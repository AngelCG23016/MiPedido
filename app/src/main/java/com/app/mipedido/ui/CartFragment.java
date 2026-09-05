package com.app.mipedido.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.adapter.CartAdapter;
import com.app.mipedido.data.model.CartItem;
import com.app.mipedido.viewmodel.CartViewModel;

import java.util.Locale;

public class CartFragment extends Fragment {
    private CartViewModel vm;
    private CartAdapter adapter;
    private TextView total;
    private Button confirmar;
    private TextView vacio;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_cart, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(requireActivity()).get(CartViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvCart);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CartAdapter(new CartAdapter.CartListener() {
            @Override
            public void onMore(CartItem item) {
                vm.changeQty(item, 1);
            }

            @Override
            public void onLess(CartItem item) {
                vm.changeQty(item, -1);
            }

            @Override
            public void onRemove(CartItem item) {
                vm.remove(item);
            }
        });
        rv.setAdapter(adapter);

        total = view.findViewById(R.id.tvTotal);
        confirmar = view.findViewById(R.id.btnConfirmar);
        vacio = view.findViewById(R.id.tvCarritoVacio);

        vm.items.observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            boolean empty = items == null || items.isEmpty();
            vacio.setVisibility(empty ? View.VISIBLE : View.GONE);
            confirmar.setEnabled(!empty);
        });
        vm.total.observe(getViewLifecycleOwner(), t ->
                total.setText(String.format(Locale.US, "Total: S/ %.2f", t != null ? t : 0)));
        vm.message.observe(getViewLifecycleOwner(), m -> {
            if (m != null) {
                Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show();
            }
        });
        confirmar.setOnClickListener(v -> vm.confirmOrder());
    }
}