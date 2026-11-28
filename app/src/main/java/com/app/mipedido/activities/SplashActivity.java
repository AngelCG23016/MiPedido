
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
        UsuarioRepository usuarios = new UsuarioRepository(this);

        // Mantener la sincronización existente.
        UsuarioCloudSync.solicitar(this);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            Intent intent;

            boolean sesionLocal = prefs.isLoggedIn();

            Usuario usuarioLocal = sesionLocal
                    ? usuarios.porId(prefs.getCurrentUserId())
                    : null;

            if (sesionLocal && usuarioLocal != null) {

                // Nunca abrir HomeActivity directamente.
                // MainActivity verificará el JWT con Flask.

                Log.d(
                        TAG,
                        "Sesión local detectada. Enviando a validación JWT"
                );

                intent = new Intent(
                        this,
                        MainActivity.class
                );

            } else {

                // No hay una sesión local válida.
                // Limpiar los datos de sesión, no las cuentas.

                prefs.logout();
                ApiSession.cerrarSesion();

                Log.d(
                        TAG,
                        "Sin sesión válida. Abriendo bienvenida"
                );

                intent = new Intent(
                        this,
                        WelcomeActivity.class
                );
            }

            startActivity(intent);
            finish();

        }, SPLASH_DELAY);
    }
}
