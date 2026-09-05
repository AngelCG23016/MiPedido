package com.app.mipedido.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.app.mipedido.LoginActivity;
import com.app.mipedido.R;
import com.app.mipedido.util.SessionManager;

public class ProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SessionManager session = SessionManager.getInstance(requireContext());

        ((TextView) view.findViewById(R.id.tvPerfilNombre)).setText(session.getName());
        ((TextView) view.findViewById(R.id.tvPerfilEmail)).setText(session.getEmail());
        ((TextView) view.findViewById(R.id.tvPerfilRol)).setText(session.getRole());

        Button cerrar = view.findViewById(R.id.btnCerrarSesion);
        cerrar.setOnClickListener(v -> {
            SessionManager.getInstance(requireContext()).clear();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            requireActivity().finish();
        });
    }
}