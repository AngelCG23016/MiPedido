package com.app.mipedido.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "productos")
public class Producto {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String idRemoto;

    private String nombre;
    private String sku;
    private String categoria;
    private String genero;
    private double precio;
    private int stock;
    private int stockMinimo;
    private String imagen;
    private String descripcion;
    private String tallas;
    private String colores;

    public Producto() {
    }

    public Producto(
            int id,
            String nombre,
            String sku,
            String categoria,
            double precio,
            int stock,
            int stockMinimo,
            String imagen
    ) {
        this.id = id;
        this.nombre = nombre;
        this.sku = sku;
        this.categoria = categoria;
        this.precio = precio;
        this.stock = stock;
        this.stockMinimo = stockMinimo;
        this.imagen = imagen;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIdRemoto() {
        return idRemoto;
    }

    public void setIdRemoto(String idRemoto) {
        this.idRemoto = idRemoto;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getGenero() {
        return "Hombre".equals(genero)
                || "Mujer".equals(genero)
                ? genero
                : "Unisex";
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(int stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public String getDescripcion() {
        return descripcion == null
                ? ""
                : descripcion.trim();
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getTallas() {
        return tallas == null || tallas.trim().isEmpty()
                ? "S,M,L,XL"
                : tallas.trim();
    }

    public void setTallas(String tallas) {
        this.tallas = tallas;
    }

    public String getColores() {
        return colores == null || colores.trim().isEmpty()
                ? "Negro,Blanco,Azul"
                : colores.trim();
    }

    public void setColores(String colores) {
        this.colores = colores;
    }

    public String getEstado() {

        if (stock == 0) {
            return "Agotado";
        }

        if (stock <= stockMinimo) {
            return "Bajo Stock";
        }

        return "Disponible";
    }
}
