package com.app.mipedido.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.app.mipedido.data.model.ApiResponse;
import com.app.mipedido.data.model.AuthResponse;
import com.app.mipedido.data.repository.AuthRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginViewModel extends AndroidViewModel {
    private final AuthRepository repo;
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>();
    public final MutableLiveData<String> message = new MutableLiveData<>();
    public final MutableLiveData<Boolean> logged = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
        super(application);
        repo = new AuthRepository(application);
    }

    public void login(String email, String password) {
        if (email.isEmpty() || password.isEmpty()) {
            message.setValue("Completa todos los campos");
            return;
        }
        loading.setValue(true);
        repo.login(email, password, new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                loading.setValue(false);
                ApiResponse<AuthResponse> body = response.body();
                if (body != null && body.success && body.data != null) {
                    repo.saveSession(body.data);
                    logged.setValue(true);
                } else {
                    message.setValue(body != null ? body.message : "Credenciales inválidas");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                loading.setValue(false);
                message.setValue("Error de red");
            }
        });
    }

    public void register(String nombre, String email, String password) {
        if (nombre.isEmpty() || email.isEmpty() || password.isEmpty()) {
            message.setValue("Completa todos los campos");
            return;
        }
        loading.setValue(true);
        repo.register(nombre, email, password, new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                loading.setValue(false);
                ApiResponse<AuthResponse> body = response.body();
                if (body != null && body.success && body.data != null) {
                    repo.saveSession(body.data);
                    logged.setValue(true);
                } else {
                    message.setValue(body != null ? body.message : "No se pudo registrar");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                loading.setValue(false);
                message.setValue("Error de red");
            }
        });
    }
}