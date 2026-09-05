const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const fs = require('fs');
const path = require('path');

const PORT = process.env.PORT || 8080;
const JWT_SECRET = process.env.JWT_SECRET || 'cambia-este-secreto-en-produccion';
const DB_FILE = path.join(__dirname, process.env.DB_FILE || 'data.json');
const ESTADOS = ['Pendiente', 'Enviado', 'Entregado', 'Cancelado'];

let db = loadDb();

function loadDb() {
  if (fs.existsSync(DB_FILE)) {
    return JSON.parse(fs.readFileSync(DB_FILE, 'utf8'));
  }
  const seeded = buildSeed();
  persist(seeded);
  return seeded;
}

function persist(data) {
  fs.writeFileSync(DB_FILE, JSON.stringify(data, null, 2));
}

function nextId(kind) {
  const key = {
    users: 'userId',
    categories: 'categoryId',
    products: 'productId',
    orders: 'orderId',
    orderItems: 'orderItemId'
  }[kind];
  db.seq = db.seq || {};
  db.seq[key] = (db.seq[key] || 0) + 1;
  return db.seq[key];
}

function buildSeed() {
  const admin = {
    id: 1,
    nombre: 'Administrador',
    email: 'admin@mipedido.com',
    password: bcrypt.hashSync('admin123', 10),
    rol: 'ADMIN'
  };
  const cliente = {
    id: 2,
    nombre: 'Cliente Demo',
    email: 'cliente@mipedido.com',
    password: bcrypt.hashSync('cliente123', 10),
    rol: 'CLIENTE'
  };
  const categorias = [
    { id: 1, nombre: 'Camisetas', deleted: false },
    { id: 2, nombre: 'Pantalones', deleted: false },
    { id: 3, nombre: 'Chaquetas', deleted: false },
    { id: 4, nombre: 'Accesorios', deleted: false }
  ];
  const productos = [
    { id: 1, nombre: 'Camiseta Básica', descripcion: 'Camiseta de algodón unisex, corte regular.', precio: 45, categoriaId: 1, categoriaNombre: 'Camisetas', tallas: 'S,M,L,XL', colores: 'Negro,Blanco,Azul', stock: 10, imagenUrl: 'https://picsum.photos/seed/camiseta1/400/400', deleted: false },
    { id: 2, nombre: 'Camiseta Oversize', descripcion: 'Camiseta holgada con cuello redondo.', precio: 60, categoriaId: 1, categoriaNombre: 'Camisetas', tallas: 'S,M,L,XL,XXL', colores: 'Negro,Gris', stock: 8, imagenUrl: 'https://picsum.photos/seed/camiseta2/400/400', deleted: false },
    { id: 3, nombre: 'Jean Clásico', descripcion: 'Pantalón jean 5 bolsillos, tiro medio.', precio: 120, categoriaId: 2, categoriaNombre: 'Pantalones', tallas: '30,32,34,36', colores: 'Azul,Negro', stock: 15, imagenUrl: 'https://picsum.photos/seed/jean1/400/400', deleted: false },
    { id: 4, nombre: 'Chino Slim', descripcion: 'Pantalón chino slim, tejido suave.', precio: 95, categoriaId: 2, categoriaNombre: 'Pantalones', tallas: '30,32,34', colores: 'Beige,Negro', stock: 12, imagenUrl: 'https://picsum.photos/seed/chino1/400/400', deleted: false },
    { id: 5, nombre: 'Chaqueta Denim', descripcion: 'Chaqueta de mezclilla con botones metálicos.', precio: 180, categoriaId: 3, categoriaNombre: 'Chaquetas', tallas: 'S,M,L,XL', colores: 'Azul,Negro', stock: 6, imagenUrl: 'https://picsum.photos/seed/denim1/400/400', deleted: false },
    { id: 6, nombre: 'Bomber Negra', descripcion: 'Chaqueta bomber acolchada, estilo urbano.', precio: 220, categoriaId: 3, categoriaNombre: 'Chaquetas', tallas: 'M,L,XL', colores: 'Negro', stock: 5, imagenUrl: 'https://picsum.photos/seed/bomber1/400/400', deleted: false },
    { id: 7, nombre: 'Gorra Trucker', descripcion: 'Gorra de malla con cierre ajustable.', precio: 35, categoriaId: 4, categoriaNombre: 'Accesorios', tallas: 'U', colores: 'Negro,Azul,Rojo', stock: 20, imagenUrl: 'https://picsum.photos/seed/gorra1/400/400', deleted: false },
    { id: 8, nombre: 'Bufanda Tejida', descripcion: 'Bufanda de lana suave, unisex.', precio: 40, categoriaId: 4, categoriaNombre: 'Accesorios', tallas: 'U', colores: 'Gris,Verde', stock: 14, imagenUrl: 'https://picsum.photos/seed/bufanda1/400/400', deleted: false }
  ];
  return {
    seq: { userId: 2, categoryId: 4, productId: 8, orderId: 0, orderItemId: 0 },
    users: [admin, cliente],
    categories: categorias,
    products: productos,
    orders: [],
    orderItems: []
  };
}

