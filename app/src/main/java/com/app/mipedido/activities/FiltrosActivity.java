package com.app.mipedido.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.utils.PrefManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.slider.RangeSlider;

import java.util.List;
import java.util.Locale;

public class FiltrosActivity extends AppCompatActivity {

    private final MaterialButton[] botonesTalla = new MaterialButton[5];
    private final View[] muestrasColor = new View[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filtros);

        botonesTalla[0] = findViewById(R.id.btnTallaXS);
        botonesTalla[1] = findViewById(R.id.btnTallaS);
        botonesTalla[2] = findViewById(R.id.btnTallaL);
        botonesTalla[3] = findViewById(R.id.btnTallaXL);
        botonesTalla[4] = findViewById(R.id.btnTallaM);

        muestrasColor[0] = findViewById(R.id.colorNegro);
        muestrasColor[1] = findViewById(R.id.colorBlanco);
        muestrasColor[2] = findViewById(R.id.colorTerracota);
        muestrasColor[3] = findViewById(R.id.colorOliva);
        muestrasColor[4] = findViewById(R.id.colorAzul);

        configurarSeleccionUnica(botonesTalla);
        configurarSeleccionUnicaColor(muestrasColor);

        RangeSlider sliderPrecio = findViewById(R.id.sliderPrecio);
        sliderPrecio.addOnChangeListener((slider, value, fromUser) ->
                actualizarEtiquetaPrecio(slider.getValues())
        );
        actualizarEtiquetaPrecio(sliderPrecio.getValues());

        findViewById(R.id.btnBackFiltros).setOnClickListener(v -> finish());
        findViewById(R.id.btnVerResultados).setOnClickListener(
                v -> devolverResultado()
        );
        findViewById(R.id.tvLimpiarTodo).setOnClickListener(v -> limpiarFiltros());
        findViewById(R.id.btnLimpiar).setOnClickListener(v -> limpiarFiltros());

        configurarNavegacion();
        limpiarFiltros();
    }

    private void configurarNavegacion() {
        BottomNavigationView navegacion = findViewById(R.id.bottomNavFiltros);
        PrefManager prefs = new PrefManager(this);
        navegacion.getMenu().clear();
        navegacion.inflateMenu(prefs.isAdmin() ? R.menu.home_menu_admin : R.menu.home_menu);
        navegacion.setSelectedItemId(R.id.nav_products);

        navegacion.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_products) {
                return true;
            }
            Intent intent = new Intent(this, HomeActivity.class);
            intent.putExtra("nav_target", id);
            startActivity(intent);
            finish();
            return true;
        });
    }

    private void configurarSeleccionUnica(MaterialButton[] botones) {
        for (MaterialButton boton : botones) {
            boton.setOnClickListener(v -> {
                for (MaterialButton otro : botones) {
                    otro.setChecked(otro == boton);
                }
            });
        }
    }

    private void configurarSeleccionUnicaColor(View[] muestras) {
        for (View muestra : muestras) {
            muestra.setOnClickListener(v -> {
                for (View otra : muestras) {
                    otra.setSelected(otra == muestra);
                }
            });
        }
    }

    private void actualizarEtiquetaPrecio(List<Float> valores) {
        if (valores == null || valores.size() < 2) {
            return;
        }
        ((android.widget.TextView) findViewById(R.id.tvPrecioMin))
                .setText(String.format(Locale.getDefault(), "$%.0f", valores.get(0)));
        ((android.widget.TextView) findViewById(R.id.tvPrecioMax))
                .setText(String.format(Locale.getDefault(), "$%.0f", valores.get(1)));
    }

    private String obtenerTallaSeleccionada() {
        for (MaterialButton boton : botonesTalla) {
            if (boton.isChecked()) {
                return boton.getText().toString();
            }
        }
        return "";
    }

    private String obtenerColorSeleccionado() {
        for (View muestra : muestrasColor) {
            if (!muestra.isSelected()) {
                continue;
            }
            int id = muestra.getId();
            if (id == R.id.colorNegro) return "Negro";
            if (id == R.id.colorBlanco) return "Blanco";
            if (id == R.id.colorTerracota) return "Terracota";
            if (id == R.id.colorOliva) return "Oliva";
            if (id == R.id.colorAzul) return "Azul";
        }
        return "";
    }

    private void devolverResultado() {

        int id = ((com.google.android.material.chip.ChipGroup)
                findViewById(R.id.grupoCategoriasFiltro))
                .getCheckedChipId();

        String genero;

        if (id == R.id.chipFiltroHombre) {
            genero = "Hombre";
        } else if (id == R.id.chipFiltroMujer) {
            genero = "Mujer";
        } else if (id == R.id.chipFiltroUnisex) {
            genero = "Unisex";
        } else {
            genero = "Todos";
        }

        RangeSlider slider = findViewById(R.id.sliderPrecio);
        List<Float> rango = slider.getValues();
        float precioMin = rango.get(0);
        float precioMax = rango.get(1);

        Intent resultado = new Intent();
        resultado.putExtra("genero", genero);
        resultado.putExtra("talla", obtenerTallaSeleccionada());
        resultado.putExtra("color", obtenerColorSeleccionado());
        resultado.putExtra("precioMin", (double) precioMin);
        resultado.putExtra("precioMax", (double) precioMax);
        resultado.putExtra(
                "enStock",
                ((CheckBox) findViewById(R.id.cbEnStock)).isChecked()
        );
        resultado.putExtra(
                "pocasUnidades",
                ((CheckBox) findViewById(R.id.cbPocasUnidades)).isChecked()
        );

        setResult(RESULT_OK, resultado);
        finish();
    }

    private void limpiarFiltros() {
        ((Chip) findViewById(R.id.chipFiltroTodos)).setChecked(true);

        for (MaterialButton boton : botonesTalla) {
            boton.setChecked(false);
        }

        for (View muestra : muestrasColor) {
            muestra.setSelected(false);
        }

        RangeSlider slider = findViewById(R.id.sliderPrecio);
        slider.setValues(0f, 500f);
        actualizarEtiquetaPrecio(slider.getValues());

        ((CheckBox) findViewById(R.id.cbEnStock)).setChecked(true);
        ((CheckBox) findViewById(R.id.cbPocasUnidades)).setChecked(false);
    }
}
