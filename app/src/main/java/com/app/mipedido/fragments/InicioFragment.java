package com.app.mipedido.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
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

        SwitchCompat switchTema = view.findViewById(R.id.switchTemaInicio);
        switchTema.setChecked(prefManager.isDarkMode());
        switchTema.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (prefManager.isDarkMode() == isChecked) {
                return;
            }
            prefManager.setDarkMode(isChecked);
            PrefManager.aplicarTema(requireContext());
            requireActivity().recreate();
        });

        return view;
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

        aplicarProducto(
                view,
                cantidad > 0 ? productos.get(0) : null,
                R.id.tvProducto1,
                R.id.tvPrecio1,
                R.id.tvStock1
        );
        aplicarProducto(
                view,
                cantidad > 1 ? productos.get(1) : null,
                R.id.tvProducto2,
                R.id.tvPrecio2,
                R.id.tvStock2
        );
    }

    private void aplicarProducto(
            View view,
            Producto producto,
            int idNombre,
            int idPrecio,
            int idStock
    ) {
        if (producto == null) {
            return;
        }

        ((TextView) view.findViewById(idNombre)).setText(producto.getNombre());
        ((TextView) view.findViewById(idPrecio))
                .setText(formatearPrecio(producto.getPrecio()));

        String estado = producto.getEstado();
        String etiqueta = "Disponible".equals(estado) ? "Disponible"
                : "Bajo Stock".equals(estado) ? "Pocas unidades" : "Agotado";
        ((TextView) view.findViewById(idStock)).setText(etiqueta);
    }

    private String formatearPrecio(double precio) {
        return String.format(Locale.ROOT, "$%.2f", precio).replace('.', ',');
    }
}
