package com.app.mipedido.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "product")
public class Product {
    @PrimaryKey
    public long id;
    public String nombre;
    public String descripcion;
    public double precio;
    public long categoriaId;
    public String categoriaNombre;
    public String tallas;
    public String colores;
    public int stock;
    public String imagenUrl;
    public boolean deleted;

    public Product() {}

    @Ignore
    public Product(long id, String nombre, String descripcion, double precio,
                   long categoriaId, String categoriaNombre, String tallas,
                   String colores, int stock, String imagenUrl) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.categoriaId = categoriaId;
        this.categoriaNombre = categoriaNombre;
        this.tallas = tallas;
        this.colores = colores;
        this.stock = stock;
        this.imagenUrl = imagenUrl;
    }
}