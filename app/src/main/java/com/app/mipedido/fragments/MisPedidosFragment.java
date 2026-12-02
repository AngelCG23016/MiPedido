
package com.app.mipedido.fragments;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.api.ApiSession;
import com.app.mipedido.database.PedidoLocal;
import com.app.mipedido.database.PedidoRepository;
import com.app.mipedido.utils.PrefManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MisPedidosFragment extends Fragment {

    private RecyclerView rv;
    private TextView vacio;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View v = inflater.inflate(
                R.layout.fragment_mis_pedidos,
                container,
                false
        );

        rv = v.findViewById(R.id.rvPedidos);

        vacio = v.findViewById(
                R.id.tvPedidosVacio
        );

        rv.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        return v;
    }

    @Override
    public void onResume() {

        super.onResume();

        if (rv != null) {
            cargarPedidos();
        }
    }

    private void cargarPedidos() {

        rv.setAdapter(null);
        rv.setVisibility(View.GONE);

        PrefManager prefs =
                new PrefManager(requireContext());

        final int usuarioId =
                prefs.getCurrentUserId();

        final String token =
                ApiSession.obtenerAutorizacion();

        if (!prefs.isLoggedIn()
                || usuarioId <= 0
                || token == null) {

            vacio.setText("Debes iniciar sesión");
            vacio.setVisibility(View.VISIBLE);

            return;
        }

        final Context contexto =
                requireContext().getApplicationContext();

        vacio.setText("Cargando pedidos...");
        vacio.setVisibility(View.VISIBLE);

        new Thread(() -> {

            try {

                PedidoRepository repository =
                        new PedidoRepository(contexto);
                repository.enviarPendientes();
                List<PedidoLocal> pedidos = repository.obtenerPedidos();
                List<PedidoLocal> propios =
                        new ArrayList<>(pedidos);

                new Handler(Looper.getMainLooper()).post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (!token.equals(
                            ApiSession.obtenerAutorizacion()
                    )) {
                        return;
                    }

                    mostrarPedidos(propios);
                });

            } catch (Exception e) {

                new Handler(Looper.getMainLooper()).post(() -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (!token.equals(
                            ApiSession.obtenerAutorizacion()
                    )) {
                        return;
                    }

                    vacio.setText(
                            "No se pudieron cargar los pedidos: "
                                    + e.getMessage()
                    );

                    vacio.setVisibility(View.VISIBLE);

                    rv.setVisibility(View.GONE);
                });
            }

        }).start();
    }

    private void mostrarPedidos(
            List<PedidoLocal> pedidos
    ) {

        boolean empty = pedidos.isEmpty();

        vacio.setText("Todavía no tienes pedidos");

        vacio.setVisibility(
                empty ? View.VISIBLE : View.GONE
        );

        rv.setVisibility(
                empty ? View.GONE : View.VISIBLE
        );

        rv.setAdapter(new Adapter(pedidos));
    }

    private boolean cancelando = false;

    private void confirmarCancelacion(PedidoLocal pedido) {

        if (cancelando
                || !isAdded()
                || !"Pendiente".equals(pedido.estado)) {
            return;
        }

        final String token =
                ApiSession.obtenerAutorizacion();

        if (token == null) {
            return;
        }

        new androidx.appcompat.app.AlertDialog.Builder(
                requireContext()
        )
                .setTitle("Cancelar pedido")
                .setMessage(
                        "¿Deseas cancelar este pedido? "
                                + "Esta acción no se puede deshacer."
                )
                .setNegativeButton("Volver", null)
                .setPositiveButton(
                        "Sí, cancelar",
                        (dialog, which) -> {

                            if (cancelando
                                    || !token.equals(
                                    ApiSession.obtenerAutorizacion()
                            )) {
                                return;
                            }

                            cancelando = true;

                            final Context contexto =
                                    requireContext()
                                            .getApplicationContext();

                            final View vista = getView();

                            new Thread(() -> {

                                PedidoRepository.Resultado resultado =
                                        new PedidoRepository(contexto)
                                                .cancelarPedido(
                                                        pedido.id,
                                                        token
                                                );

                                new Handler(
                                        Looper.getMainLooper()
                                ).post(() -> {

                                    cancelando = false;

                                    if (!isAdded()
                                            || getView() == null
                                            || !token.equals(
                                            ApiSession
                                                    .obtenerAutorizacion()
                                    )) {
                                        return;
                                    }

                                    if (getView() == vista) {

                                        android.widget.Toast.makeText(
                                                requireContext(),
                                                resultado.correcto()
                                                        ? "Pedido cancelado correctamente"
                                                        : resultado.error,
                                                android.widget.Toast
                                                        .LENGTH_LONG
                                        ).show();
                                    }

                                    cargarPedidos();
                                });

                            }).start();
                        }
                )
                .show();
    }

    class Adapter
            extends RecyclerView.Adapter<Adapter.VH> {

        private final List<PedidoLocal> data;

        Adapter(List<PedidoLocal> data) {

            this.data = data;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(
                @NonNull ViewGroup p,
                int t
        ) {

            View v = LayoutInflater.from(
                    p.getContext()
            ).inflate(
                    R.layout.item_pedido,
                    p,
                    false
            );

            return new VH(v);
        }

        @Override
        public void onBindViewHolder(
                @NonNull VH h,
                int pos
        ) {

            PedidoLocal pedido = data.get(pos);

            h.id.setText(
                    "Pedido #" + pedido.id
            );

            h.estado.setText(pedido.estado);
            h.estado.setTextColor(
                    android.graphics.Color.parseColor(
                            "Cancelado".equals(pedido.estado)
                                    ? "#D32F2F"
                                    : "#2E7D32"
                    )
            );

            h.cancelar.setVisibility(
                    "Pendiente".equals(pedido.estado)
                            ? View.VISIBLE
                            : View.GONE
            );

            h.cancelar.setOnClickListener(
                    v -> confirmarCancelacion(pedido)
            );

            h.fecha.setText(pedido.fecha);

            StringBuilder detalle = new StringBuilder();
            int cantidad = 0;
            try {
                JSONArray items = new JSONArray(
                        pedido.itemsJson == null ? "[]" : pedido.itemsJson
                );
                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.getJSONObject(i);
                    cantidad += item.optInt("cantidad");
                    String nombre = item.optString("nombre", "Producto");
                    String talla = item.optString("talla", "");
                    String color = item.optString("color", "");
                    int cant = item.optInt("cantidad", 0);
                    detalle.append("• ").append(nombre);
                    if (!talla.isEmpty()) detalle.append(" T:").append(talla);
                    if (!color.isEmpty()) detalle.append(" C:").append(color);
                    detalle.append(" x").append(cant);
                    if (i < items.length() - 1) detalle.append("\n");
                }
            } catch (Exception e) {
                android.util.Log.e("MiPedidoPedidos", "Error leyendo productos", e);
            }
            if (cantidad == 0) {
                h.detalle.setText("Sin detalle disponible");
            } else {
                h.detalle.setText(detalle.toString());
            }

            h.total.setText(
                    String.format(
                            Locale.getDefault(),
                            "Total: $%.2f",
                            pedido.total
                    )
            );
        }

        @Override
        public int getItemCount() {

            return data.size();
        }

        class VH
                extends RecyclerView.ViewHolder {

            TextView id;
            TextView estado;
            TextView fecha;
            TextView detalle;
            TextView total;
            View cancelar;

            VH(View v) {

                super(v);

                cancelar = v.findViewById(
                        R.id.btnCancelarPedido
                );

                id = v.findViewById(
                        R.id.tvPedidoId
                );

                estado = v.findViewById(
                        R.id.tvPedidoEstado
                );

                fecha = v.findViewById(
                        R.id.tvPedidoFecha
                );

                detalle = v.findViewById(
                        R.id.tvPedidoDetalle
                );

                total = v.findViewById(
                        R.id.tvPedidoTotal
                );
            }
        }
    }
}
