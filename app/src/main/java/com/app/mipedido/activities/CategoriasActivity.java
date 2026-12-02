package com.app.mipedido.activities;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.utils.CategoriasManager;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CategoriasActivity extends AppCompatActivity {

    private CategoriasManager manager;
    private LinearLayout lista;
    private TextInputEditText nuevaCategoria;
    private MaterialButton btnAgregar;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private boolean ocupado = false;

    private interface Accion {
        void ejecutar() throws Exception;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_categorias);

        manager = new CategoriasManager(this);

        lista = findViewById(R.id.listaCategorias);

        nuevaCategoria =
                findViewById(R.id.etNuevaCategoria);

        btnAgregar =
                findViewById(R.id.btnAgregarCategoria);

        findViewById(R.id.btnVolverCategorias)
                .setOnClickListener(v -> finish());

        btnAgregar.setOnClickListener(
                v -> agregar()
        );

        renderizar();

        ejecutar(
                () -> manager.sincronizar(),
                null,
                false
        );
    }

    private void agregar() {

        if (ocupado) {
            return;
        }

        String nombre = nuevaCategoria.getText() == null
                ? ""
                : nuevaCategoria.getText().toString();

        ejecutar(
                () -> manager.agregar(nombre),
                "Categoria agregada",
                true
        );
    }

    private void renderizar() {

        lista.removeAllViews();

        List<String> categorias = manager.obtener();

        if (categorias.isEmpty()) {

            TextView vacio = new TextView(this);

            vacio.setText(
                    "No hay categorias disponibles"
            );

            vacio.setTextSize(14);

            vacio.setGravity(Gravity.CENTER);

            vacio.setPadding(
                    0,
                    dp(24),
                    0,
                    dp(24)
            );

            lista.addView(vacio);

            return;
        }

        for (String categoria : categorias) {

            lista.addView(
                    crearFila(categoria)
            );
        }
    }

    private View crearFila(String categoria) {

        LinearLayout fila = new LinearLayout(this);

        fila.setOrientation(
                LinearLayout.HORIZONTAL
        );

        fila.setGravity(
                Gravity.CENTER_VERTICAL
        );

        fila.setPadding(
                0,
                dp(4),
                0,
                dp(4)
        );

        TextView nombre = new TextView(this);

        nombre.setText(categoria);

        nombre.setTextSize(16);

        nombre.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        fila.addView(nombre);

        MaterialButton editar =
                new MaterialButton(this);

        editar.setText("Editar");

        editar.setTextSize(12);

        editar.setAllCaps(false);

        editar.setMinWidth(0);

        editar.setMinimumWidth(0);

        editar.setPadding(
                dp(10),
                0,
                dp(10),
                0
        );

        editar.setEnabled(!ocupado);

        editar.setOnClickListener(
                v -> editar(categoria)
        );

        fila.addView(editar);

        MaterialButton eliminar =
                new MaterialButton(this);

        eliminar.setText("Eliminar");

        eliminar.setTextSize(12);

        eliminar.setAllCaps(false);

        eliminar.setMinWidth(0);

        eliminar.setMinimumWidth(0);

        eliminar.setPadding(
                dp(10),
                0,
                dp(10),
                0
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMarginStart(dp(8));

        eliminar.setLayoutParams(params);

        eliminar.setEnabled(!ocupado);

        eliminar.setOnClickListener(
                v -> confirmarEliminar(categoria)
        );

        fila.addView(eliminar);

        return fila;
    }

    private void editar(String anterior) {

        if (ocupado) {
            return;
        }

        EditText entrada = new EditText(this);

        entrada.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );

        entrada.setSingleLine(true);

        entrada.setText(anterior);

        entrada.setSelection(anterior.length());

        int margen = dp(20);

        entrada.setPadding(
                margen,
                margen,
                margen,
                margen
        );

        new MaterialAlertDialogBuilder(this)
                .setTitle("Editar categoría")
                .setView(entrada)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(
                        "Guardar",
                        (dialog, which) -> {

                            String nuevo =
                                    entrada.getText()
                                            .toString()
                                            .trim();

                            if (nuevo.equals(anterior)) {
                                return;
                            }

                            ejecutar(
                                    () -> manager.renombrar(
                                            anterior,
                                            nuevo
                                    ),
                                    "Categoría actualizada",
                                    false
                            );
                        }
                )
                .show();
    }

    private void confirmarEliminar(String categoria) {

        if (ocupado) {
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar categoría")
                .setMessage(
                        "¿Eliminar \"" + categoria + "\"?\n\n"
                                + "Solo se podrá eliminar si "
                                + "no tiene productos asociados."
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(
                        "Eliminar",
                        (dialog, which) -> ejecutar(
                                () -> manager.eliminar(
                                        categoria
                                ),
                                "Categoría eliminada",
                                false
                        )
                )
                .show();
    }

    private void ejecutar(
            Accion accion,
            String mensajeExito,
            boolean limpiarEntrada
    ) {

        if (ocupado) {
            return;
        }

        ocupado = true;

        btnAgregar.setEnabled(false);

        nuevaCategoria.setEnabled(false);

        renderizar();

        executor.execute(() -> {

            try {

                accion.ejecutar();

                if (mensajeExito != null) {

                    try {

                        ProductoRepository
                                .solicitarActualizacionCatalogo(
                                        getApplicationContext()
                                );

                    } catch (Exception e) {

                        android.util.Log.e(
                                "MiPedidoCategorias",
                                "Error programando catalogo",
                                e
                        );
                    }
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    ocupado = false;

                    btnAgregar.setEnabled(true);

                    nuevaCategoria.setEnabled(true);

                    if (limpiarEntrada) {
                        nuevaCategoria.setText("");
                    }

                    renderizar();

                    if (mensajeExito != null) {

                        Toast.makeText(
                                this,
                                mensajeExito,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

            } catch (Exception e) {

                String mensaje = e.getMessage();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    ocupado = false;

                    btnAgregar.setEnabled(true);

                    nuevaCategoria.setEnabled(true);

                    renderizar();

                    Toast.makeText(
                            this,
                            mensaje == null
                                    ? "No se pudo conectar al servidor"
                                    : mensaje,
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private int dp(int valor) {

        return Math.round(
                valor * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    @Override
    protected void onDestroy() {

        executor.shutdown();

        super.onDestroy();
    }
}
