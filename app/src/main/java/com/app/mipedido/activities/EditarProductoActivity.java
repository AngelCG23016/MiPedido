package com.app.mipedido.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.databinding.ActivityEditarProductoBinding;

import com.app.mipedido.utils.CategoriasManager;
import com.app.mipedido.utils.ImagenesProducto;
import com.google.android.material.chip.Chip;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class EditarProductoActivity extends AppCompatActivity {

    private ActivityEditarProductoBinding binding;

    private ProductoRepository repository;
    private Producto producto;

    private String imagenSeleccionada = "";

    private ActivityResultLauncher<Intent> launcher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        binding = ActivityEditarProductoBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        binding.btnVolver.setOnClickListener(v -> finish());

        repository = new ProductoRepository(this);

        configurarGaleria();

        int id = getIntent().getIntExtra("id", 0);

        producto = repository.obtenerPorId(id);

        cargarCategorias();

        if(producto != null){
            cargarDatos();
        }

        binding.btnGuardar.setOnClickListener(
                v -> actualizarProducto()
        );
    }

    private String obtenerGenero() {

        int id = binding.chipGroupGenero
                .getCheckedChipId();

        if (id == R.id.chipGeneroHombre)
            return "Hombre";

        if (id == R.id.chipGeneroMujer)
            return "Mujer";

        return "Unisex";
    }

    private void cargarCategorias() {
        binding.chipGroupCategoria.removeAllViews();

        List<String> categorias = new ArrayList<>(
                new CategoriasManager(this).obtener()
        );

        String actual = producto == null ? "" : producto.getCategoria();
        if (actual != null
                && !actual.isEmpty()
                && !categorias.contains(actual)) {
            categorias.add(actual);
        }

        for (String categoria : categorias) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setText(categoria);
            chip.setCheckable(true);
            chip.setClickable(true);
            binding.chipGroupCategoria.addView(chip);
        }
    }

    private void seleccionarCategoria(String nombre) {
        if (nombre == null || nombre.isEmpty()) {
            return;
        }
        for (int i = 0; i < binding.chipGroupCategoria.getChildCount(); i++) {
            View vista = binding.chipGroupCategoria.getChildAt(i);
            if (vista instanceof Chip
                    && nombre.equals(((Chip) vista).getText().toString())) {
                ((Chip) vista).setChecked(true);
                return;
            }
        }
    }

    private String obtenerCategoria() {
        int id = binding.chipGroupCategoria.getCheckedChipId();
        if (id == View.NO_ID) {
            return "";
        }
        View vista = binding.chipGroupCategoria.findViewById(id);
        return vista instanceof Chip
                ? ((Chip) vista).getText().toString()
                : "";
    }

    private void cargarDatos() {

        binding.etNombre.setText(
                producto.getNombre()
        );

        binding.etSku.setText(
                producto.getSku()
        );

        binding.etDescripcion.setText(
                producto.getDescripcion()
        );

        binding.etTallas.setText(
                producto.getTallas()
        );

        binding.etColores.setText(
                producto.getColores()
        );

        binding.etPrecio.setText(
                String.valueOf(producto.getPrecio())
        );

        binding.etStock.setText(
                String.valueOf(producto.getStock())
        );

        binding.etMinimo.setText(
                String.valueOf(producto.getStockMinimo())
        );

        imagenSeleccionada = producto.getImagen();

        cargarImagen(binding.imgProducto, imagenSeleccionada);

        binding.chipGroupGenero.check(
                "Hombre".equals(producto.getGenero())
                        ? R.id.chipGeneroHombre
                        : "Mujer".equals(producto.getGenero())
                        ? R.id.chipGeneroMujer
                        : R.id.chipGeneroUnisex
        );

        binding.chipGroupGenero.check("Hombre".equals(producto.getGenero())
                ? R.id.chipGeneroHombre : "Mujer".equals(producto.getGenero())
                ? R.id.chipGeneroMujer : R.id.chipGeneroUnisex);
        seleccionarCategoria(producto.getCategoria());
    }


    private void configurarGaleria() {

        launcher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode()
                            != Activity.RESULT_OK) {
                        return;
                    }

                    Intent data = result.getData();

                    if (data == null
                            || data.getData() == null) {
                        return;
                    }

                    Uri uri = data.getData();

                    binding.btnImagen.setEnabled(false);
                    binding.btnGuardar.setEnabled(false);

                    new Thread(() -> {

                        try {

                            String imagenPreparada =
                                    ImagenesProducto
                                            .prepararImagenLocal(
                                                    getApplicationContext(),
                                                    uri
                                            );

                            runOnUiThread(() -> {

                                if (isFinishing()
                                        || isDestroyed()) {
                                    return;
                                }

                                imagenSeleccionada =
                                        imagenPreparada;

                                binding.imgProducto.setImageURI(
                                        Uri.parse(imagenSeleccionada)
                                );

                                binding.btnImagen.setEnabled(true);
                                binding.btnGuardar.setEnabled(true);

                            });

                        } catch (Exception e) {

                            Log.e(
                                    "MiPedidoImagen",
                                    "Error preparando imagen",
                                    e
                            );

                            runOnUiThread(() -> {

                                if (isFinishing()
                                        || isDestroyed()) {
                                    return;
                                }

                                binding.btnImagen.setEnabled(true);
                                binding.btnGuardar.setEnabled(true);

                                Toast.makeText(
                                        this,
                                        "Imagen invalida o no compatible",
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                        }

                    }).start();
                }
        );

        binding.btnImagen.setOnClickListener(v -> {

            Intent intent = new Intent(
                    Intent.ACTION_OPEN_DOCUMENT
            );

            intent.addCategory(
                    Intent.CATEGORY_OPENABLE
            );

            intent.setType("image/*");

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            launcher.launch(intent);
        });
    }


    private void actualizarProducto() {

        try {

            producto.setNombre(
                    binding.etNombre
                            .getText()
                            .toString()
            );

            producto.setSku(
                    binding.etSku
                            .getText()
                            .toString()
            );

            producto.setDescripcion(
                    binding.etDescripcion
                            .getText()
                            .toString()
            );

            producto.setTallas(
                    binding.etTallas
                            .getText()
                            .toString()
            );

            producto.setColores(
                    binding.etColores
                            .getText()
                            .toString()
            );

            producto.setCategoria(
                    obtenerCategoria()
            );

            producto.setGenero(
                    obtenerGenero()
            );

            producto.setPrecio(
                    Double.parseDouble(
                            binding.etPrecio
                                    .getText()
                                    .toString()
                    )
            );

            producto.setStock(
                    Integer.parseInt(
                            binding.etStock
                                    .getText()
                                    .toString()
                    )
            );

            producto.setStockMinimo(
                    Integer.parseInt(
                            binding.etMinimo
                                    .getText()
                                    .toString()
                    )
            );

            producto.setImagen(
                    imagenSeleccionada
            );

            repository.actualizar(producto);

            Toast.makeText(
                    this,
                    "Producto actualizado",
                    Toast.LENGTH_SHORT
            ).show();

            finish();

        } catch (Exception e){

            Toast.makeText(
                    this,
                    "Complete todos los campos",
                    Toast.LENGTH_SHORT
            ).show();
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
            }
        } catch (Exception e) {
            view.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }
}
