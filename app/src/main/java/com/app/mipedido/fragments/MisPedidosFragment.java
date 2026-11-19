package com.app.mipedido.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.utils.OrderStore;

import java.util.List;
import java.util.Locale;

import com.app.mipedido.database.DatabaseProvider;
import com.app.mipedido.database.PedidoLocal;
import com.app.mipedido.utils.PrefManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

public class MisPedidosFragment extends Fragment {
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_mis_pedidos, container, false);
        RecyclerView rv = v.findViewById(R.id.rvPedidos);
        TextView vacio = v.findViewById(R.id.tvPedidosVacio);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        List<OrderStore.Order> data = cargarPedidos();
        boolean empty = data.isEmpty();
        vacio.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
        rv.setAdapter(new Adapter(data));
        return v;
    }

    static class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        List<OrderStore.Order> data;
        Adapter(List<OrderStore.Order> data) { this.data = data; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_pedido, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            OrderStore.Order o = data.get(pos);
            h.id.setText("Pedido #" + o.id);
            h.estado.setText(o.estado);
            h.fecha.setText(o.fecha);
            int cant = 0; for (OrderStore.OrderItem it : o.items) cant += it.cantidad;
            h.detalle.setText(cant + (cant == 1 ? " producto" : " productos"));
            h.total.setText(String.format(Locale.getDefault(), "Total: $%.2f", o.total));
        }
        @Override public int getItemCount() { return data.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView id, estado, fecha, detalle, total;
            VH(View v) { super(v); id = v.findViewById(R.id.tvPedidoId); estado = v.findViewById(R.id.tvPedidoEstado);
                fecha = v.findViewById(R.id.tvPedidoFecha); detalle = v.findViewById(R.id.tvPedidoDetalle);
                total = v.findViewById(R.id.tvPedidoTotal); }
        }
    }

    private List<OrderStore.Order> cargarPedidos() {

        List<OrderStore.Order> resultado = new ArrayList<>(
                new OrderStore(requireContext()).all()
        );

        PrefManager prefs = new PrefManager(requireContext());

        if (!prefs.isLoggedIn()
                || prefs.getCurrentUserId() <= 0) {
            return resultado;
        }

        List<PedidoLocal> nuevos =
                DatabaseProvider.get(requireContext())
                        .pedidoDao()
                        .obtenerPorUsuario(
                                prefs.getCurrentUserId()
                        );

        for (PedidoLocal pedido : nuevos) {

            OrderStore.Order orden = new OrderStore.Order();

            orden.id = pedido.id;
            orden.fecha = pedido.fecha;
            orden.estado = pedido.estado;
            orden.total = pedido.total;

            try {
                JSONArray items = new JSONArray(pedido.itemsJson);

                for (int i = 0; i < items.length(); i++) {

                    JSONObject json = items.getJSONObject(i);

                    OrderStore.OrderItem item =
                            new OrderStore.OrderItem();

                    item.nombre = json.optString("nombre");
                    item.cantidad = json.optInt("cantidad");
                    item.precio = json.optDouble("precio");

                    orden.items.add(item);
                }

            } catch (Exception e) {
                android.util.Log.e(
                        "MiPedido",
                        "Error al leer productos del pedido",
                        e
                );
            }

            resultado.add(0, orden);
        }

        return resultado;
    }

}
