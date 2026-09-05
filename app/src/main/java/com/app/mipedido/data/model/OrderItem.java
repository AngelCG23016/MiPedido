package com.app.mipedido.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "order_item")
public class OrderItem {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long orderId;
    public long productId;
    public String nombre;
    public double precio;
    public int cantidad;
    public String talla;
    public String color;

    public OrderItem() {}
}