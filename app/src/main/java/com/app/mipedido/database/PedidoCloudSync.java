
package com.app.mipedido.database;

import android.content.Context;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public final class PedidoCloudSync {

    private PedidoCloudSync() {
    }

    public static void solicitar(Context context) {

        Constraints restricciones =
                new Constraints.Builder()
                        .setRequiredNetworkType(
                                NetworkType.CONNECTED
                        )
                        .build();

        OneTimeWorkRequest trabajo =
                new OneTimeWorkRequest.Builder(
                        PedidoSyncWorker.class
                )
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
                "sincronizacion_pedidos",
                ExistingWorkPolicy.REPLACE,
                trabajo
        );
    }
}
