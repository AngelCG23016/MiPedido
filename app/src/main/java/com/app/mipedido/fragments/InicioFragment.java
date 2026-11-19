package com.app.mipedido.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.utils.PrefManager;
import com.app.mipedido.database.ProductoRepository;

import android.content.Intent;
import com.app.mipedido.activities.MapaActivity;

public class InicioFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_inicio, container, false);

        PrefManager prefManager = new PrefManager(requireContext());
        TextView tvBienvenida = view.findViewById(R.id.tvBienvenida);
        TextView tvCountProductos = view.findViewById(R.id.tvCountProductos);
        String usuario = prefManager.getUsuario();
        if (!usuario.isEmpty()) {
            String etiqueta = prefManager.isAdmin() ? "administrador" : "cliente";
            tvBienvenida.setText("Hola, " + usuario + " (" + etiqueta + ")");
        } else {
            tvBienvenida.setText(getString(R.string.bienvenida_default));
        }

        View btnVerMapa = view.findViewById(R.id.btnVerMapa);

        btnVerMapa.setOnClickListener(v -> {
            Intent intent = new Intent(
                    requireContext(),
                    MapaActivity.class
            );

            startActivity(intent);
        });

        int count = new ProductoRepository(requireContext()).obtenerTodos().size();
        tvCountProductos.setText(String.valueOf(count));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        View v = getView();
        if (v != null) {
            TextView tvCount = v.findViewById(R.id.tvCountProductos);
            tvCount.setText(String.valueOf(new ProductoRepository(requireContext()).obtenerTodos().size()));
        }
    }
}