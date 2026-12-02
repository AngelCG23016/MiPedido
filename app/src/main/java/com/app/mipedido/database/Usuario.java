package com.app.mipedido.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "usuarios", indices = {@Index(value = "usuario", unique = true)})
public class Usuario {
    public static final String ROL_ADMIN = "ADMIN";
    public static final String ROL_USER = "USER";

    @PrimaryKey(autoGenerate = true) public int id;
    @NonNull public String usuario = "";
    @NonNull public String email = "";
    @NonNull public String passwordHash = "";
    @NonNull public String salt = "";
    @NonNull public String rol = ROL_USER;

    public boolean esAdmin() {
        return ROL_ADMIN.equalsIgnoreCase(rol);
    }
}
