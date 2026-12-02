package com.app.mipedido.fragments;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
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
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ListaProductosFragment extends Fragment {

    private FragmentListaProductosBinding binding;

    private ProductoCatalogoAdapter adapter;

    private CategoriasManager categoriasManager;

    private final ArrayList<Producto> productos =
            new ArrayList<>();

    private final ArrayList<Producto> productosVisibles =
            new ArrayList<>();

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

                        if (result.getResultCode()
                                != Activity.RESULT_OK
                                || result.getData() == null) {
                            return;
                        }

                        Intent data = result.getData();

                        tallaSeleccionada = valor(
                                data.getStringExtra("talla")
                        );

                        colorSeleccionado = valor(
                                data.getStringExtra("color")
                        );

                        precioMin = data.getDoubleExtra(
                                "precioMin", 0d
                        );

                        precioMax = data.getDoubleExtra(
                                "precioMax", Double.MAX_VALUE
                        );

                        soloEnStock = data.getBooleanExtra(
                                "enStock", false
                        );

                        soloPocasUnidades = data.getBooleanExtra(
                                "pocasUnidades", false
                        );

                        if (!Double.isFinite(precioMin)
                                || precioMin < 0) {

                            precioMin = 0d;
                        }

                        if (!Double.isFinite(precioMax)
                                || precioMax < precioMin) {

                            precioMax = Double.MAX_VALUE;
                        }

                        String genero =
                                data.getStringExtra("genero");

                        if (genero != null) {

                            seleccionarGenero(genero);
                        }

                        aplicarFiltros();
                    }
            );

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        binding = FragmentListaProductosBinding.inflate(
                inflater,
                container,
                false
        );

        categoriasManager =
                new CategoriasManager(requireContext());

        if (new PrefManager(requireContext()).isAdmin()) {

            return crearVistaAdministrador();
        }

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        configurarRecyclerView();

        configurarGenero();

        configurarCategorias();

        configurarBuscador();

        observarProductos();

        getParentFragmentManager()
                .setFragmentResultListener(

                        "categoria_inicio",

                        getViewLifecycleOwner(),

                        (clave, resultado) -> {

                            String categoria =
                                    resultado.getString(
                                            "categoria",
                                            "Todos"
                                    );

                            categoriaSeleccionada = categoria;

                            cargarCategorias();

                            aplicarFiltros();

                            View chip = buscarChip(categoria);

                            if (chip != null) {

                                chip.post(() ->
                                        chip.requestRectangleOnScreen(
                                                new android.graphics.Rect(
                                                        0,
                                                        0,
                                                        chip.getWidth(),
                                                        chip.getHeight()
                                                ),
                                                true
                                        )
                                );
                            }
                        }
                );
    }

    @Override
    public void onResume() {

        super.onResume();

        if (binding != null) {

            cargarCategorias();

            sincronizarCategorias();

            ProductoRepository
                    .solicitarActualizacionCatalogo(
                            requireContext()
                    );
        }
    }

    private void configurarRecyclerView() {

        binding.rvProductos.setLayoutManager(

                new GridLayoutManager(
                        requireContext(),
                        2
                )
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

                    cargarCategorias();

                    aplicarFiltros();
                }
        );
    }

    private void configurarGenero() {

        binding.chipGroupGenero
                .setSingleSelection(true);

        binding.chipGroupGenero
                .setSelectionRequired(true);

        binding.chipGroupGenero
                .setOnCheckedStateChangeListener(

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

        seleccionarGenero(generoSeleccionado);
    }

    private void seleccionarGenero(String genero) {

        int id;

        switch (valor(genero)) {

            case "Hombre":

                generoSeleccionado = "Hombre";

                id = R.id.chipGeneroHombre;

                break;

            case "Mujer":

                generoSeleccionado = "Mujer";

                id = R.id.chipGeneroMujer;

                break;

            case "Unisex":

                generoSeleccionado = "Unisex";

                id = R.id.chipGeneroUnisex;

                break;

            default:

                generoSeleccionado = "Todos";

                id = R.id.chipGeneroTodos;

                break;
        }

        if (binding != null) {

            binding.chipGroupGenero.check(id);
        }

        aplicarFiltros();
    }
    private void configurarCategorias() {

        binding.chipGroupCategorias
                .setSingleSelection(true);

        binding.chipGroupCategorias
                .setSelectionRequired(true);

        cargarCategorias();

        binding.btnFiltros.setOnClickListener(
                v -> abrirFiltros()
        );
    }

    private void sincronizarCategorias() {

        FragmentListaProductosBinding vistaActual =
                binding;

        CategoriasManager manager =
                categoriasManager;

        new Thread(() -> {

            try {

                manager.sincronizar();

                android.os.Handler handler =
                        new android.os.Handler(
                                android.os.Looper.getMainLooper()
                        );

                handler.post(() -> {

                    if (!isAdded()
                            || binding == null
                            || binding != vistaActual) {

                        return;
                    }

                    cargarCategorias();

                    aplicarFiltros();
                });

            } catch (Exception e) {

                Log.w(
                        "MiPedidoCategorias",
                        "Utilizando categorias locales",
                        e
                );
            }

        }).start();
    }

    private void cargarCategorias() {

        if (binding == null
                || categoriasManager == null) {

            return;
        }

        Set<String> categorias =
                new LinkedHashSet<>();

        categorias.add("Todos");

        for (String categoria :
                categoriasManager.obtener()) {

            if (categoria != null
                    && !categoria.trim().isEmpty()) {

                categorias.add(categoria.trim());
            }
        }

        for (Producto producto : productos) {

            String categoria = producto.getCategoria();

            if (categoria != null
                    && !categoria.trim().isEmpty()) {

                categorias.add(categoria.trim());
            }
        }

        if (!categorias.contains(categoriaSeleccionada)) {

            categoriaSeleccionada = "Todos";
        }

        binding.chipGroupCategorias
                .setSelectionRequired(false);

        binding.chipGroupCategorias.removeAllViews();

        for (String categoria : categorias) {

            Chip chip = new Chip(requireContext());

            chip.setId(View.generateViewId());

            chip.setText(
                    "Todos".equals(categoria)
                            ? "Todo"
                            : categoria
            );

            chip.setTag(categoria);

            chip.setCheckable(true);

            chip.setClickable(true);

            binding.chipGroupCategorias.addView(chip);

            if (categoria.equals(categoriaSeleccionada)) {

                binding.chipGroupCategorias.check(
                        chip.getId()
                );
            }

            chip.setOnClickListener(v -> {

                categoriaSeleccionada = categoria;

                binding.chipGroupCategorias.check(
                        chip.getId()
                );

                aplicarFiltros();
            });
        }

        binding.chipGroupCategorias
                .setSelectionRequired(true);
    }

    private View buscarChip(String categoria) {

        if (binding == null) {
            return null;
        }

        for (int i = 0;
             i < binding.chipGroupCategorias.getChildCount();
             i++) {

            View vista =
                    binding.chipGroupCategorias
                            .getChildAt(i);

            if (vista instanceof Chip
                    && categoria.equals(vista.getTag())) {

                return vista;
            }
        }

        return null;
    }

    private void abrirFiltros() {

        Intent intent = new Intent(

                requireContext(),

                FiltrosActivity.class
        );

        intent.putExtra(
                "genero",
                generoSeleccionado
        );

        intent.putExtra(
                "talla",
                tallaSeleccionada
        );

        intent.putExtra(
                "color",
                colorSeleccionado
        );

        intent.putExtra(
                "precioMin",
                precioMin
        );

        intent.putExtra(
                "precioMax",
                precioMax
        );

        intent.putExtra(
                "enStock",
                soloEnStock
        );

        intent.putExtra(
                "pocasUnidades",
                soloPocasUnidades
        );

        filtrosLauncher.launch(intent);
    }

    private void configurarBuscador() {

        binding.etBuscar.setText(textoBusqueda);

        binding.etBuscar.addTextChangedListener(

                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        textoBusqueda =
                                normalizar(s.toString());

                        aplicarFiltros();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );
    }

    private String valor(String texto) {

        return texto == null
                ? ""
                : texto;
    }

    private String normalizar(String texto) {

        return valor(texto)
                .trim()
                .toLowerCase(Locale.ROOT);
    }
    private boolean contiene(
            String csv,
            String buscado) {

        if (normalizar(buscado).isEmpty()) {

            return true;
        }

        if (csv == null || csv.trim().isEmpty()) {

            return false;
        }

        String objetivo = normalizar(buscado);

        for (String parte : csv.split(",")) {

            if (normalizar(parte).equals(objetivo)) {

                return true;
            }
        }

        return false;
    }

    private void aplicarFiltros() {

        if (binding == null || adapter == null) {

            return;
        }

        productosVisibles.clear();

        for (Producto producto :
                ordenarPorSku(productos)) {

            boolean coincideCategoria =

                    "Todos".equals(categoriaSeleccionada)

                            || categoriaSeleccionada.equals(
                            producto.getCategoria()
                    );

            String texto = normalizar(

                    valor(producto.getNombre()) + " "

                            + valor(producto.getSku()) + " "

                            + valor(producto.getCategoria()) + " "

                            + valor(producto.getGenero()) + " "

                            + valor(producto.getDescripcion()) + " "

                            + valor(producto.getTallas()) + " "

                            + valor(producto.getColores())
            );

            boolean coincideBusqueda =

                    textoBusqueda.isEmpty()

                            || texto.contains(textoBusqueda);

            boolean coincideGenero =

                    "Todos".equals(generoSeleccionado)

                            || generoSeleccionado.equals(
                            producto.getGenero()
                    )

                            || (
                            !"Unisex".equals(generoSeleccionado)

                                    && "Unisex".equals(
                                    producto.getGenero()
                            )
                    );

            boolean coincideTalla = contiene(

                    producto.getTallas(),

                    tallaSeleccionada
            );

            boolean coincideColor = contiene(

                    producto.getColores(),

                    colorSeleccionado
            );

            boolean coincidePrecio =

                    producto.getPrecio() >= precioMin

                            && producto.getPrecio() <= precioMax;

            boolean coincideStock =

                    !soloEnStock

                            || producto.getStock() > 0;

            boolean coincidePocas =

                    !soloPocasUnidades

                            || (
                            producto.getStock() > 0

                                    && producto.getStock()
                                    <= producto.getStockMinimo()
                    );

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

    private ArrayList<Producto> ordenarPorSku(
            List<Producto> lista) {

        ArrayList<Producto> ordenada =
                new ArrayList<>(lista);

        ordenada.sort(

                Comparator.comparing(

                        producto -> normalizar(
                                producto.getSku()
                        )
                )
        );

        return ordenada;
    }
    private void actualizarVista(
            List<Producto> lista) {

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

                lista.size() == 1

                        ? "1 prenda"

                        : lista.size() + " prendas"
        );
    }

    private View crearVistaAdministrador() {

        FloatingActionButton fab =
                new FloatingActionButton(requireContext());

        fab.setImageResource(
                R.drawable.ic_add_24
        );

        fab.setContentDescription(
                "Agregar producto"
        );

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

                new FrameLayout.LayoutParams(
                        -1,
                        -1
                )
        );

        int dimension = dp(56);

        FrameLayout.LayoutParams fabParams =
                new FrameLayout.LayoutParams(

                        dimension,

                        dimension,

                        Gravity.BOTTOM | Gravity.END
                );

        fabParams.setMargins(
                dp(16),
                dp(16),
                dp(16),
                dp(16)
        );

        contenedor.addView(
                fab,
                fabParams
        );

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

    private int dp(int valor) {

        return (int) TypedValue.applyDimension(

                TypedValue.COMPLEX_UNIT_DIP,

                valor,

                getResources().getDisplayMetrics()
        );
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

        super.onDestroyView();
    }
}
