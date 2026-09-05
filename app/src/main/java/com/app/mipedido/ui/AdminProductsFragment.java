package com.app.mipedido.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.adapter.ProductAdapter;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.viewmodel.AdminViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class AdminProductsFragment extends Fragment {
    private AdminViewModel vm;
    private ProductAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_products, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(this).get(AdminViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvProductos);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ProductAdapter(this::showEditDialog);
        rv.setAdapter(adapter);
        vm.products.observe(getViewLifecycleOwner(), adapter::setItems);
        vm.message.observe(getViewLifecycleOwner(), m -> {
            if (m != null) {
                Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show();
            }
        });

        FloatingActionButton fab = view.findViewById(R.id.btnAgregarProducto);
        fab.setOnClickListener(v -> showEditDialog(null));
        vm.loadProducts();
    }

    private void showEditDialog(Product product) {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_product, null);
        EditText etNombre = content.findViewById(R.id.etNombre);
        EditText etDescripcion = content.findViewById(R.id.etDescripcion);
        EditText etPrecio = content.findViewById(R.id.etPrecio);
        EditText etStock = content.findViewById(R.id.etStock);
        EditText etTallas = content.findViewById(R.id.etTallas);
        EditText etColores = content.findViewById(R.id.etColores);
        EditText etCategoria = content.findViewById(R.id.etCategoria);

        boolean edit = product != null;
        if (edit) {
            etNombre.setText(product.nombre);
            etDescripcion.setText(product.descripcion);
            etPrecio.setText(String.valueOf(product.precio));
            etStock.setText(String.valueOf(product.stock));
            etTallas.setText(product.tallas);
            etColores.setText(product.colores);
            etCategoria.setText(product.categoriaNombre);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(edit ? "Editar producto" : "Nuevo producto")
                .setView(content)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    Product p = edit ? product : new Product();
                    p.nombre = etNombre.getText().toString();
                    p.descripcion = etDescripcion.getText().toString();
                    p.precio = toDouble(etPrecio.getText().toString());
                    p.stock = toInt(etStock.getText().toString());
                    p.tallas = etTallas.getText().toString();
                    p.colores = etColores.getText().toString();
                    p.categoriaNombre = etCategoria.getText().toString();
                    vm.saveProduct(p, edit);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private double toDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int toInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}