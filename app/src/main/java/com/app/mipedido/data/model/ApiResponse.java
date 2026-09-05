package com.app.mipedido.data.model;

public class ApiResponse<T> {
    public boolean success;
    public String message;
    public T data;

    public ApiResponse() {}
}