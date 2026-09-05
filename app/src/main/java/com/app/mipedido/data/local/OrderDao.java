package com.app.mipedido.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.app.mipedido.data.model.Order;

import java.util.List;

@Dao
public interface OrderDao {

    @Insert
    void insert(Order order);

    @Insert
    void insertAll(List<Order> orders);

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY id DESC")
    LiveData<List<Order>> getByUser(long userId);

    @Query("SELECT * FROM orders ORDER BY id DESC")
    LiveData<List<Order>> getAll();

    @Query("DELETE FROM orders")
    void clear();
}