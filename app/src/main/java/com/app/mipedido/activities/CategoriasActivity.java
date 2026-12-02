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
import java.util.Locale;

public class CategoriasActivity extends AppCompatActivity {

    private CategoriasManager manager;
    private ProductoRepository repository;
    private LinearLayout lista;
    private TextInputEditText nuevaCategoria;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categorias);

        manager = new CategoriasManager(this);
        repository = new ProductoRepository(this);

        lista = findViewById(R.id.listaCategorias);
        nuevaCategoria = findViewById(R.id.etNuevaCategoria);

        findViewById(R.id.btnVolverCategorias).setOnClickListener(v -> finish());
        findViewById(R.id.btnAgregarCategoria).setOnClickListener(v -> agregar());

        renderizar();
    }

    private void agregar() {
        String nombre = nuevaCategoria.getText() == null
                ? ""
                : nuevaCategoria.getText().toString();

        if (manager.agregar(nombre)) {
            nuevaCategoria.setText("");
            renderizar();
            Toast.makeText(this, "Categoría agregada", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(
                    this,
                    "Escribe una categoría nueva y distinta",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void renderizar() {
        lista.removeAllViews();
        List<String> categorias = manager.obtener();

        if (categorias.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText("No hay categorías. Agrega la primera.");
            vacio.setTextSize(14);
            vacio.setGravity(Gravity.CENTER);
            vacio.setPadding(0, dp(24), 0, dp(24));
            lista.addView(vacio);
            return;
        }

        for (String categoria : categorias) {
            lista.addView(crearFila(categoria));
        }
    }

    private View crearFila(String categoria) {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(0, dp(4), 0, dp(4));

        TextView nombre = new TextView(this);
        nombre.setText(categoria);
        nombre.setTextSize(16);
        nombre.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        );
        fila.addView(nombre);

        MaterialButton editar = new MaterialButton(this);
        editar.setText("Editar");
        editar.setTextSize(12);
        editar.setAllCaps(false);
        editar.setMinWidth(0);
        editar.setMinimumWidth(0);
        editar.setPadding(dp(10), 0, dp(10), 0);
        editar.setOnClickListener(v -> editar(categoria));
        fila.addView(editar);

        MaterialButton eliminar = new MaterialButton(this);
        eliminar.setText("Eliminar");
        eliminar.setTextSize(12);
        eliminar.setAllCaps(false);
        eliminar.setMinWidth(0);
        eliminar.setMinimumWidth(0);
        eliminar.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMarginStart(dp(8));
        eliminar.setLayoutParams(params);
        eliminar.setOnClickListener(v -> confirmarEliminar(categoria));
        fila.addView(eliminar);

        return fila;
    }

    private void editar(String anterior) {
        EditText entrada = new EditText(this);
        entrada.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        entrada.setText(anterior);
        entrada.setSelection(anterior.length());
        int margen = dp(20);
        entrada.setPadding(margen, margen, margen, margen);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Editar categoría")
                .setView(entrada)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String nuevo = entrada.getText().toString();
                    if (nuevo.trim().equals(anterior)) {
                        return;
                    }
                    if (!manager.renombrar(anterior, nuevo)) {
                        Toast.makeText(
                                this,
                                "Nombre vacío o ya existente",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }
                    int afectados = repository.renombrarCategoria(
                            anterior,
                            nuevo.trim().replace(",", "")
                    );
                    renderizar();
                    Toast.makeText(
                            this,
                            String.format(
                                    Locale.getDefault(),
                                    "Categoría actualizada (%d productos)",
                                    afectados
                            ),
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    private void confirmarEliminar(String categoria) {
        if (manager.obtener().size() <= 1) {
            Toast.makeText(
                    this,
                    "Debe existir al menos una categoría",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar categoría")
                .setMessage(
                        "¿Eliminar \"" + categoria + "\"? "
                                + "Los productos existentes conservarán su categoría."
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    if (manager.eliminar(categoria)) {
                        renderizar();
                        Toast.makeText(
                                this,
                                "Categoría eliminada",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .show();
    }

    private int dp(int valor) {
        return Math.round(
                valor * getResources().getDisplayMetrics().density
        );
    }
}
