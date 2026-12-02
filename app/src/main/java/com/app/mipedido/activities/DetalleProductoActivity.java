package com.app.mipedido.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.databinding.ActivityDetalleProductoBinding;
import com.app.mipedido.utils.CartManager;
import com.app.mipedido.utils.PrefManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public class DetalleProductoActivity extends AppCompatActivity {

    private ActivityDetalleProductoBinding binding;

    private ProductoRepository repository;

    private Producto producto;

    private int productoId;

    private int cantidad = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        binding = ActivityDetalleProductoBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        binding.btnVolver.setOnClickListener(
                v -> finish()
        );

        repository = new ProductoRepository(this);

        productoId = getIntent().getIntExtra("id", 0);

        producto = repository.obtenerPorId(productoId);

        if (producto == null) {

            mostrarNoDisponible();

            return;
        }

        configurarRol();

        configurarBotones();

        cargar();
    }

    private void configurarRol() {

        PrefManager prefs = new PrefManager(this);

        boolean admin = prefs.isAdmin();

        binding.layoutAdmin.setVisibility(
                admin ? View.VISIBLE : View.GONE
        );

        binding.layoutCompraCliente.setVisibility(
                admin ? View.GONE : View.VISIBLE
        );
    }

    private void configurarBotones() {

        binding.btnMenosDetalle.setOnClickListener(v -> {

            if (cantidad > 1) {

                cantidad--;

                actualizarCantidad();
            }
        });

        binding.btnMasDetalle.setOnClickListener(v -> {

            if (producto != null
                    && cantidad < producto.getStock()) {

                cantidad++;

                actualizarCantidad();
            }
        });

        binding.btnAgregarCarrito.setOnClickListener(
                v -> agregarAlCarrito()
        );

        binding.btnEliminar.setOnClickListener(
                v -> eliminar()
        );

        binding.btnEditar.setOnClickListener(v -> {

            if (producto == null
                    || !new PrefManager(this).isAdmin()) {
                return;
            }

            Intent intent = new Intent(
                    this,
                    EditarProductoActivity.class
            );

            intent.putExtra("id", productoId);

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (repository == null || isFinishing()) {
            return;
        }

        producto = repository.obtenerPorId(productoId);

        if (producto == null) {

            mostrarNoDisponible();

            return;
        }

        configurarRol();

        cargar();
    }

    private void cargar() {

        if (producto == null) {
            return;
        }

        binding.tvNombre.setText(
                producto.getNombre()
        );

        binding.tvSku.setText(
                producto.getSku()
        );

        binding.tvCategoria.setText(
                producto.getCategoria()
        );

        String genero = producto.getGenero();

        if (genero == null || genero.trim().isEmpty()) {
            genero = "Unisex";
        }

        binding.tvGenero.setText(genero);

        binding.tvPrecio.setText(
                String.format(
                        Locale.getDefault(),
                        "$%.2f",
                        producto.getPrecio()
                )
        );

        binding.tvStock.setText(
                producto.getStock() + " unidades"
        );

        binding.tvEstado.setText(
                producto.getEstado()
        );

        String descripcion =
                producto.getDescripcion();

        binding.tvDescripcion.setText(

                descripcion == null
                        || descripcion.trim().isEmpty()

                        ? "Sin descripción"

                        : descripcion.trim()
        );

        cargarChips(
                binding.chipTallas,
                producto.getTallas()
        );

        cargarChips(
                binding.chipColores,
                producto.getColores()
        );

        actualizarCantidad();

        cargarImagen(
                binding.imgProducto,
                producto.getImagen()
        );
    }

    private void actualizarCantidad() {

        int stock = producto == null
                ? 0
                : Math.max(0, producto.getStock());

        if (stock == 0) {

            cantidad = 0;

        } else {

            cantidad = Math.max(
                    1,
                    Math.min(cantidad, stock)
            );
        }

        binding.tvCantidadDetalle.setText(
                String.valueOf(cantidad)
        );

        binding.btnMenosDetalle.setEnabled(
                stock > 0 && cantidad > 1
        );

        binding.btnMasDetalle.setEnabled(
                stock > 0 && cantidad < stock
        );

        binding.btnAgregarCarrito.setEnabled(
                stock > 0
        );

        binding.btnAgregarCarrito.setText(
                stock > 0

                        ? "Agregar al carrito"

                        : "Producto agotado"
        );
    }

    private void cargarChips(
            ChipGroup grupo,
            String csv
    ) {

        String seleccionada = textoChip(
                grupo.getCheckedChipId()
        );

        grupo.removeAllViews();

        grupo.setSingleSelection(true);

        grupo.setSelectionRequired(false);

        Set<String> opciones = obtenerOpciones(csv);

        for (String opcion : opciones) {

            Chip chip = new Chip(this);

            chip.setId(
                    View.generateViewId()
            );

            chip.setText(opcion);

            chip.setCheckable(true);

            chip.setClickable(true);

            grupo.addView(chip);

            if (opcion.equals(seleccionada)) {

                grupo.check(chip.getId());
            }
        }
    }

    private Set<String> obtenerOpciones(String csv) {

        Set<String> opciones =
                new LinkedHashSet<>();

        if (csv == null || csv.trim().isEmpty()) {
            return opciones;
        }

        for (String valor : csv.split(",")) {

            String limpio = valor.trim();

            if (!limpio.isEmpty()) {

                opciones.add(limpio);
            }
        }

        return opciones;
    }

    private String textoChip(int id) {

        if (id == View.NO_ID) {
            return "";
        }

        View vista = binding.getRoot()
                .findViewById(id);

        if (!(vista instanceof Chip)) {
            return "";
        }

        Chip chip = (Chip) vista;

        if (!chip.isChecked()) {
            return "";
        }

        return chip.getText()
                .toString()
                .trim();
    }

    private void agregarAlCarrito() {

        if (producto == null
                || new PrefManager(this).isAdmin()) {
            return;
        }

        String talla = textoChip(
                binding.chipTallas.getCheckedChipId()
        );

        String color = textoChip(
                binding.chipColores.getCheckedChipId()
        );

        String advertencia = "";

        if (talla.isEmpty() && color.isEmpty()) {

            advertencia =
                    "Debes seleccionar una talla y un color.";

        } else if (talla.isEmpty()) {

            advertencia =
                    "Debes seleccionar una talla.";

        } else if (color.isEmpty()) {

            advertencia =
                    "Debes seleccionar un color.";
        }

        if (!advertencia.isEmpty()) {

            new AlertDialog.Builder(this)

                    .setTitle(
                            "Características obligatorias"
                    )

                    .setMessage(advertencia)

                    .setPositiveButton(
                            "Entendido",
                            null
                    )

                    .show();

            return;
        }

        Producto actualizado =
                repository.obtenerPorId(productoId);

        if (actualizado == null) {

            mostrarNoDisponible();

            return;
        }

        producto = actualizado;

        if (actualizado.getStock() <= 0) {

            cargar();

            Toast.makeText(
                    this,
                    "Producto no disponible",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (!obtenerOpciones(
                actualizado.getTallas()
        ).contains(talla)

                || !obtenerOpciones(
                actualizado.getColores()
        ).contains(color)) {

            cargar();

            new AlertDialog.Builder(this)

                    .setTitle(
                            "Características actualizadas"
                    )

                    .setMessage(
                            "Las tallas o colores disponibles "
                                    + "han cambiado. Selecciona "
                                    + "nuevamente las características."
                    )

                    .setPositiveButton(
                            "Entendido",
                            null
                    )

                    .show();

            return;
        }

        if (cantidad <= 0
                || cantidad > actualizado.getStock()) {

            cargar();

            Toast.makeText(
                    this,
                    "Cantidad no disponible. Revisa el stock.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        CartManager cart = new CartManager(this);

        boolean agregado = cart.add(

                actualizado.getId(),

                actualizado.getNombre(),

                actualizado.getPrecio(),

                cantidad,

                actualizado.getImagen(),

                talla,

                color
        );

        if (!agregado) {

            Toast.makeText(
                    this,
                    "No hay suficientes unidades disponibles",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Toast.makeText(
                this,
                "Producto agregado al carrito",
                Toast.LENGTH_SHORT
        ).show();

        finish();
    }

    private void eliminar() {

        if (producto == null
                || !new PrefManager(this).isAdmin()) {
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Eliminar producto")

                .setMessage(
                        "¿Desea eliminar este producto?"
                )

                .setPositiveButton(

                        "Eliminar",

                        (dialog, which) -> {

                            if (!new PrefManager(this).isAdmin()) {
                                return;
                            }

                            try {

                                Producto actual =
                                        repository.obtenerPorId(
                                                productoId
                                        );

                                if (actual == null) {

                                    mostrarNoDisponible();

                                    return;
                                }

                                repository.eliminar(actual);

                                Toast.makeText(
                                        this,
                                        "Eliminación registrada localmente",
                                        Toast.LENGTH_SHORT
                                ).show();

                                finish();

                            } catch (Exception e) {

                                Log.e(
                                        "MiPedidoProducto",
                                        "Error eliminando producto",
                                        e
                                );

                                Toast.makeText(
                                        this,
                                        "No se pudo eliminar el producto",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }
                )

                .setNegativeButton(
                        "Cancelar",
                        null
                )

                .show();
    }

    private void mostrarNoDisponible() {

        Toast.makeText(
                this,
                "El producto ya no está disponible",
                Toast.LENGTH_LONG
        ).show();

        finish();
    }

    private void cargarImagen(
            ImageView view,
            String valor
    ) {

        try {

            if (valor != null
                    && valor.startsWith("drawable:")) {

                int id = getResources().getIdentifier(

                        valor.substring(
                                "drawable:".length()
                        ),

                        "drawable",

                        getPackageName()
                );

                if (id != 0) {

                    view.setImageResource(id);

                    return;
                }
            }

            if (valor != null
                    && !valor.trim().isEmpty()) {

                view.setImageURI(
                        Uri.parse(valor)
                );

                if (view.getDrawable() == null) {

                    view.setImageResource(
                            R.drawable.ic_inventory_24
                    );
                }

            } else {

                view.setImageResource(
                        R.drawable.ic_inventory_24
                );
            }

        } catch (Exception e) {

            view.setImageResource(
                    R.drawable.ic_inventory_24
            );
        }
    }
}
