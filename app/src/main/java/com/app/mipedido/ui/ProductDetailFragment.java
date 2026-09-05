package com.app.mipedido.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.app.mipedido.R;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.repository.ProductRepository;
import com.app.mipedido.viewmodel.CartViewModel;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ProductDetailFragment extends Fragment {
    private ProductRepository repo;
    private CartViewModel cartVm;
    private ImageView img;
    private TextView nombre;
    private TextView precio;
    private TextView descripcion;
    private TextView stock;
    private Spinner spTalla;
    private Spinner spColor;
    private Product product;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_product_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        long productId = getArguments() != null ? getArguments().getLong("productId") : 0;
        repo = new ProductRepository(requireContext());
        cartVm = new ViewModelProvider(requireActivity()).get(CartViewModel.class);

        img = view.findViewById(R.id.imgDetalle);
        nombre = view.findViewById(R.id.tvDetalleNombre);
        precio = view.findViewById(R.id.tvDetallePrecio);
        descripcion = view.findViewById(R.id.tvDetalleDescripcion);
        stock = view.findViewById(R.id.tvDetalleStock);
        spTalla = view.findViewById(R.id.spTalla);
        spColor = view.findViewById(R.id.spColor);
        Button agregar = view.findViewById(R.id.btnAgregar);

        repo.getProduct(productId).observe(getViewLifecycleOwner(), p -> {
            if (p != null) {
                product = p;
                render(p);
            }
        });
        cartVm.message.observe(getViewLifecycleOwner(), m -> {
            if (m != null) {
                Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show();
            }
        });
        agregar.setOnClickListener(v -> addToCart());
    }

    private void render(Product p) {
        Glide.with(this).load(p.imagenUrl).into(img);
        nombre.setText(p.nombre);
        precio.setText(String.format(Locale.US, "S/ %.2f", p.precio));
        descripcion.setText(p.descripcion);
        stock.setText("Stock: " + p.stock);
        List<String> tallas = splitOr(p.tallas, Arrays.asList("S", "M", "L", "XL"));
        List<String> colores = splitOr(p.colores, Arrays.asList("Negro", "Blanco", "Azul", "Rojo"));
        setSpinner(spTalla, tallas);
        setSpinner(spColor, colores);
    }

    private List<String> splitOr(String raw, List<String> fallback) {
        if (raw != null && !raw.isEmpty()) {
            List<String> out = new ArrayList<>();
            for (String s : raw.split(",")) {
                if (!s.trim().isEmpty()) {
                    out.add(s.trim());
                }
            }
            if (!out.isEmpty()) {
                return out;
            }
        }
        return fallback;
    }

    private void setSpinner(Spinner spinner, List<String> options) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void addToCart() {
        if (product == null || spTalla.getSelectedItem() == null || spColor.getSelectedItem() == null) {
            return;
        }
        cartVm.addToCart(product, spTalla.getSelectedItem().toString(), spColor.getSelectedItem().toString());
    }
}