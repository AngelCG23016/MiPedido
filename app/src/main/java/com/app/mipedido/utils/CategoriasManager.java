package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.app.mipedido.api.ApiClient;
import com.app.mipedido.api.ApiService;
import com.app.mipedido.api.ApiSession;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Response;

public class CategoriasManager {

    private static final String PREFS =
            "mipedido_categorias_api";

    private static final String CLAVE =
            "categorias_cache";

    private static final String[] POR_DEFECTO = {
            "Camisas",
            "Pantalones",
            "Shorts",
            "Zapatos",
            "Chalecos"
    };

    private final SharedPreferences prefs;
    private final ApiService api;

    public CategoriasManager(Context context) {

        prefs = context.getApplicationContext()
                .getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                );

        api = ApiClient.getInstance()
                .create(ApiService.class);
    }

    public List<String> obtener() {

        String contenido = prefs.getString(CLAVE, null);

        if (contenido == null) {
            return new ArrayList<>(
                    Arrays.asList(POR_DEFECTO)
            );
        }

        List<String> categorias = new ArrayList<>();

        try {

            JsonArray lista = JsonParser
                    .parseString(contenido)
                    .getAsJsonArray();

            for (JsonElement elemento : lista) {

                JsonObject categoria =
                        elemento.getAsJsonObject();

                categorias.add(
                        categoria.get("nombre").getAsString()
                );
            }

        } catch (Exception e) {

            return new ArrayList<>(
                    Arrays.asList(POR_DEFECTO)
            );
        }

        return categorias;
    }

    public synchronized void sincronizar()
            throws Exception {

        Response<JsonObject> respuesta =
                api.obtenerCategorias().execute();

        verificarRespuesta(respuesta);

        JsonObject cuerpo = respuesta.body();

        if (!cuerpo.has("categorias")
                || !cuerpo.get("categorias").isJsonArray()
                || !cuerpo.has("total")) {

            throw new IllegalStateException(
                    "Respuesta incompleta de categorias"
            );
        }

        JsonArray categorias =
                cuerpo.getAsJsonArray("categorias");

        if (cuerpo.get("total").getAsInt()
                != categorias.size()) {

            throw new IllegalStateException(
                    "Listado incompleto de categorias"
            );
        }

        for (JsonElement elemento : categorias) {

            JsonObject categoria =
                    elemento.getAsJsonObject();

            if (!categoria.has("id")
                    || categoria.get("id").isJsonNull()
                    || !categoria.has("nombre")
                    || categoria.get("nombre").isJsonNull()
                    || categoria.get("nombre")
                    .getAsString().trim().isEmpty()) {

                throw new IllegalStateException(
                        "Categoria invalida recibida"
                );
            }
        }

        boolean guardado = prefs.edit()
                .putString(CLAVE, categorias.toString())
                .commit();

        if (!guardado) {

            throw new IllegalStateException(
                    "No se pudo actualizar la cache"
            );
        }
    }

    public synchronized boolean agregar(String nombre)
            throws Exception {

        String limpio = validarNombre(nombre);
        String token = obtenerToken();

        JsonObject datos = new JsonObject();

        datos.addProperty("nombre", limpio);

        Response<JsonObject> respuesta =
                api.crearCategoria(
                        token,
                        datos
                ).execute();

        verificarRespuesta(respuesta);

        sincronizar();

        return true;
    }

    public synchronized boolean renombrar(
            String anterior,
            String nuevo
    ) throws Exception {

        String limpio = validarNombre(nuevo);
        String token = obtenerToken();

        sincronizar();

        String id = obtenerId(anterior);

        if (id == null) {

            throw new IllegalStateException(
                    "La categoria ya no existe"
            );
        }

        if (!token.equals(
                ApiSession.obtenerAutorizacion()
        )) {

            throw new IllegalStateException(
                    "La sesion ha cambiado"
            );
        }

        JsonObject datos = new JsonObject();

        datos.addProperty("nombre", limpio);

        Response<JsonObject> respuesta =
                api.actualizarCategoria(
                        token,
                        id,
                        datos
                ).execute();

        verificarRespuesta(respuesta);

        sincronizar();

        return true;
    }
    public synchronized boolean eliminar(String nombre)
            throws Exception {

        String token = obtenerToken();

        sincronizar();

        String id = obtenerId(nombre);

        if (id == null) {

            throw new IllegalStateException(
                    "La categoria ya no existe"
            );
        }

        if (!token.equals(
                ApiSession.obtenerAutorizacion()
        )) {

            throw new IllegalStateException(
                    "La sesion ha cambiado"
            );
        }

        Response<JsonObject> respuesta =
                api.eliminarCategoria(
                        token,
                        id
                ).execute();

        verificarRespuesta(respuesta);

        sincronizar();

        return true;
    }

    private String obtenerId(String nombre) {

        String contenido = prefs.getString(CLAVE, null);

        if (contenido == null) {
            return null;
        }

        JsonArray categorias = JsonParser
                .parseString(contenido)
                .getAsJsonArray();

        for (JsonElement elemento : categorias) {

            JsonObject categoria =
                    elemento.getAsJsonObject();

            if (categoria.get("nombre")
                    .getAsString()
                    .equalsIgnoreCase(nombre)) {

                return categoria.get("id").getAsString();
            }
        }

        return null;
    }

    private String validarNombre(String nombre) {

        String limpio = nombre == null
                ? ""
                : nombre.trim();

        if (limpio.length() < 2
                || limpio.length() > 50
                || limpio.contains(",")
                || limpio.contains("/")
                || limpio.contains("\n")
                || limpio.contains("\r")) {

            throw new IllegalArgumentException(
                    "La categoria debe tener de 2 a 50 "
                            + "caracteres y no contener comas "
                            + "ni barras"
            );
        }

        return limpio;
    }

    private String obtenerToken() {

        String token = ApiSession.obtenerAutorizacion();

        if (token == null || token.trim().isEmpty()) {

            throw new IllegalStateException(
                    "Debes iniciar sesion nuevamente"
            );
        }

        return token;
    }
    private void verificarRespuesta(
            Response<JsonObject> respuesta
    ) throws Exception {

        if (respuesta.isSuccessful()
                && respuesta.body() != null
                && respuesta.body().has("estado")
                && "OK".equals(
                respuesta.body()
                        .get("estado")
                        .getAsString()
        )) {

            return;
        }

        String mensaje = "Error HTTP " + respuesta.code();

        if (respuesta.errorBody() != null) {

            try {

                JsonObject error = JsonParser
                        .parseString(
                                respuesta.errorBody().string()
                        )
                        .getAsJsonObject();

                if (error.has("mensaje")) {

                    mensaje = error.get("mensaje")
                            .getAsString();
                }

            } catch (Exception ignored) {
            }
        }

        throw new IllegalStateException(mensaje);
    }
}
