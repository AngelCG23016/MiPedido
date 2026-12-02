package com.app.mipedido.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface OperacionSyncDAO {
    @Insert long agregar(OperacionSync operacion);
    @Query("SELECT * FROM operaciones_sync ORDER BY id ASC") List<OperacionSync> pendientes();
    @Query("DELETE FROM operaciones_sync WHERE id = :id") void quitar(long id);
    @Query("SELECT COUNT(*) FROM operaciones_sync") int contar();
}
