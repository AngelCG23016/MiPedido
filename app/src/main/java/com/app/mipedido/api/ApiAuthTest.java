package com.app.mipedido.api;

import android.util.Log;

import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class ApiAuthTest {

    private static final String TAG = "MiPedidoAuth";

    private ApiAuthTest() {
    }

    public static void probarLogin(
            String correo,
            String password
    ) {

        ApiService servicio = ApiClient.getInstance()
                .create(ApiService.class);

        LoginRequest datos = new LoginRequest(
                correo,
                password
        );

        servicio.iniciarSesion(datos).enqueue(
                new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Log.w(
                                    TAG,
                                    "Login Flask rechazado. HTTP "
                                            + response.code()
                            );
                            return;
                        }

                        JsonObject resultado = response.body();

                        if (!resultado.has("token")
                                || !resultado.has("rol")) {

                            Log.e(
                                    TAG,
                                    "Respuesta de login incompleta"
                            );
                            return;
                        }

                        String token = resultado
                                .get("token")
                                .getAsString();

                        String rol = resultado
                                .get("rol")
                                .getAsString();

                        Log.d(
                                TAG,
                                "LOGIN FLASK CORRECTO. Rol: " + rol
                        );

                        // Probar el JWT en un endpoint protegido.
                        probarPerfil(servicio, token);
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable t
                    ) {

                        Log.e(
                                TAG,
                                "No se pudo conectar con Flask",
                                t
                        );
                    }
                }
        );
    }

    private static void probarPerfil(
            ApiService servicio,
            String token
    ) {

        servicio.obtenerPerfil(
                "Bearer " + token
        ).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(
                    Call<JsonObject> call,
                    Response<JsonObject> response
            ) {

                if (response.isSuccessful()) {

                    Log.d(
                            TAG,
                            "PERFIL JWT VERIFICADO. HTTP "
                                    + response.code()
                    );

                } else {

                    Log.w(
                            TAG,
                            "Error verificando perfil. HTTP "
                                    + response.code()
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<JsonObject> call,
                    Throwable t
            ) {

                Log.e(
                        TAG,
                        "Error consultando perfil",
                        t
                );
            }
        });
    }
}
