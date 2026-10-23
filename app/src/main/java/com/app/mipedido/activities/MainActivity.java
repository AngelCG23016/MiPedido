package com.app.mipedido.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.databinding.ActivityMainBinding;
import com.app.mipedido.utils.PrefManager;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private PrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefManager = new PrefManager(this);

        if (prefManager.isLoggedIn() && prefManager.hasRegisteredUser()) {
            startActivity(new Intent(MainActivity.this, HomeActivity.class));
            finish();
            return;
        }

        if (!prefManager.hasRegisteredUser()) {
            prefManager.saveUser("admin", "12345");
        }

        binding.btnLogin.setOnClickListener(v -> {
            String user = binding.etUser.getText().toString();
            String pass = binding.etPass.getText().toString();

            if (prefManager.validateCredentials(user, pass)) {
                prefManager.setLoggedIn(true);
                Intent intent = new Intent(MainActivity.this, HomeActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(MainActivity.this, "Credenciales incorrectas", Toast.LENGTH_SHORT).show();
            }
        });

        binding.tvRegister.setText("¿No tienes cuenta? Registrate");
        String text = "¿No tienes cuenta? Registrate";
        android.text.SpannableString spannable = new android.text.SpannableString(text);
        int start = text.indexOf("Registrate");
        if (start >= 0) {
            spannable.setSpan(new android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor("#FF6A00")),
                    start, start + "Registrate".length(), android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannable.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                    start, start + "Registrate".length(), android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        binding.tvRegister.setText(spannable);

        binding.tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }
}