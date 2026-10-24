package com.app.mipedido.fragments;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

import com.app.mipedido.R;

public class ProductoAdapterSimple extends RecyclerView.Adapter<ProductoAdapterSimple.ProductoViewHolder> {

    private final List<String> listaProductos;
    private final OnItemClickListener onItemClick;
    private final OnDeleteClickListener onDeleteClick;

    public interface OnItemClickListener {
        void onItemClick(String item);
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(String item);
    }

    public ProductoAdapterSimple(List<String> listaProductos, OnItemClickListener onItemClick, OnDeleteClickListener onDeleteClick) {
        this.listaProductos = listaProductos;
        this.onItemClick = onItemClick;
        this.onDeleteClick = onDeleteClick;
    }

    @NonNull
    @Override
    public ProductoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.fragment_productos, parent, false);
        return new ProductoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder holder, int position) {
    }

    @Override
    public int getItemCount() {
        return listaProductos.size();
    }

    public static class ProductoViewHolder extends RecyclerView.ViewHolder {
        public TextView tvNombre;
        public MaterialButton btnEliminar;

        public ProductoViewHolder(View itemView) {
            super(itemView);
        }
    }
}
