package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import com.app.mipedido.database.DatabaseProvider;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoDAO;

public class CartManager {
    private static final String PREF = "mipedido_cart";
    private static final String KEY = "items";
    private final SharedPreferences prefs;
    private final ProductoDAO productoDao;

    public static class CartItem {
        public int productoId;
        public String nombre;
        public double precio;
        public int cantidad;
        public String imagen;
        public String talla;
        public String color;
        public double subtotal() { return precio * cantidad; }
    }


    public CartManager(Context context) {

        Context appContext = context.getApplicationContext();

        PrefManager prefManager = new PrefManager(appContext);

        int usuarioId = prefManager.getCurrentUserId();

        if (!prefManager.isLoggedIn() || usuarioId <= 0) {
            throw new IllegalStateException(
                    "No hay una sesión valida para utilizar el carrito"
            );
        }

        String nombrePreferencias = PREF + "_user_" + usuarioId;

        prefs = appContext.getSharedPreferences(
                nombrePreferencias,
                Context.MODE_PRIVATE
        );
        productoDao = DatabaseProvider.get(context).productoDao();
    }


    public List<CartItem> items() {
        List<CartItem> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                CartItem it = new CartItem();
                it.productoId = o.optInt("productoId");
                it.nombre = o.optString("nombre");
                it.precio = o.optDouble("precio");
                it.cantidad = Math.max(1, o.optInt("cantidad", 1));
                it.imagen = o.optString("imagen");
                it.talla = o.optString("talla", "");
                it.color = o.optString("color", "");
                list.add(it);
            }
        } catch (Exception ignored) {}
        return list;
    }


    public boolean add(int productoId, String nombre, double precio,
                       int cantidad, String imagen,
                       String talla, String color) {

        if (cantidad <= 0) return false;

        Producto producto = productoDao.obtenerPorId(productoId);

        if (producto == null || producto.getStock() <= 0) {
            return false;
        }

        List<CartItem> list = items();

        long cantidadEnCarrito = 0;

        for (CartItem it : list) {
            if (it.productoId == productoId) {
                cantidadEnCarrito += it.cantidad;
            }
        }

        if (cantidadEnCarrito + cantidad > producto.getStock()) {
            return false;
        }

        for (CartItem it : list) {
            if (it.productoId == productoId
                    && eq(it.talla, talla)
                    && eq(it.color, color)) {

                it.cantidad += cantidad;
                save(list);
                return true;
            }
        }

        CartItem it = new CartItem();
        it.productoId = productoId;
        it.nombre = producto.getNombre();
        it.precio = producto.getPrecio();
        it.cantidad = cantidad;
        it.imagen = producto.getImagen() == null
                ? "" : producto.getImagen();
        it.talla = talla == null ? "" : talla;
        it.color = color == null ? "" : color;

        list.add(it);
        save(list);

        return true;
    }



    public boolean updateCantidad(int index, int cantidad) {

        List<CartItem> list = items();

        if (index < 0 || index >= list.size()) {
            return false;
        }

        if (cantidad <= 0) {
            list.remove(index);
            save(list);
            return true;
        }

        CartItem actual = list.get(index);
        Producto producto =
                productoDao.obtenerPorId(actual.productoId);

        if (producto == null) {
            return false;
        }

        long totalUnidades = cantidad;

        for (int i = 0; i < list.size(); i++) {
            if (i != index &&
                    list.get(i).productoId == actual.productoId) {

                totalUnidades += list.get(i).cantidad;
            }
        }

        if (totalUnidades > producto.getStock()) {
            return false;
        }

        actual.cantidad = cantidad;
        save(list);

        return true;
    }


    public void remove(int index) { updateCantidad(index, 0); }
    public void clear() { prefs.edit().putString(KEY, "[]").apply(); }
    public int count() { int c = 0; for (CartItem it : items()) c += it.cantidad; return c; }
    public double total() { double t = 0; for (CartItem it : items()) t += it.subtotal(); return t; }

    private void save(List<CartItem> list) {
        JSONArray arr = new JSONArray();
        try {
            for (CartItem it : list) {
                JSONObject o = new JSONObject();
                o.put("productoId", it.productoId); o.put("nombre", it.nombre);
                o.put("precio", it.precio); o.put("cantidad", it.cantidad);
                o.put("imagen", it.imagen); o.put("talla", it.talla); o.put("color", it.color);
                arr.put(o);
            }
        } catch (Exception ignored) {}
        prefs.edit().putString(KEY, arr.toString()).apply();
    }

    private boolean eq(String a, String b) {
        if (a == null) a = ""; if (b == null) b = "";
        return a.equals(b);
    }

    public String validarStock() {

        List<CartItem> list = items();

        if (list.isEmpty()) {
            return "El carrito está vacío";
        }

        java.util.Map<Integer, Long> cantidades =
                new java.util.HashMap<>();

        for (CartItem item : list) {

            if (item.cantidad <= 0) {
                return "Hay una cantidad inválida en el carrito";
            }

            long acumulado = cantidades.getOrDefault(
                    item.productoId, 0L
            );

            cantidades.put(
                    item.productoId,
                    acumulado + item.cantidad
            );
        }

        for (java.util.Map.Entry<Integer, Long> entry
                : cantidades.entrySet()) {

            Producto producto = productoDao.obtenerPorId(
                    entry.getKey()
            );

            if (producto == null) {
                return "Uno de los productos ya no está disponible";
            }

            if (entry.getValue() > producto.getStock()) {
                return "Stock insuficiente para "
                        + producto.getNombre()
                        + ". Disponible: "
                        + producto.getStock()
                        + ", solicitado: "
                        + entry.getValue();
            }
        }

        return null;
    }

}
