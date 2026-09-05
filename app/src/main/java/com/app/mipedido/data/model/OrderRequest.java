package com.app.mipedido.data.model;

import java.util.List;

public class OrderRequest {
    public long userId;
    public List<OrderItem> items;
    public double total;

    public OrderRequest() {}

    public OrderRequest(long userId, List<OrderItem> items, double total) {
        this.userId = userId;
        this.items = items;
        this.total = total;
    }
}