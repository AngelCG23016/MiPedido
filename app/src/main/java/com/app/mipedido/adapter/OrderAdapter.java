package com.app.mipedido.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.data.model.Order;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.VH> {
    private final List<Order> items = new ArrayList<>();
    private final OnStatus onStatus;

    public interface OnStatus {
        void onStatus(Order order);
    }

    public OrderAdapter(OnStatus onStatus) {
        this.onStatus = onStatus;
    }

    public void setItems(List<Order> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Order order = items.get(position);
        holder.num.setText("Pedido #" + order.id);
        holder.fecha.setText(order.fecha);
        holder.total.setText(String.format(Locale.US, "S/ %.2f", order.total));
        holder.estado.setText(order.estado);
        if (onStatus != null) {
            holder.btnEstado.setVisibility(View.VISIBLE);
            holder.btnEstado.setOnClickListener(v -> onStatus.onStatus(order));
        } else {
            holder.btnEstado.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView num;
        TextView fecha;
        TextView total;
        TextView estado;
        Button btnEstado;

        VH(@NonNull View view) {
            super(view);
            num = view.findViewById(R.id.tvPedidoNum);
            fecha = view.findViewById(R.id.tvPedidoFecha);
            total = view.findViewById(R.id.tvPedidoTotal);
            estado = view.findViewById(R.id.tvPedidoEstado);
            btnEstado = view.findViewById(R.id.btnCambiarEstado);
        }
    }
}