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

public class ProductoRepository {
    private final AppDatabase db;
    private final ProductoDAO dao;
    private final Context context;

    public ProductoRepository(Context context) {
        this.context = context.getApplicationContext();
        db = DatabaseProvider.get(context);
        dao = db.productoDao();
        solicitarSincronizacion(this.context);
    }

    public long insertar(Producto producto) {
        final long[] nuevoId = new long[1];
        db.runInTransaction(() -> {
            nuevoId[0] = dao.insertar(producto);
            producto.setId((int) nuevoId[0]);
            db.operacionSyncDao().agregar(new OperacionSync(producto.getId(), "GUARDAR", serializar(producto)));
        });
        solicitarSincronizacion(context);
        return nuevoId[0];
    }

    public void actualizar(Producto producto) {
        db.runInTransaction(() -> {
            dao.actualizar(producto);
            db.operacionSyncDao().agregar(new OperacionSync(producto.getId(), "GUARDAR", serializar(producto)));
        });
        solicitarSincronizacion(context);
    }

    public void eliminar(Producto producto) {
        db.runInTransaction(() -> {
            dao.eliminar(producto);
            db.operacionSyncDao().agregar(new OperacionSync(producto.getId(), "ELIMINAR", ""));
        });
        solicitarSincronizacion(context);
    }

    private String serializar(Producto p) {
        JSONObject json = new JSONObject();
        try {
            json.put("nombre", p.getNombre());
            json.put("sku", p.getSku());
            json.put("categoria", p.getCategoria());
            json.put("precio", p.getPrecio());
            json.put("stock", p.getStock());
            json.put("stockMinimo", p.getStockMinimo());
            json.put("imagenLocal", p.getImagen() == null ? "" : p.getImagen());
        } catch (JSONException e) { throw new IllegalStateException(e); }
        return json.toString();
    }

    public Producto obtenerPorId(int id) { return dao.obtenerPorId(id); }
    public ArrayList<Producto> obtenerTodos() { return new ArrayList<>(dao.obtenerTodos()); }
    public ArrayList<Producto> buscar(String texto) { return new ArrayList<>(dao.buscar(texto)); }

    public static void solicitarSincronizacion(Context context) {
        Constraints requirements = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED).build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ProductoSyncWorker.class)
                .setConstraints(requirements).build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork("sincronizacion_productos", ExistingWorkPolicy.KEEP, request);
    }
}
