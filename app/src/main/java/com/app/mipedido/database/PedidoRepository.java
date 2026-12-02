package com.app.mipedido.database;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.app.mipedido.api.ApiClient;
import com.app.mipedido.api.ApiService;
import com.app.mipedido.api.ApiSession;
import com.app.mipedido.utils.CartManager;
import com.app.mipedido.utils.PrefManager;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.List;
import java.util.UUID;

import retrofit2.Response;

public class PedidoRepository {

    private static final Object BLOQUEO = new Object();

    private final AppDatabase db;
    private final Context context;
    private final PrefManager prefs;
    private final ApiService api;
    private final SharedPreferences pendientes;

    public static class Resultado {

        public final String id;
        public final String error;

        private Resultado(String id, String error) {
            this.id = id;
            this.error = error;
        }

        public boolean correcto() {
            return id != null;
        }
    }

    public PedidoRepository(Context context) {

        this.context = context.getApplicationContext();

        this.db = DatabaseProvider.get(this.context);

        this.prefs = new PrefManager(this.context);

        this.api = ApiClient.getInstance()
                .create(ApiService.class);

        this.pendientes = this.context.getSharedPreferences(
                "pedidos_pendientes_api",
                Context.MODE_PRIVATE
        );
    }

    public Resultado confirmar(
            List<CartManager.CartItem> items
    ) {

        synchronized (BLOQUEO) {

            return confirmarInterno(items);
        }
    }

