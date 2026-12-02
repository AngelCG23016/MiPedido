package com.app.mipedido.database;

import android.content.Context;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import androidx.work.BackoffPolicy;
import java.util.concurrent.TimeUnit;

import com.app.mipedido.utils.ImagenesProducto;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import java.util.List;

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
        String idRemoto = producto.getIdRemoto();
        JSONObject datos = new JSONObject();

        try {
            datos.put(
                    "idRemoto",
                    idRemoto == null ? JSONObject.NULL : idRemoto
            );

            datos.put("idLocal", producto.getId());

        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }

        db.runInTransaction(() -> {

            dao.eliminar(producto);

            db.operacionSyncDao().agregar(
                    new OperacionSync(
                            producto.getId(),
                            "ELIMINAR",
                            datos.toString()
                    )
            );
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

            datos.put("imagenLocal", imagen);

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
            json.put("nombre", p.getNombre());
            json.put("sku", p.getSku());
            json.put("categoria", p.getCategoria());
            json.put("genero", p.getGenero());
            json.put("precio", p.getPrecio());
            json.put("stock", p.getStock());
            json.put("stockMinimo", p.getStockMinimo());
            json.put("imagenLocal", p.getImagen() == null ? "" : p.getImagen());
            json.put("descripcion", p.getDescripcion());
            json.put("tallas", p.getTallas());
            json.put("colores", p.getColores());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return json.toString();
    }

    public int renombrarCategoria(String anterior, String nuevo) {
        List<Producto> afectados = dao.obtenerPorCategoria(anterior);
        if (afectados.isEmpty()) {
            return 0;
        }
        db.runInTransaction(() -> {
            for (Producto producto : afectados) {
                producto.setCategoria(nuevo);
                dao.actualizar(producto);
                db.operacionSyncDao().agregar(
                        new OperacionSync(
                                producto.getId(),
                                "GUARDAR",
                                serializar(producto)
                        )
                );
            }
        });
        solicitarSincronizacion(context);
        return afectados.size();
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

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(
                        "sincronizacion_productos_v2",
                        ExistingWorkPolicy.APPEND_OR_REPLACE,
                        request
                );
    }
}
