package com.app.mipedido.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ProductoDAO {

    @Insert
    long insertar(Producto producto);

    @Update
    void actualizar(Producto producto);

    @Delete
    void eliminar(Producto producto);

    @Query("SELECT * FROM productos")
    List<Producto> obtenerTodos();

    @Query("SELECT * FROM productos")
    LiveData<List<Producto>> observarTodos();

    @Query("SELECT * FROM productos WHERE id = :id")
    Producto obtenerPorId(int id);

    @Query("SELECT * FROM productos " +
            "WHERE nombre LIKE '%' || :texto || '%' " +
            "OR sku LIKE '%' || :texto || '%' " +
            "OR categoria LIKE '%' || :texto || '%' " +
            "OR genero LIKE '%' || :texto || '%' " +
            "OR descripcion LIKE '%' || :texto || '%' " +
            "OR tallas LIKE '%' || :texto || '%' " +
            "OR colores LIKE '%' || :texto || '%'")
    List<Producto> buscar(String texto);

    @Query("UPDATE productos SET idRemoto = :idRemoto " +
            "WHERE id = :idLocal")
    int actualizarIdRemoto(int idLocal, String idRemoto);

    @Query("SELECT * FROM productos " +
            "WHERE idRemoto = :idRemoto LIMIT 1")
    Producto obtenerPorIdRemoto(String idRemoto);

    @Query("SELECT * FROM productos " +
            "WHERE categoria = :categoria")
    List<Producto> obtenerPorCategoria(String categoria);

    @Query("UPDATE productos SET stock = stock - :cantidad " +
            "WHERE id = :productoId " +
            "AND stock >= :cantidad " +
            "AND :cantidad > 0")
    int descontarStock(int productoId, int cantidad);

    @Query("UPDATE productos SET stock = :stock " +
            "WHERE idRemoto = :idRemoto")
    int actualizarStockDesdeApi(String idRemoto, int stock);

}
