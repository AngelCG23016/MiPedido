package com.app.mipedido.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.activities.HomeActivity;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.databinding.FragmentAgregarProductoBinding;
import com.app.mipedido.utils.CategoriasManager;
import com.app.mipedido.utils.ImagenesProducto;

import com.google.android.material.chip.Chip;

import java.util.List;

public class AgregarProductoFragment extends Fragment {

    private FragmentAgregarProductoBinding binding;

    private CategoriasManager categoriasManager;

    private String imagenSeleccionada = "";

    private boolean preparandoImagen = false;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<Intent> launcher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode()
                                != Activity.RESULT_OK) {
                            return;
                        }

                        Intent data = result.getData();

                        if (data == null
                                || data.getData() == null
                                || binding == null
                                || !isAdded()) {
                            return;
                        }

                        prepararImagen(data.getData());
                    }
            );

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        binding = FragmentAgregarProductoBinding.inflate(
                inflater,
                container,
                false
        );

        categoriasManager =
                new CategoriasManager(requireContext());

        configurarGaleria();

        cargarCategorias();

        binding.btnGuardar.setOnClickListener(
                v -> guardar()
        );

        return binding.getRoot();
    }

    @Override
    public void onResume() {

        super.onResume();

        if (binding != null) {

            cargarCategorias();

            sincronizarCategorias();
        }
    }
    private void configurarGaleria() {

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

        Context contexto = requireContext()
                .getApplicationContext();

        FragmentAgregarProductoBinding vistaActual =
                binding;

        preparandoImagen = true;

        binding.btnImagen.setEnabled(false);
        binding.btnGuardar.setEnabled(false);

        new Thread(() -> {

            try {

                String imagenPreparada =
                        ImagenesProducto.prepararImagenLocal(
                                contexto,
                                uri
                        );

                handler.post(() -> {

                    if (!isAdded()
                            || binding == null
                            || binding != vistaActual) {
                        return;
                    }

                    imagenSeleccionada = imagenPreparada;

                    binding.imgProducto.setImageURI(
                            Uri.parse(imagenSeleccionada)
                    );

                    preparandoImagen = false;

                    binding.btnImagen.setEnabled(true);
                    binding.btnGuardar.setEnabled(true);
                });

            } catch (Exception e) {

                Log.e(
                        "MiPedidoImagen",
                        "Error preparando imagen",
                        e
                );

                handler.post(() -> {

                    if (!isAdded()
                            || binding == null
                            || binding != vistaActual) {
                        return;
                    }

                    preparandoImagen = false;

                    binding.btnImagen.setEnabled(true);
                    binding.btnGuardar.setEnabled(true);

                    Toast.makeText(
                            requireContext(),
                            "Imagen inválida o no compatible",
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

        }).start();
    }

    private void sincronizarCategorias() {

        FragmentAgregarProductoBinding vistaActual =
                binding;

        CategoriasManager manager = categoriasManager;

        new Thread(() -> {

            try {

                manager.sincronizar();

                handler.post(() -> {

                    if (!isAdded()
                            || binding == null
                            || binding != vistaActual) {
                        return;
                    }

                    cargarCategorias();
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

    private void cargarCategorias() {

        if (binding == null) {
            return;
        }

        String seleccionada = obtenerCategoria();

        List<String> categorias =
                categoriasManager.obtener();

        binding.chipGroupCategoria.removeAllViews();

        binding.chipGroupCategoria.setSingleSelection(true);

        binding.chipGroupCategoria
                .setSelectionRequired(false);

        for (String categoria : categorias) {

            Chip chip = new Chip(requireContext());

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

    private void guardar() {

        if (binding == null || preparandoImagen) {
            return;
        }

        String nombre = binding.etNombre.getText()
                .toString().trim();

        String sku = binding.etSku.getText()
                .toString().trim();

        String descripcion =
                binding.etDescripcion.getText()
                        .toString().trim();

        String tallas = binding.etTallas.getText()
                .toString().trim();

        String colores = binding.etColores.getText()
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
                    requireContext(),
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
                    requireContext(),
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

            Producto producto = new Producto();

            producto.setNombre(nombre);

            producto.setSku(sku);

            producto.setDescripcion(descripcion);

            producto.setTallas(tallas);

            producto.setColores(colores);

            producto.setCategoria(categoria);

            producto.setGenero(genero);

            producto.setPrecio(precio);

            producto.setStock(stock);

            producto.setStockMinimo(stockMinimo);

            producto.setImagen(imagenSeleccionada);

            ProductoRepository repository =
                    new ProductoRepository(requireContext());

            repository.insertar(producto);

            Toast.makeText(
                    requireContext(),
                    "Producto guardado",
                    Toast.LENGTH_SHORT
            ).show();

            limpiar();

            if (requireActivity() instanceof HomeActivity) {

                ((HomeActivity) requireActivity())
                        .irACatalogo();
            }

        } catch (Exception e) {

            Log.e(
                    "MiPedidoProducto",
                    "Error al guardar",
                    e
            );

            Toast.makeText(
                    requireContext(),
                    "No se pudo guardar el producto",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void limpiar() {

        binding.chipGroupCategoria.clearCheck();

        binding.chipGroupGenero.check(
                R.id.chipGeneroUnisex
        );

        binding.etNombre.setText("");

        binding.etSku.setText("");

        binding.etDescripcion.setText("");

        binding.etTallas.setText("");

        binding.etColores.setText("");

        binding.etPrecio.setText("");

        binding.etStock.setText("");

        binding.etMinimo.setText("");

        binding.imgProducto.setImageDrawable(null);

        imagenSeleccionada = "";
    }

    @Override
    public void onDestroyView() {

        super.onDestroyView();

        preparandoImagen = false;

        binding = null;
    }
}
