package com.app.mipedido.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "pedidos")
public class PedidoLocal {

    @PrimaryKey
    @NonNull
    public String id;

    public int usuarioId;
    public String fecha;
    public String estado;
    public double total;
    public String itemsJson;
    public String nombreCliente;
    public String emailCliente;

    @Ignore
    public PedidoLocal(
            @NonNull String id,
            int usuarioId,
            String fecha,
            String estado,
            double total,
            String itemsJson
    ) {
        this(
                id,
                usuarioId,
                fecha,
                estado,
                total,
                itemsJson,
                null,
                null
        );
    }

    public PedidoLocal(
            @NonNull String id,
            int usuarioId,
            String fecha,
            String estado,
            double total,
            String itemsJson,
            String nombreCliente,
            String emailCliente
    ) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.fecha = fecha;
        this.estado = estado;
        this.total = total;
        this.itemsJson = itemsJson;
        this.nombreCliente = nombreCliente;
        this.emailCliente = emailCliente;
    }
}
