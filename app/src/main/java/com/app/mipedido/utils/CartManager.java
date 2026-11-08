package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class CartManager {
    private static final String PREF = "mipedido_cart";
    private static final String KEY = "items";
    private final SharedPreferences prefs;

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
        prefs = context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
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

    public void add(int productoId, String nombre, double precio, int cantidad, String imagen, String talla, String color) {
        List<CartItem> list = items();
        for (CartItem it : list) {
            if (it.productoId == productoId && eq(it.talla, talla) && eq(it.color, color)) {
                it.cantidad += Math.max(1, cantidad);
                save(list);
                return;
            }
        }
        CartItem it = new CartItem();
        it.productoId = productoId; it.nombre = nombre; it.precio = precio;
        it.cantidad = Math.max(1, cantidad); it.imagen = imagen == null ? "" : imagen;
        it.talla = talla == null ? "" : talla; it.color = color == null ? "" : color;
        list.add(it);
        save(list);
    }

    public void updateCantidad(int index, int cantidad) {
        List<CartItem> list = items();
        if (index < 0 || index >= list.size()) return;
        if (cantidad <= 0) list.remove(index); else list.get(index).cantidad = cantidad;
        save(list);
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
}
