import os
import sys
import tempfile
import unittest
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

_DIR_IMPORTACION = tempfile.mkdtemp(prefix="mipedido-import-")
os.environ.setdefault("DATABASE", os.path.join(_DIR_IMPORTACION, "import.db"))
os.environ.setdefault("IMAGENES_DIR", os.path.join(_DIR_IMPORTACION, "imagenes"))
os.environ.setdefault(
    "JWT_SECRET", "test-secret-con-mas-de-treinta-y-dos-bytes"
)

import app as backend  # noqa: E402


class MiPedidoApiTest(unittest.TestCase):

    def setUp(self):
        self.directorio = tempfile.mkdtemp(prefix="mipedido-test-")
        self.app = backend.crear_app(
            {
                "TESTING": True,
                "DATABASE": os.path.join(self.directorio, "test.db"),
                "IMAGENES_DIR": os.path.join(self.directorio, "imagenes"),
                "JWT_SECRET": "test-secret-con-mas-de-treinta-y-dos-bytes",
                "ADMIN_USUARIO": "admin",
                "ADMIN_CORREO": "admin@mipedido.com",
                "ADMIN_PASSWORD": "admin123",
            }
        )
        self.client = self.app.test_client()

    def login(self, correo, password):
        respuesta = self.client.post(
            "/api/auth/login",
            json={"correo": correo, "password": password},
        )
        self.assertEqual(respuesta.status_code, 200, respuesta.get_data(as_text=True))
        return respuesta.get_json()["token"]

    def login_admin(self):
        return self.login("admin@mipedido.com", "admin123")

    def test_health(self):
        respuesta = self.client.get("/api/health")
        self.assertEqual(respuesta.status_code, 200)
        cuerpo = respuesta.get_json()
        self.assertEqual(cuerpo["estado"], "OK")

    def test_registro_login_y_perfil(self):
        correo = f"{uuid.uuid4().hex[:8]}@example.com"
        registro = self.client.post(
            "/api/auth/registro",
            json={"usuario": "cliente_" + uuid.uuid4().hex[:6],
                  "correo": correo, "password": "Clave1234"},
        )
        self.assertEqual(registro.status_code, 201, registro.get_data(as_text=True))

        token = self.login(correo, "Clave1234")
        perfil = self.client.get(
            "/api/auth/perfil", headers={"Authorization": f"Bearer {token}"}
        )
        self.assertEqual(perfil.status_code, 200)
        self.assertEqual(perfil.get_json()["correo"], correo)

    def test_admin_y_categorias(self):
        token = self.login_admin()
        cabeceras = {"Authorization": f"Bearer {token}"}

        verificar = self.client.get("/api/admin/verificar", headers=cabeceras)
        self.assertEqual(verificar.status_code, 200)

        nombre = "Categoria_" + uuid.uuid4().hex[:6]
        crear = self.client.post(
            "/api/categorias", headers=cabeceras, json={"nombre": nombre}
        )
        self.assertEqual(crear.status_code, 201, crear.get_data(as_text=True))
        categoria = crear.get_json()["categoria"]

        nuevo = nombre + "_edit"
        actualizar = self.client.put(
            f"/api/categorias/{categoria['id']}",
            headers=cabeceras,
            json={"nombre": nuevo},
        )
        self.assertEqual(actualizar.status_code, 200)
        self.assertEqual(actualizar.get_json()["categoria"]["nombre"], nuevo)

        eliminar = self.client.delete(
            f"/api/categorias/{categoria['id']}", headers=cabeceras
        )
        self.assertEqual(eliminar.status_code, 200)

        listado = self.client.get("/api/categorias").get_json()
        self.assertNotIn(nuevo, [c["nombre"] for c in listado["categorias"]])

    def test_productos_crud(self):
        token = self.login_admin()
        cabeceras = {
            "Authorization": f"Bearer {token}",
            "Idempotency-Key": uuid.uuid4().hex,
        }

        sku = "SKU-" + uuid.uuid4().hex[:6]
        crear = self.client.post(
            "/api/productos",
            headers=cabeceras,
            json={
                "nombre": "Producto prueba",
                "sku": sku,
                "categoria": "Camisas",
                "genero": "Unisex",
                "precio": 55.5,
                "stock": 4,
                "stockMinimo": 1,
                "descripcion": "Prueba",
                "tallas": "S,M,L",
                "colores": "Negro,Blanco",
            },
        )
        self.assertEqual(crear.status_code, 201, crear.get_data(as_text=True))
        cuerpo = crear.get_json()
        self.assertTrue(cuerpo["idDocumento"].startswith("api_"))
        producto = cuerpo["producto"]
        self.assertEqual(producto["descripcion"], "Prueba")

        id_documento = producto["idDocumento"]
        actualizar = self.client.put(
            f"/api/productos/{id_documento}",
            headers={"Authorization": f"Bearer {token}"},
            json={"stock": 9},
        )
        self.assertEqual(actualizar.status_code, 200)
        self.assertEqual(actualizar.get_json()["producto"]["stock"], 9)

        publico = self.client.get("/api/productos").get_json()
        self.assertEqual(publico["total"], len(publico["productos"]))
        self.assertIn(id_documento, [p["idDocumento"] for p in publico["productos"]])

        eliminar = self.client.delete(
            f"/api/productos/{id_documento}",
            headers={"Authorization": f"Bearer {token}"},
        )
        self.assertEqual(eliminar.status_code, 200)

        publico = self.client.get("/api/productos").get_json()
        self.assertNotIn(id_documento, [p["idDocumento"] for p in publico["productos"]])

    def test_flujo_pedido_y_cancelacion(self):
        correo = f"cliente_{uuid.uuid4().hex[:8]}@example.com"
        self.client.post(
            "/api/auth/registro",
            json={"usuario": "cliente_" + uuid.uuid4().hex[:6],
                  "correo": correo, "password": "Clave1234"},
        )
        token = self.login(correo, "Clave1234")
        cabeceras = {"Authorization": f"Bearer {token}"}

        producto = self.client.get("/api/productos").get_json()["productos"][0]
        stock_inicial = producto["stock"]
        id_documento = producto["idDocumento"]

        crear = self.client.post(
            "/api/pedidos",
            headers=cabeceras,
            json={
                "id": str(uuid.uuid4()),
                "items": [
                    {
                        "idRemoto": id_documento,
                        "cantidad": 1,
                        "talla": "M",
                        "color": "Negro",
                    }
                ],
            },
        )
        self.assertEqual(crear.status_code, 201, crear.get_data(as_text=True))
        pedido = crear.get_json()["pedido"]
        self.assertEqual(pedido["estado"], "Pendiente")
        self.assertEqual(pedido["items"][0]["idRemoto"], id_documento)

        productos = self.client.get("/api/productos").get_json()["productos"]
        actual = next(p for p in productos if p["idDocumento"] == id_documento)
        self.assertEqual(actual["stock"], stock_inicial - 1)

        listado = self.client.get("/api/pedidos", headers=cabeceras).get_json()
        self.assertEqual(listado["total"], 1)
        self.assertEqual(listado["pedidos"][0]["id"], pedido["id"])

        cancelar = self.client.put(
            f"/api/pedidos/{pedido['id']}/cancelar", headers=cabeceras
        )
        self.assertEqual(cancelar.status_code, 200, cancelar.get_data(as_text=True))
        self.assertEqual(cancelar.get_json()["pedido"]["estado"], "Cancelado")

        productos = self.client.get("/api/productos").get_json()["productos"]
        actual = next(p for p in productos if p["idDocumento"] == id_documento)
        self.assertEqual(actual["stock"], stock_inicial)

    def test_cliente_no_puede_crear_productos_ni_categorias(self):
        correo = f"cliente_{uuid.uuid4().hex[:8]}@example.com"
        self.client.post(
            "/api/auth/registro",
            json={"usuario": "cliente_" + uuid.uuid4().hex[:6],
                  "correo": correo, "password": "Clave1234"},
        )
        token = self.login(correo, "Clave1234")
        cabeceras = {"Authorization": f"Bearer {token}"}

        producto = self.client.post(
            "/api/productos",
            headers=cabeceras,
            json={
                "nombre": "No permitido",
                "sku": "X-" + uuid.uuid4().hex[:6],
                "categoria": "Camisas",
                "precio": 10,
                "stock": 1,
            },
        )
        self.assertEqual(producto.status_code, 403)

        categoria = self.client.post(
            "/api/categorias", headers=cabeceras, json={"nombre": "Otra"}
        )
        self.assertEqual(categoria.status_code, 403)


if __name__ == "__main__":
    unittest.main()
