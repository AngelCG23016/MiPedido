package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.app.mipedido.database.Usuario;
import com.app.mipedido.api.ApiSession;

public class PrefManager {

    private static final String PREF_NAME = "LoginPrefs";
    private static final String KEY_USER = "user";
    private static final String KEY_PASS = "pass";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_PRODUCT_LIST = "product_list";
    private static final String KEY_DARK_MODE = "dark_mode";

    private final SharedPreferences pref;

    public PrefManager(Context context) {
        this.pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void setCurrentUser(int id, String nombre, String email, String rol) {
        pref.edit().putInt("current_user_id", id).putString(KEY_USER, nombre)
            .putString(KEY_EMAIL, email).putString(KEY_ROLE, normalizarRol(rol))
            .putBoolean(KEY_LOGGED_IN, true).remove(KEY_PASS).apply();
    }

    public void setCurrentUser(int id, String nombre, String email) {
        setCurrentUser(id, nombre, email, pref.getString(KEY_ROLE, Usuario.ROL_USER));
    }

    public int getCurrentUserId() { return pref.getInt("current_user_id", -1); }
    public String getRole() { return normalizarRol(pref.getString(KEY_ROLE, Usuario.ROL_USER)); }
    public boolean isAdmin() { return Usuario.ROL_ADMIN.equalsIgnoreCase(getRole()); }

    public void clearLegacyPassword() { pref.edit().remove(KEY_PASS).apply(); }

    public String getLegacyPassword() { return pref.getString(KEY_PASS, ""); }

    public void saveUser(String user, String pass) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_USER, user);
        editor.putString(KEY_PASS, pass);
        editor.apply();
    }

    public void saveEmail(String email) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_EMAIL, email);
        editor.apply();
    }

    public void setLoggedIn(boolean loggedIn) {
        SharedPreferences.Editor editor = pref.edit();
        editor.putBoolean(KEY_LOGGED_IN, loggedIn);
        editor.apply();
    }

    public String getUsuario() {
        return pref.getString(KEY_USER, "");
    }

    public String getEmail() {
        return pref.getString(KEY_EMAIL, "");
    }

    public boolean hasRegisteredUser() {
        return pref.contains(KEY_USER);
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_LOGGED_IN, false);
    }

    public void logout() {

        ApiSession.cerrarSesion();

        SharedPreferences.Editor editor = pref.edit();

        editor.putBoolean(KEY_LOGGED_IN, false);
        editor.remove(KEY_ROLE);
        editor.remove("current_user_id");

        editor.apply();
    }

    private String normalizarRol(String rol) {
        return Usuario.ROL_ADMIN.equalsIgnoreCase(rol) ? Usuario.ROL_ADMIN : Usuario.ROL_USER;
    }

    public boolean validateCredentials(String user, String pass) {
        String savedUser = pref.getString(KEY_USER, "");
        String savedPass = pref.getString(KEY_PASS, "");
        return !user.isEmpty() && user.equals(savedUser) && pass.equals(savedPass);
    }

    public java.util.List<String> getProductList() {
        String json = pref.getString(KEY_PRODUCT_LIST, "[]");
        java.util.List<String> list = new java.util.ArrayList<>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                list.add(arr.optString(i));
            }
        } catch (org.json.JSONException e) {

        }
        return list;
    }

    public void saveProductList(java.util.List<String> list) {
        org.json.JSONArray arr = new org.json.JSONArray();
        for (String s : list) arr.put(s);
        SharedPreferences.Editor editor = pref.edit();
        editor.putString(KEY_PRODUCT_LIST, arr.toString());
        editor.apply();
    }

    public void addProduct(String product) {
        java.util.List<String> list = getProductList();
        list.add(product);
        saveProductList(list);
    }

    public void removeProduct(String product) {
        java.util.List<String> list = getProductList();
        java.util.Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            String p = it.next();
            if (p.equals(product)) {
                it.remove();
                break;
            }
        }
        saveProductList(list);
    }

    public int getProductCount() {
        return getProductList().size();
    }

    public boolean isDarkMode() {
        return pref.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        pref.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public static void aplicarTema(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int modo = prefs.getBoolean(KEY_DARK_MODE, false)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO;
        AppCompatDelegate.setDefaultNightMode(modo);
    }
}
