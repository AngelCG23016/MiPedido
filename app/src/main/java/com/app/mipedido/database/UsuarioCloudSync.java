package com.app.mipedido.database;

import android.content.Context;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

public final class UsuarioCloudSync {
    private UsuarioCloudSync() {}
    public static void solicitar(Context context) {
        Constraints red = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED).build();
        OneTimeWorkRequest trabajo = new OneTimeWorkRequest.Builder(UsuarioSyncWorker.class)
                .setConstraints(red).build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork("mipedido_usuarios_sync", ExistingWorkPolicy.REPLACE, trabajo);
    }
}
