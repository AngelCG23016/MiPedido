
package com.app.mipedido.database;

import android.content.Context;

import androidx.work.WorkManager;

public final class UsuarioCloudSync {

    private UsuarioCloudSync() {
    }

    public static void solicitar(Context context) {

        WorkManager.getInstance(
                context.getApplicationContext()
        ).cancelUniqueWork(
                "mipedido_usuarios_sync"
        );
    }
}
