package com.app.mipedido.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.utils.PrefManager;

public class RegisterActivity extends AppCompatActivity {

    EditText edtUsuario, edtEmail, edtPassword, edtConfirmar;
    Button btnGuardar, btnRegresar;
    PrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        edtUsuario = findViewById(R.id.edtUsuario);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmar = findViewById(R.id.edtConfirmar);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnRegresar = findViewById(R.id.btnRegresar);

        prefManager = new PrefManager(this);

        btnGuardar.setOnClickListener(v -> guardar());
        btnRegresar.setOnClickListener(v -> finish());
    }

    private void guardar() {
        String user = edtUsuario.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String pass = edtPassword.getText().toString().trim();
        String confirm = edtConfirmar.getText().toString().trim();

        if (user.length() < 3) {
            toast("Usuario mínimo 3 caracteres");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            toast("Correo electrónico inválido");
            return;
        }

        // Validación actualizada según indicaciones:
        // Mínimo 7 caracteres, alfanumérica y al menos una letra y un número
        if (pass.length() < 7) {
            toast("La contraseña debe tener un mínimo de 7 caracteres");
            return;
        }

        if (!pass.matches("[a-zA-Z0-9]+")) {
            toast("La contraseña debe ser alfanumérica");
            return;
        }

        if (!pass.matches(".*[a-zA-Z].*") || !pass.matches(".*[0-9].*")) {
            toast("La contraseña debe incluir al menos una letra y un número");
            return;
        }

        if (!pass.equals(confirm)) {
            toast("Las contraseñas no coinciden");
            return;
        }

        prefManager.saveUser(user, pass);
        prefManager.saveEmail(email);
        toast("Usuario registrado exitosamente");
        limpiar();
    }

    private void limpiar() {
        edtUsuario.setText("");
        edtEmail.setText("");
        edtPassword.setText("");
        edtConfirmar.setText("");
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}