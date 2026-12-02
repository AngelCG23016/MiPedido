package com.app.mipedido.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "operaciones_sync")
public class OperacionSync {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public int productoId;
    public String tipo;
    public String datosJson;

    public OperacionSync(
            int productoId,
            String tipo,
            String datosJson
    ) {
        this.productoId = productoId;
        this.tipo = tipo;
        this.datosJson = datosJson;
    }
}
