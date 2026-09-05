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
import com.app.mipedido.adapter.CategoryAdapter;
import com.app.mipedido.data.model.Category;
import com.app.mipedido.viewmodel.AdminViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class AdminCategoriesFragment extends Fragment {
    private AdminViewModel vm;
    private CategoryAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_categories, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(this).get(AdminViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvCategorias);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CategoryAdapter(new CategoryAdapter.OnActions() {
            @Override
            public void onEdit(Category category) {
                showEditDialog(category);
            }

            @Override
            public void onDelete(Category category) {
                confirmDelete(category);
            }
        });
        rv.setAdapter(adapter);
        vm.categories.observe(getViewLifecycleOwner(), adapter::setItems);
        vm.message.observe(getViewLifecycleOwner(), m -> {
            if (m != null) {
                Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show();
            }
        });

        FloatingActionButton fab = view.findViewById(R.id.btnAgregarCategoria);
        fab.setOnClickListener(v -> showEditDialog(null));
        vm.loadCategories();
    }

    private void showEditDialog(Category category) {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_category, null);
        EditText etNombre = content.findViewById(R.id.etNombre);
        boolean edit = category != null;
        if (edit) {
            etNombre.setText(category.nombre);
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(edit ? "Editar categoría" : "Nueva categoría")
                .setView(content)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    if (edit) {
                        category.nombre = etNombre.getText().toString();
                        vm.saveCategory(category, true);
                    } else {
                        Category c = new Category(etNombre.getText().toString());
                        vm.saveCategory(c, false);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmDelete(Category category) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar categoría")
                .setMessage("¿Eliminar " + category.nombre + "?")
                .setPositiveButton("Eliminar", (dialog, which) -> vm.deleteCategory(category))
                .setNegativeButton("Cancelar", null)
                .show();
    }
}