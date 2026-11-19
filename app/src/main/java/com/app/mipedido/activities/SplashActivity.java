
package com.app.mipedido.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.utils.PrefManager;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 2000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        PrefManager prefs = new PrefManager(this);
        UsuarioRepository usuarios = new UsuarioRepository(this);
        UsuarioCloudSync.solicitar(this);


        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent;

            if (prefs.isLoggedIn()
                    && usuarios.porId(prefs.getCurrentUserId()) != null) {

                intent = new Intent(this, HomeActivity.class);

            } else {
                prefs.logout();
                intent = new Intent(this, WelcomeActivity.class);
            }

            startActivity(intent);
            finish();
        }, SPLASH_DELAY);

    }
}
