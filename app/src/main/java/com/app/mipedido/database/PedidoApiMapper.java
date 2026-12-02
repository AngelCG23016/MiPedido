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

        if (pedido.has("usuario")
                && pedido.get("usuario").isJsonObject()) {

            JsonObject usuario =
                    pedido.getAsJsonObject("usuario");

            nombreCliente = obtenerTexto(
                    usuario,
                    "nombre"
            );

            if (nombreCliente.isEmpty()) {
                nombreCliente = obtenerTexto(
                        usuario,
                        "usuario"
                );
            }

            emailCliente = obtenerTexto(
                    usuario,
                    "correo"
            );

            if (emailCliente.isEmpty()) {
                emailCliente = obtenerTexto(
                        usuario,
                        "email"
                );
            }
        }

        if (nombreCliente.isEmpty()) {

            nombreCliente = obtenerTexto(
                    pedido,
                    "nombreCliente"
            );
        }

        if (emailCliente.isEmpty()) {

            emailCliente = obtenerTexto(
                    pedido,
                    "correoCliente"
            );
        }

        if (emailCliente.isEmpty()) {

            emailCliente = obtenerTexto(
                    pedido,
                    "emailCliente"
            );
        }

        return new PedidoLocal(
                pedido.get("id").getAsString(),
                pedido.get("usuarioId").getAsInt(),
                pedido.get("fecha").getAsString(),
                pedido.get("estado").getAsString(),
                pedido.get("total").getAsDouble(),
                detalles.toString(),
                nombreCliente,
                emailCliente
        );
    }

    private static String obtenerTexto(
            JsonObject json,
            String campo
    ) {

        if (json == null
                || !json.has(campo)
                || json.get(campo).isJsonNull()
                || !json.get(campo).isJsonPrimitive()
                || !json.get(campo)
                .getAsJsonPrimitive().isString()) {

            return "";
        }

        return json.get(campo)
                .getAsString()
                .trim();
    }
}
