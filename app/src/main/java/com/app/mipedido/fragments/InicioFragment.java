package com.app.mipedido.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.utils.PrefManager;

public class InicioFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_inicio, container, false);

        PrefManager prefManager = new PrefManager(requireContext());
        TextView tvBienvenida = view.findViewById(R.id.tvBienvenida);
        TextView tvCountProductos = view.findViewById(R.id.tvCountProductos);
        String usuario = prefManager.getUsuario();
        if (!usuario.isEmpty()) {
            tvBienvenida.setText(getString(R.string.bienvenida_usuario, usuario));
        } else {
            tvBienvenida.setText(getString(R.string.bienvenida_default));
        }

        int count = prefManager.getProductCount();
        tvCountProductos.setText(String.valueOf(count));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        PrefManager prefManager = new PrefManager(requireContext());
        View v = getView();
        if (v != null) {
            TextView tvCount = v.findViewById(R.id.tvCountProductos);
            tvCount.setText(String.valueOf(prefManager.getProductCount()));
        }
    }
}