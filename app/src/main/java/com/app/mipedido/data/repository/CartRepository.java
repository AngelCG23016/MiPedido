package com.app.mipedido.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.app.mipedido.data.local.AppDatabase;
import com.app.mipedido.data.local.CartItemDao;
import com.app.mipedido.data.model.CartItem;

import java.util.List;

public class CartRepository {
    private final CartItemDao cartItemDao;

    public CartRepository(Context context) {
        cartItemDao = AppDatabase.get(context).cartItemDao();
    }

    public LiveData<List<CartItem>> getItems() {
        return cartItemDao.getAll();
    }

    public void add(CartItem item) {
        new Thread(() -> {
            CartItem existing = cartItemDao.find(item.productId, item.talla, item.color);
            if (existing == null) {
                cartItemDao.insert(item);
            } else {
                existing.cantidad += item.cantidad;
                cartItemDao.update(existing);
            }
        }).start();
    }

    public void changeQty(CartItem item, int delta) {
        new Thread(() -> {
            item.cantidad += delta;
            if (item.cantidad <= 0) {
                cartItemDao.delete(item);
            } else {
                cartItemDao.update(item);
            }
        }).start();
    }

    public void remove(CartItem item) {
        new Thread(() -> cartItemDao.delete(item)).start();
    }

    public void clear() {
        new Thread(cartItemDao::clear).start();
    }
}