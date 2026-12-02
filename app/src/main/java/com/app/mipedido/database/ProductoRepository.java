package com.app.mipedido.database;

import android.content.Context;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.app.mipedido.utils.ImagenesProducto;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.app.mipedido.api.ApiSession;
import com.app.mipedido.api.IdentidadSync;

public class ProductoRepository {

    private final AppDatabase db;
    private final ProductoDAO dao;
    private final Context context;

    public ProductoRepository(Context context) {

        this.context = context.getApplicationContext();
        db = DatabaseProvider.get(context);
        dao = db.productoDao();
    }

    public long insertar(Producto producto) {

        final long[] nuevoId = new long[1];

        db.runInTransaction(() -> {

            nuevoId[0] = dao.insertar(producto);

            producto.setId((int) nuevoId[0]);

            db.operacionSyncDao().agregar(
                    new OperacionSync(
                            producto.getId(),
                            "GUARDAR",
                            serializar(producto)
                    )
            );

            registrarImagenPendiente(producto);
        });

        solicitarSincronizacion(context);

        return nuevoId[0];
    }

    public void actualizar(Producto producto) {

        db.runInTransaction(() -> {

            dao.actualizar(producto);

            db.operacionSyncDao().agregar(
                    new OperacionSync(
                            producto.getId(),
                            "GUARDAR",
                            serializar(producto)
                    )
            );

            registrarImagenPendiente(producto);
        });

        solicitarSincronizacion(context);
    }

    public void eliminar(Producto producto) {

        final long cuentaApiId =
                ApiSession.obtenerCuentaApiId();

        if (cuentaApiId <= 0) {

            throw new IllegalStateException(
                    "No se pudo identificar la cuenta autenticada"
            );
        }

        db.runInTransaction(() -> {

            Producto actual =
                    dao.obtenerPorId(producto.getId());

            if (actual == null) {
                return;
            }

            String idRemoto = actual.getIdRemoto();

            boolean tieneIdRemoto =

                    idRemoto != null
                            && !idRemoto.trim().isEmpty()
                            && !"null".equals(idRemoto);

            JSONObject datos = new JSONObject();

            try {

                datos.put(
                        "idLocal",
                        actual.getId()
                );

                datos.put(
                        "idRemoto",
                        tieneIdRemoto
                                ? idRemoto
                                : JSONObject.NULL
                );

                datos.put(
                        "cuentaApiId",
                        cuentaApiId
                );

                List<OperacionSync> pendientes =
                        db.operacionSyncDao()
                                .pendientesPorProducto(
                                        actual.getId()
                                );

                if (!tieneIdRemoto) {

                    OperacionSync creacion = null;

                    for (OperacionSync op : pendientes) {

                        if ("GUARDAR".equals(op.tipo)) {

                            creacion = op;

                            break;
                        }
                    }

                    if (creacion == null) {

                        throw new IllegalStateException(
                                "No se encontro la creacion original"
                        );
                    }

                    JSONObject datosCreacion =
                            new JSONObject(
                                    creacion.datosJson
                            );

                    long cuentaCreacion =
                            datosCreacion.optLong(
                                    "cuentaApiId",
                                    -1
                            );

                    if (cuentaCreacion <= 0) {

                        throw new IllegalStateException(
                                "La creacion pendiente no tiene "
                                        + "una cuenta identificada"
                        );
                    }

                    if (cuentaCreacion != cuentaApiId) {

                        throw new IllegalStateException(
                                "La creacion pertenece a otra cuenta"
                        );
                    }

                    String claveCreacion =
                            IdentidadSync.generarClaveOperacion(

                                    context,

                                    creacion.id
                            );

                    datos.put(
                            "claveCreacion",
                            claveCreacion
                    );

                    datos.put(
                            "operacionCreacionId",
                            creacion.id
                    );
                }

                db.operacionSyncDao().agregar(

                        new OperacionSync(

                                actual.getId(),

                                "ELIMINAR",

                                datos.toString()
                        )
                );

                dao.eliminar(actual);

            } catch (JSONException e) {

                throw new IllegalStateException(e);
            }
        });

        solicitarSincronizacion(context);
    }

    private void registrarImagenPendiente(Producto producto) {

        String imagen = producto.getImagen();

        if (imagen == null || imagen.trim().isEmpty()) {
            return;
        }

        if (ImagenesProducto.esDescargada(context, imagen)) {
            return;
        }

        String esquema = Uri.parse(imagen).getScheme();

        if (!"content".equals(esquema)
                && !"file".equals(esquema)) {

            return;
        }

        JSONObject datos = new JSONObject();

        try {

            long cuentaApiId = ApiSession.obtenerCuentaApiId();

            if (cuentaApiId <= 0) {
                throw new IllegalStateException(
                        "No se pudo identificar la cuenta autenticada"
                );
            }

            datos.put("imagenLocal", imagen);

            datos.put("cuentaApiId", cuentaApiId);

        } catch (JSONException e) {

            throw new IllegalStateException(e);
        }

        db.operacionSyncDao().agregar(
                new OperacionSync(
                        producto.getId(),
                        "SUBIR_IMAGEN",
                        datos.toString()
                )
        );
    }

    private String serializar(Producto p) {

        JSONObject json = new JSONObject();


        try {

            long cuentaApiId = ApiSession.obtenerCuentaApiId();

            if (cuentaApiId <= 0) {

                throw new IllegalStateException(
                        "No se pudo identificar la cuenta autenticada"
                );
            }

            json.put("cuentaApiId", cuentaApiId);
            json.put("nombre", p.getNombre());
            json.put("sku", p.getSku());
            json.put("categoria", p.getCategoria());
            json.put("genero", p.getGenero());
            json.put("precio", p.getPrecio());
            json.put("stock", p.getStock());
            json.put("stockMinimo", p.getStockMinimo());

            json.put(
                    "imagenLocal",
                    p.getImagen() == null
                            ? ""
                            : p.getImagen()
            );

            json.put("descripcion", p.getDescripcion());
            json.put("tallas", p.getTallas());
            json.put("colores", p.getColores());

        } catch (JSONException e) {

            throw new IllegalStateException(e);
        }

        return json.toString();
    }

    public Producto obtenerPorId(int id) {

        return dao.obtenerPorId(id);
    }

    public ArrayList<Producto> obtenerTodos() {

        return new ArrayList<>(dao.obtenerTodos());
    }

    public LiveData<List<Producto>> observarTodos() {

        return dao.observarTodos();
    }

    public ArrayList<Producto> buscar(String texto) {

        return new ArrayList<>(dao.buscar(texto));
    }

    public static void solicitarSincronizacion(Context context) {

        programarSincronizacion(
                context,
                ExistingWorkPolicy.APPEND_OR_REPLACE
        );
    }

    public static void solicitarActualizacionCatalogo(Context context) {

        programarSincronizacion(
                context,
                ExistingWorkPolicy.KEEP
        );
    }

    private static void programarSincronizacion(
            Context context,
            ExistingWorkPolicy politica
    ) {

        Constraints requirements = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest request =
                new OneTimeWorkRequest.Builder(ProductoSyncWorker.class)
                        .setConstraints(requirements)
                        .setBackoffCriteria(
                                BackoffPolicy.LINEAR,
                                10,
                                TimeUnit.SECONDS
                        )
                        .build();

        WorkManager manager = WorkManager.getInstance(
                context.getApplicationContext()
        );

        manager.cancelUniqueWork(
                "sincronizacion_productos_v2"
        );

        manager.enqueueUniqueWork(
                "sincronizacion_productos_v3",
                politica,
                request
        );
    }
}
