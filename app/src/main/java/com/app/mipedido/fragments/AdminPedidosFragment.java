package com.app.mipedido.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.database.AppDatabase;
import com.app.mipedido.database.DatabaseProvider;
import com.app.mipedido.database.PedidoLocal;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.utils.PrefManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Locale;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.app.mipedido.api.ApiSession;
import com.app.mipedido.database.PedidoRepository;

public class AdminPedidosFragment extends Fragment {

    private AppDatabase db;
    private RecyclerView rv;
    private TextView tvVacio;

    private boolean actualizando = false;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View v = inflater.inflate(
                R.layout.fragment_admin_pedidos,
                container,
                false
        );

        rv = v.findViewById(R.id.rvPedidosAdmin);
        tvVacio = v.findViewById(R.id.tvSinPedidosAdmin);

        db = DatabaseProvider.get(requireContext());

        rv.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (rv != null) cargarPedidos();
    }

    private boolean esAdministrador() {
        PrefManager prefs = new PrefManager(requireContext());

        if (!prefs.isLoggedIn()) return false;

        Usuario usuario = db.usuarioDao()
                .porId(prefs.getCurrentUserId());

        return usuario != null && usuario.esAdmin();
    }


    private void cargarPedidos() {

        rv.setAdapter(null);
        rv.setVisibility(View.GONE);

        if (!esAdministrador()) {

            tvVacio.setText("Acceso no autorizado");
            tvVacio.setVisibility(View.VISIBLE);

            return;
        }

        final Context contexto =
                requireContext().getApplicationContext();

        final String token =
                ApiSession.obtenerAutorizacion();

        tvVacio.setText("Cargando pedidos...");
        tvVacio.setVisibility(View.VISIBLE);

        new Thread(() -> {

            try {

                PedidoRepository repository =
                        new PedidoRepository(contexto);

                List<PedidoLocal> pedidos =
                        repository.consultarPedidosApi();

                new Handler(Looper.getMainLooper()).post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (token == null || !token.equals(
                            ApiSession.obtenerAutorizacion()
                    )) {
                        return;
                    }

                    boolean vacio = pedidos.isEmpty();

                    tvVacio.setText("No hay pedidos");

                    tvVacio.setVisibility(
                            vacio ? View.VISIBLE : View.GONE
                    );

                    rv.setVisibility(
                            vacio ? View.GONE : View.VISIBLE
                    );

                    rv.setAdapter(
                            new PedidoAdapter(pedidos)
                    );
                });

            } catch (Exception e) {

                new Handler(Looper.getMainLooper()).post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (token != null && !token.equals(
                            ApiSession.obtenerAutorizacion()
                    )) {
                        return;
                    }

                    tvVacio.setText(
                            "No se pudieron cargar los pedidos: "
                                    + e.getMessage()
                    );

                    tvVacio.setVisibility(View.VISIBLE);
                    rv.setVisibility(View.GONE);
                });
            }

        }).start();
    }


    private void mostrarOpciones(PedidoLocal pedido) {

        if (actualizando) {
            return;
        }

        if (!esAdministrador()) {
            Toast.makeText(
                    requireContext(),
                    "Acceso no autorizado",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String siguiente;


        switch (pedido.estado) {

            case "Pendiente":
                siguiente = "En preparación";
                break;

            case "En preparacion":
            case "En preparación":
                siguiente = "Enviado";
                break;

            case "Enviado":
                siguiente = "Entregado";
                break;

            default:
                new AlertDialog.Builder(requireContext())
                        .setTitle("Pedido finalizado")
                        .setMessage(
                                "Este pedido ya no tiene una transición disponible."
                        )
                        .setPositiveButton("Aceptar", null)
                        .show();
                return;
        }


        new AlertDialog.Builder(requireContext())
                .setTitle("Actualizar pedido")
                .setMessage(
                        "Pedido: " + pedido.id +
                                "\nEstado actual: " + pedido.estado +
                                "\nNuevo estado: " + siguiente
                )
                .setPositiveButton(
                        "Actualizar",
                        (dialog, which) -> cambiarEstado(
                                pedido,
                                siguiente
                        )
                )
                .setNegativeButton("Cancelar", null)
                .show();
    }




    private void cambiarEstado(
            PedidoLocal pedido,
            String nuevoEstado
    ) {

        if (!esAdministrador()) {

            Toast.makeText(
                    requireContext(),
                    "Acceso no autorizado",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (actualizando) {
            return;
        }

        final Context contexto =
                requireContext().getApplicationContext();

        final String token =
                ApiSession.obtenerAutorizacion();

        if (token == null) {

            Toast.makeText(
                    contexto,
                    "Debes iniciar sesión",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        actualizando = true;
        rv.setEnabled(false);

        new Thread(() -> {

            PedidoRepository repository =
                    new PedidoRepository(contexto);

            PedidoRepository.Resultado resultado =
                    repository.cambiarEstado(
                            pedido.id,
                            nuevoEstado
                    );

            new Handler(Looper.getMainLooper()).post(() -> {

                actualizando = false;

                if (!isAdded() || getView() == null) {
                    return;
                }

                rv.setEnabled(true);

                if (!token.equals(
                        ApiSession.obtenerAutorizacion()
                )) {
                    return;
                }

                if (resultado.correcto()) {

                    Toast.makeText(
                            requireContext(),
                            "Estado actualizado correctamente",
                            Toast.LENGTH_LONG
                    ).show();

                } else {

                    new AlertDialog.Builder(requireContext())
                            .setTitle("No se pudo actualizar")
                            .setMessage(resultado.error)
                            .setPositiveButton("Aceptar", null)
                            .show();
                }

                cargarPedidos();
            });

        }).start();
    }




    private class PedidoAdapter
            extends RecyclerView.Adapter<PedidoAdapter.VH> {

        private final List<PedidoLocal> data;

        PedidoAdapter(List<PedidoLocal> pedidos) {
            data = pedidos;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(
                @NonNull ViewGroup parent,
                int viewType
        ) {
            View view = LayoutInflater.from(
                    parent.getContext()
            ).inflate(
                    R.layout.item_pedido,
                    parent,
                    false
            );

            return new VH(view);
        }


        @Override
        public void onBindViewHolder(
                @NonNull VH h,
                int position
        ) {

            PedidoLocal pedido = data.get(position);

            String nombreCliente =
                    pedido.nombreCliente != null
                            && !pedido.nombreCliente.trim().isEmpty()

                            ? pedido.nombreCliente.trim()

                            : "Usuario #" + pedido.usuarioId;

            String emailCliente =
                    pedido.emailCliente == null

                            ? ""

                            : pedido.emailCliente.trim();

            h.id.setText("Pedido #" + pedido.id);

            h.fecha.setText(pedido.fecha);

            h.estado.setText(pedido.estado);

            String colorEstado;

            switch (pedido.estado == null ? "" : pedido.estado) {

                case "Cancelado":
                    colorEstado = "#D32F2F";
                    break;

                case "Pendiente":
                    colorEstado = "#E65100";
                    break;

                case "En preparacion":
                case "En preparación":
                    colorEstado = "#1565C0";
                    break;

                case "Enviado":
                    colorEstado = "#6A1B9A";
                    break;

                case "Entregado":
                    colorEstado = "#2E7D32";
                    break;

                default:
                    colorEstado = "#757575";
                    break;
            }

            h.estado.setTextColor(
                    android.graphics.Color.parseColor(
                            colorEstado
                    )
            );

            StringBuilder detalle = new StringBuilder();

            detalle.append("Cliente: ")
                    .append(nombreCliente);

            if (!emailCliente.isEmpty()) {

                detalle.append("\nCorreo: ")
                        .append(emailCliente);
            }

            int cantidadTotal = 0;

            StringBuilder productos = new StringBuilder();

            try {

                JSONArray items = new JSONArray(

                        pedido.itemsJson == null

                                ? "[]"

                                : pedido.itemsJson
                );

                for (int i = 0; i < items.length(); i++) {

                    JSONObject item = items.getJSONObject(i);

                    String nombre = item.isNull("nombre")
                            ? "Producto"
                            : item.optString("nombre", "Producto");

                    String talla = item.isNull("talla")
                            ? ""
                            : item.optString("talla", "");

                    String color = item.isNull("color")
                            ? ""
                            : item.optString("color", "");

                    double precio = item.optDouble(
                            "precio", 0d
                    );

                    int cantidad = item.optInt(
                            "cantidad", 0
                    );

                    cantidadTotal += cantidad;

                    productos.append("\n\n")
                            .append(nombre);

                    if (!talla.trim().isEmpty()) {

                        productos.append("\nTalla: ")
                                .append(talla);
                    }

                    if (!color.trim().isEmpty()) {

                        productos.append(" | Color: ")
                                .append(color);
                    }

                    productos.append("\nCantidad: ")
                            .append(cantidad);

                    productos.append("\nPrecio unitario: ")
                            .append(
                                    String.format(
                                            Locale.US,
                                            "$%.2f",
                                            precio
                                    )
                            );

                    productos.append("\nSubtotal: ")
                            .append(
                                    String.format(
                                            Locale.US,
                                            "$%.2f",
                                            precio * cantidad
                                    )
                            );
                }

                detalle.append("\nProductos: ")
                        .append(cantidadTotal);

                if (items.length() > 0) {

                    detalle.append("\n")
                            .append(productos);

                } else {

                    detalle.append("\nSin detalle disponible");
                }

            } catch (Exception e) {

                android.util.Log.e(

                        "MiPedido",

                        "No se pudo leer el detalle del pedido",

                        e
                );

                detalle.append(
                        "\nNo se pudo cargar el detalle"
                );
            }

            h.detalle.setText(
                    detalle.toString()
            );

            h.total.setText(

                    String.format(

                            Locale.US,

                            "Total: $%.2f",

                            pedido.total
                    )
            );

            boolean editable =

                    "Pendiente".equals(pedido.estado)

                            || "En preparación".equals(pedido.estado)

                            || "En preparacion".equals(pedido.estado)

                            || "Enviado".equals(pedido.estado);

            h.itemView.setOnClickListener(

                    editable

                            ? v -> mostrarOpciones(pedido)

                            : null
            );

            h.itemView.setClickable(editable);
        }


        @Override
        public int getItemCount() {
            return data.size();
        }

        class VH extends RecyclerView.ViewHolder {

            TextView id, fecha, estado, detalle, total;

            VH(View v) {
                super(v);

                id = v.findViewById(R.id.tvPedidoId);
                fecha = v.findViewById(R.id.tvPedidoFecha);
                estado = v.findViewById(R.id.tvPedidoEstado);
                detalle = v.findViewById(R.id.tvPedidoDetalle);
                total = v.findViewById(R.id.tvPedidoTotal);
            }
        }
    }

    @Override
    public void onDestroyView() {

        if (rv != null) {

            rv.setAdapter(null);
        }

        rv = null;
        tvVacio = null;

        super.onDestroyView();
    }
}
