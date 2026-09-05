package com.app.mipedido.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.app.mipedido.data.model.CartItem;

import java.util.List;

@Dao
public interface CartItemDao {

    @Insert
    long insert(CartItem item);

    @Update
    void update(CartItem item);

    @Delete
    void delete(CartItem item);

    @Query("SELECT * FROM cart_item ORDER BY id")
    LiveData<List<CartItem>> getAll();

    @Query("SELECT * FROM cart_item WHERE productId = :productId AND talla = :talla AND color = :color LIMIT 1")
    CartItem find(long productId, String talla, String color);

    @Query("DELETE FROM cart_item")
    void clear();
}