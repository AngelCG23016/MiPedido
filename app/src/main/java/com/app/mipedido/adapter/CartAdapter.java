package com.app.mipedido.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.data.model.CartItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {
    private final List<CartItem> items = new ArrayList<>();
    private final CartListener listener;

    public interface CartListener {
        void onMore(CartItem item);
        void onLess(CartItem item);
        void onRemove(CartItem item);
    }

    public CartAdapter(CartListener listener) {
        this.listener = listener;
    }

    public void setItems(List<CartItem> list) {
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
                .inflate(R.layout.item_cart, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CartItem item = items.get(position);
        holder.nombre.setText(item.nombre);
        holder.detalle.setText(String.format("Talla %s · %s", item.talla, item.color));
        holder.cantidad.setText(String.valueOf(item.cantidad));
        holder.subtotal.setText(String.format(Locale.US, "S/ %.2f", item.precio * item.cantidad));
        holder.mas.setOnClickListener(v -> listener.onMore(item));
        holder.menos.setOnClickListener(v -> listener.onLess(item));
        holder.eliminar.setOnClickListener(v -> listener.onRemove(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView nombre;
        TextView detalle;
        TextView cantidad;
        TextView subtotal;
        Button mas;
        Button menos;
        Button eliminar;

        VH(@NonNull View view) {
            super(view);
            nombre = view.findViewById(R.id.tvItemNombre);
            detalle = view.findViewById(R.id.tvItemDetalle);
            cantidad = view.findViewById(R.id.tvCantidad);
            subtotal = view.findViewById(R.id.tvItemSubtotal);
            mas = view.findViewById(R.id.btnMas);
            menos = view.findViewById(R.id.btnMenos);
            eliminar = view.findViewById(R.id.btnEliminar);
        }
    }
}