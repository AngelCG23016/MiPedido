package com.app.mipedido.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import android.widget.FrameLayout;
import android.view.Gravity;
import android.util.TypedValue;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;

import com.app.mipedido.Adapter.ProductoAdapter;
import com.app.mipedido.database.Producto;
import com.app.mipedido.database.ProductoDAO;
import com.app.mipedido.database.ProductoRepository;
import com.app.mipedido.databinding.FragmentListaProductosBinding;

public class ListaProductosFragment extends Fragment {

    private FragmentListaProductosBinding binding;

    private TextView tvResultados;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        binding =
                FragmentListaProductosBinding.inflate(
                        inflater,
                        container,
                        false
                );

        tvResultados =
                binding.tvResultados;

        binding.chipTodos.setOnClickListener(
                v -> filtrarCategoria("Todos"));

        binding.chipCamisas.setOnClickListener(
                v -> filtrarCategoria("Camisas"));

        binding.chipPantalones.setOnClickListener(
                v -> filtrarCategoria("Pantalones"));

        binding.chipShorts.setOnClickListener(
                v -> filtrarCategoria("Shorts"));

        binding.chipZapatos.setOnClickListener(
                v -> filtrarCategoria("Zapatos"));

        binding.chipChalecos.setOnClickListener(
                v -> filtrarCategoria("Chalecos"));

        FloatingActionButton fab = new FloatingActionButton(requireContext());
        fab.setImageResource(com.app.mipedido.R.drawable.ic_add_24);
        FrameLayout contenedor = new FrameLayout(requireContext());
        View contenido = binding.getRoot();
        android.view.ViewParent padre = contenido.getParent();
        if (padre instanceof android.view.ViewGroup) ((android.view.ViewGroup) padre).removeView(contenido);
        contenedor.addView(contenido, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(
                (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 56, getResources().getDisplayMetrics()),
                (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 56, getResources().getDisplayMetrics()),
                Gravity.BOTTOM | Gravity.END);
        fabParams.setMargins(16, 16, 24, 24);
        contenedor.addView(fab, fabParams);
        fab.setOnClickListener(v -> requireActivity().getSupportFragmentManager()
                .beginTransaction().replace(com.app.mipedido.R.id.fragment_container, new AgregarProductoFragment())
                .addToBackStack("productos").commit());
        cargarProductos();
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

                        buscarProductos(
                                s.toString()
                        );
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                });
        return contenedor;
    }

    @Override
    public void onResume() {
        super.onResume();
        cargarProductos();
    }



    private void cargarProductos() {

        ProductoRepository repository =
                new ProductoRepository(requireContext());

        ArrayList<Producto> lista =
                repository.obtenerTodos();

        if(lista.isEmpty()){

            binding.tvSinProductos.setVisibility(
                    View.VISIBLE);

            binding.rvProductos.setVisibility(
                    View.GONE);

        }else{

            binding.tvSinProductos.setVisibility(
                    View.GONE);

            binding.rvProductos.setVisibility(
                    View.VISIBLE);
        }

        ProductoAdapter adapter =
                new ProductoAdapter(
                        requireContext(),
                        lista
                );

        binding.rvProductos.setLayoutManager(
                new LinearLayoutManager(
                        requireContext()
                )
        );
        actualizarVista(lista);

        binding.rvProductos.setAdapter(
                adapter
        );

        if (lista.size() == 1) {

            binding.tvResultados.setText(
                    "1 resultado"
            );

        } else {

            binding.tvResultados.setText(
                    lista.size() + " resultados"
            );
        }
    }
    private void buscarProductos(String texto){

        ProductoRepository repository =
                new ProductoRepository(requireContext());

        ArrayList<Producto> lista;

        if(texto.isEmpty()){
            lista = repository.obtenerTodos();
        }else{
            lista = repository.buscar(texto);
        }
        if(lista.isEmpty()){

            binding.tvSinProductos.setVisibility(
                    View.VISIBLE);

            binding.rvProductos.setVisibility(
                    View.GONE);

        }else{

            binding.tvSinProductos.setVisibility(
                    View.GONE);

            binding.rvProductos.setVisibility(
                    View.VISIBLE);
        }

        ProductoAdapter adapter =
                new ProductoAdapter(
                        requireContext(),
                        lista
                );

        binding.rvProductos.setAdapter(
                adapter
        );

        actualizarVista(lista);

        if(lista.size() == 1){

            binding.tvResultados.setText(
                    "1 resultado"
            );

        }else{

            binding.tvResultados.setText(
                    lista.size() + " resultados"
            );
        }
    }

    private void filtrarCategoria(String categoria){

        ProductoRepository repository =
                new ProductoRepository(requireContext());

        ArrayList<Producto> lista =
                repository.obtenerTodos();

        ArrayList<Producto> filtrada =
                new ArrayList<>();

        if(categoria.equals("Todos")){

            filtrada = lista;

        }else{

            for(Producto p : lista){

                if(p.getCategoria()
                        .equals(categoria)){

                    filtrada.add(p);
                }
            }
        }

        ProductoAdapter adapter =
                new ProductoAdapter(
                        requireContext(),
                        filtrada
                );

        binding.rvProductos.setAdapter(
                adapter
        );

        actualizarVista(filtrada);

        binding.tvResultados.setText(
                filtrada.size() + " resultados"
        );
    }

    private void actualizarVista(ArrayList<Producto> lista){

        if(lista.isEmpty()){

            binding.tvSinProductos.setText(
                    "No se encontraron productos"
            );

            binding.tvSinProductos.setVisibility(
                    View.VISIBLE
            );

            binding.rvProductos.setVisibility(
                    View.GONE
            );

        }else{

            binding.tvSinProductos.setVisibility(
                    View.GONE
            );

            binding.rvProductos.setVisibility(
                    View.VISIBLE
            );
        }

        binding.tvResultados.setText(
                lista.size() +
                        (lista.size() == 1
                                ? " producto"
                                : " productos")
        );
    }
}



