package com.app.mipedido.Adapter;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.activities.DetalleProductoActivity;
import com.app.mipedido.database.Producto;

import java.util.ArrayList;
import java.util.Locale;

public class ProductoCatalogoAdapter extends RecyclerView.Adapter<ProductoCatalogoAdapter.ViewHolder> {

    private final Context context;
    private final ArrayList<Producto> lista;

    public ProductoCatalogoAdapter(Context context, ArrayList<Producto> lista) {
        this.context = context;
        this.lista = lista;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_producto_catalogo, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Producto producto = lista.get(position);

        holder.tvNombre.setText(producto.getNombre());
        holder.tvPrecio.setText(formatearPrecio(producto.getPrecio()));
        aplicarEstado(holder.tvEstado, producto.getEstado());
        cargarImagen(holder.imgProducto, producto.getImagen());


        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetalleProductoActivity.class);
            intent.putExtra("id", producto.getId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    private void aplicarEstado(TextView view, String estado) {
        if ("Bajo Stock".equals(estado)) {
            view.setText("Pocas unidades");
            view.setTextColor(0xFF57B894);
        } else if ("Agotado".equals(estado)) {
            view.setText("Agotado");
            view.setTextColor(0xFFE5533C);
        } else {
            view.setText("Disponible");
            view.setTextColor(0xFF57B894);
        }
    }

    private String formatearPrecio(double precio) {
        return String.format(Locale.ROOT, "$%.2f", precio);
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
            if (valor != null && !valor.isEmpty()) {
                view.setImageDrawable(null);
                view.setImageURI(Uri.parse(valor));
                if (view.getDrawable() == null) view.setImageResource(R.drawable.ic_inventory_24);
            }
            else view.setImageResource(R.drawable.ic_inventory_24);
        } catch (Exception e) {
            view.setImageResource(R.drawable.ic_inventory_24);
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgProducto;
        final TextView tvNombre;
        final TextView tvPrecio;
        final TextView tvEstado;

        ViewHolder(View itemView) {
            super(itemView);
            imgProducto = itemView.findViewById(R.id.imgProducto);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvPrecio = itemView.findViewById(R.id.tvPrecio);
            tvEstado = itemView.findViewById(R.id.tvEstado);
        }
    }
}
