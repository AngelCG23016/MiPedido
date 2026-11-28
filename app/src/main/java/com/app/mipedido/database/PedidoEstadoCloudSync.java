package com.app.mipedido.database;

import android.content.Context;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class PedidoEstadoCloudSync {

    private PedidoEstadoCloudSync() {
    }

    public static void solicitar(
            Context context,
            String pedidoId
    ) {

        if (pedidoId == null || pedidoId.isEmpty()) {
            return;
        }

        Data datos = new Data.Builder()
                .putString("pedidoId", pedidoId)
                .build();

        Constraints restricciones =
                new Constraints.Builder()
                        .setRequiredNetworkType(
                                NetworkType.CONNECTED
                        )
                        .build();

        OneTimeWorkRequest trabajo =
                new OneTimeWorkRequest.Builder(
                        PedidoEstadoSyncWorker.class
                )
                        .setInputData(datos)
                        .setConstraints(restricciones)
                        .setBackoffCriteria(
                                BackoffPolicy.EXPONENTIAL,
                                30,
                                TimeUnit.SECONDS
                        )
                        .build();

        WorkManager.getInstance(
                context.getApplicationContext()
        ).enqueueUniqueWork(
                "estado_pedido_" + pedidoId,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                trabajo
        );
    }
}
