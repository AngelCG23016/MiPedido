"""MiPedido API - backend Flask.

Servidor REST que implementa el contrato consumido por la app Android
(api/productos, api/auth/*, api/pedidos, api/admin/*, api/categorias).
Persistencia en SQLite, autenticación JWT y contraseñas con hash.
"""

from __future__ import annotations

import os
import sqlite3
import uuid
from datetime import datetime, timedelta, timezone
from functools import wraps

import jwt
from flask import Flask, g, jsonify, request, send_from_directory
from werkzeug.security import check_password_hash, generate_password_hash
from werkzeug.utils import secure_filename

BASE_DIR = os.path.dirname(os.path.abspath(__file__))

ESTADOS_VALIDOS = ("Pendiente", "Enviado", "Entregado", "Cancelado")
EXTENSIONES_IMAGEN = {"png", "jpg", "jpeg", "webp"}
PREFIJO_ID = "api_"

SCHEMA = """
CREATE TABLE IF NOT EXISTS usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario TEXT NOT NULL UNIQUE,
    correo TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    rol TEXT NOT NULL DEFAULT 'USER',
    activo INTEGER NOT NULL DEFAULT 1,
    creado_en TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS categorias (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL UNIQUE,
    eliminado INTEGER NOT NULL DEFAULT 0,
    creado_en TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS productos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_documento TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL,
    sku TEXT NOT NULL UNIQUE,
    categoria TEXT NOT NULL DEFAULT '',
    genero TEXT NOT NULL DEFAULT 'Unisex',
    precio REAL NOT NULL DEFAULT 0,
    stock INTEGER NOT NULL DEFAULT 0,
    stock_minimo INTEGER NOT NULL DEFAULT 0,
    imagen_url TEXT NOT NULL DEFAULT '',
    origen TEXT NOT NULL DEFAULT 'API',
    descripcion TEXT NOT NULL DEFAULT '',
    tallas TEXT NOT NULL DEFAULT 'S,M,L,XL',
    colores TEXT NOT NULL DEFAULT 'Negro,Blanco,Azul',
    eliminado INTEGER NOT NULL DEFAULT 0,
    idempotency_key TEXT UNIQUE,
    creado_en TEXT NOT NULL,
    actualizado_en TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS pedidos (
    id TEXT PRIMARY KEY,
    usuario_id INTEGER NOT NULL,
    fecha TEXT NOT NULL,
    estado TEXT NOT NULL DEFAULT 'Pendiente',
    total REAL NOT NULL DEFAULT 0,
    total_productos INTEGER NOT NULL DEFAULT 0,
    cantidad_items INTEGER NOT NULL DEFAULT 0,
    origen TEXT NOT NULL DEFAULT 'API',
    resumen TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS pedido_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    pedido_id TEXT NOT NULL,
    id_remoto TEXT NOT NULL,
    nombre TEXT NOT NULL,
    precio REAL NOT NULL,
    cantidad INTEGER NOT NULL,
    talla TEXT NOT NULL DEFAULT '',
    color TEXT NOT NULL DEFAULT ''
);
"""


def ahora() -> str:
    return datetime.now(timezone.utc).isoformat()


def crear_id() -> str:
    return PREFIJO_ID + str(uuid.uuid4())


def normalizar_correo(valor: str) -> str:
    return (valor or "").strip().lower()