    private Resultado confirmarInterno(
            List<CartManager.CartItem> items
    ) {

        String token = ApiSession.obtenerAutorizacion();

        int usuarioId = prefs.getCurrentUserId();

        if (!prefs.isLoggedIn()
                || usuarioId <= 0
                || token == null) {

            return new Resultado(
                    null,
                    "Debes iniciar sesión"
            );
        }

        if (items == null || items.isEmpty()) {

            return new Resultado(
                    null,
                    "El carrito está vacío"
            );
        }

        String clave = "pedido_usuario_" + usuarioId;

        JsonObject solicitud = null;

        try {

            JsonArray detalles = new JsonArray();

            for (CartManager.CartItem item : items) {

                if (item.cantidad <= 0) {

                    return new Resultado(
                            null,
                            "Cantidad inválida"
                    );
                }

                Producto producto = db.productoDao()
                        .obtenerPorId(item.productoId);

                if (producto == null) {

                    return new Resultado(
                            null,
                            "Un producto ya no existe"
                    );
                }

                String idRemoto = producto.getIdRemoto();

                if (idRemoto == null
                        || !idRemoto.startsWith("api_")) {

                    return new Resultado(
                            null,
                            "Producto no sincronizado: "
                                    + producto.getNombre()
                    );
                }

                JsonObject detalle = new JsonObject();

                detalle.addProperty(
                        "idRemoto",
                        idRemoto
                );

                detalle.addProperty(
                        "cantidad",
                        item.cantidad
                );

                detalle.addProperty(
                        "talla",
                        item.talla == null
                                ? ""
                                : item.talla
                );

                detalle.addProperty(
                        "color",
                        item.color == null
                                ? ""
                                : item.color
                );

                detalles.add(detalle);
            }

            String anterior = pendientes.getString(
                    clave,
                    null
            );

            Log.d("MiPedidoPedidos",
                    "Usuario local: " + usuarioId);

            Log.d("MiPedidoPedidos",
                    "Solicitud pendiente: " + anterior);

            Log.d("MiPedidoPedidos",
                    "Carrito actual: " + detalles.toString());


            if (anterior != null) {

                solicitud = JsonParser.parseString(anterior)
                        .getAsJsonObject();

                String idPendiente =
                        solicitud.get("id").getAsString();

                Response<JsonObject> consulta =
                        api.obtenerPedido(
                                token,
                                idPendiente
                        ).execute();

                if (consulta.isSuccessful()
                        && consulta.body() != null
                        && consulta.body().has("pedido")) {

                    JsonObject remoto = consulta.body()
                            .getAsJsonObject("pedido");

                    PedidoLocal recuperado =
                            PedidoApiMapper.convertir(db, remoto);

                    if (!idPendiente.equals(recuperado.id)
                            || !token.equals(
                            ApiSession.obtenerAutorizacion()
                    )) {

                        return new Resultado(
                                null,
                                "No se pudo verificar el pedido"
                        );
                    }

                    Response<JsonObject> confirmacion =
                            api.crearPedido(token, solicitud).execute();

                    if (!confirmacion.isSuccessful()) {

                        return new Resultado(
                                null,
                                obtenerError(confirmacion)
                        );
                    }

                    db.pedidoDao().guardarDesdeApi(recuperado);

                    actualizarExistencias(token, remoto);

                    pendientes.edit()
                            .remove(clave)
                            .commit();

                    PedidoCloudSync.solicitar(context);

                    if (solicitud.getAsJsonArray("items").equals(detalles)) {

                        return new Resultado(
                                recuperado.id,
                                null
                        );
                    }

                    return new Resultado(
                            null,
                            "El pedido anterior se recuperó correctamente. "
                                    + "Revisa Mis pedidos y el contenido del carrito."
                    );
                }

                if (consulta.code() != 404) {

                    return new Resultado(
                            null,
                            obtenerError(consulta)
                    );
                }


                if (!solicitud.getAsJsonArray("items")
                        .equals(detalles)) {

                    if (!token.equals(
                            ApiSession.obtenerAutorizacion()
                    )) {

                        return new Resultado(
                                null,
                                "La sesión ha cambiado"
                        );
                    }


                    boolean eliminado = pendientes.edit()
                            .remove(clave)
                            .commit();

                    if (!eliminado) {

                        return new Resultado(
                                null,
                                "No se pudo limpiar la solicitud pendiente"
                        );
                    }

                    Log.d(
                            "MiPedidoPedidos",
                            "Solicitud anterior descartada: "
                                    + idPendiente
                    );

                    return new Resultado(
                            null,
                            "Pedido anterior descartado. "
                                    + "Presiona confirmar nuevamente."
                    );
                }


            } else {

                solicitud = new JsonObject();

                solicitud.addProperty(
                        "id",
                        UUID.randomUUID().toString()
                );

                solicitud.add("items", detalles);

                boolean guardado = pendientes.edit()
                        .putString(
                                clave,
                                solicitud.toString()
                        )
                        .commit();

                if (!guardado) {

                    return new Resultado(
                            null,
                            "No se pudo guardar la solicitud"
                    );
                }
            }

            Response<JsonObject> respuesta =
                    api.crearPedido(
                            token,
                            solicitud
                    ).execute();

            if (!respuesta.isSuccessful()) {

                String mensaje = obtenerError(respuesta);

                if (respuesta.code() == 400
                        || respuesta.code() == 409) {

                    pendientes.edit()
                            .remove(clave)
                            .commit();
                }

                return new Resultado(
                        null,
                        mensaje
                );
            }

            if (respuesta.body() == null
                    || !respuesta.body().has("pedido")) {

                return new Resultado(
                        null,
                        "Respuesta incompleta. Reintenta."
                );
            }

            JsonObject datosPedido = respuesta.body()
                    .getAsJsonObject("pedido");

            PedidoLocal pedido = PedidoApiMapper.convertir(
                    db,
                    datosPedido
            );


            Log.d("MiPedidoPedidos",
                    "Usuario local: " + usuarioId);

            Log.d("MiPedidoPedidos",
                    "Usuario API: " + pedido.usuarioId);

            Log.d("MiPedidoPedidos",
                    "ID enviado: " +
                            solicitud.get("id").getAsString());

            Log.d("MiPedidoPedidos",
                    "ID recibido: " + pedido.id);

            if (!pedido.id.equals(
                    solicitud.get("id").getAsString()
            )) {
                return new Resultado(
                        null,
                        "El identificador del pedido no coincide"
                );
            }


            if (!token.equals(ApiSession.obtenerAutorizacion())) {

                return new Resultado(
                        null,
                        "La sesión ha cambiado"
                );
            }



            db.runInTransaction(() -> {

                db.pedidoDao().guardarDesdeApi(pedido);
            });

            actualizarExistencias(token, datosPedido);

            pendientes.edit()
                    .remove(clave)
                    .commit();

            try {

                PedidoCloudSync.solicitar(context);

            } catch (Exception e) {

                Log.e(
                        "MiPedidoPedidos",
                        "No se pudo programar la actualización",
                        e
                );
            }

            Log.d(
                    "MiPedidoPedidos",
                    "Pedido confirmado por Flask: "
                            + pedido.id
            );

            return new Resultado(
                    pedido.id,
                    null
            );

            } catch (java.io.IOException e) {

                Log.e("MiPedidoPedidos", "Sin conexión al confirmar pedido", e);

                if (solicitud != null) {
                    guardarPedidoPendienteLocal(solicitud, usuarioId);
                    PedidoCloudSync.solicitar(context);
                    return new Resultado(
                            solicitud.get("id").getAsString(),
                            null
                    );
                }

                return new Resultado(
                        null,
                        "No se pudo confirmar el pedido. "
                                + "Reintenta con el mismo carrito."
                );

            } catch (Exception e) {

                Log.e(
                        "MiPedidoPedidos",
                        "Error confirmando pedido",
                        e
                );

                return new Resultado(
                        null,
                        "No se pudo confirmar el pedido. "
                                + "Reintenta con el mismo carrito."
                );
            }
    }

