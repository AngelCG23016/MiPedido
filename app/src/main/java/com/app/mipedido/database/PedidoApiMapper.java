package com.app.mipedido.database;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class PedidoApiMapper {

    private PedidoApiMapper() {
    }

    public static PedidoLocal convertir(
            AppDatabase db,
            JsonObject pedido
    ) {

        JsonArray detalles = new JsonArray();

        for (JsonElement elemento :
                pedido.getAsJsonArray("items")) {

            JsonObject item =
                    elemento.getAsJsonObject().deepCopy();

            String idRemoto =
                    item.get("idRemoto").getAsString();

            Producto producto =
                    db.productoDao()
                            .obtenerPorIdRemoto(idRemoto);

            item.addProperty(
                    "productoId",
                    producto == null
                            ? 0
                            : producto.getId()
            );

            detalles.add(item);
        }

        return new PedidoLocal(
                pedido.get("id").getAsString(),
                pedido.get("usuarioId").getAsInt(),
                pedido.get("fecha").getAsString(),
                pedido.get("estado").getAsString(),
                pedido.get("total").getAsDouble(),
                detalles.toString()
        );
    }
}
