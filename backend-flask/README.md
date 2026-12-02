# MiPedido API (Flask)

Backend REST que implementa el contrato consumido por la app Android de
MiPedido. Incluye autenticación JWT, catálogo de productos, categorías,
pedidos, control de stock, roles de administrador y carga de imágenes.

## Requisitos

- Python 3.10+
- pip / venv

## Puesta en marcha local

```bash
cd backend-flask
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env        # ajusta JWT_SECRET y credenciales
export $(grep -v '^#' .env | xargs)
python app.py
```

El servidor queda en `http://localhost:8080`. La primera ejecución crea
`mipedido.db` y siembra categorías, productos y el usuario administrador.

Credenciales iniciales por defecto (cámbialas en producción):

- Administrador: `admin@mipedido.com` / `admin123`
- Regístrate desde la app para crear clientes.

## Variables de entorno

| Variable | Descripción | Por defecto |
| --- | --- | --- |
| `JWT_SECRET` | Secreto para firmar tokens (obligatorio en producción) | valor de desarrollo |
| `DATABASE` | Ruta del archivo SQLite | `./mipedido.db` |
| `IMAGENES_DIR` | Carpeta donde se guardan las imágenes | `./imagenes` |
| `JWT_EXPIRA_SEGUNDOS` | Duración del token | `7200` |
| `ADMIN_USUARIO` | Usuario administrador inicial | `admin` |
| `ADMIN_CORREO` | Correo administrador inicial | `admin@mipedido.com` |
| `ADMIN_PASSWORD` | Contraseña administrador inicial | `admin123` |
| `HOST` / `PORT` | Dirección y puerto del servidor | `0.0.0.0` / `8080` |
| `FLASK_ENV` | `production` desactiva debug y exige `JWT_SECRET` | `development` |

## Producción

```bash
export JWT_SECRET="$(python3 -c 'import secrets; print(secrets.token_hex(32))')"
export FLASK_ENV=production
gunicorn --workers 2 --bind 0.0.0.0:8080 app:app
```

Coloca un proxy inverso (Nginx, Caddy o un balanceador) con HTTPS delante.
Si publicas en una IP o dominio nuevo, actualiza `BASE_URL` en
`app/src/main/java/com/app/mipedido/api/ApiClient.java` o usa `adb reverse`
para apuntar al servidor local durante las pruebas.

## Endpoints

### Salud

- `GET /api/health`

### Autenticación

- `POST /api/auth/registro` — `{usuario, correo, password}`
- `POST /api/auth/login` — `{correo, password}` → `{token, tipo, expiraEn, usuario, correo, rol}`
- `GET /api/auth/perfil` — requiere `Authorization: Bearer <token>`
- `PUT /api/auth/perfil` — `{usuario, correo, passwordActual, passwordNueva?}`
- `DELETE /api/auth/cuenta` — `{passwordActual}`
- `GET /api/admin/verificar` — solo administradores

### Categorías

- `GET /api/categorias`
- `POST /api/categorias` — admin, `{nombre}`
- `PUT /api/categorias/{id}` — admin, `{nombre}`
- `DELETE /api/categorias/{id}` — admin (borrado lógico)

### Productos

- `GET /api/productos` — filtros opcionales `categoria`, `genero`, `talla`, `color`
- `GET /api/productos/{id}` — acepta `idDocumento` o id numérico
- `GET /api/productos/{id}/stock`
- `POST /api/productos` — admin, requiere `Idempotency-Key`
- `PUT /api/productos/{id}` — admin
- `DELETE /api/productos/{id}` — admin (borrado lógico)
- `POST /api/productos/{id}/imagen` — admin, multipart con campo `imagen`
- `DELETE /api/productos/{id}/imagen` — admin

### Pedidos

- `POST /api/pedidos` — `{id, items:[{idRemoto, cantidad, talla, color}]}`
- `GET /api/pedidos` — el cliente ve los suyos, el admin ve todos
- `GET /api/pedidos/{id}`
- `PUT /api/pedidos/{id}/estado` — admin, `{estado}`
- `PUT /api/pedidos/{id}/cancelar` — dueño o admin; devuelve el stock

## Pruebas

```bash
cd backend-flask
python -m unittest discover -s tests -v
```

Las pruebas crean una base temporal, registran usuarios, validan roles,
crean categorías/productos y ejecutan el flujo completo de un pedido con
descuento y reposición de stock.

## Notas de integración con Android

- Los identificadores de producto usan el prefijo `api_`.
- Las respuestas correctas incluyen `"estado": "OK"`; los errores usan
  `"estado": "ERROR"` y `"mensaje"`.
- La app envía el token JWT en `Authorization: Bearer ...`.
- La creación de productos es idempotente mediante `Idempotency-Key`.
- El alta de imágenes devuelve `idDocumento` e `imagenUrl` en la raíz.
