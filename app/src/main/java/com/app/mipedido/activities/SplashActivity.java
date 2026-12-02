package com.app.mipedido.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.api.ApiSession;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.utils.PrefManager;

public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "MiPedidoSplash";
    private static final int SPLASH_DELAY = 2000;

    @Override
    protected void attachBaseContext(Context newBase) {
        PrefManager.aplicarTema(newBase);
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        PrefManager prefs = new PrefManager(this);


        UsuarioRepository usuarios = null;
        try {
            usuarios = new UsuarioRepository(this);
        } catch (Exception e) {
            Log.e(TAG, "No se pudo inicializar UsuarioRepository", e);
        }

        UsuarioCloudSync.solicitar(this);

        final UsuarioRepository repoFinal = usuarios;

        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            Intent intent;
            boolean sesionLocal = prefs.isLoggedIn();
            Usuario usuarioLocal = null;


            if (sesionLocal && repoFinal != null) {
                try {
                    usuarioLocal = repoFinal.porId(prefs.getCurrentUserId());
                } catch (Exception e) {
                    Log.e(TAG, "Error consultando usuario local", e);
                }
            }

            if (sesionLocal && usuarioLocal != null) {

                Log.d(TAG, "Sesión local válida. Enviando a MainActivity");

                intent = new Intent(this, MainActivity.class);

            } else {

                if (sesionLocal) {
                    Log.w(TAG, "Sesión local inválida o BD no disponible. Limpiando sesión.");
                } else {
                    Log.d(TAG, "Sin sesión. Abriendo bienvenida");
                }

                prefs.logout();
                ApiSession.cerrarSesion();

                intent = new Intent(this, WelcomeActivity.class);
            }

            startActivity(intent);
            finish();

        }, SPLASH_DELAY);
    }
}