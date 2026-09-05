package com.app.mipedido.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.data.model.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
    private final List<Category> items = new ArrayList<>();
    private final OnActions actions;

    public interface OnActions {
        void onEdit(Category category);
        void onDelete(Category category);
    }

    public CategoryAdapter(OnActions actions) {
        this.actions = actions;
    }

    public void setItems(List<Category> list) {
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
                .inflate(R.layout.item_category, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Category category = items.get(position);
        holder.nombre.setText(category.nombre);
        holder.editar.setOnClickListener(v -> actions.onEdit(category));
        holder.eliminar.setOnClickListener(v -> actions.onDelete(category));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView nombre;
        Button editar;
        Button eliminar;

        VH(@NonNull View view) {
            super(view);
            nombre = view.findViewById(R.id.tvCategoriaNombre);
            editar = view.findViewById(R.id.btnEditarCategoria);
            eliminar = view.findViewById(R.id.btnEliminarCategoria);
        }
    }
}