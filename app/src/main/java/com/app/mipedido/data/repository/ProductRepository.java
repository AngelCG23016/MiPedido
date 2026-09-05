package com.app.mipedido.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.app.mipedido.data.local.AppDatabase;
import com.app.mipedido.data.local.ProductDao;
import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.Category;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.remote.ApiService;
import com.app.mipedido.data.remote.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductRepository {
    private final ApiService api;
    private final ProductDao productDao;

    public ProductRepository(Context context) {
        api = RetrofitClient.create(context, ApiService.class);
        productDao = AppDatabase.get(context).productDao();
    }

    public LiveData<List<Product>> getProducts() {
        return productDao.getAll();
    }

    public LiveData<Product> getProduct(long id) {
        return productDao.getById(id);
    }

    // Guarda caché local
    public void refresh() {
        api.getProducts(null, null, null).enqueue(new Callback<ApiResponse<List<Product>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Product>>> call, Response<ApiResponse<List<Product>>> response) {
                ApiResponse<List<Product>> body = response.body();
                if (body != null && body.success && body.data != null) {
                    new Thread(() -> {
                        productDao.clear();
                        productDao.insertAll(body.data);
                    }).start();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Product>>> call, Throwable t) {
            }
        });
    }

    public void getProductsByFilter(String categoria, String talla, String color, Callback<ApiResponse<List<Product>>> callback) {
        api.getProducts(categoria, talla, color).enqueue(callback);
    }

    public void getCategories(Callback<ApiResponse<List<Category>>> callback) {
        api.getCategories().enqueue(callback);
    }

    public void createCategory(String nombre, Callback<ApiResponse<Category>> callback) {
        api.createCategory(new Category(nombre)).enqueue(callback);
    }

    public void updateCategory(Category category, Callback<ApiResponse<Category>> callback) {
        api.updateCategory(category.id, category).enqueue(callback);
    }

    public void deleteCategory(Category category, Callback<ApiResponse<Void>> callback) {
        api.deleteCategory(category.id).enqueue(callback);
    }

    public void createProduct(Product product, Callback<ApiResponse<Product>> callback) {
        api.createProduct(product).enqueue(callback);
    }

    public void updateProduct(Product product, Callback<ApiResponse<Product>> callback) {
        api.updateProduct(product.id, product).enqueue(callback);
    }

    public void deleteProduct(Product product, Callback<ApiResponse<Void>> callback) {
        api.deleteProduct(product.id).enqueue(callback);
    }
}