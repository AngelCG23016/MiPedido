package com.app.mipedido.database;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class PedidoSyncWorker extends Worker {

    public PedidoSyncWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params
    ) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        AppDatabase db = DatabaseProvider.get(
                getApplicationContext()
        );

        FirebaseFirestore firestore =
                FirebaseFirestore.getInstance();

        try {

            List<PedidoLocal> pedidos =
                    db.pedidoDao().obtenerTodos();

            for (PedidoLocal pedido : pedidos) {

                if (isStopped()) {
                    return Result.retry();
                }

                if (pedido.id == null || pedido.id.isEmpty()) {
                    Log.e("MiPedidoPedidos",
                            "Pedido sin identificador");
                    continue;
                }

                DocumentReference referencia =
                        firestore.collection("pedidos")
                                .document(pedido.id);

                Map<String, Object> datos =
                        convertirPedido(pedido);


                Tasks.await(
                        firestore.runTransaction(transaction -> {

                            DocumentSnapshot existente =
                                    transaction.get(referencia);

                            if (!existente.exists()) {

                                transaction.set(referencia, datos);

                            } else {

                                String estadoRemoto =
                                        existente.getString("estado");

                                int nivelRemoto = nivelEstado(estadoRemoto);
                                int nivelLocal = nivelEstado(pedido.estado);


                                if (nivelLocal < 0 || nivelRemoto < 0) {

                                    android.util.Log.e(
                                            "MiPedidoPedidos",
                                            "Estado no reconocido en pedido: " + pedido.id
                                                    + " | Estado local: [" + pedido.estado + "]"
                                                    + " | Estado remoto: [" + estadoRemoto + "]"
                                    );

                                    throw new IllegalStateException(
                                            "Estado de pedido no reconocido"
                                    );
                                }


                                if (nivelLocal > nivelRemoto) {

                                    transaction.update(
                                            referencia,
                                            "estado",
                                            pedido.estado
                                    );
                                }
                            }

                            return null;
                        }),
                        30,
                        TimeUnit.SECONDS
                );


                Log.d(
                        "MiPedidoPedidos",
                        "Pedido comprobado en Firestore: "
                                + pedido.id
                );
            }

            return Result.success();

        } catch (Exception e) {

            Log.e(
                    "MiPedidoPedidos",
                    "Error al sincronizar pedidos",
                    e
            );

            Throwable causa = e;

            while (causa.getCause() != null) {
                causa = causa.getCause();
            }

            if (causa instanceof FirebaseFirestoreException) {

                FirebaseFirestoreException error =
                        (FirebaseFirestoreException) causa;

                if (error.getCode()
                        == FirebaseFirestoreException.Code.PERMISSION_DENIED
                        || error.getCode()
                        == FirebaseFirestoreException.Code.UNAUTHENTICATED) {

                    return Result.failure();
                }
            }

            return Result.retry();
        }
    }



    private static int nivelEstado(String estado) {

        if (estado == null) {
            return -1;
        }

        String valor = estado.trim()
                .toLowerCase(java.util.Locale.ROOT);

        switch (valor) {

            case "pendiente":
                return 0;

            case "en preparación":
            case "en preparacion":
            case "preparando":
                return 1;

            case "enviado":
                return 2;

            case "entregado":
                return 3;

            default:
                return -1;
        }
    }



    private Map<String, Object> convertirPedido(
            PedidoLocal pedido
    ) throws Exception {

        Map<String, Object> datos = new HashMap<>();

        datos.put("id", pedido.id);
        datos.put("usuarioId", pedido.usuarioId);
        datos.put("fecha", pedido.fecha);
        datos.put("estado", pedido.estado);
        datos.put("total", pedido.total);

        List<Map<String, Object>> productos = new ArrayList<>();

        JSONArray items = new JSONArray(
                pedido.itemsJson == null
                        ? "[]"
                        : pedido.itemsJson
        );

        int cantidadItems = items.length();
        int totalProductos = 0;
        StringBuilder resumen = new StringBuilder();

        for (int i = 0; i < items.length(); i++) {

            JSONObject item = items.getJSONObject(i);

            Map<String, Object> producto = new HashMap<>();

            int productoId = item.optInt("productoId");
            String nombre = item.optString("nombre");
            double precio = item.optDouble("precio");
            int cantidad = item.optInt("cantidad");
            String talla = item.optString("talla");
            String color = item.optString("color");

            producto.put("productoId", productoId);
            producto.put("nombre", nombre);
            producto.put("precio", precio);
            producto.put("cantidad", cantidad);
            producto.put("talla", talla);
            producto.put("color", color);

            productos.add(producto);

            totalProductos += cantidad;

            if (resumen.length() > 0) {
                resumen.append(" | ");
            }

            resumen.append(nombre)
                    .append(" x")
                    .append(cantidad);

            if (!talla.isEmpty()) {
                resumen.append(", talla ").append(talla);
            }

            if (!color.isEmpty()) {
                resumen.append(", color ").append(color);
            }
        }

        datos.put("items", productos);
        datos.put("cantidadItems", cantidadItems);
        datos.put("totalProductos", totalProductos);
        datos.put("resumen", resumen.toString());

        return datos;
    }
}
