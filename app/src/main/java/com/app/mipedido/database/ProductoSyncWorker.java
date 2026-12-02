package com.app.mipedido.database;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.app.mipedido.api.ApiClient;
import com.app.mipedido.api.ApiService;
import com.app.mipedido.api.ApiSession;
import com.app.mipedido.api.IdentidadSync;
import com.app.mipedido.api.ProductoApiMapper;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import org.json.JSONObject;

import java.util.List;
import java.util.Objects;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import com.app.mipedido.api.SesionSegura;
import java.util.HashSet;
import java.util.Set;
import com.app.mipedido.utils.ImagenesProducto;
public class ProductoSyncWorker extends Worker {

    private static final String TAG = "MiPedidoSync";

    private static final String BASE_URL =
            ApiClient.BASE_URL;

    private final ApiService api;

    private static class DatosInvalidosException extends Exception {

        DatosInvalidosException(String mensaje) {
            super(mensaje);
        }
    }


    public ProductoSyncWorker(
            @NonNull Context appContext,
            @NonNull WorkerParameters params
    ) {
        super(appContext, params);

        OkHttpClient cliente = new OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(cliente)
                .addConverterFactory(
                        GsonConverterFactory.create()
                )
                .build();

        api = retrofit.create(ApiService.class);
    }

    @NonNull
    @Override
    public Result doWork() {

        AppDatabase db = DatabaseProvider.get(
                getApplicationContext()
        );

        List<OperacionSync> cola =
                db.operacionSyncDao().pendientes();

        if (cola.isEmpty()) {
            return descargarCatalogo(db) ? Result.success() : Result.retry();
        }


        String autorizacion =
                ApiSession.obtenerAutorizacion();

        if (autorizacion == null
                || autorizacion.trim().isEmpty()) {

            String tokenGuardado = SesionSegura.recuperar(
                    getApplicationContext()
            );

            if (tokenGuardado != null
                    && !tokenGuardado.trim().isEmpty()) {

                ApiSession.guardarToken(tokenGuardado);

                autorizacion =
                        ApiSession.obtenerAutorizacion();
            }
        }

        if (autorizacion == null
                || autorizacion.trim().isEmpty()) {

            Log.w(
                    TAG,
                    "No hay JWT disponible. Cola conservada."
            );

            descargarCatalogo(db);
            return Result.retry();
        }

        if (!autorizacion.startsWith("Bearer ")) {
            autorizacion = "Bearer " + autorizacion;
        }

        Set<Integer> bloqueados = new HashSet<>();
        boolean quedanPendientes = false;


        for (OperacionSync op : cola) {

            if (isStopped()) {
                return Result.retry();
            }

            if (bloqueados.contains(op.productoId)) {
                continue;
            }

            Log.d(
                    TAG,
                    "Procesando operacion: " + op.id
                            + " | Producto: " + op.productoId
                            + " | Tipo: " + op.tipo
            );

            try {

                boolean completado = false;

                if ("GUARDAR".equals(op.tipo)) {

                    completado = sincronizarGuardar(
                            db,
                            op,
                            autorizacion
                    );

                } else if ("SUBIR_IMAGEN".equals(op.tipo)) {

                    completado = sincronizarImagen(db, op, autorizacion);

                } else if ("ELIMINAR".equals(op.tipo)) {

                    completado = sincronizarEliminar(
                            db,
                            op,
                            autorizacion
                    );
                }

                if (!completado) {
                    bloqueados.add(op.productoId);
                    quedanPendientes = true;
                }

            } catch (DatosInvalidosException e) {

                Log.e(
                        TAG,
                        "Datos invalidos. Operacion "
                                + op.id
                                + " | Producto "
                                + op.productoId
                                + " | " + e.getMessage()
                );

                bloqueados.add(op.productoId);

            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Error sincronizando operacion " + op.id,
                        e
                );

                bloqueados.add(op.productoId);
                quedanPendientes = true;
            }
        }

        boolean catalogoOk = descargarCatalogo(db);

