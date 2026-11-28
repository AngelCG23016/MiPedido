package com.app.mipedido.database;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class PedidoEstadoSyncWorker extends Worker {

    public PedidoEstadoSyncWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params
    ) {

        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        Log.w(
                "MiPedidoEstados",
                "Worker anterior desactivado. "
                        + "Utilizar API REST."
        );

        return Result.failure();
    }
}
