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

import com.app.mipedido.util.SessionManager;
import com.app.mipedido.viewmodel.LoginViewModel;

public class LoginActivity extends AppCompatActivity {
    private LoginViewModel vm;
    private EditText etEmail;
    private EditText etPass;
    private ProgressBar loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = SessionManager.getInstance(this);
        if (session.isLoggedIn()) {
            goMain();
            return;
        }
        setContentView(R.layout.activity_login);

        vm = new ViewModelProvider(this).get(LoginViewModel.class);
        etEmail = findViewById(R.id.etEmail);
        etPass = findViewById(R.id.etPassword);
        loading = findViewById(R.id.progressLogin);

        ((Button) findViewById(R.id.btnLogin)).setOnClickListener(v ->
                vm.login(etEmail.getText().toString(), etPass.getText().toString()));
        ((TextView) findViewById(R.id.linkRegistrar)).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        vm.loading.observe(this, b ->
                loading.setVisibility(Boolean.TRUE.equals(b) ? View.VISIBLE : View.GONE));
        vm.message.observe(this, m -> {
            if (m != null) {
                Toast.makeText(this, m, Toast.LENGTH_SHORT).show();
            }
        });
        vm.logged.observe(this, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                goMain();
            }
        });
    }

    private void goMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}