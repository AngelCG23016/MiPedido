package com.app.mipedido.data.model;

public class RegisterRequest {
    public String nombre;
    public String email;
    public String password;

    public RegisterRequest() {}

    public RegisterRequest(String nombre, String email, String password) {
        this.nombre = nombre;
        this.email = email;
        this.password = password;
    }
}