def crear_app(config: dict | None = None) -> Flask:
    app = Flask(__name__)

    secreto = os.environ.get("JWT_SECRET")
    produccion = os.environ.get("FLASK_ENV") == "production"

    if not secreto:
        if produccion:
            raise RuntimeError("JWT_SECRET es obligatorio en producción")
        secreto = "dev-secret-cambiar-en-produccion"

    app.config.update(
        DATABASE=os.environ.get("DATABASE", os.path.join(BASE_DIR, "mipedido.db")),
        IMAGENES_DIR=os.environ.get("IMAGENES_DIR", os.path.join(BASE_DIR, "imagenes")),
        JWT_SECRET=secreto,
        JWT_EXPIRA_SEGUNDOS=int(os.environ.get("JWT_EXPIRA_SEGUNDOS", "7200")),
        MAX_CONTENT_LENGTH=8 * 1024 * 1024,
        ADMIN_USUARIO=os.environ.get("ADMIN_USUARIO", "admin"),
        ADMIN_CORREO=os.environ.get("ADMIN_CORREO", "admin@mipedido.com"),
        ADMIN_PASSWORD=os.environ.get("ADMIN_PASSWORD", "admin123"),
    )

    if config:
        app.config.update(config)

    os.makedirs(app.config["IMAGENES_DIR"], exist_ok=True)

    if produccion and app.config["JWT_SECRET"] == "dev-secret-cambiar-en-produccion":
        raise RuntimeError("Configura JWT_SECRET para producción")

    # ------------------------------------------------------------------ DB

    def conectar() -> sqlite3.Connection:
        conexion = sqlite3.connect(app.config["DATABASE"])
        conexion.row_factory = sqlite3.Row
        conexion.isolation_level = None
        conexion.execute("PRAGMA foreign_keys = ON")
        return conexion

    def bd() -> sqlite3.Connection:
        if "bd" not in g:
            g.bd = conectar()
        return g.bd

    @app.teardown_appcontext
    def cerrar_bd(_error):
        conexion = g.pop("bd", None)
        if conexion is not None:
            conexion.close()

    def inicializar_bd():
        conexion = conectar()
        try:
            conexion.executescript(SCHEMA)
            sembrar(conexion)
        finally:
            conexion.close()

    def sembrar(conexion: sqlite3.Connection):
        if conexion.execute("SELECT COUNT(*) FROM usuarios").fetchone()[0] == 0:
            conexion.execute(
                "INSERT INTO usuarios (usuario, correo, password_hash, rol, creado_en)"
                " VALUES (?, ?, ?, 'ADMIN', ?)",
                (
                    app.config["ADMIN_USUARIO"],
                    normalizar_correo(app.config["ADMIN_CORREO"]),
                    generate_password_hash(app.config["ADMIN_PASSWORD"]),
                    ahora(),
                ),
            )

        if conexion.execute("SELECT COUNT(*) FROM categorias").fetchone()[0] == 0:
            for nombre in ("Camisas", "Pantalones", "Shorts", "Zapatos", "Chalecos"):
                conexion.execute(
                    "INSERT INTO categorias (nombre, creado_en) VALUES (?, ?)",
                    (nombre, ahora()),
                )

        if conexion.execute("SELECT COUNT(*) FROM productos").fetchone()[0] == 0:
            semilla = [
                ("Camisa Oversize", "1001", "Camisas", "Mujer", 60.0, 12, 2,
                 "Camisa de algodón con corte holgado.",
                 "S,M,L,XL", "Negro,Blanco,Azul"),
                ("Camisa Formal", "1002", "Camisas", "Hombre", 75.0, 8, 2,
                 "Camisa formal de manga larga.",
                 "S,M,L,XL", "Blanco,Azul"),
                ("Pantalón Jean", "2001", "Pantalones", "Unisex", 120.0, 15, 3,
                 "Jean clásico de cinco bolsillos.",
                 "30,32,34,36", "Azul,Negro"),
                ("Chaleco Deportivo", "3001", "Chalecos", "Hombre", 100.0, 10, 2,
                 "Chaleco ligero para uso diario.",
                 "M,L,XL", "Negro,Gris"),
            ]
            for nombre, sku, categoria, genero, precio, stock, minimo, descripcion, tallas, colores in semilla:
                momento = ahora()
                conexion.execute(
                    "INSERT INTO productos (id_documento, nombre, sku, categoria, genero,"
                    " precio, stock, stock_minimo, descripcion, tallas, colores,"
                    " creado_en, actualizado_en) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    (
                        crear_id(), nombre, sku, categoria, genero, precio, stock,
                        minimo, descripcion, tallas, colores, momento, momento,
                    ),
                )

    inicializar_bd()

    # ----------------------------------------------------------- Respuestas

    def ok(**datos):
        respuesta = {"estado": "OK"}
        respuesta.update(datos)
        return jsonify(respuesta)

    def error(mensaje: str, codigo: int = 400):
        return jsonify({"estado": "ERROR", "mensaje": mensaje}), codigo

    def cuerpo_json() -> dict:
        datos = request.get_json(silent=True)
        return datos if isinstance(datos, dict) else {}

    # --------------------------------------------------------------- Auth

    def usuario_desde_token():
        cabecera = request.headers.get("Authorization", "")
        if not cabecera.startswith("Bearer "):
            return None
        token = cabecera[7:].strip()
        if not token:
            return None
        try:
            payload = jwt.decode(
                token,
                app.config["JWT_SECRET"],
                algorithms=["HS256"],
            )
            usuario_id = int(payload.get("sub"))
        except (jwt.PyJWTError, TypeError, ValueError):
            return None
        fila = bd().execute(
            "SELECT * FROM usuarios WHERE id = ? AND activo = 1",
            (usuario_id,),
        ).fetchone()
        return fila

    def requiere_auth(funcion):
        @wraps(funcion)
        def envoltura(*args, **kwargs):
            usuario = usuario_desde_token()
            if usuario is None:
                return error("No autenticado", 401)
            g.usuario = dict(usuario)
            return funcion(*args, **kwargs)

        return envoltura

    def requiere_admin(funcion):
        @wraps(funcion)
        def envoltura(*args, **kwargs):
            usuario = usuario_desde_token()
            if usuario is None:
                return error("No autenticado", 401)
            if usuario["rol"] != "ADMIN":
                return error("Acceso exclusivo para administradores", 403)
            g.usuario = dict(usuario)
            return funcion(*args, **kwargs)

        return envoltura

    def usuario_dto(fila) -> dict:
        return {
            "id": fila["id"],
            "usuario": fila["usuario"],
            "correo": fila["correo"],
            "rol": fila["rol"],
            "activo": bool(fila["activo"]),
        }

    def emitir_token(usuario_id: int, rol: str) -> str:
        expira = datetime.now(timezone.utc) + timedelta(
            seconds=app.config["JWT_EXPIRA_SEGUNDOS"]
        )
        return jwt.encode(
            {"sub": str(usuario_id), "rol": rol, "iss": "mipedido-api", "exp": expira},
            app.config["JWT_SECRET"],
            algorithm="HS256",
        )

    # ---------------------------------------------------------- Mapeadores

    def producto_dto(fila) -> dict:
        return {
            "idDocumento": fila["id_documento"],
            "nombre": fila["nombre"],
            "sku": fila["sku"],
            "categoria": fila["categoria"],
            "genero": fila["genero"],
            "precio": fila["precio"],
            "stock": fila["stock"],
            "stockMinimo": fila["stock_minimo"],
            "imagenUrl": fila["imagen_url"] or "",
            "origen": fila["origen"] or "API",
            "descripcion": fila["descripcion"] or "",
            "tallas": fila["tallas"] or "S,M,L,XL",
            "colores": fila["colores"] or "Negro,Blanco,Azul",
        }

    def categoria_dto(fila) -> dict:
        return {"id": fila["id"], "nombre": fila["nombre"]}

    def pedido_dto(fila) -> dict:
        items = bd().execute(
            "SELECT * FROM pedido_items WHERE pedido_id = ? ORDER BY id",
            (fila["id"],),
        ).fetchall()

        items_json = []
        solicitud_json = []
        for item in items:
            items_json.append(
                {
                    "idRemoto": item["id_remoto"],
                    "nombre": item["nombre"],
                    "precio": item["precio"],
                    "cantidad": item["cantidad"],
                    "talla": item["talla"],
                    "color": item["color"],
                }
            )
            solicitud_json.append(
                {
                    "idRemoto": item["id_remoto"],
                    "cantidad": item["cantidad"],
                    "talla": item["talla"],
                    "color": item["color"],
                }
            )

        return {
            "id": fila["id"],
            "usuarioId": fila["usuario_id"],
            "fecha": fila["fecha"],
            "estado": fila["estado"],
            "total": fila["total"],
            "totalProductos": fila["total_productos"],
            "cantidadItems": fila["cantidad_items"],
            "origen": fila["origen"] or "API",
            "resumen": fila["resumen"] or "",
            "items": items_json,
            "solicitud": solicitud_json,
        }

    # ------------------------------------------------------------- Rutas

    @app.get("/api/health")
    def health():
        return ok(
            aplicacion="MiPedido API",
            mensaje="Servidor Flask funcionando",
            version="1.0.0",
        )

    @app.get("/imagenes/<nombre>")
    def servir_imagen(nombre: str):
        return send_from_directory(app.config["IMAGENES_DIR"], nombre)

    @app.post("/api/auth/registro")
    def registro():
        datos = cuerpo_json()
        usuario = (datos.get("usuario") or "").strip()
        correo = normalizar_correo(datos.get("correo") or "")
        password = datos.get("password") or ""

        if not usuario or not correo or not password:
            return error("El usuario, correo y contraseña son obligatorios", 400)
        if len(password) < 8:
            return error("La contraseña debe tener al menos 8 caracteres", 400)

        existente = bd().execute(
            "SELECT 1 FROM usuarios WHERE usuario = ? OR correo = ?",
            (usuario, correo),
        ).fetchone()
        if existente is not None:
            return error("El usuario o correo ya está registrado", 409)

        cursor = bd().execute(
            "INSERT INTO usuarios (usuario, correo, password_hash, rol, creado_en)"
            " VALUES (?, ?, ?, 'USER', ?)",
            (usuario, correo, generate_password_hash(password), ahora()),
        )
        fila = bd().execute(
            "SELECT * FROM usuarios WHERE id = ?", (cursor.lastrowid,)
        ).fetchone()
        return ok(
            id=fila["id"],
            usuario=fila["usuario"],
            correo=fila["correo"],
            rol=fila["rol"],
            mensaje="Usuario registrado",
            sincronizadoFirebase=False,
        ), 201

    @app.post("/api/auth/login")
    def login():
        datos = cuerpo_json()
        correo = normalizar_correo(datos.get("correo") or "")
        password = datos.get("password") or ""

        fila = bd().execute(
            "SELECT * FROM usuarios WHERE correo = ? AND activo = 1", (correo,)
        ).fetchone()

        if fila is None or not check_password_hash(fila["password_hash"], password):
            return error("Correo o contraseña incorrectos", 401)

        token = emitir_token(fila["id"], fila["rol"])
        return ok(
            id=fila["id"],
            token=token,
            tipo="Bearer",
            expiraEn=app.config["JWT_EXPIRA_SEGUNDOS"],
            usuario=fila["usuario"],
            correo=fila["correo"],
            rol=fila["rol"],
            mensaje="Inicio de sesión correcto",
        )

    @app.get("/api/auth/perfil")
    @requiere_auth
    def perfil():
        return ok(**usuario_dto(g.usuario))

    @app.put("/api/auth/perfil")
    @requiere_auth
    def actualizar_perfil():
        datos = cuerpo_json()
        actual = g.usuario
        password_actual = datos.get("passwordActual") or datos.get("contrasenaActual")

        if not password_actual or not check_password_hash(
            actual["password_hash"], password_actual
        ):
            return error("Debes ingresar la contraseña actual", 400)

        nuevo_usuario = (datos.get("usuario") or actual["usuario"]).strip()
        nuevo_correo = normalizar_correo(datos.get("correo") or actual["correo"])
        password_nueva = datos.get("passwordNueva") or ""

        conflicto = bd().execute(
            "SELECT 1 FROM usuarios WHERE (usuario = ? OR correo = ?) AND id <> ?",
            (nuevo_usuario, nuevo_correo, actual["id"]),
        ).fetchone()
        if conflicto is not None:
            return error("El usuario o correo ya está en uso", 409)

        hash_nuevo = actual["password_hash"]
        if password_nueva:
            if len(password_nueva) < 8:
                return error("La nueva contraseña es demasiado corta", 400)
            hash_nuevo = generate_password_hash(password_nueva)

        bd().execute(
            "UPDATE usuarios SET usuario = ?, correo = ?, password_hash = ? WHERE id = ?",
            (nuevo_usuario, nuevo_correo, hash_nuevo, actual["id"]),
        )
        fila = bd().execute(
            "SELECT * FROM usuarios WHERE id = ?", (actual["id"],)
        ).fetchone()
        return ok(usuario=usuario_dto(fila), mensaje="Perfil actualizado")

    @app.delete("/api/auth/cuenta")
    @requiere_auth
    def eliminar_cuenta():
        datos = cuerpo_json()
        password_actual = datos.get("passwordActual") or datos.get("contrasenaActual")
        actual = g.usuario

        if not password_actual or not check_password_hash(
            actual["password_hash"], password_actual
        ):
            return error("Debes ingresar la contraseña actual", 400)

        bd().execute(
            "DELETE FROM pedido_items WHERE pedido_id IN"
            " (SELECT id FROM pedidos WHERE usuario_id = ?)",
            (actual["id"],),
        )
        bd().execute("DELETE FROM pedidos WHERE usuario_id = ?", (actual["id"],))
        bd().execute("DELETE FROM usuarios WHERE id = ?", (actual["id"],))
        return ok(mensaje="Cuenta eliminada")

    @app.get("/api/admin/verificar")
    @requiere_admin
    def verificar_admin():
        return ok(admin=True, usuario=g.usuario["usuario"], rol=g.usuario["rol"])

    # --------------------------------------------------------- Categorías

    @app.get("/api/categorias")
    def listar_categorias():
        filas = bd().execute(
            "SELECT * FROM categorias WHERE eliminado = 0 ORDER BY nombre"
        ).fetchall()
        return ok(categorias=[categoria_dto(f) for f in filas], total=len(filas))

    @app.post("/api/categorias")
    @requiere_admin
    def crear_categoria():
        nombre = (cuerpo_json().get("nombre") or "").strip()
        if not nombre:
            return error("El nombre es obligatorio", 400)

        existente = bd().execute(
            "SELECT * FROM categorias WHERE nombre = ?", (nombre,)
        ).fetchone()
        if existente is not None:
            if existente["eliminado"]:
                bd().execute(
                    "UPDATE categorias SET eliminado = 0 WHERE id = ?",
                    (existente["id"],),
                )
                fila = bd().execute(
                    "SELECT * FROM categorias WHERE id = ?", (existente["id"],)
                ).fetchone()
                return ok(categoria=categoria_dto(fila), mensaje="Categoría restaurada"), 201
            return error("La categoría ya existe", 409)

        cursor = bd().execute(
            "INSERT INTO categorias (nombre, creado_en) VALUES (?, ?)",
            (nombre, ahora()),
        )
        fila = bd().execute(
            "SELECT * FROM categorias WHERE id = ?", (cursor.lastrowid,)
        ).fetchone()
        return ok(categoria=categoria_dto(fila), mensaje="Categoría creada"), 201

    @app.put("/api/categorias/<int:categoria_id>")
    @requiere_admin
    def actualizar_categoria(categoria_id: int):
        fila = bd().execute(
            "SELECT * FROM categorias WHERE id = ? AND eliminado = 0",
            (categoria_id,),
        ).fetchone()
        if fila is None:
            return error("Categoría no encontrada", 404)

        nombre = (cuerpo_json().get("nombre") or "").strip()
        if not nombre:
            return error("El nombre es obligatorio", 400)

        duplicada = bd().execute(
            "SELECT 1 FROM categorias WHERE nombre = ? AND id <> ?",
            (nombre, categoria_id),
        ).fetchone()
        if duplicada is not None:
            return error("La categoría ya existe", 409)

        anterior = fila["nombre"]
        bd().execute("BEGIN")
        try:
            bd().execute(
                "UPDATE categorias SET nombre = ? WHERE id = ?",
                (nombre, categoria_id),
            )
            bd().execute(
                "UPDATE productos SET categoria = ? WHERE categoria = ?",
                (nombre, anterior),
            )
            bd().execute("COMMIT")
        except Exception:
            bd().execute("ROLLBACK")
            raise

        fila = bd().execute(
            "SELECT * FROM categorias WHERE id = ?", (categoria_id,)
        ).fetchone()
        return ok(categoria=categoria_dto(fila), mensaje="Categoría actualizada")

    @app.delete("/api/categorias/<int:categoria_id>")
    @requiere_admin
    def eliminar_categoria(categoria_id: int):
        fila = bd().execute(
            "SELECT * FROM categorias WHERE id = ? AND eliminado = 0",
            (categoria_id,),
        ).fetchone()
        if fila is None:
            return error("Categoría no encontrada", 404)

        bd().execute(
            "UPDATE categorias SET eliminado = 1 WHERE id = ?", (categoria_id,)
        )
        return ok(mensaje="Categoría eliminada")

    # ----------------------------------------------------------- Productos

    def buscar_producto(identificador: str):
        return bd().execute(
            "SELECT * FROM productos WHERE eliminado = 0 AND"
            " (id_documento = ? OR CAST(id AS TEXT) = ?)",
            (identificador, identificador),
        ).fetchone()

    def validar_producto(datos: dict, parcial: bool = False):
        if not parcial:
            if not (datos.get("nombre") or "").strip():
                return "El nombre es obligatorio"
            if not (datos.get("sku") or "").strip():
                return "El SKU es obligatorio"
            if not (datos.get("categoria") or "").strip():
                return "La categoría es obligatoria"
            if datos.get("precio") is None:
                return "El precio es obligatorio"
            if datos.get("stock") is None:
                return "El stock es obligatorio"
        return None

    def asegurar_categoria(nombre: str):
        nombre = (nombre or "").strip()
        if not nombre:
            return
        existente = bd().execute(
            "SELECT 1 FROM categorias WHERE nombre = ?", (nombre,)
        ).fetchone()
        if existente is None:
            bd().execute(
                "INSERT INTO categorias (nombre, creado_en) VALUES (?, ?)",
                (nombre, ahora()),
            )
        else:
            bd().execute(
                "UPDATE categorias SET eliminado = 0 WHERE nombre = ?", (nombre,)
            )

    @app.get("/api/productos")
    def listar_productos():
        filas = bd().execute(
            "SELECT * FROM productos WHERE eliminado = 0 ORDER BY id"
        ).fetchall()

        categoria = (request.args.get("categoria") or "").strip().lower()
        genero = (request.args.get("genero") or "").strip().lower()
        talla = (request.args.get("talla") or "").strip().lower()
        color = (request.args.get("color") or "").strip().lower()

        def contiene(valor: str, buscado: str) -> bool:
            return buscado in {
                parte.strip().lower() for parte in (valor or "").split(",")
            }

        resultado = []
        for fila in filas:
            if categoria and fila["categoria"].lower() != categoria:
                continue
            if genero and fila["genero"].lower() != genero:
                continue
            if talla and not contiene(fila["tallas"], talla):
                continue
            if color and not contiene(fila["colores"], color):
                continue
            resultado.append(producto_dto(fila))

        return ok(productos=resultado, total=len(resultado))

    @app.get("/api/productos/<identificador>")
    def obtener_producto(identificador: str):
        fila = buscar_producto(identificador)
        if fila is None:
            return error("Producto no encontrado", 404)
        return ok(producto=producto_dto(fila), **producto_dto(fila))

    @app.get("/api/productos/<identificador>/stock")
    @requiere_auth
    def consultar_stock(identificador: str):
        fila = buscar_producto(identificador)
        if fila is None:
            return error("Producto no encontrado", 404)
        return ok(idDocumento=fila["id_documento"], stock=fila["stock"])

    @app.post("/api/productos")
    @requiere_admin
    def crear_producto():
        datos = cuerpo_json()
        mensaje = validar_producto(datos)
        if mensaje:
            return error(mensaje, 400)

        clave_idempotencia = request.headers.get("Idempotency-Key")
        if clave_idempotencia:
            existente = bd().execute(
                "SELECT * FROM productos WHERE idempotency_key = ?",
                (clave_idempotencia,),
            ).fetchone()
            if existente is not None:
                return ok(
                    producto=producto_dto(existente),
                    idDocumento=existente["id_documento"],
                    mensaje="Producto ya creado",
                )

        sku = (datos.get("sku") or "").strip()
        if bd().execute("SELECT 1 FROM productos WHERE sku = ?", (sku,)).fetchone():
            return error("El SKU ya existe", 409)

        categoria = (datos.get("categoria") or "").strip()
        asegurar_categoria(categoria)

        momento = ahora()
        id_documento = crear_id()
        try:
            cursor = bd().execute(
                "INSERT INTO productos (id_documento, nombre, sku, categoria, genero,"
                " precio, stock, stock_minimo, imagen_url, origen, descripcion,"
                " tallas, colores, idempotency_key, creado_en, actualizado_en)"
                " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                (
                    id_documento,
                    (datos.get("nombre") or "").strip(),
                    sku,
                    categoria,
                    (datos.get("genero") or "Unisex").strip() or "Unisex",
                    float(datos.get("precio") or 0),
                    int(datos.get("stock") or 0),
                    int(datos.get("stockMinimo") or 0),
                    datos.get("imagenUrl") or "",
                    "API",
                    datos.get("descripcion") or "",
                    datos.get("tallas") or "S,M,L,XL",
                    datos.get("colores") or "Negro,Blanco,Azul",
                    clave_idempotencia,
                    momento,
                    momento,
                ),
            )
        except sqlite3.IntegrityError:
            return error("El SKU ya existe", 409)

        fila = bd().execute(
            "SELECT * FROM productos WHERE id = ?", (cursor.lastrowid,)
        ).fetchone()
        return ok(
            producto=producto_dto(fila),
            idDocumento=fila["id_documento"],
            mensaje="Producto creado",
        ), 201

    @app.put("/api/productos/<identificador>")
    @requiere_admin
    def actualizar_producto(identificador: str):
        fila = buscar_producto(identificador)
        if fila is None:
            return error("Producto no encontrado", 404)

        datos = cuerpo_json()
        mensaje = validar_producto(datos, parcial=True)
        if mensaje:
            return error(mensaje, 400)

        if datos.get("sku") is not None:
            sku = (datos.get("sku") or "").strip()
            if not sku:
                return error("El SKU es obligatorio", 400)
            duplicado = bd().execute(
                "SELECT 1 FROM productos WHERE sku = ? AND id <> ?",
                (sku, fila["id"]),
            ).fetchone()
            if duplicado is not None:
                return error("El SKU ya existe", 409)

        categoria = datos.get("categoria")
        if categoria is not None:
            asegurar_categoria(str(categoria))

        campos = {
            "nombre": datos.get("nombre"),
            "sku": datos.get("sku"),
            "categoria": datos.get("categoria"),
            "genero": datos.get("genero"),
            "precio": datos.get("precio"),
            "stock": datos.get("stock"),
            "stock_minimo": datos.get("stockMinimo"),
            "imagen_url": datos.get("imagenUrl"),
            "descripcion": datos.get("descripcion"),
            "tallas": datos.get("tallas"),
            "colores": datos.get("colores"),
        }
        asignaciones = []
        valores = []
        for columna, valor in campos.items():
            if valor is None:
                continue
            if columna in ("precio",):
                valor = float(valor)
            elif columna in ("stock", "stock_minimo"):
                valor = int(valor)
            elif columna in ("nombre", "sku", "categoria", "genero"):
                valor = str(valor).strip()
            asignaciones.append(f"{columna} = ?")
            valores.append(valor)

        if not asignaciones:
            return error("No hay campos para actualizar", 400)

        asignaciones.append("actualizado_en = ?")
        valores.append(ahora())
        valores.append(fila["id"])
        bd().execute(
            f"UPDATE productos SET {', '.join(asignaciones)} WHERE id = ?",
            tuple(valores),
        )

        fila = bd().execute(
            "SELECT * FROM productos WHERE id = ?", (fila["id"],)
        ).fetchone()
        return ok(
            producto=producto_dto(fila),
            idDocumento=fila["id_documento"],
            mensaje="Producto actualizado",
        )

    @app.delete("/api/productos/<identificador>")
    @requiere_admin
    def eliminar_producto(identificador: str):
        fila = buscar_producto(identificador)
        if fila is None:
            return error("Producto no encontrado", 404)
        bd().execute(
            "UPDATE productos SET eliminado = 1, actualizado_en = ? WHERE id = ?",
            (ahora(), fila["id"]),
        )
        return ok(idDocumento=fila["id_documento"], mensaje="Producto eliminado")

    @app.post("/api/productos/<identificador>/imagen")
    @requiere_admin
    def subir_imagen(identificador: str):
        fila = buscar_producto(identificador)
        if fila is None:
            return error("Producto no encontrado", 404)

        archivo = request.files.get("imagen")
        if archivo is None or not archivo.filename:
            return error("Debes adjuntar una imagen en el campo 'imagen'", 400)

        nombre_seguro = secure_filename(archivo.filename)
        extension = nombre_seguro.rsplit(".", 1)[-1].lower() if "." in nombre_seguro else ""
        if extension not in EXTENSIONES_IMAGEN:
            return error("Formato de imagen no permitido", 400)

        nombre_archivo = f"{uuid.uuid4().hex}.{extension}"
        destino = os.path.join(app.config["IMAGENES_DIR"], nombre_archivo)
        archivo.save(destino)

        anterior = fila["imagen_url"] or ""
        url = request.url_root.rstrip("/") + "/imagenes/" + nombre_archivo

        if anterior.startswith(request.url_root.rstrip("/") + "/imagenes/"):
            anterior_archivo = anterior.rsplit("/", 1)[-1]
            ruta_anterior = os.path.join(app.config["IMAGENES_DIR"], anterior_archivo)
            if os.path.isfile(ruta_anterior):
                try:
                    os.remove(ruta_anterior)
                except OSError:
                    pass

        bd().execute(
            "UPDATE productos SET imagen_url = ?, actualizado_en = ? WHERE id = ?",
            (url, ahora(), fila["id"]),
        )
        fila = bd().execute(
            "SELECT * FROM productos WHERE id = ?", (fila["id"],)
        ).fetchone()
        return ok(
            idDocumento=fila["id_documento"],
            imagenUrl=fila["imagen_url"],
            producto=producto_dto(fila),
            mensaje="Imagen actualizada",
        )

    @app.delete("/api/productos/<identificador>/imagen")
    @requiere_admin
    def eliminar_imagen(identificador: str):
        fila = buscar_producto(identificador)
        if fila is None:
            return error("Producto no encontrado", 404)

        anterior = fila["imagen_url"] or ""
        if anterior.startswith(request.url_root.rstrip("/") + "/imagenes/"):
            archivo = anterior.rsplit("/", 1)[-1]
            ruta = os.path.join(app.config["IMAGENES_DIR"], archivo)
            if os.path.isfile(ruta):
                try:
                    os.remove(ruta)
                except OSError:
                    pass

        bd().execute(
            "UPDATE productos SET imagen_url = '', actualizado_en = ? WHERE id = ?",
            (ahora(), fila["id"]),
        )
        fila = bd().execute(
            "SELECT * FROM productos WHERE id = ?", (fila["id"],)
        ).fetchone()
        return ok(
            idDocumento=fila["id_documento"],
            imagenUrl="",
            producto=producto_dto(fila),
            mensaje="Imagen eliminada",
        )

    # ------------------------------------------------------------- Pedidos

    def pedido_accsesible(pedido_id: str, usuario: dict):
        fila = bd().execute(
            "SELECT * FROM pedidos WHERE id = ?", (pedido_id,)
        ).fetchone()
        if fila is None:
            return None
        if usuario["rol"] != "ADMIN" and fila["usuario_id"] != usuario["id"]:
            return None
        return fila

    @app.post("/api/pedidos")
    @requiere_auth
    def crear_pedido():
        datos = cuerpo_json()
        usuario = g.usuario
        pedido_id = (datos.get("id") or "").strip() or str(uuid.uuid4())
        items = datos.get("items")

        if not isinstance(items, list) or not items:
            return error("El pedido no tiene productos", 400)

        existente = bd().execute(
            "SELECT * FROM pedidos WHERE id = ?", (pedido_id,)
        ).fetchone()
        if existente is not None:
            if existente["usuario_id"] != usuario["id"] and usuario["rol"] != "ADMIN":
                return error("El pedido pertenece a otro usuario", 403)
            return ok(pedido=pedido_dto(existente), mensaje="Pedido confirmado")

        preparados = []
        total = 0.0
        total_unidades = 0
        for item in items:
            if not isinstance(item, dict):
                return error("Formato de producto inválido", 400)

            id_remoto = (item.get("idRemoto") or "").strip()
            try:
                cantidad = int(item.get("cantidad") or 0)
            except (TypeError, ValueError):
                return error("Cantidad inválida", 400)

            if not id_remoto or cantidad <= 0:
                return error("Producto o cantidad inválidos", 400)

            producto = bd().execute(
                "SELECT * FROM productos WHERE id_documento = ? AND eliminado = 0",
                (id_remoto,),
            ).fetchone()
            if producto is None:
                return error("Un producto del pedido ya no existe", 400)
            if producto["stock"] < cantidad:
                return error(
                    f"Stock insuficiente para {producto['nombre']}", 409
                )

            precio = float(producto["precio"])
            total += precio * cantidad
            total_unidades += cantidad
            preparados.append(
                {
                    "id_remoto": id_remoto,
                    "nombre": producto["nombre"],
                    "precio": precio,
                    "cantidad": cantidad,
                    "talla": (item.get("talla") or "").strip(),
                    "color": (item.get("color") or "").strip(),
                    "producto_id": producto["id"],
                }
            )

        resumen = ", ".join(
            f"{p['nombre']} x{p['cantidad']}" for p in preparados
        )

        bd().execute("BEGIN IMMEDIATE")
        try:
            for preparado in preparados:
                cursor = bd().execute(
                    "UPDATE productos SET stock = stock - ?"
                    " WHERE id = ? AND stock >= ?",
                    (preparado["cantidad"], preparado["producto_id"], preparado["cantidad"]),
                )
                if cursor.rowcount != 1:
                    raise ValueError("Stock insuficiente")

            bd().execute(
                "INSERT INTO pedidos (id, usuario_id, fecha, estado, total,"
                " total_productos, cantidad_items, origen, resumen)"
                " VALUES (?,?,?,?,?,?,?,?,?)",
                (
                    pedido_id,
                    usuario["id"],
                    ahora(),
                    "Pendiente",
                    total,
                    len(preparados),
                    total_unidades,
                    "API",
                    resumen,
                ),
            )
            for preparado in preparados:
                bd().execute(
                    "INSERT INTO pedido_items (pedido_id, id_remoto, nombre,"
                    " precio, cantidad, talla, color) VALUES (?,?,?,?,?,?,?)",
                    (
                        pedido_id,
                        preparado["id_remoto"],
                        preparado["nombre"],
                        preparado["precio"],
                        preparado["cantidad"],
                        preparado["talla"],
                        preparado["color"],
                    ),
                )
            bd().execute("COMMIT")
        except ValueError:
            bd().execute("ROLLBACK")
            return error("Stock insuficiente", 409)
        except Exception:
            bd().execute("ROLLBACK")
            raise

        fila = bd().execute(
            "SELECT * FROM pedidos WHERE id = ?", (pedido_id,)
        ).fetchone()
        return ok(pedido=pedido_dto(fila), mensaje="Pedido confirmado"), 201

    @app.get("/api/pedidos")
    @requiere_auth
    def listar_pedidos():
        if g.usuario["rol"] == "ADMIN":
            filas = bd().execute(
                "SELECT * FROM pedidos ORDER BY fecha DESC"
            ).fetchall()
        else:
            filas = bd().execute(
                "SELECT * FROM pedidos WHERE usuario_id = ? ORDER BY fecha DESC",
                (g.usuario["id"],),
            ).fetchall()
        return ok(pedidos=[pedido_dto(f) for f in filas], total=len(filas))

    @app.get("/api/pedidos/<pedido_id>")
    @requiere_auth
    def obtener_pedido(pedido_id: str):
        fila = pedido_accsesible(pedido_id, g.usuario)
        if fila is None:
            return error("Pedido no encontrado", 404)
        return ok(pedido=pedido_dto(fila))

    def devolver_stock(pedido_id: str):
        items = bd().execute(
            "SELECT id_remoto, cantidad FROM pedido_items WHERE pedido_id = ?",
            (pedido_id,),
        ).fetchall()
        for item in items:
            bd().execute(
                "UPDATE productos SET stock = stock + ? WHERE id_documento = ?",
                (item["cantidad"], item["id_remoto"]),
            )

    @app.put("/api/pedidos/<pedido_id>/estado")
    @requiere_admin
    def actualizar_estado(pedido_id: str):
        fila = bd().execute(
            "SELECT * FROM pedidos WHERE id = ?", (pedido_id,)
        ).fetchone()
        if fila is None:
            return error("Pedido no encontrado", 404)

        nuevo_estado = (cuerpo_json().get("estado") or "").strip()
        if nuevo_estado not in ESTADOS_VALIDOS:
            return error("Estado inválido", 400)

        bd().execute("BEGIN IMMEDIATE")
        try:
            if nuevo_estado == "Cancelado" and fila["estado"] != "Cancelado":
                devolver_stock(pedido_id)
            bd().execute(
                "UPDATE pedidos SET estado = ? WHERE id = ?",
                (nuevo_estado, pedido_id),
            )
            bd().execute("COMMIT")
        except Exception:
            bd().execute("ROLLBACK")
            raise

        fila = bd().execute(
            "SELECT * FROM pedidos WHERE id = ?", (pedido_id,)
        ).fetchone()
        return ok(pedido=pedido_dto(fila), mensaje="Estado actualizado")

    @app.put("/api/pedidos/<pedido_id>/cancelar")
    @requiere_auth
    def cancelar_pedido(pedido_id: str):
        fila = pedido_accsesible(pedido_id, g.usuario)
        if fila is None:
            return error("Pedido no encontrado", 404)

        if fila["estado"] == "Cancelado":
            return ok(pedido=pedido_dto(fila), mensaje="El pedido ya estaba cancelado")
        if fila["estado"] != "Pendiente":
            return error("Solo se pueden cancelar pedidos pendientes", 409)

        bd().execute("BEGIN IMMEDIATE")
        try:
            devolver_stock(pedido_id)
            bd().execute(
                "UPDATE pedidos SET estado = 'Cancelado' WHERE id = ?",
                (pedido_id,),
            )
            bd().execute("COMMIT")
        except Exception:
            bd().execute("ROLLBACK")
            raise

        fila = bd().execute(
            "SELECT * FROM pedidos WHERE id = ?", (pedido_id,)
        ).fetchone()
        return ok(pedido=pedido_dto(fila), mensaje="Pedido cancelado")

    # ------------------------------------------------------------ Errores

    @app.after_request
    def cabeceras_cors(respuesta):
        respuesta.headers["Access-Control-Allow-Origin"] = "*"
        respuesta.headers["Access-Control-Allow-Headers"] = (
            "Content-Type, Authorization, Idempotency-Key"
        )
        respuesta.headers["Access-Control-Allow-Methods"] = (
            "GET, POST, PUT, DELETE, OPTIONS"
        )
        return respuesta

    @app.errorhandler(404)
    def no_encontrado(_error):
        return error("Recurso no encontrado", 404)

    @app.errorhandler(405)
    def metodo_no_permitido(_error):
        return error("Método no permitido", 405)

    @app.errorhandler(413)
    def demasiado_grande(_error):
        return error("El archivo supera el tamaño máximo permitido", 413)

    return app


app = crear_app()


if __name__ == "__main__":
    app.run(
        host=os.environ.get("HOST", "0.0.0.0"),
        port=int(os.environ.get("PORT", "8080")),
        debug=os.environ.get("FLASK_ENV") != "production",
    )
