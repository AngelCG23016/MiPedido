package com.app.mipedido.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

@Database(
        entities = {
                Producto.class,
                Usuario.class,
                OperacionSync.class,
                PedidoLocal.class
        },
        version = 6,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ProductoDAO productoDao();

    public abstract UsuarioDAO usuarioDao();

    public abstract OperacionSyncDAO operacionSyncDao();

    public abstract PedidoDAO pedidoDao();
}
