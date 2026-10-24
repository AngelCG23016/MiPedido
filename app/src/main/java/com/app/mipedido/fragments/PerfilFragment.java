package com.app.mipedido.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.app.mipedido.R;
import com.app.mipedido.activities.MainActivity;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.utils.PrefManager;

public class PerfilFragment extends Fragment {
    private PrefManager prefs;
    private UsuarioRepository repo;
    private TextView nombre, usuario, email, correo;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        View view = inflater.inflate(R.layout.fragment_perfil, parent, false);
        prefs = new PrefManager(requireContext());
        repo = new UsuarioRepository(requireContext());
        nombre = view.findViewById(R.id.tvPerfilNombre);
        usuario = view.findViewById(R.id.tvPerfilUsuario);
        email = view.findViewById(R.id.tvPerfilEmail);
        correo = view.findViewById(R.id.tvPerfilCorreo);
        view.findViewById(R.id.btnEditarPerfil).setOnClickListener(v -> editarPerfil());
        view.findViewById(R.id.btnLogout).setOnClickListener(v ->
            new AlertDialog.Builder(requireContext())
                .setTitle("Cerrar sesion")
                .setMessage("¿Deseas cerrar sesion?")
                .setPositiveButton("Sí", (d, w) -> {
                    prefs.logout();
                    Intent i = new Intent(requireContext(), MainActivity.class);
                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    requireActivity().finish();
                })
                .setNegativeButton("No", null)
                .show());
        cargar();
        return view;
    }

    private void cargar() {
        Usuario u = repo.porId(prefs.getCurrentUserId());
        if (u == null) return;
        nombre.setText(u.usuario);
        usuario.setText(u.usuario);
        email.setText(u.email);
        correo.setText(u.email);
    }

    private void editarPerfil() {
        Usuario actual = repo.porId(prefs.getCurrentUserId());
        if (actual == null) { aviso("No hay una sesion local valida"); return; }
        LinearLayout cont = new LinearLayout(requireContext());
        cont.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        cont.setPadding(pad, 0, pad, 0);
        EditText user = new EditText(requireContext());
        user.setHint("Nombre completo"); user.setSingleLine(true); user.setText(actual.usuario);
        EditText mail = new EditText(requireContext());
        mail.setHint("Correo electronico"); mail.setSingleLine(true);
        mail.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        mail.setText(actual.email);
        EditText pass = new EditText(requireContext());
        pass.setHint("Nueva contraseña");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText passConfirm = new EditText(requireContext());
        passConfirm.setHint("Confirmar nueva contraseña");
        passConfirm.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        cont.addView(user); cont.addView(mail); cont.addView(pass); cont.addView(passConfirm);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
            .setTitle("Perfil de Usuario").setView(cont)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {
                String n = user.getText().toString().trim();
                String e = mail.getText().toString().trim();
                String p = pass.getText().toString();
                String pc = passConfirm.getText().toString();
                if (n.isEmpty()) { user.setError("Ingrese el usuario"); return; }
                if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) { mail.setError("Correo inválido"); return; }
                if (p.isEmpty()) { pass.setError("Ingrese la nueva contraseña"); return; }
                if (p.length() < 7 || !p.matches("[A-Za-z0-9]+")) {
                    pass.setError("Mínimo 7 caracteres alfanuméricos"); return;
                }
                if (!p.equals(pc)) { passConfirm.setError("Las contraseñas no coinciden"); return; }
                Usuario otro = repo.buscar(n);
                if (otro != null && otro.id != actual.id) { user.setError("Usuario ya utilizado"); return; }
                Usuario mismoCorreo = repo.buscarPorCorreo(e);
                if (mismoCorreo != null && mismoCorreo.id != actual.id) {
                    mail.setError("Correo ya utilizado"); return;
                }
                new AlertDialog.Builder(requireContext())
                    .setTitle("Editar perfil")
                    .setMessage("¿Desea guardar los cambios realizados en su perfil?")
                    .setPositiveButton("Guardar", (confirmacion, which) -> {
                        if (!repo.actualizar(actual.id, n, e, p)) {
                            aviso("No se pudieron actualizar los datos"); return;
                        }
                        prefs.setCurrentUser(actual.id, n, e);
                        prefs.setLoggedIn(true);
                        cargar();
                        dialog.dismiss();
                        UsuarioCloudSync.solicitar(requireContext());
                        new AlertDialog.Builder(requireContext())
                            .setTitle("Actualización exitosa")
                            .setMessage("Perfil actualizado correctamente")
                            .setPositiveButton("Aceptar", null).show();
                    })
                    .setNegativeButton("Cancelar", null).show();
            }));
        dialog.show();
    }

    private void aviso(String texto) {
        if (isAdded()) Toast.makeText(requireContext(), texto, Toast.LENGTH_LONG).show();
    }
}
