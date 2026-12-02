package com.app.mipedido.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PedidoDAO {

    @Insert
    void insertar(PedidoLocal pedido);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarDesdeApi(PedidoLocal pedido);

    @Query("SELECT * FROM pedidos " +
            "WHERE usuarioId = :usuarioId " +
            "ORDER BY fecha DESC")
    List<PedidoLocal> obtenerPorUsuario(int usuarioId);

    @Query("SELECT * FROM pedidos ORDER BY fecha DESC")
    List<PedidoLocal> obtenerTodos();

    @Query("SELECT * FROM pedidos WHERE id = :id LIMIT 1")
    PedidoLocal obtenerPorId(String id);

    @Query("DELETE FROM pedidos WHERE id = :id")
    void eliminarPorId(String id);

    @Query("UPDATE pedidos SET estado = :nuevoEstado " +
            "WHERE id = :pedidoId AND estado = :estadoActual")
    int cambiarEstado(
            String pedidoId,
            String estadoActual,
            String nuevoEstado
    );

    @Query("UPDATE pedidos SET estado = :estado " +
            "WHERE id = :pedidoId")
    void actualizarEstadoDesdeApi(
            String pedidoId,
            String estado
    );

    @Query("SELECT COUNT(*) FROM pedidos " +
            "WHERE estado = 'Pendiente'")
    int contarPendientes();

}
