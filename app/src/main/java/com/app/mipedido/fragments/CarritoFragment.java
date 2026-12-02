package com.app.mipedido.fragments;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.activities.HomeActivity;
import com.app.mipedido.utils.CartManager;
import com.app.mipedido.utils.OrderStore;

import java.util.List;
import java.util.Locale;

import com.app.mipedido.database.PedidoRepository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.app.mipedido.api.ApiSession;

import java.util.ArrayList;

public class CarritoFragment extends Fragment {
    private CartManager cart;
    private OrderStore orders;
    private RecyclerView rv;
    private TextView tvVacio, tvTotal, tvItems;
    private View cardResumen;

    private Button btnConfirmar;
    private static final java.util.concurrent.atomic.AtomicBoolean
            procesandoPedido = new java.util.concurrent.atomic.AtomicBoolean(false);

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_carrito, container, false);
        cart = new CartManager(requireContext());
        orders = new OrderStore(requireContext());
        rv = v.findViewById(R.id.rvCarrito);
        tvVacio = v.findViewById(R.id.tvCarritoVacio);
        tvTotal = v.findViewById(R.id.tvTotalCarrito);
        tvItems = v.findViewById(R.id.tvItemsCarrito);
        cardResumen = v.findViewById(R.id.cardResumen);
        btnConfirmar = v.findViewById(R.id.btnConfirmarPedido);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        btnConfirmar.setOnClickListener(b -> confirmarPedido());
        render();

        btnConfirmar.setEnabled(!procesandoPedido.get());

        btnConfirmar.setText(
                procesandoPedido.get()
                        ? "Procesando pedido..."
                        : "Confirmar pedido"
        );
        return v;
    }

    @Override public void onResume() { super.onResume(); render(); }

    private void render() {
        List<CartManager.CartItem> items = cart.items();
        boolean vacio = items.isEmpty();
        tvVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        rv.setVisibility(vacio ? View.GONE : View.VISIBLE);
        cardResumen.setVisibility(vacio ? View.GONE : View.VISIBLE);
        tvTotal.setText(String.format(Locale.getDefault(), "$%.2f", cart.total()));
        tvItems.setText(cart.count() + (cart.count() == 1 ? " item" : " items"));
        rv.setAdapter(new Adapter(items));
    }


    private void confirmarPedido() {

        if (procesandoPedido.get()) {
            return;
        }

        if (cart.items().isEmpty()) {

            Toast.makeText(
                    requireContext(),
                    "El carrito está vacío",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Confirmar pedido")
                .setMessage(
                        "Total estimado: " +
                                String.format(
                                        Locale.getDefault(),
                                        "$%.2f",
                                        cart.total()
                                ) +
                                "\nEl servidor verificará el precio y stock."
                )
                .setPositiveButton(
                        "Confirmar",
                        (dialog, which) -> procesarPedidoApi()
                )
                .setNegativeButton("Cancelar", null)
                .show();
    }


    private void procesarPedidoApi() {

        if (!procesandoPedido.compareAndSet(false, true)) {
            return;
        }

        final Context contexto =
                requireContext().getApplicationContext();

        final String sesion =
                ApiSession.obtenerAutorizacion();

        if (sesion == null) {

            procesandoPedido.set(false);

            Toast.makeText(
                    contexto,
                    "Debes iniciar sesión",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        final List<CartManager.CartItem> items =
                new ArrayList<>(cart.items());

        btnConfirmar.setEnabled(false);
        btnConfirmar.setText("Procesando pedido...");

        new Thread(() -> {

            PedidoRepository repository =
                    new PedidoRepository(contexto);

            PedidoRepository.Resultado resultado =
                    repository.confirmar(items);

            new Handler(Looper.getMainLooper()).post(() -> {

                procesandoPedido.set(false);

                if (!sesion.equals(
                        ApiSession.obtenerAutorizacion()
                )) {
                    return;
                }

                if (resultado.correcto()) {
                    cart.clear();
                }

                if (!isAdded() || getView() == null) {
                    return;
                }

                render();

                if (!resultado.correcto()) {

                    new AlertDialog.Builder(requireContext())
                            .setTitle("Información del pedido")
                            .setMessage(resultado.error)
                            .setPositiveButton("Aceptar", null)
                            .show();

                    return;
                }

                Toast.makeText(
                        requireContext(),
                        "Pedido guardado. Se enviará cuando haya conexión si es necesario.",
                        Toast.LENGTH_LONG
                ).show();

                if (getActivity() instanceof HomeActivity) {

                    ((HomeActivity) getActivity())
                            .irAPedidos();
                }
            });

        }).start();
    }



    class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        List<CartManager.CartItem> data;
        Adapter(List<CartManager.CartItem> data) { this.data = data; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_carrito, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            CartManager.CartItem it = data.get(pos);
            h.nombre.setText(it.nombre);
            String det = "Cant: " + it.cantidad;
            if (it.talla != null && !it.talla.isEmpty()) det += " · Talla " + it.talla;
            if (it.color != null && !it.color.isEmpty()) det += " · " + it.color;
            h.detalle.setText(det);
            h.precio.setText(String.format(Locale.getDefault(), "$%.2f", it.subtotal()));
            h.cantidad.setText(String.valueOf(it.cantidad));
            try {
                if (it.imagen != null && !it.imagen.isEmpty()) h.img.setImageURI(Uri.parse(it.imagen));
                else h.img.setImageResource(R.drawable.ic_inventory_24);
            } catch (Exception e) { h.img.setImageResource(R.drawable.ic_inventory_24); }


            h.mas.setOnClickListener(v -> {

                if (procesandoPedido.get()) {
                    return;
                }

                int p = h.getAdapterPosition();

                if (p == RecyclerView.NO_POSITION) {
                    return;
                }

                CartManager.CartItem itemActual = data.get(p);

                boolean actualizado = cart.updateCantidad(
                        p,
                        itemActual.cantidad + 1
                );

                if (!actualizado) {
                    Toast.makeText(
                            requireContext(),
                            "No hay más unidades disponibles",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                render();
            });

            h.menos.setOnClickListener(v -> {

                if (procesandoPedido.get()) {
                    return;
                }

                int p = h.getAdapterPosition();

                if (p == RecyclerView.NO_POSITION) {
                    return;
                }

                CartManager.CartItem itemActual = data.get(p);

                cart.updateCantidad(
                        p,
                        itemActual.cantidad - 1
                );

                render();
            });

            h.quitar.setOnClickListener(v -> {

                if (procesandoPedido.get()) {
                    return;
                }

                int p = h.getAdapterPosition();

                if (p == RecyclerView.NO_POSITION) {
                    return;
                }

                cart.remove(p);
                render();
            });

        }
        @Override public int getItemCount() { return data.size(); }
        class VH extends RecyclerView.ViewHolder {
            ImageView img; TextView nombre, detalle, precio, cantidad, quitar; ImageButton mas, menos;
            VH(View v) { super(v); img = v.findViewById(R.id.imgCarrito); nombre = v.findViewById(R.id.tvNombreCarrito);
                detalle = v.findViewById(R.id.tvDetalleCarrito); precio = v.findViewById(R.id.tvPrecioCarrito);
                cantidad = v.findViewById(R.id.tvCantidadCarrito); quitar = v.findViewById(R.id.btnQuitar);
                mas = v.findViewById(R.id.btnMas); menos = v.findViewById(R.id.btnMenos); }
        }
    }
}
