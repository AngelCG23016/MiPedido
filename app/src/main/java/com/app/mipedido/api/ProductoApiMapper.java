package com.app.mipedido.api;

import com.app.mipedido.database.Producto;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

public final class ProductoApiMapper {

    private ProductoApiMapper() {
    }

    public static JsonObject desdeProducto(Producto producto) {
        JsonObject json = new JsonObject();
        json.addProperty("nombre", producto.getNombre());
        json.addProperty("sku", producto.getSku());
        json.addProperty("categoria", producto.getCategoria());
        json.addProperty("genero", producto.getGenero());
        json.addProperty("precio", producto.getPrecio());
        json.addProperty("stock", producto.getStock());
        json.addProperty("stockMinimo", producto.getStockMinimo());
        return json;
    }

    public static JsonObject desdeOperacion(String datosJson)
            throws JSONException {
        JSONObject datos = new JSONObject(datosJson);
        JsonObject json = new JsonObject();
        json.addProperty("nombre", datos.getString("nombre"));
        json.addProperty("sku", datos.getString("sku"));
        json.addProperty("categoria", datos.getString("categoria"));
        if (datos.has("genero") && !datos.isNull("genero")) {
            json.addProperty("genero", datos.getString("genero"));
        }
        json.addProperty("precio", datos.getDouble("precio"));
        json.addProperty("stock", datos.getInt("stock"));
        json.addProperty("stockMinimo", datos.getInt("stockMinimo"));
        return json;
    }

    // API / BD

    public static Producto desdeApi(JsonObject json) {

        Producto producto = new Producto();

        producto.setIdRemoto(
                json.get("idDocumento").getAsString()
        );

        producto.setNombre(
                json.get("nombre").getAsString()
        );

        producto.setSku(
                json.get("sku").getAsString()
        );

        producto.setCategoria(
                json.get("categoria").getAsString()
        );

        producto.setGenero(
                json.has("genero")
                        && !json.get("genero").isJsonNull()
                        ? json.get("genero").getAsString()
                        : "Unisex"
        );

        producto.setPrecio(
                json.get("precio").getAsDouble()
        );

        producto.setStock(
                json.get("stock").getAsInt()
        );

        producto.setStockMinimo(
                json.get("stockMinimo").getAsInt()
        );

        String imagenUrl = "";

        if (json.has("imagenUrl")
                && !json.get("imagenUrl").isJsonNull()) {

            imagenUrl = json.get("imagenUrl").getAsString();
        }

        producto.setImagen(imagenUrl);

        return producto;
    }

}
