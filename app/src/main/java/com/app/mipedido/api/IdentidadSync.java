package com.app.mipedido.api;

import android.content.Context;
import android.content.SharedPreferences;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class IdentidadSync {

    private static final String PREFS = "MiPedidoSyncPrefs";
    private static final String KEY_INSTALACION = "instalacion_id";

    private IdentidadSync() {
    }

    public static synchronized String obtenerInstalacionId(
            Context context
    ) {
        SharedPreferences prefs =
                context.getApplicationContext()
                        .getSharedPreferences(
                                PREFS,
                                Context.MODE_PRIVATE
                        );

        String id = prefs.getString(KEY_INSTALACION, null);

        if (id != null && !id.isEmpty()) {
            return id;
        }

        id = UUID.randomUUID().toString();

        // Guardar antes de usar este identificador.
        boolean guardado = prefs.edit()
                .putString(KEY_INSTALACION, id)
                .commit();

        if (!guardado) {
            throw new IllegalStateException(
                    "No se pudo guardar el ID de instalacion"
            );
        }

        return id;
    }

    public static String generarClaveOperacion(
            Context context,
            long operacionId
    ) {
        if (operacionId <= 0) {
            throw new IllegalArgumentException(
                    "El ID de operacion debe ser positivo"
            );
        }

        String instalacionId =
                obtenerInstalacionId(context);

        String origen = "mipedido:producto:"
                + instalacionId
                + ":"
                + operacionId;

        return UUID.nameUUIDFromBytes(
                origen.getBytes(StandardCharsets.UTF_8)
        ).toString();
    }
}

