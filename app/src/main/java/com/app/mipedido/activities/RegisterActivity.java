package com.app.mipedido.activities;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.api.ApiClient;
import com.app.mipedido.api.ApiService;
import com.app.mipedido.api.RegistroRequest;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.database.UsuarioRepository;
import com.google.gson.JsonObject;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "MiPedidoRegistro";

    private EditText edtUsuario;
    private EditText edtEmail;
    private EditText edtPassword;
    private EditText edtConfirmar;
    private Button btnGuardar;

    private UsuarioRepository usuarios;
    private ApiService apiService;

    private boolean registrando = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        setContentView(R.layout.activity_register);

        edtUsuario = findViewById(R.id.edtUsuario);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmar = findViewById(R.id.edtConfirmar);
        btnGuardar = findViewById(R.id.btnGuardar);

        Button btnRegresar = findViewById(R.id.btnRegresar);

        usuarios = new UsuarioRepository(this);

        apiService = ApiClient.getInstance()
                .create(ApiService.class);

        btnGuardar.setOnClickListener(v -> guardar());

        btnRegresar.setOnClickListener(v -> {
            if (!registrando) {
                finish();
            } else {
                mostrarMensaje(
                        "Espera a que termine el registro"
                );
            }
        });
    }

    private void guardar() {

        if (registrando) {
            return;
        }

        String user = edtUsuario.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String email = edtEmail.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String pass = edtPassword.getText().toString();
        String confirm = edtConfirmar.getText().toString();

        // Validaciones de usuario
        if (!user.matches("[a-z0-9_.-]{3,40}")) {
            edtUsuario.setError(
                    "De 3 a 40 caracteres: letras, números, punto o guion"
            );
            return;
        }

        // Validaciones de correo
        if (email.length() > 254 ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            edtEmail.setError("Correo inválido");
            return;
        }

        // Se conserva la regla de contraseña de MiPedido
        if (pass.length() < 8 ||
                pass.length() > 128 ||
                !pass.matches("[a-zA-Z0-9]+")) {

            edtPassword.setError(
                    "Contraseña de 8 a 128 caracteres alfanuméricos"
            );
            return;
        }

        if (!pass.equals(confirm)) {
            edtConfirmar.setError(
                    "Las contraseñas no coinciden"
            );
            return;
        }

        // Evitar duplicados en Room antes de llamar a Flask
        if (usuarios.buscar(user) != null) {
            edtUsuario.setError("Usuario ya registrado");
            return;
        }

        if (usuarios.buscarPorCorreo(email) != null) {
            edtEmail.setError("Correo ya registrado");
            return;
        }

        registrarEnServidor(user, email, pass);
    }

    private void registrarEnServidor(
            String user,
            String email,
            String pass
    ) {

        registrando = true;
        btnGuardar.setEnabled(false);

        RegistroRequest datos = new RegistroRequest(
                user,
                email,
                pass
        );

        apiService.registrarUsuario(datos).enqueue(
                new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (response.code() == 201 &&
                                response.body() != null) {

                            Log.d(
                                    TAG,
                                    "Cuenta creada correctamente en Flask"
                            );

                            guardarEnRoom(user, email, pass);

                        } else {

                            habilitarFormulario();

                            if (response.code() == 409) {
                                mostrarMensaje(
                                        "El usuario o correo ya existe en el servidor"
                                );

                            } else if (response.code() == 400) {
                                mostrarMensaje(
                                        "Datos rechazados por Flask. Verifica el formulario"
                                );

                            } else {
                                mostrarMensaje(
                                        "No se pudo registrar. Código HTTP: "
                                                + response.code()
                                );
                            }

                            Log.e(
                                    TAG,
                                    "Registro rechazado. HTTP: "
                                            + response.code()
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable t
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        habilitarFormulario();

                        Log.e(
                                TAG,
                                "Error comunicándose con Flask",
                                t
                        );

                        mostrarMensaje(
                                "No se confirmó el registro. Verifica la conexión y consulta si la cuenta existe antes de reintentar"
                        );
                    }
                }
        );
    }

    private void guardarEnRoom(
            String user,
            String email,
            String pass
    ) {

        try {

            // Comprobar nuevamente antes de insertar
            if (usuarios.buscar(user) != null ||
                    usuarios.buscarPorCorreo(email) != null) {

                habilitarFormulario();

                mostrarMensaje(
                        "Cuenta creada en Flask, pero ya existe localmente. Se necesita vincularla"
                );

                return;
            }

            long id = usuarios.registrar(
                    user,
                    email,
                    pass,
                    Usuario.ROL_USER
            );

            if (id == -1) {

                habilitarFormulario();

                mostrarMensaje(
                        "Cuenta creada en Flask, pero no se pudo guardar en Room. No vuelvas a registrarla"
                );

                return;
            }

            // Mantener sincronización actual con Firestore
            UsuarioCloudSync.solicitar(
                    getApplicationContext()
            );

            Log.d(
                    TAG,
                    "Cuenta guardada en Room y sincronización solicitada"
            );

            mostrarMensaje(
                    "Cuenta de cliente registrada exitosamente"
            );

            finish();

        } catch (Exception e) {

            habilitarFormulario();

            Log.e(
                    TAG,
                    "Error guardando usuario local",
                    e
            );

            mostrarMensaje(
                    "Cuenta creada en Flask, pero ocurrió un error local. Se necesita vincular la cuenta"
            );
        }
    }

    private void habilitarFormulario() {
        registrando = false;
        btnGuardar.setEnabled(true);
    }

    private void mostrarMensaje(String mensaje) {
        Toast.makeText(
                this,
                mensaje,
                Toast.LENGTH_LONG
        ).show();
    }
}
