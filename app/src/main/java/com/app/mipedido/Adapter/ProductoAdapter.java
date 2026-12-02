package com.app.mipedido.Adapter;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import com.app.mipedido.R;
import com.app.mipedido.activities.DetalleProductoActivity;
import com.app.mipedido.database.Producto;
import com.app.mipedido.databinding.ItemProductoBinding;

public class ProductoAdapter
        extends RecyclerView.Adapter<ProductoAdapter.ViewHolder> {

    private final Context context;
    private final ArrayList<Producto> lista;

    public ProductoAdapter(Context context,
                           ArrayList<Producto> lista) {

        this.context = context;
        this.lista = lista;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        ItemProductoBinding binding =
                ItemProductoBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position) {

        Producto producto = lista.get(position);

        holder.binding.tvNombre.setText(producto.getNombre());

        holder.binding.tvSku.setText(
                producto.getSku()
                        + " - "
                        + producto.getCategoria()
        );

        holder.binding.tvPrecio.setText(
                "$" + producto.getPrecio()
        );

        holder.binding.tvEstado.setText(
                producto.getEstado()
        );

        holder.binding.tvStock.setText(
                String.valueOf(
                        producto.getStock()
                )
        );

        switch (producto.getEstado()) {

            case "Disponible":

                holder.binding.tvEstado.setTextColor(
                        0xFF2E7D32
                );

                holder.binding.tvStock.setTextColor(
                        0xFF2E7D32
                );

                break;

            case "Bajo Stock":

                holder.binding.tvEstado.setTextColor(
                        0xFFF57C00
                );

                holder.binding.tvStock.setTextColor(
                        0xFFF57C00
                );

                break;

            case "Agotado":

                holder.binding.tvEstado.setTextColor(
                        0xFFC62828
                );

                holder.binding.tvStock.setTextColor(
                        0xFFC62828
                );

                break;
        }
        cargarImagen(holder.binding.imgProducto, producto.getImagen());

        holder.itemView.setOnClickListener(v -> {

            Intent intent =
                    new Intent(context,
                            DetalleProductoActivity.class);

            intent.putExtra("id", producto.getId());

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    private void cargarImagen(ImageView view, String valor) {
        try {
            if (valor != null && valor.startsWith("drawable:")) {
                int id = context.getResources().getIdentifier(
                        valor.substring("drawable:".length()), "drawable", context.getPackageName());
                if (id != 0) {
                    view.setImageResource(id);
                    return;
                }
            }
            if (valor != null && !valor.isEmpty()) view.setImageURI(Uri.parse(valor));
            else view.setImageResource(R.drawable.ic_inventory_24);
        } catch (Exception e) {
            view.setImageResource(R.drawable.ic_inventory_24);
        }
    }

    public static class ViewHolder
            extends RecyclerView.ViewHolder {

        ItemProductoBinding binding;

        public ViewHolder(
                ItemProductoBinding binding) {

            super(binding.getRoot());

            this.binding = binding;
        }
    }

}