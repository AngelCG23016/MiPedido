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

        if (datos.has("descripcion")
                && !datos.isNull("descripcion")) {

            json.addProperty(
                    "descripcion",
                    datos.getString("descripcion")
            );
        }

        if (datos.has("tallas")
                && !datos.isNull("tallas")) {

            json.addProperty(
                    "tallas",
                    datos.getString("tallas")
            );
        }

        if (datos.has("colores")
                && !datos.isNull("colores")) {

            json.addProperty(
                    "colores",
                    datos.getString("colores")
            );
        }

        return json;
    }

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
                obtenerTexto(json, "genero", "Unisex")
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

        producto.setImagen(
                obtenerTexto(json, "imagenUrl", "")
        );

        producto.setDescripcion(
                obtenerTexto(json, "descripcion", "")
        );

        producto.setTallas(
                obtenerTexto(json, "tallas", "S,M,L,XL")
        );

        producto.setColores(
                obtenerTexto(json, "colores", "Negro,Blanco,Azul")
        );

        return producto;
    }

    private static String obtenerTexto(
            JsonObject json,
            String campo,
            String valorPredeterminado
    ) {

        if (!json.has(campo)
                || json.get(campo).isJsonNull()) {

            return valorPredeterminado;
        }

        return json.get(campo).getAsString();
    }
}
