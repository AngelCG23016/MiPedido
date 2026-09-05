package com.app.mipedido;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.app.mipedido.viewmodel.LoginViewModel;

public class RegisterActivity extends AppCompatActivity {
    private LoginViewModel vm;
    private EditText etNombre;
    private EditText etEmail;
    private EditText etPass;
    private ProgressBar loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        vm = new ViewModelProvider(this).get(LoginViewModel.class);
        etNombre = findViewById(R.id.etNombre);
        etEmail = findViewById(R.id.etEmail);
        etPass = findViewById(R.id.etPassword);
        loading = findViewById(R.id.progressRegister);

        ((Button) findViewById(R.id.btnRegister)).setOnClickListener(v ->
                vm.register(etNombre.getText().toString(),
                        etEmail.getText().toString(),
                        etPass.getText().toString()));
        ((TextView) findViewById(R.id.linkLogin)).setOnClickListener(v -> finish());

        vm.loading.observe(this, b ->
                loading.setVisibility(Boolean.TRUE.equals(b) ? View.VISIBLE : View.GONE));
        vm.message.observe(this, m -> {
            if (m != null) {
                Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
            }
        });
        vm.logged.observe(this, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }
        });
    }
}