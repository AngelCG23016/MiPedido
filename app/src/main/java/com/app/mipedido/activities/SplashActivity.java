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
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.utils.PrefManager;
import com.app.mipedido.utils.TemaCloud;

public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "MiPedidoSplash";

    private static final int SPLASH_DELAY = 2000;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void attachBaseContext(Context newBase) {

        TemaCloud.aplicar(newBase);

        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_splash);

        handler.postDelayed(
                this::comprobarSesion,
                SPLASH_DELAY
        );
    }

    private void comprobarSesion() {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        PrefManager prefs = new PrefManager(this);

        if (!prefs.isLoggedIn()) {

            prefs.logout();

            ApiSession.cerrarSesion();

            Log.d(
                    TAG,
                    "Sin sesión. Abriendo bienvenida"
            );

            abrirPantalla(WelcomeActivity.class);

            return;
        }

        try {

            UsuarioRepository usuarios =
                    new UsuarioRepository(this);

            Usuario usuarioLocal =
                    usuarios.porId(
                            prefs.getCurrentUserId()
                    );

            if (usuarioLocal != null) {

                Log.d(
                        TAG,
                        "Sesión local detectada. Validando JWT"
                );

                abrirPantalla(MainActivity.class);

            } else {

                Log.w(
                        TAG,
                        "Usuario local no encontrado. Revisando sesión"
                );

                abrirPantalla(MainActivity.class);
            }

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Error consultando la sesión local",
                    e
            );

            abrirPantalla(MainActivity.class);
        }
    }

    private void abrirPantalla(Class<?> destino) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        Intent intent = new Intent(this, destino);

        startActivity(intent);

        finish();
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        super.onDestroy();
    }
}