        return quedanPendientes || !catalogoOk
                ? Result.retry()
                : Result.success();
    }

    private boolean descargarCatalogo(AppDatabase db) {
        try {
            if (isStopped()) return false;

            Response<JsonObject> respuesta = api.obtenerProductos().execute();
            if (!respuesta.isSuccessful() || respuesta.body() == null) {
                Log.w(TAG, "GET productos rechazado. HTTP " + respuesta.code());
                return false;
            }

            JsonObject cuerpo = respuesta.body();
            if (!cuerpo.has("estado")
                    || !"OK".equals(cuerpo.get("estado").getAsString())
                    || !cuerpo.has("productos")
                    || !cuerpo.get("productos").isJsonArray()
                    || !cuerpo.has("total")) {
                Log.w(TAG, "Catalogo incompleto; Room conservado");
                return false;
            }

            JsonArray lista = cuerpo.getAsJsonArray("productos");
            if (cuerpo.get("total").getAsInt() != lista.size()) {
                Log.w(TAG, "Catalogo parcial; Room conservado");
                return false;
            }

            List<Producto> remotos = new ArrayList<>();
            Set<String> idsRemotos = new HashSet<>();
            Set<String> imagenesFallidas = new HashSet<>();
            for (JsonElement elemento : lista) {
                JsonObject json = elemento.getAsJsonObject();
                String id = json.get("idDocumento").getAsString();
                if (!id.startsWith("api_")) continue;
                if (!idsRemotos.add(id)) {
                    throw new IllegalStateException("ID remoto duplicado");
                }

                Producto remoto = ProductoApiMapper.desdeApi(json);

                try {

                    String imagenLocal =
                            ImagenesProducto.descargar(
                                    getApplicationContext(),
                                    remoto.getImagen()
                            );

                    remoto.setImagen(imagenLocal);

                } catch (Exception e) {

                    imagenesFallidas.add(id);

                    remoto.setImagen("");

                    Log.e(
                            TAG,
                            "No se pudo descargar imagen: " + id,
                            e
                    );
                }

                remotos.add(remoto);

            }

            if (isStopped()) return false;
            db.runInTransaction(() -> {
                if (isStopped()) {
                    throw new IllegalStateException("Worker detenido");
                }
                ProductoDAO dao = db.productoDao();
                Set<Integer> localesPendientes = new HashSet<>();
                Set<String> remotosPendientes = new HashSet<>();
                boolean hayIdDesconocido = false;

                for (OperacionSync op : db.operacionSyncDao().pendientes()) {
                    localesPendientes.add(op.productoId);
                    Producto local = dao.obtenerPorId(op.productoId);
                    String id = local == null ? null : local.getIdRemoto();
                    if ("ELIMINAR".equals(op.tipo)) {
                        try {
                            JSONObject datos = new JSONObject(op.datosJson);
                            id = datos.optString("idRemoto", "");
                        } catch (Exception e) {
                            id = null;
                        }
                    }
                    if (id == null || id.trim().isEmpty() || "null".equals(id)) {
                        hayIdDesconocido = true;
                    } else {
                        remotosPendientes.add(id);
                    }
                }

                int insertados = 0;
                int actualizados = 0;
                int eliminados = 0;


                for (Producto remoto : remotos) {

                    String id = remoto.getIdRemoto();

                    if (remotosPendientes.contains(id)) {
                        continue;
                    }

                    Producto local = dao.obtenerPorIdRemoto(id);

                    if (local == null) {

                        if (hayIdDesconocido) {
                            continue;
                        }

                        dao.insertar(remoto);

                        insertados++;

                    } else {

                        if (localesPendientes.contains(local.getId())) {
                            continue;
                        }

                        String imagenActual = local.getImagen();

                        boolean imagenOriginalLocal =
                                imagenActual != null
                                        && !imagenActual.isEmpty()
                                        && !ImagenesProducto.esDescargada(
                                        getApplicationContext(),
                                        imagenActual
                                );

                        if (imagenOriginalLocal
                                || imagenesFallidas.contains(id)) {

                            remoto.setImagen(imagenActual);
                        }


                        boolean cambio =
                                !Objects.equals(
                                        local.getNombre(),
                                        remoto.getNombre()
                                )
                                        || !Objects.equals(
                                        local.getSku(),
                                        remoto.getSku()
                                )
                                        || !Objects.equals(
                                        local.getCategoria(),
                                        remoto.getCategoria()
                                )
                                        || !Objects.equals(
                                        local.getGenero(),
                                        remoto.getGenero()
                                )
                                        || Double.compare(
                                        local.getPrecio(),
                                        remoto.getPrecio()
                                ) != 0
                                        || local.getStock() != remoto.getStock()
                                        || local.getStockMinimo() != remoto.getStockMinimo()
                                        || !Objects.equals(
                                        local.getImagen(),
                                        remoto.getImagen()
                                )
                                        || !Objects.equals(
                                        local.getDescripcion(),
                                        remoto.getDescripcion()
                                )
                                        || !Objects.equals(
                                        local.getTallas(),
                                        remoto.getTallas()
                                )
                                        || !Objects.equals(
                                        local.getColores(),
                                        remoto.getColores()
                                );

                        if (cambio) {

                            remoto.setId(local.getId());

                            dao.actualizar(remoto);

                            actualizados++;
                        }

                    }
                }


                for (Producto local : dao.obtenerTodos()) {
                    String id = local.getIdRemoto();
                    if (id != null && id.startsWith("api_")
                            && !idsRemotos.contains(id)
                            && !localesPendientes.contains(local.getId())
                            && !remotosPendientes.contains(id)) {
                        dao.eliminar(local);
                        eliminados++;
                    }
                }

                Log.d(TAG, "Catalogo descargado: " + remotos.size()
                        + " | Insertados: " + insertados
                        + " | Actualizados: " + actualizados
                        + " | Eliminados: " + eliminados);
                if (hayIdDesconocido) {
                    Log.w(TAG, "Nuevas descargas aplazadas por operaciones sin ID remoto");
                }
            });
            return imagenesFallidas.isEmpty();
        } catch (Exception e) {
            Log.e(TAG, "Error descargando catalogo; revisar Room y API", e);
            return false;
        }
    }

    private boolean sincronizarGuardar(
            AppDatabase db,
            OperacionSync op,
            String autorizacion
    ) throws Exception {

        Producto local = db.productoDao()
                .obtenerPorId(op.productoId);


        if (local == null) {

            boolean tieneEliminacionPosterior = false;

            List<OperacionSync> pendientes =
                    db.operacionSyncDao().pendientes();

            for (OperacionSync siguiente : pendientes) {

                if (siguiente.id > op.id
                        && siguiente.productoId == op.productoId
                        && "ELIMINAR".equals(siguiente.tipo)) {

                    tieneEliminacionPosterior = true;
                    break;
                }
            }

            if (tieneEliminacionPosterior) {

                db.operacionSyncDao().quitar(op.id);

                Log.d(
                        TAG,
                        "GUARDAR obsoleto descartado: "
                                + op.id
                );

                return true;
            }

            Log.w(
                    TAG,
                    "Producto local no encontrado y sin "
                            + "eliminacion posterior: "
                            + op.productoId
            );

            return false;
        }


        String idRemoto = local.getIdRemoto();

        JsonObject datos =
                ProductoApiMapper.desdeOperacion(
                        op.datosJson
                );

        if (idRemoto == null
                || idRemoto.trim().isEmpty()) {

            String clave =
                    IdentidadSync.generarClaveOperacion(
                            getApplicationContext(),
                            op.id
                    );

            Response<JsonObject> respuesta =
                    api.crearProducto(
                            autorizacion,
                            clave,
                            datos
                    ).execute();

            if (!respuesta.isSuccessful()) {

                String detalle = respuesta.errorBody() != null
                        ? respuesta.errorBody().string()
                        : "Sin detalles";

                Log.e(
                        TAG,
                        "POST rechazado. HTTP "
                                + respuesta.code()
                                + " | " + detalle
                );

                if (respuesta.code() == 400) {
                    throw new DatosInvalidosException(detalle);
                }

                return false;
            }

            if (respuesta.body() == null
                    || !respuesta.body().has("idDocumento")
                    || respuesta.body().get("idDocumento").isJsonNull()) {
                Log.e(TAG, "POST sin identificador remoto");
                return false;
            }

            String nuevoId =
                    respuesta.body()
                            .get("idDocumento")
                            .getAsString();

            if (nuevoId == null
                    || !nuevoId.startsWith("api_")) {

                Log.e(
                        TAG,
                        "ID remoto inesperado: " + nuevoId
                );

                return false;
            }

            db.runInTransaction(() -> {

                Producto actual = db.productoDao()
                        .obtenerPorId(op.productoId);

                if (actual == null) {
                    throw new IllegalStateException(
                            "Producto eliminado durante POST"
                    );
                }

                String existente = actual.getIdRemoto();

                if (existente != null
                        && !existente.isEmpty()
                        && !existente.equals(nuevoId)) {

                    throw new IllegalStateException(
                            "Conflicto de ID remoto"
                    );
                }

                db.productoDao().actualizarIdRemoto(
                        op.productoId,
                        nuevoId
                );

                db.operacionSyncDao().quitar(op.id);
            });

            Log.d(
                    TAG,
                    "POST completado: " + nuevoId
            );

            return true;
        }

        if (!idRemoto.startsWith("api_")) {

            Log.w(
                    TAG,
                    "Producto antiguo requiere migracion: "
                            + idRemoto
            );

            return false;
        }

        Response<JsonObject> respuesta =
                api.actualizarProducto(
                        autorizacion,
                        idRemoto,
                        datos
                ).execute();

        if (!respuesta.isSuccessful()) {

            String detalle = respuesta.errorBody() != null
                    ? respuesta.errorBody().string()
                    : "Sin detalles";

            Log.e(
                    TAG,
                    "PUT rechazado. HTTP "
                            + respuesta.code()
                            + " | " + detalle
            );

            if (respuesta.code() == 400) {
                throw new DatosInvalidosException(detalle);
            }

            return false;
        }

        db.operacionSyncDao().quitar(op.id);

        Log.d(
                TAG,
                "PUT completado: " + idRemoto
        );

        return true;
    }

    private boolean sincronizarImagen(
            AppDatabase db,
            OperacionSync op,
            String autorizacion
    ) throws Exception {

        String origen = new JSONObject(op.datosJson)
                .getString("imagenLocal");
        Producto local = db.productoDao().obtenerPorId(op.productoId);

        if (local == null || !Objects.equals(origen, local.getImagen())) {
            db.operacionSyncDao().quitar(op.id);
            return true;
        }

        String idRemoto = local.getIdRemoto();
        if (idRemoto == null || !idRemoto.startsWith("api_")) {
            Log.w(TAG, "Imagen pendiente: producto sin ID remoto API");
            return false;
        }

        if (!origen.startsWith("content://")
                && !origen.startsWith("file://")) {
            Log.w(TAG, "Origen de imagen no permitido");
            return false;
        }

        if (ImagenesProducto.esDescargada(getApplicationContext(), origen)) {
            db.operacionSyncDao().quitar(op.id);
            return true;
        }

        Response<JsonObject> respuesta = api.subirImagenProducto(
                autorizacion,
                idRemoto,
                ImagenesProducto.prepararSubida(getApplicationContext(), origen)
        ).execute();

        if (!respuesta.isSuccessful() || respuesta.body() == null) {
            Log.w(TAG, "POST imagen rechazado. HTTP " + respuesta.code());
            return false;
        }

        JsonObject cuerpo = respuesta.body();
        if (!cuerpo.has("imagenUrl") || cuerpo.get("imagenUrl").isJsonNull()
                || !cuerpo.has("idDocumento")
                || !idRemoto.equals(cuerpo.get("idDocumento").getAsString())) {
            return false;
        }

        String url = cuerpo.get("imagenUrl").getAsString();
        if (url.isEmpty()) return false;

        String imagenDescargada = ImagenesProducto.descargar(
                getApplicationContext(), url);

        db.runInTransaction(() -> {
            Producto actual = db.productoDao().obtenerPorId(op.productoId);
            if (actual != null
                    && Objects.equals(idRemoto, actual.getIdRemoto())
                    && Objects.equals(origen, actual.getImagen())) {
                actual.setImagen(imagenDescargada);
                db.productoDao().actualizar(actual);
            }
            db.operacionSyncDao().quitar(op.id);
        });

        Log.d(TAG, "Imagen sincronizada: " + idRemoto);
        return true;
    }

    private boolean sincronizarEliminar(
            AppDatabase db,
            OperacionSync op,
            String autorizacion
    ) throws Exception {

        JSONObject datos =
                new JSONObject(op.datosJson);

        String idRemoto =
                datos.optString("idRemoto", "");

        if (idRemoto.isEmpty()
                || "null".equals(idRemoto)) {

            Log.w(
                    TAG,
                    "ELIMINAR sin ID remoto. "
                            + "Operacion conservada: " + op.id
            );

            return false;
        }

        if (!idRemoto.startsWith("api_")) {

            Log.w(
                    TAG,
                    "Eliminacion antigua requiere migracion: "
                            + idRemoto
            );

            return false;
        }

        Response<JsonObject> respuesta =
                api.eliminarProducto(
                        autorizacion,
                        idRemoto
                ).execute();

        if (!respuesta.isSuccessful()) {

            Log.e(
                    TAG,
                    "DELETE rechazado. HTTP "
                            + respuesta.code()
            );

            return false;
        }

        db.operacionSyncDao().quitar(op.id);

        Log.d(
                TAG,
                "DELETE completado: " + idRemoto
        );

        return true;
    }
}
