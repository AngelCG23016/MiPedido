package com.app.mipedido.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.adapter.OrderAdapter;
import com.app.mipedido.data.model.Order;
import com.app.mipedido.viewmodel.AdminViewModel;

public class AdminOrdersFragment extends Fragment {
    private AdminViewModel vm;
    private OrderAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_orders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(this).get(AdminViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvOrdenesAdmin);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new OrderAdapter(this::showStatusDialog);
        rv.setAdapter(adapter);
        vm.orders.observe(getViewLifecycleOwner(), adapter::setItems);
        vm.message.observe(getViewLifecycleOwner(), m -> {
            if (m != null) {
                Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show();
            }
        });
        vm.refreshOrders();
    }

    private void showStatusDialog(Order order) {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_status, null);
        Spinner spinner = content.findViewById(R.id.spinnerEstado);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.estados_pedido));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        String estado = order.estado;
        if (estado != null) {
            for (int i = 0; i < adapter.getCount(); i++) {
                if (adapter.getItem(i).equals(estado)) {
                    spinner.setSelection(i);
                    break;
                }
            }
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Pedido #" + order.id)
                .setView(content)
                .setPositiveButton("Actualizar", (dialog, which) ->
                        vm.updateOrderStatus(order, spinner.getSelectedItem().toString()))
                .setNegativeButton("Cancelar", null)
                .show();
    }
}