    public Resultado cambiarEstado(
            String pedidoId,
            String nuevoEstado
    ) {

        String token = ApiSession.obtenerAutorizacion();

        if (token == null) {

            return new Resultado(
                    null,
                    "Debes iniciar sesión"
            );
        }

        try {

            JsonObject datos = new JsonObject();

            datos.addProperty(
                    "estado",
                    nuevoEstado
            );

            Response<JsonObject> respuesta =
                    api.actualizarEstadoPedido(
                            token,
                            pedidoId,
                            datos
                    ).execute();

            if (!respuesta.isSuccessful()) {

                return new Resultado(
                        null,
                        obtenerError(respuesta)
                );
            }

            if (respuesta.body() == null
                    || !respuesta.body().has("pedido")) {

                return new Resultado(
                        null,
                        "Respuesta incompleta del servidor"
                );
            }

            PedidoLocal pedido =
                    PedidoApiMapper.convertir(
                            db,
                            respuesta.body()
                                    .getAsJsonObject("pedido")
                    );

            db.pedidoDao().guardarDesdeApi(pedido);

            return new Resultado(
                    pedido.id,
                    null
            );

        } catch (Exception e) {

            Log.e(
                    "MiPedidoEstados",
                    "Error actualizando estado",
                    e
            );

            return new Resultado(
                    null,
                    "No se pudo actualizar el estado"
            );
        }
    }

    public Resultado cancelarPedido(
            String pedidoId,
            String token
    ) {

        synchronized (BLOQUEO) {

            if (token == null
                    || !token.equals(
                    ApiSession.obtenerAutorizacion()
            )) {

                return new Resultado(
                        null,
                        "Debes iniciar sesión nuevamente"
                );
            }

            try {

                Response<JsonObject> respuesta =
                        api.cancelarPedido(
                                token,
                                pedidoId,
                                new JsonObject()
                        ).execute();

                if (!respuesta.isSuccessful()) {

                    return new Resultado(
                            null,
                            obtenerError(respuesta)
                    );
                }

                if (respuesta.body() == null
                        || !respuesta.body().has("pedido")) {

                    return new Resultado(
                            null,
                            "Respuesta incompleta; actualiza tus pedidos"
                    );
                }

                JsonObject datos = respuesta.body()
                        .getAsJsonObject("pedido");

                if (!pedidoId.equals(
                        datos.get("id").getAsString()
                ) || !"Cancelado".equals(
                        datos.get("estado").getAsString()
                )) {

                    return new Resultado(
                            null,
                            "Respuesta inesperada; actualiza tus pedidos"
                    );
                }

                if (!token.equals(
                        ApiSession.obtenerAutorizacion()
                )) {

                    return new Resultado(
                            null,
                            "La sesión ha cambiado"
                    );
                }

                try {

                    db.pedidoDao().guardarDesdeApi(
                            PedidoApiMapper.convertir(
                                    db,
                                    datos
                            )
                    );

                    PedidoCloudSync.solicitar(context);
                    ProductoRepository.solicitarSincronizacion(
                            context
                    );

                } catch (Exception e) {

                    Log.e(
                            "MiPedidoPedidos",
                            "Cancelado; falta actualizar caché",
                            e
                    );
                }

                return new Resultado(
                        pedidoId,
                        null
                );

            } catch (Exception e) {

                Log.e(
                        "MiPedidoPedidos",
                        "Error cancelando pedido",
                        e
                );

                return new Resultado(
                        null,
                        "No se pudo verificar la cancelación. "
                                + "Actualiza tus pedidos o reintenta."
                );
            }
        }
    }

