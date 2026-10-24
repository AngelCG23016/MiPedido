package com.app.mipedido.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.app.mipedido.R;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.database.UsuarioCloudSync;

public class RegisterActivity extends AppCompatActivity {
    private EditText edtUsuario, edtEmail, edtPassword, edtConfirmar;
    private Button btnGuardar;
    private UsuarioRepository usuarios;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_register);
        edtUsuario = findViewById(R.id.edtUsuario);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmar = findViewById(R.id.edtConfirmar);
        btnGuardar = findViewById(R.id.btnGuardar);
        Button btnRegresar = findViewById(R.id.btnRegresar);
        usuarios = new UsuarioRepository(this);
        btnGuardar.setOnClickListener(v -> guardar());
        btnRegresar.setOnClickListener(v -> finish());
    }

    private void guardar() {
        String user = edtUsuario.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String pass = edtPassword.getText().toString();
        String confirm = edtConfirmar.getText().toString();
        if (user.isEmpty()) {
            edtUsuario.setError("Ingrese el usuario");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Correo inválido");
            return;
        }
        if (pass.length() < 7 || !pass.matches("[A-Za-z0-9]+")) {
            edtPassword.setError("Mínimo 7 caracteres alfanuméricos");
            return;
        }
        if (!pass.equals(confirm)) {
            edtConfirmar.setError("Las contraseñas no coinciden");
            return;
        }
        if (usuarios.buscar(user) != null) {
            edtUsuario.setError("Usuario ya registrado");
            return;
        }
        if (usuarios.buscarPorCorreo(email) != null) {
            edtEmail.setError("Correo ya registrado");
            return;
        }
        btnGuardar.setEnabled(false);
        long id = usuarios.registrar(user, email, pass);
        btnGuardar.setEnabled(true);
        if (id == -1) {
            Toast.makeText(this, "No se pudo registrar el usuario", Toast.LENGTH_LONG).show();
            return;
        }
        UsuarioCloudSync.solicitar(this);
        Toast.makeText(this, "Usuario registrado exitosamente", Toast.LENGTH_LONG).show();
        finish();
    }
}
