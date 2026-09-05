# API MiPedido (Backend WS)

API REST para la app **MiPedido** (tienda de vestimenta unisex). Express + JWT + bcrypt, persistencia en `data.json` (se crea automáticamente con datos de prueba en el primer arranque).

## Requisitos
- Node.js >= 16

## Ejecutar local
```bash
cd backend
npm install
npm start
```
Servidor queda en `http://localhost:8080`. Health check: `GET /api/health`.

## Usuarios de prueba (seed)
| Rol | Email | Contraseña |
|---|---|---|
| ADMIN | admin@mipedido.com | admin123 |
| CLIENTE | cliente@mipedido.com | cliente123 |

## Endpoints

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | /api/auth/register | público | Registro de cliente, devuelve JWT |
| POST | /api/auth/login | público | Login, devuelve JWT |
| GET | /api/categories | autenticado | Lista categorías |
| POST | /api/categories | ADMIN | Crear categoría |
| PUT | /api/categories/:id | ADMIN | Editar categoría |
| DELETE | /api/categories/:id | ADMIN | Soft delete |
| GET | /api/products?categoria=&talla=&color= | autenticado | Lista/filtra productos |
| GET | /api/products/:id | autenticado | Detalle producto |
| POST | /api/products | ADMIN | Crear producto |
| PUT | /api/products/:id | ADMIN | Editar producto |
| DELETE | /api/products/:id | ADMIN | Soft delete |
| POST | /api/orders | autenticado | Crear pedido (descuenta stock) |
| GET | /api/orders | autenticado | Cliente: sus pedidos; ADMIN: todos |
| PUT | /api/orders/:id/estado?estado= | ADMIN | Cambiar estado (Pendiente/Enviado/Entregado/Cancelado) |

La respuesta siempre es `{ "success": boolean, "message": string, "data": ... }`.

## Seguridad
- Contraseñas hasheadas con **bcrypt**.
- Autenticación con **JWT** (Bearer) en todos los endpoints protegidos.
- **helmet** (cabeceras seguras) y **cors** habilitado.
- Validación de entrada y control de stock en pedidos.
- `JWT_SECRET` y `PORT` configurables mediante variables de entorno (ver `.env.example`).

## Despliegue (IaaS / PaaS)
Opciones gratuitas recomendadas: **Render**, **Railway** o **Fly.io**.

Ejemplo en Render:
1. Crea un Web Service apuntando a este repo.
2. Build command: `npm install`.
3. Start command: `npm start`.
4. Define la variable de entorno `JWT_SECRET` con un valor secreto.

## Conectar la app Android
En `MiPedido/app/build.gradle.kts` cambia `API_BASE_URL`:
- Emulador local: `http://10.0.2.2:8080/api/`
- Servidor desplegado: `https://TU-DOMINIO/api/`