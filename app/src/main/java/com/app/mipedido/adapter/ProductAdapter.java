package com.app.mipedido.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.data.model.Product;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.VH> {
    private final List<Product> items = new ArrayList<>();
    private final OnClick listener;

    public interface OnClick {
        void onClick(Product product);
    }

    public ProductAdapter(OnClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Product> list) {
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
                .inflate(R.layout.item_product, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Product p = items.get(position);
        holder.nombre.setText(p.nombre);
        holder.precio.setText(String.format(Locale.US, "S/ %.2f", p.precio));
        holder.stock.setText("Stock: " + p.stock);
        holder.itemView.setOnClickListener(v -> listener.onClick(p));
        Glide.with(holder.itemView).load(p.imagenUrl).into(holder.imagen);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView imagen;
        TextView nombre;
        TextView precio;
        TextView stock;

        VH(@NonNull View view) {
            super(view);
            imagen = view.findViewById(R.id.imgProducto);
            nombre = view.findViewById(R.id.tvProductoNombre);
            precio = view.findViewById(R.id.tvProductoPrecio);
            stock = view.findViewById(R.id.tvProductoStock);
        }
    }
}