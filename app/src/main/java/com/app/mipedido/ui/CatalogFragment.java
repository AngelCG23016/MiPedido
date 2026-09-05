package com.app.mipedido.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.adapter.ProductAdapter;
import com.app.mipedido.data.model.Product;
import com.app.mipedido.viewmodel.CatalogViewModel;

import java.util.List;

public class CatalogFragment extends Fragment {
    private CatalogViewModel vm;
    private ProductAdapter adapter;
    private Spinner spCat;
    private Spinner spTalla;
    private Spinner spColor;
    private boolean updating;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_catalog, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(this).get(CatalogViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvProducts);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ProductAdapter(product -> {
            Bundle args = new Bundle();
            args.putLong("productId", product.id);
            Navigation.findNavController(view).navigate(R.id.action_catalog_to_detail, args);
        });
        rv.setAdapter(adapter);

        spCat = view.findViewById(R.id.spFiltroCategoria);
        spTalla = view.findViewById(R.id.spFiltroTalla);
        spColor = view.findViewById(R.id.spFiltroColor);

        setupStaticSpinner(spTalla, getResources().getStringArray(R.array.tallas));
        setupStaticSpinner(spColor, getResources().getStringArray(R.array.colores));

        vm.filtered.observe(getViewLifecycleOwner(), adapter::setItems);
        vm.categorias.observe(getViewLifecycleOwner(), this::refreshCategorias);
        setupListeners();
        vm.refresh();
    }

    private void setupStaticSpinner(Spinner spinner, String[] options) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void refreshCategorias(List<String> categorias) {
        if (categorias == null) {
            return;
        }
        int pos = spCat.getSelectedItemPosition();
        updating = true;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, categorias);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCat.setAdapter(adapter);
        if (pos >= 0 && pos < categorias.size()) {
            spCat.setSelection(pos);
        }
        updating = false;
    }

    private void setupListeners() {
        spCat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!updating && parent.getAdapter().getCount() > 0) {
                    vm.setCat((String) parent.getItemAtPosition(position));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spTalla.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                vm.setTalla((String) parent.getItemAtPosition(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spColor.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                vm.setColor((String) parent.getItemAtPosition(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }
}