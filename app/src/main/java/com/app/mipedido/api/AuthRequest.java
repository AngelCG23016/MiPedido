package com.app.mipedido.api;

public class AuthRequest {

    private final String usuario;
    private final String password;

    public AuthRequest(String usuario, String password) {
        this.usuario = usuario;
        this.password = password;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getPassword() {
        return password;
    }
}
