package com.app.mipedido.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.slider.RangeSlider;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class FiltrosActivity extends AppCompatActivity {

    private static final double SIN_LIMITE =
            Double.MAX_VALUE;

    private ChipGroup grupoGenero;
    private ChipGroup grupoTallas;
    private ChipGroup grupoColores;

    private RangeSlider sliderPrecio;

    private CheckBox cbEnStock;
    private CheckBox cbPocasUnidades;

    private TextView tvPrecioMin;
    private TextView tvPrecioMax;

    private float limitePrecio = 100f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_filtros);

        grupoGenero = findViewById(
                R.id.grupoCategoriasFiltro
        );

        grupoTallas = findViewById(
                R.id.grupoTallasFiltro
        );

        grupoColores = findViewById(
                R.id.grupoColoresFiltro
        );

        sliderPrecio = findViewById(
                R.id.sliderPrecio
        );

        cbEnStock = findViewById(
                R.id.cbEnStock
        );

        cbPocasUnidades = findViewById(
                R.id.cbPocasUnidades
        );

        tvPrecioMin = findViewById(
                R.id.tvPrecioMin
        );

        tvPrecioMax = findViewById(
                R.id.tvPrecioMax
        );

        configurarOpciones();

        configurarBotones();

        configurarSlider();

        restaurarFiltros();

        if (savedInstanceState != null) {

            restaurarEstado(savedInstanceState);
        }
    }

    private void configurarOpciones() {

        ProductoRepository repository =
                new ProductoRepository(this);

        List<Producto> productos =
                repository.obtenerTodos();

        Map<String, String> tallas =
                new TreeMap<>();

        Map<String, String> colores =
                new TreeMap<>();

        double precioMayor = 0d;

        for (Producto producto : productos) {

            agregarOpciones(
                    tallas,
                    producto.getTallas()
            );

            agregarOpciones(
                    colores,
                    producto.getColores()
            );

            double precio = producto.getPrecio();

            if (Double.isFinite(precio)
                    && precio >= 0
                    && precio <= 1000000) {

                precioMayor = Math.max(
                        precioMayor,
                        precio
                );
            }
        }

        agregarOpciones(
                tallas,
                getIntent().getStringExtra("talla")
        );

        agregarOpciones(
                colores,
                getIntent().getStringExtra("color")
        );

        double maxAnterior = getIntent()
                .getDoubleExtra(
                        "precioMax",
                        SIN_LIMITE
                );

        double minAnterior = getIntent()
                .getDoubleExtra(
                        "precioMin",
                        0d
                );

        if (Double.isFinite(maxAnterior)
                && maxAnterior >= 0
                && maxAnterior <= 1000000) {

            precioMayor = Math.max(
                    precioMayor,
                    maxAnterior
            );
        }

        if (Double.isFinite(minAnterior)
                && minAnterior >= 0
                && minAnterior <= 1000000) {

            precioMayor = Math.max(
                    precioMayor,
                    minAnterior
            );
        }

        limitePrecio = (float) Math.min(
                1000000,
                Math.max(
                        100,
                        Math.ceil(precioMayor / 50d) * 50d
                )
        );

        cargarChips(grupoTallas, tallas);

        cargarChips(grupoColores, colores);

        grupoGenero.setSingleSelection(true);

        grupoGenero.setSelectionRequired(true);
    }

    private void agregarOpciones(
            Map<String, String> destino,
            String csv
    ) {

        if (csv == null || csv.trim().isEmpty()) {
            return;
        }

        for (String parte : csv.split(",")) {

            String opcion = parte.trim();

            if (!opcion.isEmpty()) {

                destino.putIfAbsent(

                        opcion.toLowerCase(Locale.ROOT),

                        opcion
                );
            }
        }
    }

    private void cargarChips(
            ChipGroup grupo,
            Map<String, String> opciones
    ) {

        grupo.removeAllViews();

        grupo.setSingleSelection(true);

        grupo.setSelectionRequired(true);

        Chip todos = crearChip("Todos", "");

        grupo.addView(todos);

        for (String opcion : opciones.values()) {

            grupo.addView(
                    crearChip(opcion, opcion)
            );
        }

        grupo.check(todos.getId());
    }

    private Chip crearChip(
            String texto,
            String valor
    ) {

        Chip chip = new Chip(this);

        chip.setId(View.generateViewId());

        chip.setText(texto);

        chip.setTag(valor);

        chip.setCheckable(true);

        chip.setClickable(true);

        return chip;
    }

    private void configurarSlider() {

        sliderPrecio.setStepSize(0f);

        sliderPrecio.setValueFrom(0f);

        sliderPrecio.setValueTo(limitePrecio);

        sliderPrecio.setValues(
                0f,
                limitePrecio
        );

        sliderPrecio.addOnChangeListener(

                (slider, value, fromUser) ->

                        actualizarEtiquetaPrecio(
                                slider.getValues()
                        )
        );

        actualizarEtiquetaPrecio(
                sliderPrecio.getValues()
        );
    }

    private void actualizarEtiquetaPrecio(
            List<Float> valores
    ) {

        if (valores == null
                || valores.size() < 2) {
            return;
        }

        tvPrecioMin.setText(

                String.format(
                        Locale.US,
                        "$%.2f",
                        valores.get(0)
                )
        );

        if (valores.get(1) >= limitePrecio) {

            tvPrecioMax.setText("Sin límite");

        } else {

            tvPrecioMax.setText(

                    String.format(
                            Locale.US,
                            "$%.2f",
                            valores.get(1)
                    )
            );
        }
    }

    private void configurarBotones() {

        findViewById(R.id.btnBackFiltros)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnVerResultados)
                .setOnClickListener(
                        v -> devolverResultado()
                );

        findViewById(R.id.tvLimpiarTodo)
                .setOnClickListener(
                        v -> limpiarFiltros()
                );

        findViewById(R.id.btnLimpiar)
                .setOnClickListener(
                        v -> limpiarFiltros()
                );
    }

    private void restaurarFiltros() {

        Intent intent = getIntent();

        seleccionarGenero(
                intent.getStringExtra("genero")
        );

        seleccionarOpcion(
                grupoTallas,
                intent.getStringExtra("talla")
        );

        seleccionarOpcion(
                grupoColores,
                intent.getStringExtra("color")
        );

        restaurarPrecio(

                intent.getDoubleExtra(
                        "precioMin", 0d
                ),

                intent.getDoubleExtra(
                        "precioMax", SIN_LIMITE
                )
        );

        cbEnStock.setChecked(

                intent.getBooleanExtra(
                        "enStock", false
                )
        );

        cbPocasUnidades.setChecked(

                intent.getBooleanExtra(
                        "pocasUnidades", false
                )
        );
    }

    private void restaurarPrecio(
            double minimo,
            double maximo
    ) {

        if (!Double.isFinite(minimo)
                || minimo < 0
                || minimo > limitePrecio) {

            minimo = 0d;
        }

        if (!Double.isFinite(maximo)
                || maximo < minimo
                || maximo > limitePrecio) {

            maximo = limitePrecio;
        }

        sliderPrecio.setValues(

                (float) minimo,

                (float) maximo
        );

        actualizarEtiquetaPrecio(
                sliderPrecio.getValues()
        );
    }

    private void seleccionarGenero(String genero) {

        int id = R.id.chipFiltroTodos;

        if ("Hombre".equals(genero)) {

            id = R.id.chipFiltroHombre;

        } else if ("Mujer".equals(genero)) {

            id = R.id.chipFiltroMujer;

        } else if ("Unisex".equals(genero)) {

            id = R.id.chipFiltroUnisex;
        }

        grupoGenero.check(id);
    }

    private String obtenerGenero() {

        int id = grupoGenero.getCheckedChipId();

        if (id == R.id.chipFiltroHombre) {

            return "Hombre";
        }

        if (id == R.id.chipFiltroMujer) {

            return "Mujer";
        }

        if (id == R.id.chipFiltroUnisex) {

            return "Unisex";
        }

        return "Todos";
    }

    private void seleccionarOpcion(
            ChipGroup grupo,
            String valor
    ) {

        String buscado =
                valor == null ? "" : valor.trim();

        for (int i = 0;
             i < grupo.getChildCount();
             i++) {

            View vista = grupo.getChildAt(i);

            if (!(vista instanceof Chip)) {
                continue;
            }

            Object etiqueta = vista.getTag();

            if (etiqueta instanceof String
                    && buscado.equalsIgnoreCase(
                    (String) etiqueta
            )) {

                grupo.check(vista.getId());

                return;
            }
        }

        if (grupo.getChildCount() > 0) {

            grupo.check(
                    grupo.getChildAt(0).getId()
            );
        }
    }

    private String obtenerOpcion(ChipGroup grupo) {

        int id = grupo.getCheckedChipId();

        if (id == View.NO_ID) {
            return "";
        }

        View vista = grupo.findViewById(id);

        if (!(vista instanceof Chip)) {
            return "";
        }

        Object valor = vista.getTag();

        return valor instanceof String
                ? (String) valor
                : "";
    }

    private double obtenerPrecioMaximo() {

        List<Float> rango =
                sliderPrecio.getValues();

        float maximo = rango.get(1);

        return maximo >= limitePrecio

                ? SIN_LIMITE

                : Double.parseDouble(
                Float.toString(maximo)
        );
    }

    private double obtenerPrecioMinimo() {

        return Double.parseDouble(

                Float.toString(
                        sliderPrecio.getValues().get(0)
                )
        );
    }

    private void devolverResultado() {

        Intent resultado = new Intent();

        resultado.putExtra(
                "genero",
                obtenerGenero()
        );

        resultado.putExtra(
                "talla",
                obtenerOpcion(grupoTallas)
        );

        resultado.putExtra(
                "color",
                obtenerOpcion(grupoColores)
        );

        resultado.putExtra(
                "precioMin",
                obtenerPrecioMinimo()
        );

        resultado.putExtra(
                "precioMax",
                obtenerPrecioMaximo()
        );

        resultado.putExtra(
                "enStock",
                cbEnStock.isChecked()
        );

        resultado.putExtra(
                "pocasUnidades",
                cbPocasUnidades.isChecked()
        );

        setResult(RESULT_OK, resultado);

        finish();
    }

    private void limpiarFiltros() {

        seleccionarGenero("Todos");

        seleccionarOpcion(grupoTallas, "");

        seleccionarOpcion(grupoColores, "");

        sliderPrecio.setValues(
                0f,
                limitePrecio
        );

        cbEnStock.setChecked(false);

        cbPocasUnidades.setChecked(false);

        actualizarEtiquetaPrecio(
                sliderPrecio.getValues()
        );
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);

        outState.putString(
                "genero",
                obtenerGenero()
        );

        outState.putString(
                "talla",
                obtenerOpcion(grupoTallas)
        );

        outState.putString(
                "color",
                obtenerOpcion(grupoColores)
        );

        outState.putDouble(
                "precioMin",
                obtenerPrecioMinimo()
        );

        outState.putDouble(
                "precioMax",
                obtenerPrecioMaximo()
        );

        outState.putBoolean(
                "enStock",
                cbEnStock.isChecked()
        );

        outState.putBoolean(
                "pocasUnidades",
                cbPocasUnidades.isChecked()
        );
    }

    private void restaurarEstado(Bundle estado) {

        seleccionarGenero(
                estado.getString("genero")
        );

        seleccionarOpcion(
                grupoTallas,
                estado.getString("talla")
        );

        seleccionarOpcion(
                grupoColores,
                estado.getString("color")
        );

        restaurarPrecio(

                estado.getDouble(
                        "precioMin", 0d
                ),

                estado.getDouble(
                        "precioMax", SIN_LIMITE
                )
        );

        cbEnStock.setChecked(
                estado.getBoolean("enStock", false)
        );

        cbPocasUnidades.setChecked(
                estado.getBoolean("pocasUnidades", false)
        );
    }
}
