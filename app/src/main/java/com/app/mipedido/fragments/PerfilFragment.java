package com.app.mipedido.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.activities.MainActivity;
import com.app.mipedido.api.ApiClient;
import com.app.mipedido.api.ApiService;
import com.app.mipedido.api.ApiSession;
import com.app.mipedido.database.Usuario;
import com.app.mipedido.database.UsuarioCloudSync;
import com.app.mipedido.database.UsuarioRepository;
import com.app.mipedido.utils.PrefManager;
import com.google.gson.JsonObject;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.app.mipedido.api.SesionSegura;

import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textfield.TextInputEditText;

public class PerfilFragment extends Fragment {

    private PrefManager prefs;
    private UsuarioRepository repo;
    private ApiService api;

    private TextView nombre, usuario, email, correo;
    private boolean guardando = false;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup parent,
            @Nullable Bundle state
    ) {
        View view = inflater.inflate(
                R.layout.fragment_perfil,
                parent,
                false
        );

        view.findViewById(R.id.btnEliminarCuenta)
                .setOnClickListener(v -> confirmarEliminarCuenta());

        prefs = new PrefManager(requireContext());
        repo = new UsuarioRepository(requireContext());

        api = ApiClient.getInstance()
                .create(ApiService.class);

        nombre = view.findViewById(R.id.tvPerfilNombre);
        usuario = view.findViewById(R.id.tvPerfilUsuario);
        email = view.findViewById(R.id.tvPerfilEmail);
        correo = view.findViewById(R.id.tvPerfilCorreo);

        view.findViewById(R.id.btnEditarPerfil)
                .setOnClickListener(v -> editarPerfil());

        androidx.appcompat.widget.SwitchCompat switchTema =
                view.findViewById(R.id.switchTemaPerfil);
        switchTema.setChecked(com.app.mipedido.utils.TemaCloud.oscuro(requireContext()));
        switchTema.setOnCheckedChangeListener((button, marcado) -> {
            if (guardando) {
                button.setChecked(com.app.mipedido.utils.TemaCloud.oscuro(requireContext()));
                return;
            }
            if (com.app.mipedido.utils.TemaCloud.oscuro(requireContext()) != marcado) {
                com.app.mipedido.utils.TemaCloud.cambiar(requireContext(), marcado);
            }
        });

        view.findViewById(R.id.btnLogout)
                .setOnClickListener(v ->
                        new AlertDialog.Builder(requireContext())
                                .setTitle("Cerrar sesión")
                                .setMessage("¿Deseas cerrar sesión?")
                                .setPositiveButton(
                                        "Sí",
                                        (d, w) -> cerrarSesion()
                                )
                                .setNegativeButton("No", null)
                                .show()
                );

        cargar();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        if (repo == null || prefs == null) return;

        Usuario u = repo.porId(
                prefs.getCurrentUserId()
        );

        if (u == null) return;

        nombre.setText(u.usuario);
        usuario.setText(u.usuario);
        email.setText(u.email);
        correo.setText(u.email);
    }

    private void editarPerfil() {

        if (guardando) return;

        Usuario actual = repo.porId(
                prefs.getCurrentUserId()
        );

        if (actual == null) {
            aviso("No se encontró la cuenta local");
            return;
        }

        String token = ApiSession.obtenerAutorizacion();

        if (token == null || token.isEmpty()) {
            aviso("Inicia sesión nuevamente");
            return;
        }

        LinearLayout cont = new LinearLayout(requireContext());
        cont.setOrientation(LinearLayout.VERTICAL);

        int pad = (int) (
                20 * getResources()
                        .getDisplayMetrics().density
        );

        cont.setPadding(pad, 0, pad, 0);

        EditText user = new EditText(requireContext());
        user.setHint("Usuario");
        user.setSingleLine(true);
        user.setText(actual.usuario);

        EditText mail = new EditText(requireContext());
        mail.setHint("Correo electrónico");
        mail.setSingleLine(true);
        mail.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );
        mail.setText(actual.email);

        EditText current = new EditText(requireContext());
        current.setHint("Contraseña actual");
        current.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        EditText pass = new EditText(requireContext());
        pass.setHint("Nueva contraseña (opcional)");
        pass.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        cont.addView(user);
        cont.addView(mail);
        cont.addView(current);
        cont.addView(pass);

        AlertDialog dialog = new AlertDialog.Builder(
                requireContext()
        )
                .setTitle("Editar perfil")
                .setView(cont)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialog.setOnShowListener(d -> {

            android.widget.Button guardar =
                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    );

            guardar.setOnClickListener(v -> {

                if (guardando) return;

                String n = user.getText().toString()
                        .trim().toLowerCase(Locale.ROOT);

                String e = mail.getText().toString()
                        .trim().toLowerCase(Locale.ROOT);

                String claveActual =
                        current.getText().toString();

                String nuevaClave =
                        pass.getText().toString();

                if (!n.matches("[a-z0-9_.-]{3,40}")) {
                    user.setError("Usuario inválido");
                    return;
                }

                if (!Patterns.EMAIL_ADDRESS
                        .matcher(e).matches()) {
                    mail.setError("Correo inválido");
                    return;
                }

                if (claveActual.isEmpty()) {
                    current.setError(
                            "Ingresa tu contraseña actual"
                    );
                    return;
                }

                if (!nuevaClave.isEmpty()
                        && (nuevaClave.length() < 8
                        || nuevaClave.length() > 128
                        || !nuevaClave.matches(
                        "[a-zA-Z0-9]+"
                ))) {
                    pass.setError(
                            "Usa de 8 a 128 caracteres alfanuméricos"
                    );
                    return;
                }

                JsonObject datos = new JsonObject();

                datos.addProperty("usuario", n);
                datos.addProperty("correo", e);
                datos.addProperty(
                        "passwordActual", claveActual
                );
                datos.addProperty(
                        "passwordNueva", nuevaClave
                );

                guardando = true;
                guardar.setEnabled(false);

                api.actualizarPerfil(token, datos).enqueue(
                        new Callback<JsonObject>() {

                            @Override
                            public void onResponse(
                                    Call<JsonObject> call,
                                    Response<JsonObject> response
                            ) {

                                if (!isAdded()) return;

                                guardando = false;
                                guardar.setEnabled(true);

                                if (!response.isSuccessful()) {

                                    if (response.code() == 401) {
                                        aviso(
                                                "Contraseña actual incorrecta o sesión inválida"
                                        );
                                    } else if (response.code() == 409) {
                                        aviso(
                                                "Usuario o correo ya registrado"
                                        );
                                    } else {
                                        aviso(
                                                "Error de Flask: HTTP "
                                                        + response.code()
                                        );
                                    }

                                    return;
                                }

                                boolean localOk = repo.actualizar(
                                        actual.id,
                                        n,
                                        e,
                                        nuevaClave
                                );

                                if (localOk) {

                                    prefs.setCurrentUser(
                                            actual.id,
                                            n,
                                            e,
                                            actual.rol
                                    );

                                    UsuarioCloudSync.solicitar(
                                            requireContext()
                                                    .getApplicationContext()
                                    );

                                    cargar();

                                    aviso(
                                            "Perfil actualizado. Inicia sesión con tus nuevas credenciales"
                                    );

                                } else {

                                    Log.e(
                                            "MiPedidoPerfil",
                                            "Flask actualizado, pero Room no pudo actualizarse"
                                    );

                                    aviso(
                                            "Servidor actualizado. Hay un conflicto local; vuelve a iniciar sesión"
                                    );
                                }

                                dialog.dismiss();
                                cerrarSesion();
                            }

                            @Override
                            public void onFailure(
                                    Call<JsonObject> call,
                                    Throwable t
                            ) {

                                if (!isAdded()) return;

                                guardando = false;
                                guardar.setEnabled(true);

                                Log.e(
                                        "MiPedidoPerfil",
                                        "Error actualizando perfil",
                                        t
                                );

                                aviso(
                                        "No se confirmó el cambio. Comprueba la cuenta en Flask antes de reintentar"
                                );
                            }
                        }
                );
            });
        });

        dialog.show();
    }

    private void cerrarSesion() {

        SesionSegura.borrar(requireContext());
        ApiSession.cerrarSesion();
        prefs.setLoggedIn(false);

        Intent i = new Intent(
                requireContext(),
                MainActivity.class
        );

        i.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(i);
        requireActivity().finish();
    }

    private void aviso(String mensaje) {
        if (!isAdded()) return;

        Toast.makeText(
                requireContext(),
                mensaje,
                Toast.LENGTH_LONG
        ).show();
    }


    private void confirmarEliminarCuenta() {

        if (guardando) return;

        String token = ApiSession.obtenerAutorizacion();

        if (token == null || token.isEmpty()) {

            aviso("Inicia sesión nuevamente");

            return;
        }

        LinearLayout contenedor =
                new LinearLayout(requireContext());

        contenedor.setOrientation(LinearLayout.VERTICAL);

        int margen = Math.round(
                24 * getResources().getDisplayMetrics().density
        );

        int margenVertical = Math.round(
                16 * getResources().getDisplayMetrics().density
        );

        contenedor.setPadding(
                margen,
                margenVertical,
                margen,
                margenVertical
        );

        TextInputLayout campoPassword =
                new TextInputLayout(requireContext());

        campoPassword.setLayoutParams(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        campoPassword.setHint("Contraseña actual");

        campoPassword.setBoxBackgroundMode(
                TextInputLayout.BOX_BACKGROUND_OUTLINE
        );

        campoPassword.setEndIconMode(
                TextInputLayout.END_ICON_PASSWORD_TOGGLE
        );

        TextInputEditText password =
                new TextInputEditText(campoPassword.getContext());

        password.setLayoutParams(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        password.setSingleLine(true);

        password.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        password.setSaveEnabled(false);

        campoPassword.addView(password);

        contenedor.addView(campoPassword);

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle("Eliminar cuenta")
                        .setMessage(
                                "Esta acción es permanente. "
                                        + "Ingresa tu contraseña actual "
                                        + "para confirmar la eliminación "
                                        + "de tu cuenta."
                        )
                        .setView(contenedor)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Eliminar", null)
                        .create();

        dialog.setOnShowListener(d -> {

            android.widget.Button boton =
                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    );

            android.widget.Button cancelar =
                    dialog.getButton(
                            AlertDialog.BUTTON_NEGATIVE
                    );

            boton.setOnClickListener(v -> {

                if (guardando) return;

                String clave = password.getText() == null
                        ? ""
                        : password.getText().toString();

                campoPassword.setError(null);

                if (clave.isEmpty()) {

                    campoPassword.setError(
                            "Ingresa tu contraseña actual"
                    );

                    password.requestFocus();

                    return;
                }

                guardando = true;

                boton.setEnabled(false);

                cancelar.setEnabled(false);

                password.setEnabled(false);

                dialog.setCancelable(false);

                JsonObject datos = new JsonObject();

                datos.addProperty(
                        "passwordActual",
                        clave
                );

                api.eliminarCuenta(token, datos).enqueue(
                        new Callback<JsonObject>() {

                            @Override
                            public void onResponse(
                                    Call<JsonObject> call,
                                    Response<JsonObject> response
                            ) {

                                guardando = false;

                                if (!isAdded()) return;

                                if (!response.isSuccessful()) {

                                    boton.setEnabled(true);

                                    cancelar.setEnabled(true);

                                    password.setEnabled(true);

                                    dialog.setCancelable(true);

                                    if (response.code() == 401) {

                                        campoPassword.setError(
                                                "Contraseña incorrecta o sesión inválida"
                                        );

                                        password.requestFocus();

                                    } else {

                                        aviso(
                                                "No se pudo eliminar la cuenta. HTTP "
                                                        + response.code()
                                        );
                                    }

                                    return;
                                }

                                int idLocal =
                                        prefs.getCurrentUserId();

                                try {

                                    com.app.mipedido.database.DatabaseProvider
                                            .get(requireContext())
                                            .usuarioDao()
                                            .eliminarPorId(idLocal);

                                } catch (Exception error) {

                                    Log.e(
                                            "MiPedidoPerfil",
                                            "Cuenta eliminada de Flask; error limpiando Room",
                                            error
                                    );
                                }

                                password.setText("");

                                dialog.dismiss();

                                aviso(
                                        "Cuenta eliminada correctamente"
                                );

                                cerrarSesion();
                            }

                            @Override
                            public void onFailure(
                                    Call<JsonObject> call,
                                    Throwable t
                            ) {

                                guardando = false;

                                if (!isAdded()) return;

                                boton.setEnabled(true);

                                cancelar.setEnabled(true);

                                password.setEnabled(true);

                                dialog.setCancelable(true);

                                Log.e(
                                        "MiPedidoPerfil",
                                        "Error eliminando cuenta",
                                        t
                                );

                                aviso(
                                        "No se confirmó la eliminación. "
                                                + "Comprueba tu conexión o intenta iniciar sesión nuevamente."
                                );
                            }
                        }
                );
            });
        });

        dialog.show();
    }


}
