package com.app.mipedido.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.api.ApiClient;
import com.app.mipedido.api.ApiService;
import com.app.mipedido.api.ApiSession;
import com.app.mipedido.api.LoginRequest;
import com.app.mipedido.database.PedidoCloudSync;
import com.app.mipedido.databinding.ActivityMainBinding;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.utils.PrefManager;
import com.google.gson.JsonObject;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.app.mipedido.api.SesionSegura;
import com.app.mipedido.database.ProductoRepository;
import androidx.work.WorkManager;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MiPedidoLogin";

    private ActivityMainBinding binding;
    private PrefManager prefs;
    private UsuarioRepository usuarios;
    private ApiService apiService;

    private boolean procesandoLogin = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        binding = ActivityMainBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        prefs = new PrefManager(this);
        usuarios = new UsuarioRepository(this);

        apiService = ApiClient.getInstance()
                .create(ApiService.class);

        prefs.clearLegacyPassword();


// Recuperar el JWT guardado al iniciar la aplicacion.
        if (prefs.isLoggedIn() && !ApiSession.tieneToken()) {

            String tokenGuardado = SesionSegura.recuperar(this);

            if (tokenGuardado != null
                    && !tokenGuardado.isEmpty()) {

                ApiSession.guardarToken(tokenGuardado);

                Log.d(
                        TAG,
                        "Sesion anterior recuperada"
                );
            }
        }


        // Una sesión anterior de Room no es suficiente
        // para acreditar una sesión válida del servidor.
        if (prefs.isLoggedIn() && ApiSession.tieneToken()) {

            Usuario actual = usuarios.porId(
                    prefs.getCurrentUserId()
            );

            if (actual != null) {
                verificarSesionExistente(actual);
                return;
            }
        }

        prefs.setLoggedIn(false);
        ApiSession.cerrarSesion();

        configurarBotones();
    }

    private void configurarBotones() {

        binding.btnLogin.setOnClickListener(
                v -> ingresar()
        );

        binding.tvRegister.setOnClickListener(v ->
                startActivity(
                        new Intent(
                                this,
                                RegisterActivity.class
                        )
                )
        );
    }

    private void ingresar() {

        if (procesandoLogin) {
            return;
        }

        String correo = binding.etUser.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String clave = binding.etPass.getText()
                .toString();

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {

            binding.etUser.setError(
                    "Ingresa un correo válido"
            );

            return;
        }

        if (clave.isEmpty()) {

            binding.etPass.setError(
                    "Ingresa tu contraseña"
            );

            return;
        }

        procesandoLogin = true;
        binding.btnLogin.setEnabled(false);

        LoginRequest datos = new LoginRequest(
                correo,
                clave
        );

        apiService.iniciarSesion(datos).enqueue(
                new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            habilitarLogin();

                            if (response.code() == 401) {
                                mostrarMensaje(
                                        "Correo o contraseña incorrectos, o cuenta pendiente de migración"
                                );

                            } else if (response.code() == 403) {
                                mostrarMensaje(
                                        "Tu cuenta está desactivada"
                                );

                            } else {
                                mostrarMensaje(
                                        "Error al iniciar sesión. HTTP "
                                                + response.code()
                                );
                            }

                            return;
                        }

                        procesarRespuesta(
                                correo,
                                clave,
                                response.body()
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable t
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        habilitarLogin();

                        Log.e(
                                TAG,
                                "Error de conexión con Flask",
                                t
                        );

                        mostrarMensaje(
                                "No se pudo conectar con el servidor. Verifica Flask y ADB Reverse"
                        );
                    }
                }
        );
    }


    private void procesarRespuesta(
            String correo,
            String clave,
            JsonObject respuesta
    ) {

        try {

            if (!respuesta.has("token")
                    || !respuesta.has("rol")
                    || !respuesta.has("usuario")) {

                habilitarLogin();

                mostrarMensaje(
                        "Respuesta incompleta del servidor"
                );

                return;
            }

            String token = respuesta.get("token")
                    .getAsString();

            String rolServidor = respuesta.get("rol")
                    .getAsString();

            String usuarioServidor = respuesta.get("usuario")
                    .getAsString();

            if (token.trim().isEmpty()) {

                habilitarLogin();

                mostrarMensaje(
                        "El servidor no devolvió un token válido"
                );

                return;
            }

            verificarToken(
                    token,
                    correo,
                    clave,
                    usuarioServidor,
                    rolServidor
            );

        } catch (Exception e) {

            habilitarLogin();

            Log.e(
                    TAG,
                    "Error interpretando login",
                    e
            );

            mostrarMensaje(
                    "No se pudo procesar la respuesta de Flask"
            );
        }
    }



    private void verificarToken(
            String token,
            String correo,
            String clave,
            String usuarioServidor,
            String rolServidor
    ) {

        apiService.obtenerPerfil(
                "Bearer " + token
        ).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(
                    Call<JsonObject> call,
                    Response<JsonObject> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (!response.isSuccessful()
                        || response.body() == null) {

                    habilitarLogin();

                    mostrarMensaje(
                            "No se pudo verificar la sesión JWT"
                    );

                    return;
                }

                try {

                    JsonObject perfil = response.body();

                    String correoPerfil =
                            perfil.get("correo").getAsString();

                    String usuarioPerfil =
                            perfil.get("usuario").getAsString();

                    String rolPerfil =
                            perfil.get("rol").getAsString();

                    // Comprobar que el perfil verificado
                    // corresponde al login solicitado.
                    if (!correo.equalsIgnoreCase(correoPerfil)
                            || !usuarioServidor.equalsIgnoreCase(
                            usuarioPerfil
                    )
                            || !rolServidor.equalsIgnoreCase(
                            rolPerfil
                    )) {

                        habilitarLogin();

                        mostrarMensaje(
                                "La identidad del servidor no coincide"
                        );

                        return;
                    }

                    // Vincular solo despues de la
                    // autenticacion y verificacion JWT.
                    Usuario usuarioLocal =
                            usuarios.vincularCuentaVerificada(
                                    usuarioPerfil,
                                    correoPerfil,
                                    clave,
                                    rolPerfil
                            );

                    if (usuarioLocal == null) {
                        throw new IllegalStateException(
                                "No se pudo vincular la cuenta"
                        );
                    }

                    SesionSegura.guardar(
                            getApplicationContext(),
                            token
                    );

                    ApiSession.guardarToken(token);

                    prefs.setCurrentUser(
                            usuarioLocal.id,
                            usuarioLocal.usuario,
                            usuarioLocal.email,
                            rolPerfil
                    );

                    UsuarioCloudSync.solicitar(
                            getApplicationContext()
                    );

                    Log.d(
                            TAG,
                            "LOGIN API CORRECTO. Cuenta vinculada con Room"
                    );

                    abrirHome();

                } catch (Exception e) {

                    habilitarLogin();

                    Log.e(
                            TAG,
                            "Error vinculando cuenta con Room",
                            e
                    );

                    mostrarMensaje(
                            "Flask autenticó la cuenta, pero no fue "
                                    + "posible vincularla con Room. "
                                    + "Revisa Logcat."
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

                habilitarLogin();

                Log.e(
                        TAG,
                        "Error verificando JWT",
                        t
                );

                mostrarMensaje(
                        "No se pudo verificar la sesión"
                );
            }
        });
    }


    private void verificarSesionExistente(
            Usuario usuarioLocal
    ) {

        String autorizacion = ApiSession.obtenerAutorizacion();

        if (autorizacion == null) {
            prefs.setLoggedIn(false);
            configurarBotones();
            return;
        }

        apiService.obtenerPerfil(autorizacion).enqueue(
                new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (response.isSuccessful()
                                && response.body() != null) {

                            try {

                                JsonObject perfil = response.body();

                                String usuarioServidor = perfil
                                        .get("usuario").getAsString();

                                String correoServidor = perfil
                                        .get("correo").getAsString();

                                String rolServidor = perfil
                                        .get("rol").getAsString();

                                if (usuarioLocal.usuario.equalsIgnoreCase(
                                        usuarioServidor
                                ) && usuarioLocal.email.equalsIgnoreCase(
                                        correoServidor
                                ) && usuarioLocal.rol.equalsIgnoreCase(
                                        rolServidor
                                )) {

                                    prefs.setCurrentUser(
                                            usuarioLocal.id,
                                            usuarioLocal.usuario,
                                            usuarioLocal.email,
                                            rolServidor
                                    );

                                    abrirHome();
                                    return;
                                }

                            } catch (Exception e) {
                                Log.e(TAG, "Perfil inválido", e);
                            }
                        }

                        cerrarSesionLocal();
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable t
                    ) {
                        if (!isFinishing() && !isDestroyed()) {
                            cerrarSesionLocal();
                        }
                    }
                }
        );
    }

    private void cerrarSesionLocal() {

        SesionSegura.borrar(this);
        ApiSession.cerrarSesion();
        prefs.setLoggedIn(false);

        configurarBotones();
    }

    private void habilitarLogin() {

        procesandoLogin = false;
        binding.btnLogin.setEnabled(true);
    }

    private void mostrarMensaje(String mensaje) {

        Toast.makeText(
                this,
                mensaje,
                Toast.LENGTH_LONG
        ).show();
    }

    private void abrirHome() {

        WorkManager.getInstance(getApplicationContext())
                .cancelUniqueWork("sincronizacion_productos");

        ProductoRepository.solicitarSincronizacion(
                getApplicationContext()
        );

        PedidoCloudSync.solicitar(
                getApplicationContext()
        );

        startActivity(
                new Intent(this, HomeActivity.class)
        );

        finish();
    }
}
