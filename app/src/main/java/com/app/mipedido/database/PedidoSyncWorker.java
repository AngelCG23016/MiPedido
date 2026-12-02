package com.app.mipedido.database;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.app.mipedido.api.ApiSession;
import com.app.mipedido.api.SesionSegura;

public class PedidoSyncWorker extends Worker {

    private static final String TAG = "MiPedidoPedidos";

    public PedidoSyncWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params
    ) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        try {

            String token = ApiSession.obtenerAutorizacion();

            if (token == null || token.trim().isEmpty()) {

                String tokenGuardado = SesionSegura.recuperar(
                        getApplicationContext()
                );

                if (tokenGuardado != null
                        && !tokenGuardado.trim().isEmpty()) {

                    ApiSession.guardarToken(tokenGuardado);
                }
            }

            token = ApiSession.obtenerAutorizacion();

            if (token == null || token.trim().isEmpty()) {
                Log.w(TAG, "No hay sesión disponible");
                return Result.success();
            }

            PedidoRepository repository =
                    new PedidoRepository(getApplicationContext());

            int enviados = repository.enviarPendientes();
            int cantidad = repository.consultarPedidosApi().size();

            Log.d(TAG, "Pedidos sincronizados: " + cantidad + ", enviados: " + enviados);

            return Result.success();

        } catch (Exception e) {

            Log.e(TAG, "Error sincronizando pedidos", e);

            return Result.retry();
        }
    }
}
