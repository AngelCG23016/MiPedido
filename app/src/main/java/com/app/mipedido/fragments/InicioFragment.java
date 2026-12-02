package com.app.mipedido.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.activities.CategoriasActivity;
import com.app.mipedido.activities.DetalleProductoActivity;
import com.app.mipedido.activities.MapaActivity;
import com.app.mipedido.database.PedidoRepository;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.utils.CategoriasManager;
import com.app.mipedido.utils.PrefManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;
import java.util.Locale;

public class InicioFragment extends Fragment {

    private CategoriasManager categoriasManager;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View view = inflater.inflate(

                R.layout.fragment_inicio,

                container,

                false
        );

        categoriasManager =
                new CategoriasManager(requireContext());

        configurarBienvenida(view);

        configurarPanelAdmin(view);

        configurarNavegacion(view);

        cargarCategorias(view);

        return view;
    }

    private void configurarBienvenida(View view) {

        PrefManager prefs =
                new PrefManager(requireContext());

        TextView tvBienvenida =
                view.findViewById(R.id.tvBienvenida);

        String usuario = prefs.getUsuario();

        tvBienvenida.setText(

                usuario == null
                        || usuario.trim().isEmpty()

                        ? "Hola,"

                        : "Hola, " + usuario
        );
    }

    private void configurarPanelAdmin(View view) {

        PrefManager prefs =
                new PrefManager(requireContext());

        boolean admin = prefs.isAdmin();

        View panelAdmin =
                view.findViewById(R.id.panelAdmin);

        panelAdmin.setVisibility(

                admin
                        ? View.VISIBLE
                        : View.GONE
        );

        if (!admin) {
            return;
        }

        view.findViewById(R.id.btnAdminInventario)
                .setOnClickListener(
                        v -> abrirCategoria("Todos")
                );

        view.findViewById(R.id.btnAdminCategorias)
                .setOnClickListener(v -> {

                    if (!new PrefManager(
                            requireContext()
                    ).isAdmin()) {

                        return;
                    }

                    Intent intent = new Intent(

                            requireContext(),

                            CategoriasActivity.class
                    );

                    startActivity(intent);
                });

        actualizarPedidosPendientes(view);
    }
    private void actualizarPedidosPendientes(View view) {

        if (!new PrefManager(
                requireContext()
        ).isAdmin()) {

            return;
        }

        TextView tvPendientes =
                view.findViewById(
                        R.id.tvAdminPendientes
                );

        try {

            PedidoRepository repository =
                    new PedidoRepository(
                            requireContext()
                    );

            int pendientes =
                    repository.contarPendientesLocales();

            tvPendientes.setText(
                    String.valueOf(pendientes)
            );

        } catch (Exception e) {

            Log.e(

                    "MiPedidoInicio",

                    "Error consultando pedidos locales",

                    e
            );

            tvPendientes.setText("—");
        }
    }

    private void configurarNavegacion(View view) {

        View.OnClickListener irAlMapa = v -> {

            Intent intent = new Intent(

                    requireContext(),

                    MapaActivity.class
            );

            startActivity(intent);
        };

        view.findViewById(R.id.btnVerMapa)
                .setOnClickListener(irAlMapa);

        view.findViewById(R.id.btnVerUbicacion)
                .setOnClickListener(irAlMapa);

        View.OnClickListener irACatalogo =
                v -> abrirCategoria("Todos");

        view.findViewById(R.id.bannerPromo)
                .setOnClickListener(irACatalogo);

        view.findViewById(R.id.tvVerTodoCategorias)
                .setOnClickListener(irACatalogo);

        view.findViewById(R.id.tvVerTodoDestacados)
                .setOnClickListener(irACatalogo);
    }
    private void abrirCategoria(String categoria) {

        BottomNavigationView bottom =
                requireActivity().findViewById(
                        R.id.bottom_navigation
                );

        if (bottom == null) {
            return;
        }

        Bundle resultado = new Bundle();

        resultado.putString(
                "categoria",
                categoria
        );

        getParentFragmentManager()
                .setFragmentResult(

                        "categoria_inicio",

                        resultado
                );

        bottom.setSelectedItemId(
                R.id.nav_products
        );
    }

    private void cargarCategorias(View view) {

        LinearLayout contenedor =
                view.findViewById(
                        R.id.contenedorCategoriasInicio
                );

        contenedor.removeAllViews();

        List<String> categorias =
                categoriasManager.obtener();

        for (String categoria : categorias) {

            if (categoria == null
                    || categoria.trim().isEmpty()) {

                continue;
            }

            contenedor.addView(
                    crearCategoria(categoria)
            );
        }
    }

    private View crearCategoria(String categoria) {

        LinearLayout elemento =
                new LinearLayout(requireContext());

        elemento.setOrientation(LinearLayout.VERTICAL);

        elemento.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        dp(90),
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMarginEnd(dp(10));

        elemento.setLayoutParams(params);

        elemento.setPadding(
                dp(4), dp(6), dp(4), dp(6)
        );

        ImageView icono =
                new ImageView(requireContext());

        icono.setLayoutParams(
                new LinearLayout.LayoutParams(
                        dp(64),
                        dp(64)
                )
        );

        icono.setBackgroundResource(
                R.drawable.bg_categoria_cloud
        );

        icono.setPadding(
                dp(14), dp(14), dp(14), dp(14)
        );

        icono.setImageResource(
                obtenerIconoCategoria(categoria)
        );

        icono.setScaleType(
                ImageView.ScaleType.FIT_CENTER
        );

        int colorIcono =
                com.google.android.material.color.MaterialColors.getColor(
                        icono,
                        com.google.android.material.R.attr.colorOnSurface
                );

        icono.setImageTintList(
                android.content.res.ColorStateList.valueOf(
                        colorIcono
                )
        );

        elemento.addView(icono);

        TextView nombre =
                new TextView(requireContext());

        nombre.setText(categoria);

        nombre.setTextSize(12);

        nombre.setTextColor(colorIcono);

        nombre.setGravity(Gravity.CENTER);

        nombre.setMaxLines(2);

        nombre.setPadding(
                0, dp(6), 0, 0
        );

        elemento.addView(nombre);

        elemento.setClickable(true);

        elemento.setFocusable(true);

        elemento.setContentDescription(
                "Ver categoría " + categoria
        );

        elemento.setOnClickListener(
                v -> abrirCategoria(categoria)
        );

        return elemento;
    }

    private int obtenerIconoCategoria(String categoria) {

        String nombre = categoria.trim()
                .toLowerCase(Locale.ROOT);

        String recurso;

        switch (nombre) {

            case "camisas":
                recurso = "ic_categoria_camisas";
                break;

            case "pantalones":
                recurso = "ic_categoria_pantalones";
                break;

            case "shorts":
                recurso = "ic_categoria_shorts";
                break;

            case "zapatos":
                recurso = "ic_categoria_zapatos";
                break;

            case "chalecos":
                recurso = "ic_categoria_chalecos";
                break;

            default:
                return R.drawable.ic_inventory_24;
        }

        int id = getResources().getIdentifier(

                recurso,

                "drawable",

                requireContext().getPackageName()
        );

        return id != 0

                ? id

                : R.drawable.ic_inventory_24;
    }

    private void sincronizarCategorias(View vistaActual) {

        CategoriasManager manager =
                categoriasManager;

        new Thread(() -> {

            try {

                manager.sincronizar();

                new android.os.Handler(

                        android.os.Looper.getMainLooper()

                ).post(() -> {

                    if (!isAdded()
                            || getView() != vistaActual) {

                        return;
                    }

                    cargarCategorias(vistaActual);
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

    @Override
    public void onViewCreated(
            @NonNull View view,
            Bundle savedInstanceState
    ) {

        super.onViewCreated(
                view,
                savedInstanceState
        );

        ProductoRepository repository =
                new ProductoRepository(
                        requireContext()
                );

        repository.observarTodos().observe(

                getViewLifecycleOwner(),

                productos ->
                        actualizarProductos(
                                view,
                                productos
                        )
        );
    }

    @Override
    public void onResume() {

        super.onResume();

        View view = getView();

        if (view == null) {
            return;
        }

        configurarBienvenida(view);

        configurarPanelAdmin(view);

        cargarCategorias(view);

        sincronizarCategorias(view);

        ProductoRepository
                .solicitarActualizacionCatalogo(
                        requireContext()
                );
    }
    private void actualizarProductos(
            View view,
            List<Producto> productos
    ) {

        int cantidad = productos == null

                ? 0

                : productos.size();

        TextView tvCountProductos =
                view.findViewById(
                        R.id.tvCountProductos
                );

        tvCountProductos.setText(

                cantidad + (

                        cantidad == 1

                                ? " producto"

                                : " productos"
                )
        );

        if (new PrefManager(
                requireContext()
        ).isAdmin()) {

            TextView tvAdminProductos =
                    view.findViewById(
                            R.id.tvAdminProductos
                    );

            tvAdminProductos.setText(
                    String.valueOf(cantidad)
            );

            int bajoStock = 0;

            if (productos != null) {

                for (Producto producto : productos) {

                    if (producto.getStock() > 0
                            && producto.getStock()
                            <= producto.getStockMinimo()) {

                        bajoStock++;
                    }
                }
            }

            TextView tvAdminBajoStock =
                    view.findViewById(
                            R.id.tvAdminBajoStock
                    );

            tvAdminBajoStock.setText(
                    String.valueOf(bajoStock)
            );
        }

        aplicarProducto(

                view,

                cantidad > 0
                        ? productos.get(0)
                        : null,

                R.id.tvProducto1,

                R.id.tvPrecio1,

                R.id.tvStock1,

                R.id.destacado1,

                R.id.imgDestacado1
        );

        aplicarProducto(

                view,

                cantidad > 1
                        ? productos.get(1)
                        : null,

                R.id.tvProducto2,

                R.id.tvPrecio2,

                R.id.tvStock2,

                R.id.destacado2,

                R.id.imgDestacado2
        );
    }
    private void aplicarProducto(
            View view,
            Producto producto,
            int idNombre,
            int idPrecio,
            int idStock,
            int idCard,
            int idImagen
    ) {

        View card = view.findViewById(idCard);

        card.setVisibility(

                producto == null

                        ? View.GONE

                        : View.VISIBLE
        );

        if (producto == null) {

            card.setOnClickListener(null);

            return;
        }

        ImageView imagen =
                view.findViewById(idImagen);

        imagen.setImageDrawable(null);

        try {

            String valor = producto.getImagen();

            if (valor != null
                    && !valor.trim().isEmpty()) {

                imagen.setImageURI(
                        Uri.parse(valor)
                );
            }

        } catch (Exception e) {

            Log.w(

                    "MiPedidoInicio",

                    "No se pudo mostrar la imagen",

                    e
            );
        }

        if (imagen.getDrawable() == null) {

            imagen.setImageResource(
                    R.drawable.ic_inventory_24
            );
        }

        card.setOnClickListener(v -> {

            Intent intent = new Intent(

                    requireContext(),

                    DetalleProductoActivity.class
            );

            intent.putExtra(
                    "id",
                    producto.getId()
            );

            startActivity(intent);
        });

        ((TextView) view.findViewById(idNombre))
                .setText(producto.getNombre());

        ((TextView) view.findViewById(idPrecio))
                .setText(
                        formatearPrecio(
                                producto.getPrecio()
                        )
                );

        String estado = producto.getEstado();

        String etiqueta =

                "Disponible".equals(estado)

                        ? "Disponible"

                        : "Bajo Stock".equals(estado)

                        ? "Pocas unidades"

                        : "Agotado";

        ((TextView) view.findViewById(idStock))
                .setText(etiqueta);
    }

    private String formatearPrecio(double precio) {

        return String.format(

                Locale.ROOT,

                "$%.2f",

                precio
        );
    }

    private int dp(int valor) {

        return Math.round(

                valor * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