    private String obtenerError(
            Response<JsonObject> respuesta
    ) {

        try {

            if (respuesta.errorBody() != null) {

                JsonObject error = JsonParser.parseString(
                        respuesta.errorBody().string()
                ).getAsJsonObject();

                if (error.has("mensaje")) {

                    return error.get("mensaje")
                            .getAsString();
                }
            }

        } catch (Exception ignored) {
        }

        return "Error HTTP " + respuesta.code();
    }


    private void actualizarExistencias(
            String token,
            JsonObject pedido
    ) {

        java.util.Set<String> consultados =
                new java.util.HashSet<>();

        for (com.google.gson.JsonElement elemento :
                pedido.getAsJsonArray("items")) {

            try {

                String idRemoto = elemento
                        .getAsJsonObject()
                        .get("idRemoto")
                        .getAsString();

                if (!consultados.add(idRemoto)) {
                    continue;
                }

                Response<JsonObject> respuesta =
                        api.consultarStock(
                                token,
                                idRemoto
                        ).execute();

                if (respuesta.isSuccessful()
                        && respuesta.body() != null
                        && token.equals(
                        ApiSession.obtenerAutorizacion()
                )) {

                    int stock = respuesta.body()
                            .get("stock")
                            .getAsInt();

                    db.productoDao()
                            .actualizarStockDesdeApi(
                                    idRemoto,
                                    stock
                            );
                }

            } catch (Exception e) {

                Log.e(
                        "MiPedidoPedidos",
                        "No se pudo actualizar stock local",
                        e
                );
            }
        }
    }


    public List<PedidoLocal> consultarPedidosApi()
            throws Exception {

        String token = ApiSession.obtenerAutorizacion();

        if (token == null) {
            throw new IllegalStateException(
                    "Debes iniciar sesión"
            );
        }

        Response<JsonObject> respuesta =
                api.obtenerPedidos(token).execute();

        if (!respuesta.isSuccessful()) {

            throw new IllegalStateException(
                    obtenerError(respuesta)
            );
        }

        if (respuesta.body() == null
                || !respuesta.body().has("pedidos")) {

            throw new IllegalStateException(
                    "Respuesta incompleta del servidor"
            );
        }

        List<PedidoLocal> pedidos =
                new java.util.ArrayList<>();

        for (com.google.gson.JsonElement elemento :
                respuesta.body().getAsJsonArray("pedidos")) {

            PedidoLocal pedido =
                    PedidoApiMapper.convertir(
                            db,
                            elemento.getAsJsonObject()
                    );

            pedidos.add(pedido);
        }

        if (!token.equals(
                ApiSession.obtenerAutorizacion()
        )) {

            throw new IllegalStateException(
                    "La sesión ha cambiado"
            );
        }

        db.runInTransaction(() -> {

            for (PedidoLocal pedido : pedidos) {

                db.pedidoDao().guardarDesdeApi(pedido);
            }
        });

        return pedidos;
    }

