package com.app.mipedido.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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

public class DetalleProductoActivity extends AppCompatActivity {

    private ActivityDetalleProductoBinding binding;
    private Producto producto;
    private int cantidad = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        binding = ActivityDetalleProductoBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        binding.btnVolver.setOnClickListener(v -> finish());

        int id = getIntent().getIntExtra("id", 0);

        ProductoRepository repository =
                new ProductoRepository(this);

        producto = repository.obtenerPorId(id);

        if (producto != null) {
            cargar();
        }

        PrefManager prefs = new PrefManager(this);
        boolean admin = prefs.isAdmin();
        binding.layoutAdmin.setVisibility(admin ? View.VISIBLE : View.GONE);
        binding.layoutCompraCliente.setVisibility(admin ? View.GONE : View.VISIBLE);

        binding.btnMenosDetalle.setOnClickListener(v -> {
            if (cantidad > 1) {
                cantidad--;
                binding.tvCantidadDetalle.setText(String.valueOf(cantidad));
            }
        });
        binding.btnMasDetalle.setOnClickListener(v -> {
            if (producto != null && cantidad < Math.max(1, producto.getStock())) {
                cantidad++;
                binding.tvCantidadDetalle.setText(String.valueOf(cantidad));
            }
        });
        binding.btnAgregarCarrito.setOnClickListener(v -> agregarAlCarrito());

        binding.btnEliminar.setOnClickListener(v -> eliminar());
        binding.btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditarProductoActivity.class);
            intent.putExtra("id", producto.getId());
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (producto != null) {

            ProductoRepository repository =
                    new ProductoRepository(this);

            producto = repository.obtenerPorId(
                    producto.getId()
            );

            if (producto != null) {
                cargar();
            }
        }
    }

    private void cargar() {

        binding.tvNombre.setText(producto.getNombre());
        binding.tvSku.setText(producto.getSku());
        binding.tvCategoria.setText(producto.getCategoria());
        binding.tvGenero.setText(producto.getGenero());
        binding.tvPrecio.setText(String.format(java.util.Locale.getDefault(), "$%.2f", producto.getPrecio()));
        binding.tvStock.setText(producto.getStock() + " unidades");
        binding.tvEstado.setText(producto.getEstado());
        binding.tvDescripcion.setText(
                producto.getDescripcion() == null || producto.getDescripcion().trim().isEmpty()
                        ? "Sin descripción"
                        : producto.getDescripcion()
        );
        cargarChips(binding.chipTallas, producto.getTallas());
        cargarChips(binding.chipColores, producto.getColores());

        binding.tvCantidadDetalle.setText(
                String.valueOf(cantidad)
        );

        binding.btnAgregarCarrito.setEnabled(
                producto.getStock() > 0
        );

        if (producto.getStock() <= 0) {
            binding.btnAgregarCarrito.setText("Producto agotado");
        } else {
            binding.btnAgregarCarrito.setText("Agregar al carrito");
        }

        cargarImagen(binding.imgProducto, producto.getImagen());
    }



    private void agregarAlCarrito() {

        if (producto == null) return;

        String talla = textoChip(
                binding.chipTallas.getCheckedChipId()
        );

        String color = textoChip(
                binding.chipColores.getCheckedChipId()
        );


        String advertencia = "";

        if (talla.isEmpty() && color.isEmpty()) {

            advertencia = "Debes seleccionar una talla y un color.";

        } else if (talla.isEmpty()) {

            advertencia = "Debes seleccionar una talla.";

        } else if (color.isEmpty()) {

            advertencia = "Debes seleccionar un color.";
        }

        if (!advertencia.isEmpty()) {

            new AlertDialog.Builder(this)
                    .setTitle("Características obligatorias")
                    .setMessage(advertencia)
                    .setPositiveButton("Entendido", null)
                    .show();

            return;
        }

        ProductoRepository repository =
                new ProductoRepository(this);

        Producto actualizado =
                repository.obtenerPorId(producto.getId());

        if (actualizado == null
                || actualizado.getStock() <= 0) {

            Toast.makeText(
                    this,
                    "Producto no disponible",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (cantidad <= 0
                || cantidad > actualizado.getStock()) {

            Toast.makeText(
                    this,
                    "Cantidad no disponible",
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

    private String textoChip(int id) {

        if (id == View.NO_ID) {
            return "";
        }

        Chip chip = binding.getRoot().findViewById(id);

        if (chip == null || !chip.isChecked()) {
            return "";
        }

        return chip.getText().toString().trim();
    }


    private void eliminar() {

        new AlertDialog.Builder(this)
                .setTitle("Eliminar")
                .setMessage(
                        "¿Desea eliminar este producto?"
                )
                .setPositiveButton(
                        "Eliminar",
                        (dialog, which) -> {

                            ProductoRepository repository =
                                    new ProductoRepository(this);

                            repository.eliminar(producto);

                            finish();
                        }
                )
                .setNegativeButton(
                        "Cancelar",
                        null
                )
                .show();
    }

    private void cargarChips(com.google.android.material.chip.ChipGroup group, String csv) {
        group.removeAllViews();
        String[] valores = csv == null ? new String[0] : csv.split(",");
        for (String valor : valores) {
            String texto = valor.trim();
            if (texto.isEmpty()) continue;
            Chip chip = new Chip(this);
            chip.setText(texto);
            chip.setCheckable(true);
            chip.setClickable(true);
            group.addView(chip);
        }
    }

    private void cargarImagen(ImageView view, String valor) {
        try {
            if (valor != null && valor.startsWith("drawable:")) {
                int id = getResources().getIdentifier(
                        valor.substring("drawable:".length()),
                        "drawable",
                        getPackageName()
                );
                if (id != 0) {
                    view.setImageResource(id);
                    return;
                }
            }
            if (valor != null && !valor.isEmpty()) {
                view.setImageURI(Uri.parse(valor));
            } else {
                view.setImageResource(R.drawable.ic_inventory_24);
            }
        } catch (Exception e) {
            view.setImageResource(R.drawable.ic_inventory_24);
        }
    }
}
