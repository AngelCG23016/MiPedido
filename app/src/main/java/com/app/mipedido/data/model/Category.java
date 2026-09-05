package com.app.mipedido.data.model;

public class Category {
    public long id;
    public String nombre;
    public boolean deleted;

    public Category() {}

    public Category(String nombre) {
        this.nombre = nombre;
    }
}