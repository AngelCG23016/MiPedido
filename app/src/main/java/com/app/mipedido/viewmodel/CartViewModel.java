package com.app.mipedido.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.CartItem;
import com.app.mipedido.data.model.Order;
import com.app.mipedido.data.model.OrderItem;
import com.app.mipedido.data.model.OrderRequest;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.repository.CartRepository;
import com.app.mipedido.data.repository.OrderRepository;
import com.app.mipedido.util.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CartViewModel extends AndroidViewModel {
    private final CartRepository cartRepo;
    private final OrderRepository orderRepo;
    public final LiveData<List<CartItem>> items;
    public final MediatorLiveData<Double> total = new MediatorLiveData<>();
    public final MutableLiveData<String> message = new MutableLiveData<>();
    public final MutableLiveData<Boolean> sending = new MutableLiveData<>();

    public CartViewModel(@NonNull Application application) {
        super(application);
        cartRepo = new CartRepository(application);
        orderRepo = new OrderRepository(application);
        items = cartRepo.getItems();
        total.addSource(items, list -> {
            double sum = 0;
            if (list != null) {
                for (CartItem item : list) {
                    sum += item.precio * item.cantidad;
                }
            }
            total.setValue(sum);
        });
    }

    public void addToCart(Product product, String talla, String color) {
        CartItem item = new CartItem();
        item.productId = product.id;
        item.nombre = product.nombre;
        item.precio = product.precio;
        item.talla = talla;
        item.color = color;
        item.cantidad = 1;
        item.imagenUrl = product.imagenUrl;
        cartRepo.add(item);
        message.setValue("Agregado al carrito");
    }

    public void changeQty(CartItem item, int delta) {
        cartRepo.changeQty(item, delta);
    }

    public void remove(CartItem item) {
        cartRepo.remove(item);
    }

    public void confirmOrder() {
        List<CartItem> list = items.getValue();
        if (list == null || list.isEmpty()) {
            message.setValue("Carrito vacío");
            return;
        }
        double sum = total.getValue() == null ? 0 : total.getValue();
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem c : list) {
            OrderItem o = new OrderItem();
            o.productId = c.productId;
            o.nombre = c.nombre;
            o.precio = c.precio;
            o.cantidad = c.cantidad;
            o.talla = c.talla;
            o.color = c.color;
            orderItems.add(o);
        }
        OrderRequest request = new OrderRequest(
                SessionManager.getInstance(getApplication()).getUserId(), orderItems, sum);
        sending.setValue(true);
        orderRepo.submit(request, new Callback<ApiResponse<Order>>() {
            @Override
            public void onResponse(Call<ApiResponse<Order>> call, Response<ApiResponse<Order>> response) {
                sending.setValue(false);
                ApiResponse<Order> body = response.body();
                if (body != null && body.success) {
                    cartRepo.clear();
                    message.setValue("Pedido confirmado");
                } else {
                    message.setValue(body != null ? body.message : "No se pudo confirmar");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Order>> call, Throwable t) {
                sending.setValue(false);
                message.setValue("Error de red");
            }
        });
    }
}