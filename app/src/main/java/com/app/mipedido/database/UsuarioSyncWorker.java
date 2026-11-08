package com.app.mipedido.database;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
public class UsuarioSyncWorker extends Worker {
    public UsuarioSyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override public Result doWork() {
        try {
            SharedPreferences ids = getApplicationContext().getSharedPreferences("mipedido_sync_ids", Context.MODE_PRIVATE);
            String deviceId = ids.getString("install_uuid", "");
            if (deviceId.isEmpty()) {
                deviceId = UUID.randomUUID().toString();
                ids.edit().putString("install_uuid", deviceId).commit();
            }
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();
            for (Usuario u : new UsuarioRepository(getApplicationContext()).todos()) {
                if (isStopped()) return Result.retry();
                Map<String, Object> datos = new HashMap<>();
                datos.put("usuario", u.usuario);
                datos.put("correo", u.email);
                datos.put("rol", u.rol == null ? Usuario.ROL_USER : u.rol);
                String documentId = "local_" + deviceId + "_" + u.id;
                Tasks.await(firestore.collection("usuarios").document(documentId)
                        .set(datos, SetOptions.merge()), 25, TimeUnit.SECONDS);
            }
            return Result.success();
        } catch (Exception e) {
            Log.w("MiPedidoUsuarios", "Sincronizacion pendiente o sin permisos", e);
            return Result.retry();
        }
    }
}
