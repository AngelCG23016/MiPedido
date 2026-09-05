package com.app.mipedido.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.app.mipedido.data.model.OrderItem;

import java.util.List;

@Dao
public interface OrderItemDao {

    @Insert
    void insertAll(List<OrderItem> items);

    @Query("SELECT * FROM order_item WHERE orderId = :orderId")
    List<OrderItem> getByOrder(long orderId);

    @Query("DELETE FROM order_item")
    void clear();
}