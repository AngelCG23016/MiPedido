package com.app.mipedido.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.app.mipedido.R;
import com.app.mipedido.adapter.OrderAdapter;
import com.app.mipedido.data.repository.OrderRepository;
import com.app.mipedido.util.SessionManager;

public class HistoryFragment extends Fragment {
    private OrderRepository repo;
    private OrderAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = new OrderRepository(requireContext());

        RecyclerView rv = view.findViewById(R.id.rvHistorial);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new OrderAdapter(null);
        rv.setAdapter(adapter);

        long userId = SessionManager.getInstance(requireContext()).getUserId();
        repo.myOrders(userId).observe(getViewLifecycleOwner(), adapter::setItems);
        repo.refresh();
    }
}