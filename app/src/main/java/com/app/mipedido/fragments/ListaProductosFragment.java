package com.app.mipedido.fragments;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.app.mipedido.Adapter.ProductoCatalogoAdapter;
import com.app.mipedido.R;
import com.app.mipedido.activities.FiltrosActivity;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.databinding.FragmentListaProductosBinding;
import com.app.mipedido.utils.PrefManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ListaProductosFragment extends Fragment {

    private FragmentListaProductosBinding binding;

    private ProductoCatalogoAdapter adapter;

    private final ArrayList<Producto> productos = new ArrayList<>();

    private final ArrayList<Producto> productosVisibles = new ArrayList<>();

    private String categoriaSeleccionada = "Todos";

    private String generoSeleccionado = "Todos";

    private String textoBusqueda = "";

    private final ActivityResultLauncher<Intent> filtrosLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() != Activity.RESULT_OK
                                || result.getData() == null) {
                            return;
                        }

                        String genero = result.getData()
                                .getStringExtra("genero");

                        if (genero != null) {
                            seleccionarGenero(genero);
                        }
                    }
            );

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentListaProductosBinding.inflate(
                inflater,
                container,
                false
        );

        PrefManager prefs = new PrefManager(requireContext());

        if (prefs.isAdmin()) {
            return crearVistaAdministrador();
        }

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        configurarRecyclerView();
        configurarGenero();
        configurarCategorias();
        configurarBuscador();
        observarProductos();
        getParentFragmentManager().setFragmentResultListener(
                "categoria_inicio", getViewLifecycleOwner(), (clave, resultado) -> {
                    String categoria = resultado.getString("categoria", "Todos");
                    int id;
                    switch (categoria) {
                        case "Camisas":
                            id = R.id.chipCamisas;
                            break;
                        case "Pantalones":
                            id = R.id.chipPantalones;
                            break;
                        case "Shorts":
                            id = R.id.chipShorts;
                            break;
                        case "Zapatos":
                            id = R.id.chipZapatos;
                            break;
                        case "Chalecos":
                            id = R.id.chipChalecos;
                            break;
                        default:
                            id = R.id.chipTodos;
                            break;
                    }
                    binding.chipGroupCategorias.check(id);
                    filtrarCategoria(categoria);
                    View chip = binding.getRoot().findViewById(id);
                    if (chip != null) {
                        chip.post(() -> chip.requestRectangleOnScreen(
                                new android.graphics.Rect(0, 0, chip.getWidth(), chip.getHeight()),
                                true
                        ));
                    }
                });
    }

    private void configurarRecyclerView() {
        binding.rvProductos.setLayoutManager(
                new GridLayoutManager(requireContext(), 2)
        );

        adapter = new ProductoCatalogoAdapter(
                requireContext(),
                productosVisibles
        );

        binding.rvProductos.setAdapter(adapter);
    }

    private void observarProductos() {
        ProductoRepository repository =
                new ProductoRepository(requireContext());

        repository.observarTodos().observe(
                getViewLifecycleOwner(),
                lista -> {
                    productos.clear();
                    if (lista != null) {
                        productos.addAll(lista);
                    }
                    aplicarFiltros();
                }
        );
    }

    private void configurarGenero() {

        binding.chipGroupGenero.setOnCheckedStateChangeListener(
                (group, ids) -> {

                    int id = group.getCheckedChipId();

                    if (id == R.id.chipGeneroHombre) {
                        generoSeleccionado = "Hombre";
                    } else if (id == R.id.chipGeneroMujer) {
                        generoSeleccionado = "Mujer";
                    } else if (id == R.id.chipGeneroUnisex) {
                        generoSeleccionado = "Unisex";
                    } else {
                        generoSeleccionado = "Todos";
                    }

                    aplicarFiltros();
                }
        );
    }

    private void seleccionarGenero(String genero) {

        if (binding == null) {
            return;
        }

        generoSeleccionado = genero;

        int id;

        switch (genero) {
            case "Hombre":
                id = R.id.chipGeneroHombre;
                break;
            case "Mujer":
                id = R.id.chipGeneroMujer;
                break;
            case "Unisex":
                id = R.id.chipGeneroUnisex;
                break;
            default:
                id = R.id.chipGeneroTodos;
                generoSeleccionado = "Todos";
                break;
        }

        binding.chipGroupGenero.check(id);
        aplicarFiltros();
    }

    private void configurarCategorias() {
        binding.chipTodos.setOnClickListener(
                v -> filtrarCategoria("Todos")
        );
        binding.chipCamisas.setOnClickListener(
                v -> filtrarCategoria("Camisas")
        );
        binding.btnFiltros.setOnClickListener(v -> abrirFiltros());
        binding.chipPantalones.setOnClickListener(
                v -> filtrarCategoria("Pantalones")
        );
        binding.chipShorts.setOnClickListener(
                v -> filtrarCategoria("Shorts")
        );
        binding.chipZapatos.setOnClickListener(
                v -> filtrarCategoria("Zapatos")
        );
        binding.chipChalecos.setOnClickListener(
                v -> filtrarCategoria("Chalecos")
        );
    }

    private void abrirFiltros() {
        filtrosLauncher.launch(
                new Intent(requireContext(), FiltrosActivity.class)
        );
    }

    private void configurarBuscador() {
        binding.etBuscar.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {
                        textoBusqueda = normalizar(s.toString());
                        aplicarFiltros();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );
    }

    private void filtrarCategoria(String categoria) {
        categoriaSeleccionada = categoria;
        aplicarFiltros();
    }

    private String normalizar(String texto) {
        return texto == null
                ? ""
                : texto.trim().toLowerCase(Locale.ROOT);
    }

    private void aplicarFiltros() {
        if (binding == null || adapter == null) {
            return;
        }

        productosVisibles.clear();

        for (Producto producto : ordenarPorSku(productos)) {
            boolean coincideCategoria =
                    "Todos".equals(categoriaSeleccionada)
                            || categoriaSeleccionada.equals(
                            producto.getCategoria()
                    );

            String texto = normalizar(
                    producto.getNombre() + " "
                            + producto.getSku() + " "
                            + producto.getCategoria() + " "
                            + producto.getGenero()
            );

            boolean coincideBusqueda =
                    textoBusqueda.isEmpty()
                            || texto.contains(textoBusqueda);

            boolean coincideGenero =
                    "Todos".equals(generoSeleccionado)
                            || generoSeleccionado.equals(
                            producto.getGenero()
                    )
                            || (!"Unisex".equals(generoSeleccionado)
                            && "Unisex".equals(producto.getGenero()));

            if (coincideCategoria
                    && coincideBusqueda
                    && coincideGenero) {
                productosVisibles.add(producto);
            }
        }

        adapter.notifyDataSetChanged();
        actualizarVista(productosVisibles);
    }

    private ArrayList<Producto> ordenarPorSku(List<Producto> lista) {
        ArrayList<Producto> ordenada = new ArrayList<>(lista);
        Collections.sort(ordenada, Comparator.comparing(Producto::getSku));
        return ordenada;
    }

    private void actualizarVista(List<Producto> lista) {
        boolean vacia = lista.isEmpty();

        binding.tvSinProductos.setText(
                "No se encontraron productos"
        );
        binding.tvSinProductos.setVisibility(
                vacia ? View.VISIBLE : View.GONE
        );
        binding.rvProductos.setVisibility(
                vacia ? View.GONE : View.VISIBLE
        );
        binding.tvResultados.setText(
                lista.size() == 1 ? "1 prenda" : lista.size() + " prendas"
        );
    }

    private View crearVistaAdministrador() {
        FloatingActionButton fab =
                new FloatingActionButton(requireContext());

        fab.setImageResource(R.drawable.ic_add_24);

        FrameLayout contenedor =
                new FrameLayout(requireContext());

        View contenido = binding.getRoot();

        android.view.ViewParent padre =
                contenido.getParent();

        if (padre instanceof ViewGroup) {
            ((ViewGroup) padre).removeView(contenido);
        }

        contenedor.addView(
                contenido,
                new FrameLayout.LayoutParams(-1, -1)
        );

        int dimension = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                56,
                getResources().getDisplayMetrics()
        );

        FrameLayout.LayoutParams fabParams =
                new FrameLayout.LayoutParams(
                        dimension,
                        dimension,
                        Gravity.BOTTOM | Gravity.END
                );

        fabParams.setMargins(16, 16, 24, 24);

        contenedor.addView(fab, fabParams);

        fab.setOnClickListener(v ->
                requireActivity()
                        .getSupportFragmentManager()
                        .beginTransaction()
                        .replace(
                                R.id.fragment_container,
                                new AgregarProductoFragment()
                        )
                        .addToBackStack("productos")
                        .commit()
        );

        return contenedor;
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.rvProductos.setAdapter(null);
        }

        adapter = null;
        binding = null;
        productos.clear();
        productosVisibles.clear();
        categoriaSeleccionada = "Todos";
        generoSeleccionado = "Todos";
        textoBusqueda = "";

        super.onDestroyView();
    }
}
