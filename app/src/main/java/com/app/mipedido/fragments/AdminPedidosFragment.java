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
import com.app.mipedido.database.PedidoEstadoCloudSync;
import com.app.mipedido.database.PedidoCloudSync;

public class AdminPedidosFragment extends Fragment {

    private AppDatabase db;
    private RecyclerView rv;
    private TextView tvVacio;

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

        if (!esAdministrador()) {
            tvVacio.setText("Acceso no autorizado");
            tvVacio.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
            return;
        }

        List<PedidoLocal> pedidos =
                db.pedidoDao().obtenerTodos();

        boolean vacio = pedidos.isEmpty();

        tvVacio.setVisibility(
                vacio ? View.VISIBLE : View.GONE
        );

        rv.setVisibility(
                vacio ? View.GONE : View.VISIBLE
        );

        rv.setAdapter(new PedidoAdapter(pedidos));
    }

    private void mostrarOpciones(PedidoLocal pedido) {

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
                siguiente = "En preparacion";
                break;

            case "En preparacion":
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

        int cambios = db.pedidoDao().cambiarEstado(
                pedido.id,
                pedido.estado,
                nuevoEstado
        );

        if (cambios == 1) {

            PedidoCloudSync.solicitar(requireContext());

            Toast.makeText(
                    requireContext(),
                    "Estado actualizado. Sincronización programada.",
                    Toast.LENGTH_LONG
            ).show();

        } else {

            Toast.makeText(
                    requireContext(),
                    "El pedido cambió. Actualizando lista.",
                    Toast.LENGTH_LONG
            ).show();
        }

        cargarPedidos();

        if (cambios == 1) {

            PedidoCloudSync.solicitar(requireContext());

            Toast.makeText(
                    requireContext(),
                    "Estado actualizado. Sincronización programada.",
                    Toast.LENGTH_LONG
            ).show();

        } else {

            Toast.makeText(
                    requireContext(),
                    "No se pudo actualizar el estado",
                    Toast.LENGTH_LONG
            ).show();
        }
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

            Usuario cliente = db.usuarioDao()
                    .porId(pedido.usuarioId);

            String nombreCliente = cliente == null
                    ? "Usuario #" + pedido.usuarioId
                    : cliente.usuario;

            h.id.setText("Pedido #" + pedido.id);
            h.fecha.setText(pedido.fecha);
            h.estado.setText(pedido.estado);

            int cantidad = 0;

            try {
                JSONArray items = new JSONArray(
                        pedido.itemsJson == null
                                ? "[]"
                                : pedido.itemsJson
                );

                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.getJSONObject(i);
                    cantidad += item.optInt("cantidad");
                }

            } catch (Exception e) {
                android.util.Log.e(
                        "MiPedido",
                        "No se pudo leer el detalle del pedido",
                        e
                );
            }

            h.detalle.setText(
                    "Cliente: " + nombreCliente +
                            "\nProductos: " + cantidad
            );

            h.total.setText(
                    String.format(
                            Locale.getDefault(),
                            "Total: $%.2f",
                            pedido.total
                    )
            );

            h.itemView.setOnClickListener(
                    v -> mostrarOpciones(pedido)
            );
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
}
