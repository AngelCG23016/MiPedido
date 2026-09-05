package com.app.mipedido.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.app.mipedido.data.model.Product;

import java.util.List;

@Dao
public interface ProductDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Product> products);

    @Query("SELECT * FROM product WHERE deleted = 0 ORDER BY nombre")
    LiveData<List<Product>> getAll();

    @Query("SELECT * FROM product WHERE id = :id")
    LiveData<Product> getById(long id);

    @Query("DELETE FROM product")
    void clear();
}