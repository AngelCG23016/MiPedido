
package com.app.mipedido.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface UsuarioDAO {

    @Insert
    long insertar(Usuario usuario);

    @Update
    int actualizar(Usuario usuario);

    @Query("SELECT * FROM usuarios WHERE usuario = :nombre LIMIT 1")
    Usuario porNombre(String nombre);

    @Query("SELECT * FROM usuarios WHERE LOWER(email) = LOWER(:correo) LIMIT 1")
    Usuario porCorreo(String correo);

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    Usuario porId(int id);

    @Query("SELECT * FROM usuarios")
    List<Usuario> todos();

    @Query("SELECT COUNT(*) FROM usuarios")
    int contar();

    @Query("SELECT * FROM usuarios WHERE UPPER(rol) = 'ADMIN' LIMIT 1")
    Usuario primerAdmin();

    @Query("DELETE FROM usuarios WHERE id = :id")
    int eliminarPorId(int id);
}
