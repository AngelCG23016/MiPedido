
package com.app.mipedido.api;
public class RegistroRequest {

    private final String usuario;
    private final String correo;
    private final String password;

    public RegistroRequest(
            String usuario,
            String correo,
            String password
    ) {
        this.usuario = usuario;
        this.correo = correo;
        this.password = password;
    }
}
