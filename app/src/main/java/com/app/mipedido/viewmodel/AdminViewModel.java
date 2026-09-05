package com.app.mipedido.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.Category;
import com.app.mipedido.data.model.Order;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.repository.OrderRepository;
import com.app.mipedido.data.repository.ProductRepository;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminViewModel extends AndroidViewModel {
    private final ProductRepository productRepo;
    private final OrderRepository orderRepo;
    public final MutableLiveData<List<Product>> products = new MutableLiveData<>();
    public final MutableLiveData<List<Category>> categories = new MutableLiveData<>();
    public final LiveData<List<Order>> orders;
    public final MutableLiveData<String> message = new MutableLiveData<>();
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>();

    public AdminViewModel(@NonNull Application application) {
        super(application);
        productRepo = new ProductRepository(application);
        orderRepo = new OrderRepository(application);
        orders = orderRepo.allOrders();
    }

    public void loadProducts() {
        loading.setValue(true);
        productRepo.getProductsByFilter(null, null, null, new Callback<ApiResponse<List<Product>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Product>>> call, Response<ApiResponse<List<Product>>> response) {
                loading.setValue(false);
                ApiResponse<List<Product>> body = response.body();
                if (body != null && body.success && body.data != null) {
                    products.setValue(body.data);
                } else {
                    message.setValue(body != null ? body.message : "Error al cargar productos");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Product>>> call, Throwable t) {
                loading.setValue(false);
                message.setValue("Error de red");
            }
        });
    }

    public void saveProduct(Product product, boolean edit) {
        Callback<ApiResponse<Product>> callback = new Callback<ApiResponse<Product>>() {
            @Override
            public void onResponse(Call<ApiResponse<Product>> call, Response<ApiResponse<Product>> response) {
                ApiResponse<Product> body = response.body();
                if (body != null && body.success) {
                    message.setValue("Producto guardado");
                    loadProducts();
                } else {
                    message.setValue(body != null ? body.message : "Error al guardar");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Product>> call, Throwable t) {
                message.setValue("Error de red");
            }
        };
        if (edit) {
            productRepo.updateProduct(product, callback);
        } else {
            productRepo.createProduct(product, callback);
        }
    }

    public void deleteProduct(Product product) {
        productRepo.deleteProduct(product, new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                ApiResponse<Void> body = response.body();
                if (body != null && body.success) {
                    message.setValue("Producto eliminado");
                    loadProducts();
                } else {
                    message.setValue(body != null ? body.message : "Error al eliminar");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                message.setValue("Error de red");
            }
        });
    }

    public void loadCategories() {
        loading.setValue(true);
        productRepo.getCategories(new Callback<ApiResponse<List<Category>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Category>>> call, Response<ApiResponse<List<Category>>> response) {
                loading.setValue(false);
                ApiResponse<List<Category>> body = response.body();
                if (body != null && body.success && body.data != null) {
                    categories.setValue(body.data);
                } else {
                    message.setValue(body != null ? body.message : "Error al cargar categorías");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Category>>> call, Throwable t) {
                loading.setValue(false);
                message.setValue("Error de red");
            }
        });
    }

    public void saveCategory(Category category, boolean edit) {
        if (!edit) {
            productRepo.createCategory(category.nombre, callbackCategory());
        } else {
            productRepo.updateCategory(category, callbackCategory());
        }
    }

    private Callback<ApiResponse<Category>> callbackCategory() {
        return new Callback<ApiResponse<Category>>() {
            @Override
            public void onResponse(Call<ApiResponse<Category>> call, Response<ApiResponse<Category>> response) {
                ApiResponse<Category> body = response.body();
                if (body != null && body.success) {
                    message.setValue("Categoría guardada");
                    loadCategories();
                } else {
                    message.setValue(body != null ? body.message : "Error al guardar");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Category>> call, Throwable t) {
                message.setValue("Error de red");
            }
        };
    }

    public void deleteCategory(Category category) {
        productRepo.deleteCategory(category, new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                ApiResponse<Void> body = response.body();
                if (body != null && body.success) {
                    message.setValue("Categoría eliminada");
                    loadCategories();
                } else {
                    message.setValue(body != null ? body.message : "Error al eliminar");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                message.setValue("Error de red");
            }
        });
    }

    public void refreshOrders() {
        orderRepo.refresh();
    }

    public void updateOrderStatus(Order order, String estado) {
        orderRepo.updateStatus(order, estado, new Callback<ApiResponse<Order>>() {
            @Override
            public void onResponse(Call<ApiResponse<Order>> call, Response<ApiResponse<Order>> response) {
                ApiResponse<Order> body = response.body();
                message.setValue(body != null && body.success ? "Estado actualizado"
                        : (body != null ? body.message : "Error de red"));
            }

            @Override
            public void onFailure(Call<ApiResponse<Order>> call, Throwable t) {
                message.setValue("Error de red");
            }
        });
    }
}