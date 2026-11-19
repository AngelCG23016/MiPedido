
package com.app.mipedido.database;

import android.content.Context;

import com.app.mipedido.utils.CartManager;
import com.app.mipedido.utils.PrefManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

public class PedidoRepository {

    private final AppDatabase db;
    private final Context context;
    private final PrefManager prefs;

    public static class Resultado {
        public final String id;
        public final String error;

        private Resultado(String id, String error) {
            this.id = id;
            this.error = error;
        }

        public boolean correcto() {
            return id != null;
        }
    }

    public PedidoRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = DatabaseProvider.get(this.context);
        this.prefs = new PrefManager(this.context);
    }

    public Resultado confirmar(List<CartManager.CartItem> items) {

        if (!prefs.isLoggedIn()
                || prefs.getCurrentUserId() <= 0) {
            return new Resultado(null, "Debes iniciar sesión");
        }

        if (items == null || items.isEmpty()) {
            return new Resultado(null, "El carrito está vacío");
        }

        final int usuarioId = prefs.getCurrentUserId();

        try {


            String pedidoId = db.runInTransaction(
                    (Callable<String>) () -> {

                        ProductoDAO productoDao = db.productoDao();

                        Map<Integer, Integer> cantidades =
                                new HashMap<>();

                        JSONArray detalles = new JSONArray();
                        double total = 0;


                        for (CartManager.CartItem item : items) {

                            if (item.cantidad <= 0) {
                                throw new IllegalStateException(
                                        "Cantidad inválida"
                                );
                            }

                            Producto producto =
                                    productoDao.obtenerPorId(item.productoId);

                            if (producto == null) {
                                throw new IllegalStateException(
                                        "Un producto ya no existe"
                                );
                            }

                            int acumulado = cantidades.getOrDefault(
                                    item.productoId, 0
                            );

                            long nuevoTotal =
                                    (long) acumulado + item.cantidad;

                            if (nuevoTotal > Integer.MAX_VALUE) {
                                throw new IllegalStateException(
                                        "Cantidad demasiado grande"
                                );
                            }

                            cantidades.put(
                                    item.productoId,
                                    (int) nuevoTotal
                            );

                            JSONObject detalle = new JSONObject();

                            detalle.put("productoId", producto.getId());
                            detalle.put("nombre", producto.getNombre());
                            detalle.put("precio", producto.getPrecio());
                            detalle.put("cantidad", item.cantidad);
                            detalle.put("talla",
                                    item.talla == null ? "" : item.talla);
                            detalle.put("color",
                                    item.color == null ? "" : item.color);

                            detalles.put(detalle);

                            total += producto.getPrecio() * item.cantidad;
                        }

                        if (!Double.isFinite(total) || total < 0) {
                            throw new IllegalStateException(
                                    "El total del pedido es inválido"
                            );
                        }

                        for (Map.Entry<Integer, Integer> entry
                                : cantidades.entrySet()) {

                            int productoId = entry.getKey();
                            int cantidad = entry.getValue();

                            int filas = productoDao.descontarStock(
                                    productoId,
                                    cantidad
                            );

                            if (filas != 1) {
                                throw new IllegalStateException(
                                        "Stock insuficiente para un producto"
                                );
                            }

                            Producto actualizado =
                                    productoDao.obtenerPorId(productoId);

                            JSONObject datos = new JSONObject();
                            datos.put("nombre", actualizado.getNombre());
                            datos.put("sku", actualizado.getSku());
                            datos.put("categoria", actualizado.getCategoria());
                            datos.put("precio", actualizado.getPrecio());
                            datos.put("stock", actualizado.getStock());
                            datos.put("stockMinimo",
                                    actualizado.getStockMinimo());
                            datos.put("imagenLocal",
                                    actualizado.getImagen() == null
                                            ? ""
                                            : actualizado.getImagen());

                            db.operacionSyncDao().agregar(
                                    new OperacionSync(
                                            productoId,
                                            "GUARDAR",
                                            datos.toString()
                                    )
                            );
                        }

                        String id = UUID.randomUUID().toString();

                        String fecha = new SimpleDateFormat(
                                "dd/MM/yyyy HH:mm",
                                Locale.getDefault()
                        ).format(new Date());

                        PedidoLocal pedido = new PedidoLocal(
                                id,
                                usuarioId,
                                fecha,
                                "Pendiente",
                                total,
                                detalles.toString()
                        );

                        db.pedidoDao().insertar(pedido);

                        return id;
                    });

            ProductoRepository.solicitarSincronizacion(context);
            PedidoCloudSync.solicitar(context);

            return new Resultado(pedidoId, null);

        } catch (Exception e) {
            String mensaje = e.getMessage();

            return new Resultado(
                    null,
                    mensaje == null
                            ? "No se pudo registrar el pedido"
                            : mensaje
            );
        }
    }
}
