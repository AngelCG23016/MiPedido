package com.app.mipedido.data.remote;

import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.AuthResponse;
import com.app.mipedido.data.model.Category;
import com.app.mipedido.data.model.LoginRequest;
import com.app.mipedido.data.model.Order;
import com.app.mipedido.data.model.OrderRequest;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.model.RegisterRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @POST("auth/register")
    Call<ApiResponse<AuthResponse>> register(@Body RegisterRequest body);

    @POST("auth/login")
    Call<ApiResponse<AuthResponse>> login(@Body LoginRequest body);

    @GET("categories")
    Call<ApiResponse<List<Category>>> getCategories();

    @POST("categories")
    Call<ApiResponse<Category>> createCategory(@Body Category category);

    @PUT("categories/{id}")
    Call<ApiResponse<Category>> updateCategory(@Path("id") long id, @Body Category category);

    @DELETE("categories/{id}")
    Call<ApiResponse<Void>> deleteCategory(@Path("id") long id);

    @GET("products")
    Call<ApiResponse<List<Product>>> getProducts(@Query("categoria") String categoria,
                                                 @Query("talla") String talla,
                                                 @Query("color") String color);

    @GET("products/{id}")
    Call<ApiResponse<Product>> getProduct(@Path("id") long id);

    @POST("products")
    Call<ApiResponse<Product>> createProduct(@Body Product product);

    @PUT("products/{id}")
    Call<ApiResponse<Product>> updateProduct(@Path("id") long id, @Body Product product);

    @DELETE("products/{id}")
    Call<ApiResponse<Void>> deleteProduct(@Path("id") long id);

    @POST("orders")
    Call<ApiResponse<Order>> createOrder(@Body OrderRequest body);

    @GET("orders")
    Call<ApiResponse<List<Order>>> getOrders();

    @PUT("orders/{id}/estado")
    Call<ApiResponse<Order>> updateOrderStatus(@Path("id") long id, @Query("estado") String estado);
}