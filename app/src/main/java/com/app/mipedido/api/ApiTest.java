package com.app.mipedido.api;

import android.util.Log;

import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ApiTest {

    private static final String TAG = "MiPedidoAPI";

    public static void probarConexion() {

        ApiService servicio = ApiClient.getInstance()
                .create(ApiService.class);

        servicio.verificarServidor().enqueue(
                new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {
                        if (response.isSuccessful()
                                && response.body() != null) {

                            Log.d(
                                    TAG,
                                    "API CONECTADA: "
                                            + response.body()
                            );

                            probarProductos(servicio);

                        } else {
                            Log.e(
                                    TAG,
                                    "ERROR HTTP: "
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
                                "ERROR DE CONEXION",
                                t
                        );
                    }
                }
        );
    }

    private static void probarProductos(
            ApiService servicio
    ) {

        servicio.obtenerProductos().enqueue(
                new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            Log.d(
                                    TAG,
                                    "PRODUCTOS RECIBIDOS: "
                                            + response.body()
                            );

                        } else {
                            Log.e(
                                    TAG,
                                    "ERROR PRODUCTOS HTTP: "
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
                                "ERROR CONSULTANDO PRODUCTOS",
                                t
                        );
                    }
                }
        );
    }
}
