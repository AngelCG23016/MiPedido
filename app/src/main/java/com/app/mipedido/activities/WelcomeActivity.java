package com.app.mipedido.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.app.mipedido.R;
import com.app.mipedido.utils.PrefManager;
import com.google.android.material.button.MaterialButton;

public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        PrefManager.aplicarTema(newBase);
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        PrefManager prefs = new PrefManager(this);
        SwitchCompat switchTema = findViewById(R.id.switchTema);
        switchTema.setChecked(prefs.isDarkMode());
        switchTema.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (prefs.isDarkMode() == isChecked) return;
            prefs.setDarkMode(isChecked);
            PrefManager.aplicarTema(this);
            recreate();
        });

        MaterialButton btnComenzar = findViewById(R.id.btnComenzar);
        btnComenzar.setOnClickListener(v -> {
            startActivity(new Intent(WelcomeActivity.this, MainActivity.class));
            finish();
        });
    }
}
