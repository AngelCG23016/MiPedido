package com.app.mipedido.api;

import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public final class ApiSession {

    private static String token;

    private ApiSession() {
    }

    public static synchronized void guardarToken(
            String nuevoToken
    ) {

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

    public static synchronized long obtenerCuentaApiId() {

        return obtenerCuentaApiId(
                obtenerAutorizacion()
        );
    }

    public static long obtenerCuentaApiId(
            String autorizacion
    ) {

        if (autorizacion == null
                || autorizacion.trim().isEmpty()) {

            return -1;
        }

        try {

            String jwt = autorizacion.trim();

            if (jwt.startsWith("Bearer ")) {

                jwt = jwt.substring(7).trim();
            }

            String[] partes = jwt.split("\\.");

            if (partes.length != 3) {
                return -1;
            }

            byte[] contenido = Base64.decode(

                    partes[1],

                    Base64.URL_SAFE
                            | Base64.NO_WRAP
                            | Base64.NO_PADDING
            );

            JSONObject datos = new JSONObject(

                    new String(
                            contenido,
                            StandardCharsets.UTF_8
                    )
            );

            if (!"mipedido-api".equals(
                    datos.optString("iss")
            )) {

                return -1;
            }

            long id = Long.parseLong(
                    datos.getString("sub")
            );

            return id > 0 ? id : -1;

        } catch (Exception e) {

            return -1;
        }
    }
}
