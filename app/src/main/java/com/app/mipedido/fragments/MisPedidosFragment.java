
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

                List<PedidoLocal> pedidos =
                        repository.consultarPedidosApi();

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

    static class Adapter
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

            h.fecha.setText(pedido.fecha);

            int cantidad = 0;

            try {

                JSONArray items = new JSONArray(
                        pedido.itemsJson == null
                                ? "[]"
                                : pedido.itemsJson
                );

                for (int i = 0; i < items.length(); i++) {

                    JSONObject item =
                            items.getJSONObject(i);

                    cantidad += item.optInt("cantidad");
                }

            } catch (Exception e) {

                android.util.Log.e(
                        "MiPedidoPedidos",
                        "Error leyendo productos",
                        e
                );
            }

            h.detalle.setText(
                    cantidad +
                            (cantidad == 1
                                    ? " producto"
                                    : " productos")
            );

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

        static class VH
                extends RecyclerView.ViewHolder {

            TextView id;
            TextView estado;
            TextView fecha;
            TextView detalle;
            TextView total;

            VH(View v) {

                super(v);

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
