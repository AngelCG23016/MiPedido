package com.app.mipedido.api;

import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.PUT;
import retrofit2.http.DELETE;
import retrofit2.http.HTTP;

import okhttp3.MultipartBody;
import retrofit2.http.Multipart;
import retrofit2.http.Part;

public interface ApiService {

    @GET("api/health")
    Call<JsonObject> verificarServidor();

    @POST("api/auth/registro")
    Call<JsonObject> registrarUsuario(
            @Body RegistroRequest datos
    );

    @POST("api/auth/login")
    Call<JsonObject> iniciarSesion(
            @Body LoginRequest datos
    );

    @GET("api/auth/perfil")
    Call<JsonObject> obtenerPerfil(
            @Header("Authorization") String token
    );

    @GET("api/admin/verificar")
    Call<JsonObject> verificarAdministrador(
            @Header("Authorization") String token
    );

    @PUT("api/auth/perfil")
    Call<JsonObject> actualizarPerfil(
            @Header("Authorization") String token,
            @Body JsonObject datos
    );

    @HTTP(
            method = "DELETE",
            path = "api/auth/cuenta",
            hasBody = true
    )
    Call<JsonObject> eliminarCuenta(
            @Header("Authorization") String token,
            @Body JsonObject datos
    );

    @GET("api/productos")
    Call<JsonObject> obtenerProductos();

    @GET("api/productos/{id}")
    Call<JsonObject> obtenerProducto(
            @Path("id") String id
    );

    @POST("api/productos")
    Call<JsonObject> crearProducto(
            @Header("Authorization") String token,
            @Header("Idempotency-Key") String claveIdempotencia,
            @Body JsonObject producto
    );

    @PUT("api/productos/{id}")
    Call<JsonObject> actualizarProducto(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body JsonObject producto
    );

    @DELETE("api/productos/{id}")
    Call<JsonObject> eliminarProducto(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    @GET("api/productos/{id}/stock")
    Call<JsonObject> consultarStock(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    @Multipart
    @POST("api/productos/{id}/imagen")
    Call<JsonObject> subirImagenProducto(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Part MultipartBody.Part imagen
    );

    @DELETE("api/productos/{id}/imagen")
    Call<JsonObject> eliminarImagenProducto(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    @POST("api/pedidos")
    Call<JsonObject> crearPedido(
            @Header("Authorization") String token,
            @Body JsonObject datos
    );

    @GET("api/pedidos")
    Call<JsonObject> obtenerPedidos(
            @Header("Authorization") String token
    );

    @GET("api/pedidos/{id}")
    Call<JsonObject> obtenerPedido(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    @PUT("api/pedidos/{id}/estado")
    Call<JsonObject> actualizarEstadoPedido(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body JsonObject datos
    );

    @PUT("api/pedidos/{id}/cancelar")
    Call<JsonObject> cancelarPedido(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body JsonObject datos
    );


    @GET("api/categorias")
    Call<JsonObject> obtenerCategorias();

    @POST("api/categorias")
    Call<JsonObject> crearCategoria(
            @Header("Authorization") String token,
            @Body JsonObject datos
    );

    @PUT("api/categorias/{id}")
    Call<JsonObject> actualizarCategoria(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body JsonObject datos
    );

    @DELETE("api/categorias/{id}")
    Call<JsonObject> eliminarCategoria(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    @DELETE("api/productos/operacion/{clave}")
    Call<JsonObject> eliminarProductoPorOperacion(
            @Header("Authorization") String token,
            @Path("clave") String clave
    );
}
