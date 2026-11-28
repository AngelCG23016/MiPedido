package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class OrderStore {
    private static final String PREF = "mipedido_orders";
    private static final String KEY = "orders";
    private final SharedPreferences prefs;

    public static class OrderItem {
        public String nombre;
        public int cantidad;
        public double precio;
    }

    public static class Order {
        public String id;
        public String fecha;
        public String estado;
        public double total;
        public List<OrderItem> items = new ArrayList<>();
    }


    public OrderStore(Context context) {

        Context appContext = context.getApplicationContext();

        PrefManager prefManager = new PrefManager(appContext);

        int usuarioId = prefManager.getCurrentUserId();

        if (!prefManager.isLoggedIn() || usuarioId <= 0) {
            throw new IllegalStateException(
                    "No hay una sesion valida para consultar pedidos"
            );
        }

        String nombrePreferencias = PREF + "_user_" + usuarioId;

        prefs = appContext.getSharedPreferences(
                nombrePreferencias,
                Context.MODE_PRIVATE
        );
    }


    public List<Order> all() {
        List<Order> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY, "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.getJSONObject(i);
                Order ord = new Order();
                ord.id = o.optString("id");
                ord.fecha = o.optString("fecha");
                ord.estado = o.optString("estado", "Pendiente");
                ord.total = o.optDouble("total");
                JSONArray items = o.optJSONArray("items");
                if (items != null) for (int j = 0; j < items.length(); j++) {
                    JSONObject it = items.getJSONObject(j);
                    OrderItem oi = new OrderItem();
                    oi.nombre = it.optString("nombre");
                    oi.cantidad = it.optInt("cantidad");
                    oi.precio = it.optDouble("precio");
                    ord.items.add(oi);
                }
                out.add(ord);
            }
        } catch (Exception ignored) {}
        return out;
    }

    public String create(List<CartManager.CartItem> cartItems, double total) {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY, "[]"));
            JSONObject o = new JSONObject();
            String id = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            o.put("id", id);
            o.put("fecha", new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date()));
            o.put("estado", "Pendiente");
            o.put("total", total);
            JSONArray items = new JSONArray();
            for (CartManager.CartItem it : cartItems) {
                JSONObject oi = new JSONObject();
                oi.put("nombre", it.nombre); oi.put("cantidad", it.cantidad); oi.put("precio", it.precio);
                items.put(oi);
            }
            o.put("items", items);
            arr.put(o);
            prefs.edit().putString(KEY, arr.toString()).apply();
            return id;
        } catch (Exception e) {
            return null;
        }
    }
}
