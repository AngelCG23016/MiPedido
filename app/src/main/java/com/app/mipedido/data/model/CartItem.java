package com.app.mipedido.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "cart_item")
public class CartItem {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long productId;
    public String nombre;
    public double precio;
    public String talla;
    public String color;
    public int cantidad;
    public String imagenUrl;

    public CartItem() {}
}