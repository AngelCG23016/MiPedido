package com.app.mipedido.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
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

import java.util.ArrayList;
import java.util.List;

public class EditarProductoActivity extends AppCompatActivity {

    private ActivityEditarProductoBinding binding;

    private ProductoRepository repository;
    private CategoriasManager categoriasManager;

    private Producto producto;

    private String imagenSeleccionada = "";

    private boolean preparandoImagen = false;
    private boolean imagenModificada = false;
    private boolean categoriasActualizadas = false;

    private int stockInicial;

    private ActivityResultLauncher<Intent> launcher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        binding = ActivityEditarProductoBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        binding.btnVolver.setOnClickListener(
                v -> finish()
        );

        repository = new ProductoRepository(this);

        categoriasManager = new CategoriasManager(this);

        configurarGaleria();

        int id = getIntent().getIntExtra("id", 0);

        producto = repository.obtenerPorId(id);

        if (producto == null) {

            Toast.makeText(
                    this,
                    "El producto ya no existe",
                    Toast.LENGTH_LONG
            ).show();

            finish();

            return;
        }

        stockInicial = producto.getStock();

        cargarCategorias(producto.getCategoria());

        cargarDatos();

        binding.btnGuardar.setOnClickListener(
                v -> actualizarProducto()
        );

        sincronizarCategorias();
    }

    private String obtenerGenero() {

        int id = binding.chipGroupGenero
                .getCheckedChipId();

        if (id == R.id.chipGeneroHombre) {
            return "Hombre";
        }

        if (id == R.id.chipGeneroMujer) {
            return "Mujer";
        }

        return "Unisex";
    }

    private void cargarCategorias(String seleccionada) {

        List<String> categorias = new ArrayList<>(
                categoriasManager.obtener()
        );

        if (!categoriasActualizadas
                && seleccionada != null
                && !seleccionada.isEmpty()
                && !categorias.contains(seleccionada)) {

            categorias.add(seleccionada);
        }

        binding.chipGroupCategoria.removeAllViews();

        binding.chipGroupCategoria.setSingleSelection(true);

        binding.chipGroupCategoria
                .setSelectionRequired(false);

        for (String categoria : categorias) {

            Chip chip = new Chip(this);

            chip.setId(View.generateViewId());

            chip.setText(categoria);

            chip.setCheckable(true);

            chip.setClickable(true);

            binding.chipGroupCategoria.addView(chip);

            if (categoria.equals(seleccionada)) {

                binding.chipGroupCategoria.check(
                        chip.getId()
                );
            }
        }
    }
    private void sincronizarCategorias() {

        new Thread(() -> {

            try {

                categoriasManager.sincronizar();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    String seleccionada =
                            obtenerCategoria();

                    categoriasActualizadas = true;

                    cargarCategorias(seleccionada);

                    if (!seleccionada.isEmpty()
                            && obtenerCategoria().isEmpty()) {

                        Toast.makeText(
                                this,
                                "La categoría anterior ya no está disponible. "
                                        + "Selecciona una categoría.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (Exception e) {

                Log.w(
                        "MiPedidoCategorias",
                        "Utilizando categorías locales",
                        e
                );
            }

        }).start();
    }

    private String obtenerCategoria() {

        int id = binding.chipGroupCategoria
                .getCheckedChipId();

        if (id == View.NO_ID) {
            return "";
        }

        View vista = binding.chipGroupCategoria
                .findViewById(id);

        return vista instanceof Chip
                ? ((Chip) vista).getText()
                .toString().trim()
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

        cargarImagen(
                binding.imgProducto,
                imagenSeleccionada
        );

        binding.chipGroupGenero.check(

                "Hombre".equals(producto.getGenero())
                        ? R.id.chipGeneroHombre

                        : "Mujer".equals(producto.getGenero())
                        ? R.id.chipGeneroMujer

                        : R.id.chipGeneroUnisex
        );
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

                    prepararImagen(data.getData());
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

    private void prepararImagen(Uri uri) {

        preparandoImagen = true;

        binding.btnImagen.setEnabled(false);
        binding.btnGuardar.setEnabled(false);

        new Thread(() -> {

            try {

                String imagenPreparada =
                        ImagenesProducto.prepararImagenLocal(
                                getApplicationContext(),
                                uri
                        );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    imagenSeleccionada = imagenPreparada;

                    imagenModificada = true;

                    preparandoImagen = false;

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

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    preparandoImagen = false;

                    binding.btnImagen.setEnabled(true);
                    binding.btnGuardar.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Imagen inválida o no compatible",
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

        }).start();
    }

    private boolean validarOpciones(String texto) {

        if (texto.isEmpty()) {
            return true;
        }

        String[] opciones = texto.split(",", -1);

        if (opciones.length > 30) {
            return false;
        }

        for (String opcion : opciones) {

            String valor = opcion.trim();

            if (valor.isEmpty()
                    || valor.length() > 50
                    || valor.contains("\n")
                    || valor.contains("\r")) {

                return false;
            }
        }

        return true;
    }

    private void actualizarProducto() {

        if (producto == null || preparandoImagen) {
            return;
        }

        String nombre = binding.etNombre.getText()
                .toString().trim();

        String sku = binding.etSku.getText()
                .toString().trim();

        String descripcion =
                binding.etDescripcion.getText()
                        .toString().trim();

        String tallas =
                binding.etTallas.getText()
                        .toString().trim();

        String colores =
                binding.etColores.getText()
                        .toString().trim();

        String categoria = obtenerCategoria();

        String genero = obtenerGenero();

        String textoPrecio = binding.etPrecio.getText()
                .toString().trim();

        String textoStock = binding.etStock.getText()
                .toString().trim();

        String textoMinimo = binding.etMinimo.getText()
                .toString().trim();

        if (nombre.length() < 2
                || nombre.length() > 100) {

            binding.etNombre.setError(
                    "Ingrese un nombre de 2 a 100 caracteres"
            );

            return;
        }

        if (!sku.matches("[A-Za-z0-9_-]{2,40}")) {

            binding.etSku.setError(
                    "Ingrese un SKU válido, sin espacios"
            );

            return;
        }

        if (categoria.isEmpty()) {

            Toast.makeText(
                    this,
                    "Debes seleccionar una categoría",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (descripcion.length() > 2000) {

            binding.etDescripcion.setError(
                    "Máximo 2000 caracteres"
            );

            return;
        }

        if (!validarOpciones(tallas)) {

            binding.etTallas.setError(
                    "Ingrese tallas válidas separadas por comas"
            );

            return;
        }

        if (!validarOpciones(colores)) {

            binding.etColores.setError(
                    "Ingrese colores válidos separados por comas"
            );

            return;
        }

        if (tallas.isEmpty()) {
            tallas = "S,M,L,XL";
        }

        if (colores.isEmpty()) {
            colores = "Negro,Blanco,Azul";
        }

        if (textoPrecio.isEmpty()) {

            binding.etPrecio.setError(
                    "Ingrese el precio"
            );

            return;
        }

        if (textoStock.isEmpty()) {

            binding.etStock.setError(
                    "Ingrese el stock"
            );

            return;
        }

        if (textoMinimo.isEmpty()) {

            binding.etMinimo.setError(
                    "Ingrese el stock mínimo"
            );

            return;
        }

        double precio;
        int stock;
        int stockMinimo;

        try {

            precio = Double.parseDouble(textoPrecio);

            stock = Integer.parseInt(textoStock);

            stockMinimo = Integer.parseInt(textoMinimo);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Ingrese valores numéricos válidos",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (!Double.isFinite(precio)
                || precio < 0
                || precio > 1000000) {

            binding.etPrecio.setError(
                    "Precio inválido"
            );

            return;
        }

        if (stock < 0 || stock > 1000000) {

            binding.etStock.setError(
                    "Stock inválido"
            );

            return;
        }

        if (stockMinimo < 0
                || stockMinimo > 1000000) {

            binding.etMinimo.setError(
                    "Stock mínimo inválido"
            );

            return;
        }

        try {

            Producto actual =
                    repository.obtenerPorId(
                            producto.getId()
                    );

            if (actual == null) {

                Toast.makeText(
                        this,
                        "El producto ya no existe",
                        Toast.LENGTH_LONG
                ).show();

                finish();

                return;
            }

            if (stock == stockInicial) {

                stock = actual.getStock();

            } else if (actual.getStock() != stockInicial) {

                stockInicial = actual.getStock();

                binding.etStock.setText(
                        String.valueOf(stockInicial)
                );

                binding.etStock.setError(
                        "El stock cambió. Revisa las existencias "
                                + "antes de guardar."
                );

                return;
            }

            actual.setNombre(nombre);

            actual.setSku(sku);

            actual.setDescripcion(descripcion);

            actual.setTallas(tallas);

            actual.setColores(colores);

            actual.setCategoria(categoria);

            actual.setGenero(genero);

            actual.setPrecio(precio);

            actual.setStock(stock);

            actual.setStockMinimo(stockMinimo);

            if (imagenModificada) {

                actual.setImagen(imagenSeleccionada);
            }

            repository.actualizar(actual);

            Toast.makeText(
                    this,
                    "Producto actualizado",
                    Toast.LENGTH_SHORT
            ).show();

            finish();

        } catch (Exception e) {

            Log.e(
                    "MiPedidoProducto",
                    "Error actualizando producto",
                    e
            );

            Toast.makeText(
                    this,
                    "No se pudo actualizar el producto",
                    Toast.LENGTH_LONG
            ).show();
        }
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

            if (valor != null && !valor.isEmpty()) {

                view.setImageURI(
                        Uri.parse(valor)
                );

            } else {

                view.setImageResource(
                        R.drawable.ic_inventory_24
                );
            }

        } catch (Exception e) {

            view.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );
        }
    }
}