    public List<PedidoLocal> obtenerPedidos() {
        int usuarioId = prefs.getCurrentUserId();
        boolean admin = prefs.isAdmin();
        try {
            return consultarPedidosApi();
        } catch (Exception e) {
            Log.w("MiPedidoPedidos", "Usando pedidos locales", e);
            return admin ? db.pedidoDao().obtenerTodos()
                    : db.pedidoDao().obtenerPorUsuario(usuarioId);
        }
    }

    public boolean tienePedidoPendienteLocal() {
        int usuarioId = prefs.getCurrentUserId();
        if (usuarioId <= 0) return false;
        return pendientes.getString("pedido_usuario_" + usuarioId, null) != null;
    }

    public int contarPendientesLocales() {
        int total = 0;
        for (String clave : pendientes.getAll().keySet()) {
            if (clave.startsWith("pedido_usuario_")
                    && pendientes.getString(clave, null) != null) {
                total++;
            }
        }
        return total;
    }

    private void guardarPedidoPendienteLocal(JsonObject solicitud, int usuarioId) {
        JsonArray items = solicitud.getAsJsonArray("items");
        JsonArray detalles = new JsonArray();
        double total = 0;
        for (com.google.gson.JsonElement elemento : items) {
            JsonObject item = elemento.getAsJsonObject();
            String idRemoto = item.get("idRemoto").getAsString();
            Producto producto = db.productoDao().obtenerPorIdRemoto(idRemoto);
            JsonObject detalle = new JsonObject();
            detalle.addProperty("idRemoto", idRemoto);
            detalle.addProperty("productoId", producto == null ? 0 : producto.getId());
            detalle.addProperty("nombre", producto == null ? "Producto" : producto.getNombre());
            detalle.addProperty("precio", producto == null ? 0 : producto.getPrecio());
            detalle.addProperty("cantidad", item.get("cantidad").getAsInt());
            detalle.addProperty("talla", item.has("talla") ? item.get("talla").getAsString() : "");
            detalle.addProperty("color", item.has("color") ? item.get("color").getAsString() : "");
            total += detalle.get("precio").getAsDouble() * detalle.get("cantidad").getAsInt();
            detalles.add(detalle);
        }
        PedidoLocal pendiente = new PedidoLocal(
                solicitud.get("id").getAsString(),
                usuarioId,
                java.text.DateFormat.getDateTimeInstance().format(new java.util.Date()),
                "Pendiente (sin conexión)",
                total,
                detalles.toString(),
                prefs.getUsuario(),
                prefs.getEmail()
        );
        db.pedidoDao().guardarDesdeApi(pendiente);
    }

    public int enviarPendientes() {
        int usuarioId = prefs.getCurrentUserId();
        if (usuarioId <= 0) return 0;
        String clave = "pedido_usuario_" + usuarioId;
        String anterior = pendientes.getString(clave, null);
        if (anterior == null) return 0;
        String token = ApiSession.obtenerAutorizacion();
        if (token == null) return 0;
        try {
            JsonObject solicitud = JsonParser.parseString(anterior).getAsJsonObject();
            Response<JsonObject> respuesta = api.crearPedido(token, solicitud).execute();
            if (respuesta.isSuccessful() && respuesta.body() != null && respuesta.body().has("pedido")) {
                JsonObject datosPedido = respuesta.body().getAsJsonObject("pedido");
                PedidoLocal pedido = PedidoApiMapper.convertir(db, datosPedido);
                db.pedidoDao().guardarDesdeApi(pedido);
                actualizarExistencias(token, datosPedido);
                pendientes.edit().remove(clave).commit();
                PedidoCloudSync.solicitar(context);
                return 1;
            }
            if (respuesta.code() == 400 || respuesta.code() == 409) {
                pendientes.edit().remove(clave).commit();
                db.pedidoDao().eliminarPorId(solicitud.get("id").getAsString());
            }
        } catch (Exception e) {
            Log.e("MiPedidoPedidos", "Error enviando pedido pendiente", e);
        }
        return 0;
    }


}
