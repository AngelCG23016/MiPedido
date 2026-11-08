package com.app.mipedido.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.app.mipedido.databinding.ActivityMainBinding;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.utils.PrefManager;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private PrefManager prefs;
    private UsuarioRepository usuarios;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = new PrefManager(this);
        usuarios = new UsuarioRepository(this);
        usuarios.asegurarAdminInicial();

        String legacy = prefs.getLegacyPassword();
        if (!legacy.isEmpty() && !prefs.getUsuario().isEmpty()) {
            if (usuarios.buscar(prefs.getUsuario()) == null) {
                usuarios.registrar(prefs.getUsuario(), prefs.getEmail(), legacy, Usuario.ROL_ADMIN);
            }
            prefs.clearLegacyPassword();
        }
        if (prefs.isLoggedIn() && usuarios.porId(prefs.getCurrentUserId()) != null) {
            Usuario actual = usuarios.porId(prefs.getCurrentUserId());
            if (actual != null) {
                prefs.setCurrentUser(actual.id, actual.usuario, actual.email, actual.rol);
            }
            UsuarioCloudSync.solicitar(this);
            abrirHome();
            return;
        }
        prefs.setLoggedIn(false);
        binding.btnLogin.setOnClickListener(v -> ingresar());
        binding.tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void ingresar() {
        String correo = binding.etUser.getText().toString().trim();
        String clave = binding.etPass.getText().toString();
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            binding.etUser.setError("Ingresa un correo valido");
            return;
        }
        if (clave.isEmpty()) {
            binding.etPass.setError("Ingresa tu contraseña");
            return;
        }
        Usuario usuario = usuarios.autenticar(correo, clave);
        if (usuario == null) {
            Toast.makeText(this, "Correo o contraseña incorrectos", Toast.LENGTH_LONG).show();
            return;
        }
        prefs.setCurrentUser(usuario.id, usuario.usuario, usuario.email, usuario.rol);
        UsuarioCloudSync.solicitar(this);
        abrirHome();
    }

    private void abrirHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
