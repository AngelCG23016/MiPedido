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

    // Verificar conexión con Flask
    @GET("api/health")
    Call<JsonObject> verificarServidor();

    // Obtener todos los productos
    @GET("api/productos")
    Call<JsonObject> obtenerProductos();

    // Obtener un producto específico
    @GET("api/productos/{id}")
    Call<JsonObject> obtenerProducto(
            @Path("id") String id
    );

    // Registrar usuario con nombre, correo y contraseña
    @POST("api/auth/registro")
    Call<JsonObject> registrarUsuario(
            @Body RegistroRequest datos
    );

    // Iniciar sesión con correo y contraseña
    @POST("api/auth/login")
    Call<JsonObject> iniciarSesion(
            @Body LoginRequest datos
    );

    // Consultar perfil con token JWT
    @GET("api/auth/perfil")
    Call<JsonObject> obtenerPerfil(
            @Header("Authorization") String token
    );

    // Comprobar permisos de administrador
    @GET("api/admin/verificar")
    Call<JsonObject> verificarAdministrador(
            @Header("Authorization") String token
    );

    // Crear producto desde Flask
    @POST("api/productos")
    Call<JsonObject> crearProducto(
            @Header("Authorization") String token,
            @Header("Idempotency-Key") String claveIdempotencia,
            @Body JsonObject producto
    );

    // Actualizar producto desde Flask
    @PUT("api/productos/{id}")
    Call<JsonObject> actualizarProducto(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body JsonObject producto
    );

    // Eliminar producto desde Flask
    @DELETE("api/productos/{id}")
    Call<JsonObject> eliminarProducto(
            @Header("Authorization") String token,
            @Path("id") String id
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


    // Crear pedido
    @POST("api/pedidos")
    Call<JsonObject> crearPedido(
            @Header("Authorization") String token,
            @Body JsonObject datos
    );

    // Consultar pedidos
    @GET("api/pedidos")
    Call<JsonObject> obtenerPedidos(
            @Header("Authorization") String token
    );

    // Consultar un pedido
    @GET("api/pedidos/{id}")
    Call<JsonObject> obtenerPedido(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    // Cambiar estado del pedido
    @PUT("api/pedidos/{id}/estado")
    Call<JsonObject> actualizarEstadoPedido(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body JsonObject datos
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


}
