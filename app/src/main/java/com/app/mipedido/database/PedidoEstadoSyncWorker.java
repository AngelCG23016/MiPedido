package com.app.mipedido.database;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.concurrent.TimeUnit;

public class PedidoEstadoSyncWorker extends Worker {

    private static final String TAG = "MiPedidoEstados";

    public PedidoEstadoSyncWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params
    ) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        String pedidoId = getInputData()
                .getString("pedidoId");

        if (pedidoId == null || pedidoId.isEmpty()) {
            return Result.failure();
        }

        try {
            AppDatabase db = DatabaseProvider.get(
                    getApplicationContext()
            );

            PedidoLocal pedido = db.pedidoDao()
                    .obtenerPorId(pedidoId);

            if (pedido == null) {
                Log.e(TAG, "Pedido local no encontrado");
                return Result.failure();
            }

            final String estadoLocal = pedido.estado;

            if (nivel(estadoLocal) < 0) {
                Log.e(TAG, "Estado local no reconocido");
                return Result.failure();
            }

            FirebaseFirestore firestore =
                    FirebaseFirestore.getInstance();

            DocumentReference referencia =
                    firestore.collection("pedidos")
                            .document(pedidoId);

            Tasks.await(
                    firestore.runTransaction(transaction -> {

                        DocumentSnapshot remoto =
                                transaction.get(referencia);

                        if (!remoto.exists()) {
                            throw new IllegalStateException(
                                    "El pedido aún no existe en Firestore"
                            );
                        }

                        String estadoRemoto =
                                remoto.getString("estado");

                        int nivelRemoto = nivel(estadoRemoto);
                        int nivelLocal = nivel(estadoLocal);

                        if (nivelRemoto < 0) {
                            throw new IllegalStateException(
                                    "Estado remoto desconocido"
                            );
                        }

                        // Solo avanzar el estado.
                        // Evitar sobrescribir uno más reciente.
                        if (nivelLocal > nivelRemoto) {
                            transaction.update(
                                    referencia,
                                    "estado",
                                    estadoLocal
                            );
                        }

                        return null;
                    }),
                    30,
                    TimeUnit.SECONDS
            );

            Log.d(
                    TAG,
                    "Estado sincronizado: "
                            + pedidoId
                            + " -> "
                            + estadoLocal
            );

            return Result.success();

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Error sincronizando estado del pedido",
                    e
            );

            Throwable causa = e;

            while (causa.getCause() != null) {
                causa = causa.getCause();
            }

            if (causa instanceof FirebaseFirestoreException) {

                FirebaseFirestoreException error =
                        (FirebaseFirestoreException) causa;

                if (error.getCode()
                        == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        || error.getCode()
                        == FirebaseFirestoreException.Code.UNAUTHENTICATED) {

                    return Result.failure();
                }
            }

            return Result.retry();
        }
    }

    private static int nivel(String estado) {

        if (estado == null) return -1;

        switch (estado) {
            case "Pendiente":
                return 0;

            case "En preparación":
                return 1;

            case "Enviado":
                return 2;

            case "Entregado":
                return 3;

            default:
                return -1;
        }
    }
}
