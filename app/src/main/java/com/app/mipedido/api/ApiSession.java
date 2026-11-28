package com.app.mipedido.api;

public final class ApiSession {

    private static String token;

    private ApiSession() {
    }

    public static synchronized void guardarToken(String nuevoToken) {
        token = nuevoToken;
    }

    public static synchronized String obtenerAutorizacion() {
        if (token == null || token.isEmpty()) {
            return null;
        }

        return "Bearer " + token;
    }

    public static synchronized boolean tieneToken() {
        return token != null && !token.isEmpty();
    }

    public static synchronized void cerrarSesion() {
        token = null;
    }
}
