package com.app.mipedido.data.repository;

import android.content.Context;

import com.app.mipedido.data.local.AppDatabase;
import com.app.mipedido.data.local.UserDao;
import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.AuthResponse;
import com.app.mipedido.data.model.LoginRequest;
import com.app.mipedido.data.model.RegisterRequest;
import com.app.mipedido.data.model.User;
import com.app.mipedido.data.remote.ApiService;
import com.app.mipedido.data.remote.RetrofitClient;
import com.app.mipedido.util.SessionManager;

import retrofit2.Callback;

public class AuthRepository {
    private final ApiService api;
    private final UserDao userDao;
    private final SessionManager session;

    public AuthRepository(Context context) {
        api = RetrofitClient.create(context, ApiService.class);
        userDao = AppDatabase.get(context).userDao();
        session = SessionManager.getInstance(context);
    }

    public void login(String email, String password, Callback<ApiResponse<AuthResponse>> callback) {
        api.login(new LoginRequest(email, password)).enqueue(callback);
    }

    public void register(String nombre, String email, String password, Callback<ApiResponse<AuthResponse>> callback) {
        api.register(new RegisterRequest(nombre, email, password)).enqueue(callback);
    }

    public void saveSession(AuthResponse response) {
        User user = response.user;
        session.save(response.token, user.rol, user.nombre, user.email, user.id);
        new Thread(() -> {
            userDao.clear();
            userDao.insert(user);
        }).start();
    }
}