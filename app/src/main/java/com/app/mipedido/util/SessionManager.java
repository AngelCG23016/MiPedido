package com.app.mipedido.util;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREFS = "mipedido_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_ROLE = "rol";
    private static final String KEY_NAME = "nombre";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_USER_ID = "userId";

    private static SessionManager instance;
    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    public void save(String token, String rol, String nombre, String email, long userId) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_ROLE, rol)
                .putString(KEY_NAME, nombre)
                .putString(KEY_EMAIL, email)
                .putLong(KEY_USER_ID, userId)
                .apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "");
    }

    public String getName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, 0);
    }

    public boolean isLoggedIn() {
        return getToken() != null;
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}