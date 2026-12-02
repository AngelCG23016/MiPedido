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
import com.app.mipedido.utils.CategoriasManager;
import com.app.mipedido.utils.PrefManager;
import com.google.android.material.chip.Chip;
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

    private String tallaSeleccionada = "";

    private String colorSeleccionado = "";

    private double precioMin = 0d;

    private double precioMax = Double.MAX_VALUE;

    private boolean soloEnStock = false;

    private boolean soloPocasUnidades = false;

    private String textoBusqueda = "";

    private final ActivityResultLauncher<Intent> filtrosLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() != Activity.RESULT_OK
                                || result.getData() == null) {
                            return;
                        }

                        Intent data = result.getData();

                        String genero = data.getStringExtra("genero");
                        if (genero != null) {
                            seleccionarGenero(genero);
                        }

                        tallaSeleccionada = valor(data.getStringExtra("talla"));
                        colorSeleccionado = valor(data.getStringExtra("color"));
                        precioMin = data.getDoubleExtra("precioMin", 0d);
                        precioMax = data.getDoubleExtra("precioMax", Double.MAX_VALUE);
                        soloEnStock = data.getBooleanExtra("enStock", false);
                        soloPocasUnidades = data.getBooleanExtra("pocasUnidades", false);

                        aplicarFiltros();
                    }
            );

    private String valor(String texto) {
        return texto == null ? "" : texto;
    }

    private boolean contiene(String csv, String buscado) {
        if (buscado == null || buscado.isEmpty()) {
            return true;
        }
        if (csv == null || csv.isEmpty()) {
            return false;
        }
        String objetivo = buscado.toLowerCase(Locale.ROOT);
        for (String parte : csv.split(",")) {
            if (parte.trim().toLowerCase(Locale.ROOT).equals(objetivo)) {
                return true;
            }
        }
        return false;
    }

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
                    marcarCategoria(categoria);
                    filtrarCategoria(categoria);
                    View chip = buscarChip(categoria);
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
        cargarCategorias();
        binding.btnFiltros.setOnClickListener(v -> abrirFiltros());
    }

    private void cargarCategorias() {
        binding.chipGroupCategorias.removeAllViews();

        List<String> categorias = new ArrayList<>();
        categorias.add("Todos");
        for (String categoria : new CategoriasManager(requireContext()).obtener()) {
            if (!categorias.contains(categoria)) {
                categorias.add(categoria);
            }
        }

        for (String categoria : categorias) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText("Todos".equals(categoria) ? "Todo" : categoria);
            chip.setTag(categoria);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setChecked(categoria.equals(categoriaSeleccionada));
            chip.setOnClickListener(v -> {
                marcarCategoria(categoria);
                filtrarCategoria(categoria);
            });
            binding.chipGroupCategorias.addView(chip);
        }
    }

    private void marcarCategoria(String categoria) {
        for (int i = 0; i < binding.chipGroupCategorias.getChildCount(); i++) {
            View vista = binding.chipGroupCategorias.getChildAt(i);
            if (vista instanceof Chip) {
                Chip chip = (Chip) vista;
                chip.setChecked(categoria.equals(chip.getTag()));
            }
        }
    }

    private View buscarChip(String categoria) {
        for (int i = 0; i < binding.chipGroupCategorias.getChildCount(); i++) {
            View vista = binding.chipGroupCategorias.getChildAt(i);
            if (vista instanceof Chip
                    && categoria.equals(((Chip) vista).getTag())) {
                return vista;
            }
        }
        return null;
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

            boolean coincideTalla =
                    contiene(producto.getTallas(), tallaSeleccionada);

            boolean coincideColor =
                    contiene(producto.getColores(), colorSeleccionado);

            boolean coincidePrecio =
                    producto.getPrecio() >= precioMin
                            && producto.getPrecio() <= precioMax;

            boolean coincideStock =
                    !soloEnStock || producto.getStock() > 0;

            boolean coincidePocas =
                    !soloPocasUnidades
                            || (producto.getStock() > 0
                            && producto.getStock() <= producto.getStockMinimo());

            if (coincideCategoria
                    && coincideBusqueda
                    && coincideGenero
                    && coincideTalla
                    && coincideColor
                    && coincidePrecio
                    && coincideStock
                    && coincidePocas) {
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
        tallaSeleccionada = "";
        colorSeleccionado = "";
        precioMin = 0d;
        precioMax = Double.MAX_VALUE;
        soloEnStock = false;
        soloPocasUnidades = false;
        textoBusqueda = "";

        super.onDestroyView();
    }
}
