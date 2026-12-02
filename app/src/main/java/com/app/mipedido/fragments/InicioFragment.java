package com.app.mipedido.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import android.net.Uri;
import android.widget.ImageView;
import com.app.mipedido.activities.DetalleProductoActivity;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.activities.MapaActivity;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.utils.PrefManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;
import java.util.Locale;

public class InicioFragment extends Fragment {

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View view = inflater.inflate(
                R.layout.fragment_inicio,
                container,
                false
        );

        PrefManager prefManager = new PrefManager(requireContext());
        TextView tvBienvenida = view.findViewById(R.id.tvBienvenida);
        String usuario = prefManager.getUsuario();
        tvBienvenida.setText(usuario.isEmpty() ? "Hola," : "Hola, " + usuario);

        if (prefManager.isAdmin()) {
            view.findViewById(R.id.panelAdmin).setVisibility(View.VISIBLE);

            TextView tvPendientes = view.findViewById(R.id.tvAdminPendientes);
            tvPendientes.setText(String.valueOf(
                    new com.app.mipedido.database.PedidoRepository(requireContext())
                            .contarPendientesLocales()
            ));

            view.findViewById(R.id.btnAdminInventario).setOnClickListener(v -> {
                BottomNavigationView bottom =
                        requireActivity().findViewById(R.id.bottom_navigation);
                if (bottom != null) {
                    bottom.setSelectedItemId(R.id.nav_products);
                }
            });

            view.findViewById(R.id.btnAdminCategorias).setOnClickListener(v ->
                    startActivity(new Intent(
                            requireContext(),
                            com.app.mipedido.activities.CategoriasActivity.class
                    ))
            );
        }

        View.OnClickListener irAlMapa = v -> {
            Intent intent = new Intent(requireContext(), MapaActivity.class);
            startActivity(intent);
        };
        view.findViewById(R.id.btnVerMapa).setOnClickListener(irAlMapa);
        view.findViewById(R.id.btnVerUbicacion).setOnClickListener(irAlMapa);

        View.OnClickListener irACatalogo = v -> {
            BottomNavigationView bottom = requireActivity().findViewById(R.id.bottom_navigation);
            if (bottom != null) {
                bottom.setSelectedItemId(R.id.nav_products);
            }
        };
        view.findViewById(R.id.bannerPromo).setOnClickListener(irACatalogo);
        view.findViewById(R.id.tvVerTodoCategorias).setOnClickListener(irACatalogo);
        view.findViewById(R.id.tvVerTodoDestacados).setOnClickListener(irACatalogo);
        view.findViewById(R.id.categoriaCamisas).setOnClickListener(v -> abrirCategoria("Camisas"));
        view.findViewById(R.id.categoriaPantalones).setOnClickListener(v -> abrirCategoria("Pantalones"));
        view.findViewById(R.id.categoriaShorts).setOnClickListener(v -> abrirCategoria("Shorts"));
        view.findViewById(R.id.categoriaZapatos).setOnClickListener(v -> abrirCategoria("Zapatos"));
        view.findViewById(R.id.categoriaChalecos).setOnClickListener(v -> abrirCategoria("Chalecos"));



        return view;
    }

    private void abrirCategoria(String categoria) {
        BottomNavigationView bottom = requireActivity().findViewById(R.id.bottom_navigation);
        if (bottom == null) return;
        Bundle resultado = new Bundle();
        resultado.putString("categoria", categoria);
        getParentFragmentManager().setFragmentResult("categoria_inicio", resultado);
        bottom.setSelectedItemId(R.id.nav_products);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        ProductoRepository repository =
                new ProductoRepository(requireContext());

        repository.observarTodos().observe(
                getViewLifecycleOwner(),
                productos -> actualizarProductos(view, productos)
        );
    }

    private void actualizarProductos(View view, List<Producto> productos) {
        int cantidad = productos == null ? 0 : productos.size();
        ((TextView) view.findViewById(R.id.tvCountProductos))
                .setText(cantidad + (cantidad == 1 ? " producto" : " productos"));

        ((TextView) view.findViewById(R.id.tvAdminProductos))
                .setText(String.valueOf(cantidad));

        int bajoStock = 0;
        if (productos != null) {
            for (Producto producto : productos) {
                if (producto.getStock() > 0
                        && producto.getStock() <= producto.getStockMinimo()) {
                    bajoStock++;
                }
            }
        }
        ((TextView) view.findViewById(R.id.tvAdminBajoStock))
                .setText(String.valueOf(bajoStock));

        aplicarProducto(
                view,
                cantidad > 0 ? productos.get(0) : null,
                R.id.tvProducto1,
                R.id.tvPrecio1,
                R.id.tvStock1, R.id.destacado1, R.id.imgDestacado1
        );
        aplicarProducto(
                view,
                cantidad > 1 ? productos.get(1) : null,
                R.id.tvProducto2,
                R.id.tvPrecio2,
                R.id.tvStock2, R.id.destacado2, R.id.imgDestacado2
        );
    }

    private void aplicarProducto(
            View view,
            Producto producto,
            int idNombre,
            int idPrecio,
            int idStock, int idCard, int idImagen
    ) {
        View card = view.findViewById(idCard);
        card.setVisibility(producto == null ? View.GONE : View.VISIBLE);
        if (producto == null) { card.setOnClickListener(null); return; }
        ImageView imagen = view.findViewById(idImagen);
        imagen.setImageDrawable(null);
        try {
            if (producto.getImagen() != null && !producto.getImagen().isEmpty()) {
                imagen.setImageURI(Uri.parse(producto.getImagen()));
            }
        } catch (Exception ignored) { }
        if (imagen.getDrawable() == null) imagen.setImageResource(R.drawable.ic_inventory_24);
        card.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), DetalleProductoActivity.class);
            intent.putExtra("id", producto.getId());
            startActivity(intent);
        });

        ((TextView) view.findViewById(idNombre)).setText(producto.getNombre());
        ((TextView) view.findViewById(idPrecio))
                .setText(formatearPrecio(producto.getPrecio()));

        String estado = producto.getEstado();
        String etiqueta = "Disponible".equals(estado) ? "Disponible"
                : "Bajo Stock".equals(estado) ? "Pocas unidades" : "Agotado";
        ((TextView) view.findViewById(idStock)).setText(etiqueta);
    }

    private String formatearPrecio(double precio) {
        return String.format(Locale.ROOT, "$%.2f", precio);
    }
}
