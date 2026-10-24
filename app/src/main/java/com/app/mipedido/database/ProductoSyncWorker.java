package com.app.mipedido.database;

import android.content.Context;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestore;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ProductoSyncWorker extends Worker {
    public ProductoSyncWorker(@NonNull Context appContext, @NonNull WorkerParameters params) {
        super(appContext, params);
    }

    @NonNull @Override public Result doWork() {
        AppDatabase db = DatabaseProvider.get(getApplicationContext());
        List<OperacionSync> cola = db.operacionSyncDao().pendientes();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        for (OperacionSync op : cola) {
            if (isStopped()) return Result.retry();
            try {
                String id = String.valueOf(op.productoId);
                if ("ELIMINAR".equals(op.tipo)) {
                    Tasks.await(firestore.collection("productos").document(id).delete(), 25, TimeUnit.SECONDS);
                } else {
                    JSONObject json = new JSONObject(op.datosJson);
                    Map<String,Object> datos = new HashMap<>();
                    datos.put("nombre", json.optString("nombre"));
                    datos.put("sku", json.optString("sku"));
                    datos.put("categoria", json.optString("categoria"));
                    datos.put("precio", json.optDouble("precio"));
                    datos.put("stock", json.optInt("stock"));
                    datos.put("stockMinimo", json.optInt("stockMinimo"));
                    datos.put("imagenLocal", json.optString("imagenLocal"));
                    datos.put("idLocal", op.productoId);
                    Tasks.await(firestore.collection("productos").document(id).set(datos), 25, TimeUnit.SECONDS);
                }
                db.operacionSyncDao().quitar(op.id);
                Log.d("MiPedidoSync", "Sincronizado producto " + id + " operacion " + op.tipo);
            } catch (Exception error) {
                Log.e("MiPedidoSync", "Sincronizacion pendiente; se reintentara", error);
                return Result.retry();
            }
        }
        return Result.success();
    }
}