const app = express();
app.use(helmet());
app.use(cors());
app.use(express.json());

const ok = (data, message = 'OK') => ({ success: true, message, data });

function signToken(user) {
  return jwt.sign({ sub: user.id, rol: user.rol }, JWT_SECRET, { expiresIn: '7d' });
}

function toAuth(user) {
  return {
    token: signToken(user),
    user: { id: user.id, nombre: user.nombre, email: user.email, rol: user.rol }
  };
}

function auth(req, res, next) {
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7) : null;
  if (!token) {
    return res.status(401).json({ success: false, message: 'No autenticado' });
  }
  try {
    const payload = jwt.verify(token, JWT_SECRET);
    req.user = db.users.find(u => u.id === +payload.sub);
    if (!req.user) {
      throw new Error('Usuario inexistente');
    }
    next();
  } catch (e) {
    return res.status(401).json({ success: false, message: 'Token inválido o expirado' });
  }
}

function admin(req, res, next) {
  if (req.user && req.user.rol === 'ADMIN') {
    return next();
  }
  return res.status(403).json({ success: false, message: 'Acceso denegado' });
}

const splits = raw => (raw || '').split(',').map(s => s.trim().toLowerCase()).filter(Boolean);

app.get('/api/health', (req, res) => res.json(ok({ status: 'ok' })));

app.post('/api/auth/register', (req, res) => {
  const { nombre, email, password } = req.body || {};
  if (!nombre || !email || !password) {
    return res.status(400).json({ success: false, message: 'Campos requeridos' });
  }
  const exists = db.users.find(u => u.email.toLowerCase() === email.toLowerCase());
  if (exists) {
    return res.status(409).json({ success: false, message: 'El email ya está registrado' });
  }
  const user = {
    id: nextId('users'),
    nombre,
    email: email.toLowerCase(),
    password: bcrypt.hashSync(password, 10),
    rol: 'CLIENTE'
  };
  db.users.push(user);
  persist(db);
  res.status(201).json(ok(toAuth(user), 'Registro correcto'));
});

app.post('/api/auth/login', (req, res) => {
  const { email, password } = req.body || {};
  const user = db.users.find(u => u.email.toLowerCase() === (email || '').toLowerCase());
  if (!user || !bcrypt.compareSync(password || '', user.password)) {
    return res.status(401).json({ success: false, message: 'Credenciales inválidas' });
  }
  res.json(ok(toAuth(user), 'Ingreso correcto'));
});

app.get('/api/categories', auth, (req, res) => {
  res.json(ok(db.categories.filter(c => !c.deleted)));
});

app.post('/api/categories', auth, admin, (req, res) => {
  const { nombre } = req.body || {};
  if (!nombre) {
    return res.status(400).json({ success: false, message: 'Nombre requerido' });
  }
  const category = { id: nextId('categories'), nombre, deleted: false };
  db.categories.push(category);
  persist(db);
  res.status(201).json(ok(category, 'Categoría creada'));
});

app.put('/api/categories/:id', auth, admin, (req, res) => {
  const category = db.categories.find(c => c.id === +req.params.id && !c.deleted);
  if (!category) {
    return res.status(404).json({ success: false, message: 'Categoría no encontrada' });
  }
  category.nombre = req.body.nombre || category.nombre;
  persist(db);
  res.json(ok(category, 'Categoría actualizada'));
});

app.delete('/api/categories/:id', auth, admin, (req, res) => {
  const category = db.categories.find(c => c.id === +req.params.id && !c.deleted);
  if (!category) {
    return res.status(404).json({ success: false, message: 'Categoría no encontrada' });
  }
  category.deleted = true;
  persist(db);
  res.json(ok(null, 'Categoría eliminada'));
});

app.get('/api/products', auth, (req, res) => {
  let list = db.products.filter(p => !p.deleted);
  const { categoria, talla, color } = req.query;
  if (categoria) {
    list = list.filter(p => p.categoriaNombre && p.categoriaNombre.toLowerCase() === categoria.toLowerCase());
  }
  if (talla) {
    list = list.filter(p => splits(p.tallas).includes(talla.toLowerCase()));
  }
  if (color) {
    list = list.filter(p => splits(p.colores).includes(color.toLowerCase()));
  }
  res.json(ok(list));
});

function toProductDto(p) {
  const { deleted, ...dto } = p;
  return dto;
}

app.get('/api/products/:id', auth, (req, res) => {
  const product = db.products.find(p => p.id === +req.params.id && !p.deleted);
  if (!product) {
    return res.status(404).json({ success: false, message: 'Producto no encontrado' });
  }
  res.json(ok(toProductDto(product)));
});

