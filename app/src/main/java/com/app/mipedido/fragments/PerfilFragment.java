package com.app.mipedido.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.activities.MainActivity;
import com.app.mipedido.utils.PrefManager;
import com.google.android.material.textfield.TextInputEditText;

public class PerfilFragment extends Fragment {

    private PrefManager prefManager;
    private TextView tvUsuario, tvEmail, tvPerfilNombre, tvPerfilCorreoHeader;
    private TextInputEditText etNuevoNombre, etNuevaPassword, etConfirmarNuevaPassword;
    private Button btnGuardarDatos, btnLogout;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_perfil, container, false);

        prefManager = new PrefManager(requireContext());

        tvUsuario = view.findViewById(R.id.tvPerfilUsuario);
        tvEmail = view.findViewById(R.id.tvPerfilCorreo);
        tvPerfilNombre = view.findViewById(R.id.tvPerfilNombre);
        tvPerfilCorreoHeader = view.findViewById(R.id.tvPerfilCorreoHeader);

        etNuevoNombre = view.findViewById(R.id.etNuevoNombre);
        etNuevaPassword = view.findViewById(R.id.etNuevaPassword);
        etConfirmarNuevaPassword = view.findViewById(R.id.etConfirmarNuevaPassword);

        btnGuardarDatos = view.findViewById(R.id.btnGuardarDatos);
        btnLogout = view.findViewById(R.id.btnLogout);

        cargarDatosUsuario();

        btnGuardarDatos.setOnClickListener(v -> guardarDatos());
        btnLogout.setOnClickListener(v -> mostrarDialogoLogout());

        return view;
    }

    private void cargarDatosUsuario() {
        String usuario = prefManager.getUsuario();
        String email = prefManager.getEmail();

        String u = usuario.isEmpty() ? "No disponible" : usuario;
        String e = email.isEmpty() ? "No disponible" : email;

        tvUsuario.setText(u);
        tvEmail.setText(e);
        tvPerfilNombre.setText(u);
        tvPerfilCorreoHeader.setText(e);

        etNuevoNombre.setText(usuario);
        etNuevaPassword.setText("");
        etConfirmarNuevaPassword.setText("");
    }

    private void guardarDatos() {
        String nuevoNombre = etNuevoNombre.getText().toString().trim();
        String nuevaPass = etNuevaPassword.getText().toString().trim();
        String confirmarPass = etConfirmarNuevaPassword.getText().toString().trim();

        if (nuevoNombre.length() < 3) {
            Toast.makeText(requireContext(), "El nombre de usuario debe tener mínimo 3 caracteres", Toast.LENGTH_SHORT).show();
            return;
        }

        // Si se desea cambiar la contraseña, se pide confirmación
        if (!nuevaPass.isEmpty() || !confirmarPass.isEmpty()) {
            if (nuevaPass.length() < 7) {
                Toast.makeText(requireContext(), "La contraseña debe tener un mínimo de 7 caracteres", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!nuevaPass.matches("[a-zA-Z0-9]+")) {
                Toast.makeText(requireContext(), "La contraseña debe ser alfanumérica", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!nuevaPass.matches(".*[a-zA-Z].*") || !nuevaPass.matches(".*[0-9].*")) {
                Toast.makeText(requireContext(), "La contraseña debe incluir al menos una letra y un número", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!nuevaPass.equals(confirmarPass)) {
                Toast.makeText(requireContext(), "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
                return;
            }
            // TODO: Este cambio será conectado por el compañero al ViewModel/Repositorio (Room + Firebase)
            prefManager.updatePassword(nuevaPass);
            Toast.makeText(requireContext(), "Contraseña actualizada", Toast.LENGTH_SHORT).show();
        }

        // TODO: Este cambio será conectado por el compañero al ViewModel/Repositorio (Room + Firebase)
        prefManager.updateUser(nuevoNombre);
        Toast.makeText(requireContext(), "Datos actualizados correctamente", Toast.LENGTH_SHORT).show();

        cargarDatosUsuario();
        etNuevaPassword.setText("");
        etConfirmarNuevaPassword.setText("");
    }

    private void mostrarDialogoLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Cerrar sesion")
                .setMessage("Estás seguro que deseas cerrar sesion")
                .setPositiveButton("Si", (dialog, which) -> cerrarSesion())
                .setNegativeButton("No", null)
                .show();
    }

    private void cerrarSesion() {
        prefManager.logout();
        Toast.makeText(requireContext(), "Sesion cerrada", Toast.LENGTH_SHORT).show();

        if (getActivity() != null) {

            Intent intent = new Intent(getActivity(), MainActivity.class);


            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);


            startActivity(intent);


            getActivity().finish();
        }
    }
}