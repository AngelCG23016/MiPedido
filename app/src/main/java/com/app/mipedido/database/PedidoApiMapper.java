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

        String nombreCliente = "";
        String emailCliente = "";
        if (pedido.has("usuario") && !pedido.get("usuario").isJsonNull()) {
            JsonObject usuario = pedido.getAsJsonObject("usuario");
            if (usuario.has("nombre") && !usuario.get("nombre").isJsonNull()) {
                nombreCliente = usuario.get("nombre").getAsString();
            } else if (usuario.has("usuario") && !usuario.get("usuario").isJsonNull()) {
                nombreCliente = usuario.get("usuario").getAsString();
            }
            if (usuario.has("correo") && !usuario.get("correo").isJsonNull()) {
                emailCliente = usuario.get("correo").getAsString();
            } else if (usuario.has("email") && !usuario.get("email").isJsonNull()) {
                emailCliente = usuario.get("email").getAsString();
            }
        }
        if (nombreCliente.isEmpty() && pedido.has("nombreCliente")
                && !pedido.get("nombreCliente").isJsonNull()) {
            nombreCliente = pedido.get("nombreCliente").getAsString();
        }
        if (emailCliente.isEmpty() && pedido.has("correoCliente")
                && !pedido.get("correoCliente").isJsonNull()) {
            emailCliente = pedido.get("correoCliente").getAsString();
        }

        return new PedidoLocal(
                pedido.get("id").getAsString(),
                pedido.has("usuarioId") && !pedido.get("usuarioId").isJsonNull()
                        ? pedido.get("usuarioId").getAsInt() : 0,
                pedido.get("fecha").getAsString(),
                pedido.get("estado").getAsString(),
                pedido.get("total").getAsDouble(),
                detalles.toString(),
                nombreCliente,
                emailCliente
        );
    }
}
