package com.app.mipedido.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "orders")
public class Order {
    @PrimaryKey
    public long id;
    public long userId;
    public String fecha;
    public double total;
    public String estado;

    public Order() {}
}