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
        json.addProperty("descripcion", producto.getDescripcion());
        json.addProperty("tallas", producto.getTallas());
        json.addProperty("colores", producto.getColores());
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
        if (datos.has("descripcion")) json.addProperty("descripcion", datos.optString("descripcion", ""));
        if (datos.has("tallas")) json.addProperty("tallas", datos.optString("tallas", ""));
        if (datos.has("colores")) json.addProperty("colores", datos.optString("colores", ""));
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
        producto.setDescripcion(json.has("descripcion") && !json.get("descripcion").isJsonNull()
                ? json.get("descripcion").getAsString() : "");
        producto.setTallas(json.has("tallas") && !json.get("tallas").isJsonNull()
                ? json.get("tallas").getAsString() : "S,M,L,XL");
        producto.setColores(json.has("colores") && !json.get("colores").isJsonNull()
                ? json.get("colores").getAsString() : "Negro,Blanco,Azul");

        return producto;
    }

}
