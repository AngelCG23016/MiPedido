package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public class CategoriasManager {

    private static final String PREFS = "mipedido_categorias";
    private static final String CLAVE = "categorias";
    private static final String POR_DEFECTO =
            "Camisas,Pantalones,Shorts,Zapatos,Chalecos";

    private final SharedPreferences prefs;

    public CategoriasManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.contains(CLAVE)) {
            prefs.edit().putString(CLAVE, POR_DEFECTO).apply();
        }
    }

    public List<String> obtener() {
        String crudo = prefs.getString(CLAVE, POR_DEFECTO);
        List<String> lista = new ArrayList<>();
        if (crudo == null) {
            return lista;
        }
        for (String parte : crudo.split(",")) {
            String nombre = limpiar(parte);
            if (!nombre.isEmpty() && !lista.contains(nombre)) {
                lista.add(nombre);
            }
        }
        return lista;
    }

    public boolean agregar(String nombre) {
        String limpio = limpiar(nombre);
        if (limpio.isEmpty()) {
            return false;
        }
        List<String> lista = obtener();
        if (contiene(lista, limpio)) {
            return false;
        }
        lista.add(limpio);
        guardar(lista);
        return true;
    }

    public boolean renombrar(String anterior, String nuevo) {
        String limpio = limpiar(nuevo);
        if (limpio.isEmpty()) {
            return false;
        }
        List<String> lista = obtener();
        int indice = -1;
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).equalsIgnoreCase(anterior)) {
                indice = i;
                break;
            }
        }
        if (indice < 0) {
            return false;
        }
        for (int i = 0; i < lista.size(); i++) {
            if (i != indice && lista.get(i).equalsIgnoreCase(limpio)) {
                return false;
            }
        }
        lista.set(indice, limpio);
        guardar(lista);
        return true;
    }

    public boolean eliminar(String nombre) {
        List<String> lista = obtener();
        if (!lista.remove(nombre)) {
            return false;
        }
        guardar(lista);
        return true;
    }

    private boolean contiene(List<String> lista, String nombre) {
        for (String item : lista) {
            if (item.equalsIgnoreCase(nombre)) {
                return true;
            }
        }
        return false;
    }

    private String limpiar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.trim().replace(",", "");
    }

    private void guardar(List<String> lista) {
        prefs.edit()
                .putString(CLAVE, android.text.TextUtils.join(",", lista))
                .apply();
    }
}