app.post('/api/products', auth, admin, (req, res) => {
  const p = req.body || {};
  if (!p.nombre || p.precio == null || p.stock == null) {
    return res.status(400).json({ success: false, message: 'Nombre, precio y stock requeridos' });
  }
  const cat = db.categories.find(c => c.nombre === p.categoriaNombre && !c.deleted);
  const product = {
    id: nextId('products'),
    nombre: p.nombre,
    descripcion: p.descripcion || '',
    precio: +p.precio,
    categoriaId: cat ? cat.id : 0,
    categoriaNombre: p.categoriaNombre || '',
    tallas: p.tallas || 'S,M,L',
    colores: p.colores || 'Negro',
    stock: +p.stock,
    imagenUrl: p.imagenUrl || '',
    deleted: false
  };
  db.products.push(product);
  persist(db);
  res.status(201).json(ok(toProductDto(product), 'Producto creado'));
});

app.put('/api/products/:id', auth, admin, (req, res) => {
  const product = db.products.find(pp => pp.id === +req.params.id && !pp.deleted);
  if (!product) {
    return res.status(404).json({ success: false, message: 'Producto no encontrado' });
  }
  const p = req.body || {};
  const cat = db.categories.find(c => c.nombre === p.categoriaNombre && !c.deleted);
  if (p.nombre != null) product.nombre = p.nombre;
  if (p.descripcion != null) product.descripcion = p.descripcion;
  if (p.precio != null) product.precio = +p.precio;
  if (p.stock != null) product.stock = +p.stock;
  if (p.tallas != null) product.tallas = p.tallas;
  if (p.colores != null) product.colores = p.colores;
  if (p.imagenUrl != null) product.imagenUrl = p.imagenUrl;
  if (p.categoriaNombre != null) {
    product.categoriaNombre = p.categoriaNombre;
    product.categoriaId = cat ? cat.id : 0;
  }
  persist(db);
  res.json(ok(toProductDto(product), 'Producto actualizado'));
});

app.delete('/api/products/:id', auth, admin, (req, res) => {
  const product = db.products.find(pp => pp.id === +req.params.id && !pp.deleted);
  if (!product) {
    return res.status(404).json({ success: false, message: 'Producto no encontrado' });
  }
  product.deleted = true;
  persist(db);
  res.json(ok(null, 'Producto eliminado'));
});

app.post('/api/orders', auth, (req, res) => {
  const { items, total } = req.body || {};
  if (!Array.isArray(items) || items.length === 0) {
    return res.status(400).json({ success: false, message: 'Pedido vacío' });
  }
  for (const it of items) {
    if (!it.productId || !it.nombre || it.precio == null || it.cantidad == null) {
      return res.status(400).json({ success: false, message: 'Ítem de pedido inválido' });
    }
    const product = db.products.find(pp => pp.id === +it.productId && !pp.deleted);
    if (!product) {
      return res.status(400).json({ success: false, message: 'Producto no disponible: ' + it.nombre });
    }
    if (product.stock < +it.cantidad) {
      return res.status(400).json({ success: false, message: 'Stock insuficiente para ' + it.nombre });
    }
  }
  const order = {
    id: nextId('orders'),
    userId: req.user.id,
    fecha: new Date().toISOString(),
    total: Number(total || 0),
    estado: 'Pendiente'
  };
  db.orders.push(order);
  for (const it of items) {
    db.orderItems.push({
      id: nextId('orderItems'),
      orderId: order.id,
      productId: +it.productId,
      nombre: it.nombre,
      precio: +it.precio,
      cantidad: +it.cantidad,
      talla: it.talla || '',
      color: it.color || ''
    });
    const product = db.products.find(pp => pp.id === +it.productId);
    if (product) {
      product.stock -= +it.cantidad;
    }
  }
  persist(db);
  res.status(201).json(ok(order, 'Pedido confirmado'));
});

app.get('/api/orders', auth, (req, res) => {
  const sorted = [...db.orders].sort((a, b) => b.id - a.id);
  const list = req.user.rol === 'ADMIN' ? sorted : sorted.filter(o => o.userId === req.user.id);
  res.json(ok(list));
});

app.put('/api/orders/:id/estado', auth, admin, (req, res) => {
  const order = db.orders.find(o => o.id === +req.params.id);
  if (!order) {
    return res.status(404).json({ success: false, message: 'Pedido no encontrado' });
  }
  const { estado } = req.query;
  if (!ESTADOS.includes(estado)) {
    return res.status(400).json({ success: false, message: 'Estado inválido' });
  }
  order.estado = estado;
  persist(db);
  res.json(ok(order, 'Estado actualizado'));
});

app.use((req, res) => res.status(404).json({ success: false, message: 'Ruta no encontrada' }));

app.use((err, req, res, next) => {
  const code = err.http || 500;
  res.status(code).json({ success: false, message: err.message || 'Error interno' });
});

app.listen(PORT, () => console.log('API MiPedido corriendo en http://localhost:' + PORT));