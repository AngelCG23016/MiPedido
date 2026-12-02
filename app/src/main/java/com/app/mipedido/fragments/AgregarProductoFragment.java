package com.app.mipedido.fragments;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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

import com.app.mipedido.utils.ImagenesProducto;
import android.content.Context;
import android.util.Log;

public class AgregarProductoFragment extends Fragment {

    private FragmentAgregarProductoBinding binding;

    private String imagenSeleccionada = "";

    private ActivityResultLauncher<Intent> launcher;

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

        configurarGaleria();

        binding.btnGuardar.setOnClickListener(v -> guardar());

        return binding.getRoot();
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

                    Context contexto =
                            requireContext()
                                    .getApplicationContext();

                    binding.btnImagen.setEnabled(false);
                    binding.btnGuardar.setEnabled(false);

                    new Thread(() -> {

                        try {

                            String imagenPreparada =
                                    ImagenesProducto
                                            .prepararImagenLocal(
                                                    contexto,
                                                    uri
                                            );

                            new android.os.Handler(
                                    android.os.Looper.getMainLooper()
                            ).post(() -> {

                                if (!isAdded()
                                        || getView() == null) {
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

                            new android.os.Handler(
                                    android.os.Looper.getMainLooper()
                            ).post(() -> {

                                if (!isAdded()
                                        || getView() == null) {
                                    return;
                                }

                                binding.btnImagen.setEnabled(true);
                                binding.btnGuardar.setEnabled(true);

                                Toast.makeText(
                                        requireContext(),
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


    private String obtenerGenero() {

        int id = binding.chipGroupGenero
                .getCheckedChipId();

        if (id == R.id.chipGeneroHombre)
            return "Hombre";

        if (id == R.id.chipGeneroMujer)
            return "Mujer";

        return "Unisex";
    }

    private String obtenerCategoria() {

        int id =
                binding.chipGroupCategoria.getCheckedChipId();

        if(id == R.id.chipCamisas)
            return "Camisas";

        if(id == R.id.chipPantalones)
            return "Pantalones";

        if(id == R.id.chipShorts)
            return "Shorts";

        if(id == R.id.chipZapatos)
            return "Zapatos";

        if(id == R.id.chipChalecos)
            return "Chalecos";

        return "";
    }

    private void guardar() {

        try {

            Producto producto = new Producto();

            producto.setNombre(
                    binding.etNombre.getText().toString());

            producto.setSku(
                    binding.etSku.getText().toString());

            producto.setCategoria(
                    obtenerCategoria());

            producto.setGenero(
                    obtenerGenero());

            producto.setPrecio(
                    Double.parseDouble(
                            binding.etPrecio.getText().toString()
                    ));

            producto.setStock(
                    Integer.parseInt(
                            binding.etStock.getText().toString()
                    ));

            producto.setStockMinimo(
                    Integer.parseInt(
                            binding.etMinimo.getText().toString()
                    ));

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
                ((HomeActivity) requireActivity()).irACatalogo();
            }

        } catch (Exception e){

            Toast.makeText(
                    requireContext(),
                    "Complete todos los campos",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void limpiar() {
        binding.chipGroupGenero.check(R.id.chipGeneroUnisex);

        binding.chipGroupGenero.check(R.id.chipGeneroUnisex);

        binding.etNombre.setText("");
        binding.etSku.setText("");
        binding.etPrecio.setText("");
        binding.etStock.setText("");
        binding.etMinimo.setText("");

        binding.imgProducto.setImageDrawable(null);

        imagenSeleccionada = "";
    }
}