package com.app.mipedido.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.activities.MapaActivity;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.utils.PrefManager;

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

        PrefManager prefManager =
                new PrefManager(requireContext());

        TextView tvBienvenida =
                view.findViewById(R.id.tvBienvenida);

        String usuario = prefManager.getUsuario();

        if (!usuario.isEmpty()) {

            String etiqueta = prefManager.isAdmin()
                    ? "administrador"
                    : "cliente";

            tvBienvenida.setText(
                    "Hola, " + usuario
                            + " (" + etiqueta + ")"
            );

        } else {

            tvBienvenida.setText(
                    getString(R.string.bienvenida_default)
            );
        }

        View btnVerMapa =
                view.findViewById(R.id.btnVerMapa);

        btnVerMapa.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    MapaActivity.class
            );

            startActivity(intent);
        });

        return view;
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState
    ) {

        super.onViewCreated(view, savedInstanceState);

        TextView tvCountProductos =
                view.findViewById(R.id.tvCountProductos);

        ProductoRepository repository =
                new ProductoRepository(requireContext());

        repository.observarTodos().observe(
                getViewLifecycleOwner(),
                productos -> {

                    int cantidad = productos == null
                            ? 0
                            : productos.size();

                    tvCountProductos.setText(
                            String.valueOf(cantidad)
                    );
                }
        );
    }
}
