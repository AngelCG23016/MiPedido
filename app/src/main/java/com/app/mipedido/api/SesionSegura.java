package com.app.mipedido.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class SesionSegura {

    private static final String PREFS = "mipedido_sesion_segura";
    private static final String KEY_TOKEN = "jwt_cifrado";
    private static final String KEY_IV = "jwt_iv";
    private static final String ALIAS = "mipedido_jwt_key";

    private SesionSegura() {
    }

    private static SecretKey obtenerClave() throws Exception {

        KeyStore almacen = KeyStore.getInstance(
                "AndroidKeyStore"
        );

        almacen.load(null);

        if (almacen.containsAlias(ALIAS)) {
            return ((KeyStore.SecretKeyEntry)
                    almacen.getEntry(ALIAS, null))
                    .getSecretKey();
        }

        KeyGenerator generador = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
        );

        generador.init(
                new KeyGenParameterSpec.Builder(
                        ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT
                                | KeyProperties.PURPOSE_DECRYPT
                )
                        .setBlockModes(
                                KeyProperties.BLOCK_MODE_GCM
                        )
                        .setEncryptionPaddings(
                                KeyProperties.ENCRYPTION_PADDING_NONE
                        )
                        .setKeySize(256)
                        .build()
        );

        return generador.generateKey();
    }

    public static synchronized void guardar(
            Context context,
            String token
    ) {

        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Token vacio"
            );
        }

        try {

            Cipher cipher = Cipher.getInstance(
                    "AES/GCM/NoPadding"
            );

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    obtenerClave()
            );

            byte[] cifrado = cipher.doFinal(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            String valor = Base64.encodeToString(
                    cifrado,
                    Base64.NO_WRAP
            );

            String iv = Base64.encodeToString(
                    cipher.getIV(),
                    Base64.NO_WRAP
            );

            SharedPreferences prefs =
                    context.getApplicationContext()
                            .getSharedPreferences(
                                    PREFS,
                                    Context.MODE_PRIVATE
                            );

            boolean guardado = prefs.edit()
                    .putString(KEY_TOKEN, valor)
                    .putString(KEY_IV, iv)
                    .commit();

            if (!guardado) {
                throw new IllegalStateException(
                        "No se pudo guardar la sesion"
                );
            }

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Error guardando JWT cifrado",
                    e
            );
        }
    }

    public static synchronized String recuperar(
            Context context
    ) {

        SharedPreferences prefs =
                context.getApplicationContext()
                        .getSharedPreferences(
                                PREFS,
                                Context.MODE_PRIVATE
                        );

        String valor = prefs.getString(KEY_TOKEN, null);
        String iv = prefs.getString(KEY_IV, null);

        if (valor == null || iv == null) {
            return null;
        }

        try {

            Cipher cipher = Cipher.getInstance(
                    "AES/GCM/NoPadding"
            );

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    obtenerClave(),
                    new GCMParameterSpec(
                            128,
                            Base64.decode(iv, Base64.NO_WRAP)
                    )
            );

            byte[] resultado = cipher.doFinal(
                    Base64.decode(
                            valor,
                            Base64.NO_WRAP
                    )
            );

            return new String(
                    resultado,
                    StandardCharsets.UTF_8
            );

        } catch (Exception e) {

            borrar(context);
            return null;
        }
    }

    public static synchronized void borrar(
            Context context
    ) {

        context.getApplicationContext()
                .getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                )
                .edit()
                .remove(KEY_TOKEN)
                .remove(KEY_IV)
                .commit();
    }
}
