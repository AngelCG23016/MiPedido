package com.app.mipedido.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.app.mipedido.data.model.Product;
import com.app.mipedido.data.repository.ProductRepository;

import java.util.ArrayList;
import java.util.List;

public class CatalogViewModel extends AndroidViewModel {
    private final ProductRepository repo;
    private List<Product> raw;
    private String cat = "";
    private String talla = "";
    private String color = "";

    public final MediatorLiveData<List<Product>> filtered = new MediatorLiveData<>();
    public final MediatorLiveData<List<String>> categorias = new MediatorLiveData<>();

    public CatalogViewModel(@NonNull Application application) {
        super(application);
        repo = new ProductRepository(application);
        LiveData<List<Product>> all = repo.getProducts();
        filtered.addSource(all, list -> {
            raw = list;
            apply();
        });
        categorias.addSource(all, this::computeCategorias);
    }

    private void apply() {
        if (raw == null) {
            filtered.setValue(null);
            return;
        }
        List<Product> out = new ArrayList<>();
        for (Product p : raw) {
            if (!cat.isEmpty() && !cat.equalsIgnoreCase(p.categoriaNombre)) continue;
            if (!talla.isEmpty() && !contiene(p.tallas, talla)) continue;
            if (!color.isEmpty() && !contiene(p.colores, color)) continue;
            out.add(p);
        }
        filtered.setValue(out);
    }

    private boolean contiene(String lista, String valor) {
        if (lista == null) return false;
        for (String s : lista.split(",")) {
            if (s.trim().equalsIgnoreCase(valor)) return true;
        }
        return false;
    }

    private void computeCategorias(List<Product> list) {
        if (list == null) {
            categorias.setValue(null);
            return;
        }
        List<String> out = new ArrayList<>();
        out.add("Todas");
        for (Product p : list) {
            String nombre = p.categoriaNombre;
            if (nombre != null && !out.contains(nombre)) {
                out.add(nombre);
            }
        }
        categorias.setValue(out);
    }

    public void setCat(String value) {
        cat = (value == null || "Todas".equals(value)) ? "" : value;
        apply();
    }

    public void setTalla(String value) {
        talla = (value == null || "Todas".equals(value)) ? "" : value;
        apply();
    }

    public void setColor(String value) {
        color = (value == null || "Todos".equals(value)) ? "" : value;
        apply();
    }

    public void refresh() {
        repo.refresh();
    }
}