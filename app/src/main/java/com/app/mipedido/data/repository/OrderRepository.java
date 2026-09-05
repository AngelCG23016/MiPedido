package com.app.mipedido.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.app.mipedido.data.local.AppDatabase;
import com.app.mipedido.data.local.OrderDao;
import com.app.mipedido.data.local.OrderItemDao;
import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.Order;
import com.app.mipedido.data.model.OrderRequest;
import com.app.mipedido.data.remote.ApiService;
import com.app.mipedido.data.remote.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderRepository {
    private final ApiService api;
    private final OrderDao orderDao;
    private final OrderItemDao orderItemDao;

    public OrderRepository(Context context) {
        api = RetrofitClient.create(context, ApiService.class);
        orderDao = AppDatabase.get(context).orderDao();
        orderItemDao = AppDatabase.get(context).orderItemDao();
    }

    public LiveData<List<Order>> myOrders(long userId) {
        return orderDao.getByUser(userId);
    }

    public LiveData<List<Order>> allOrders() {
        return orderDao.getAll();
    }

    // Refresca pedidos
    public void refresh() {
        api.getOrders().enqueue(new Callback<ApiResponse<List<Order>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Order>>> call, Response<ApiResponse<List<Order>>> response) {
                ApiResponse<List<Order>> body = response.body();
                if (body != null && body.success && body.data != null) {
                    new Thread(() -> {
                        orderDao.clear();
                        orderItemDao.clear();
                        orderDao.insertAll(body.data);
                    }).start();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Order>>> call, Throwable t) {
            }
        });
    }

    public void submit(OrderRequest request, Callback<ApiResponse<Order>> callback) {
        api.createOrder(request).enqueue(callback);
    }

    public void updateStatus(Order order, String estado, Callback<ApiResponse<Order>> callback) {
        api.updateOrderStatus(order.id, estado).enqueue(new Callback<ApiResponse<Order>>() {
            @Override
            public void onResponse(Call<ApiResponse<Order>> call, Response<ApiResponse<Order>> response) {
                ApiResponse<Order> body = response.body();
                if (body != null && body.success) {
                    new Thread(() -> {
                        order.estado = estado;
                        orderDao.insert(order);
                    }).start();
                }
                callback.onResponse(call, response);
            }

            @Override
            public void onFailure(Call<ApiResponse<Order>> call, Throwable t) {
                callback.onFailure(call, t);
            }
        });
    }
}