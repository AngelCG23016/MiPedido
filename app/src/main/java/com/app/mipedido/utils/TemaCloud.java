package com.app.mipedido.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public final class TemaCloud {
    private TemaCloud() {}
    private static SharedPreferences preferencias(Context context) {
        return context.getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE);
    }
    public static boolean oscuro(Context context) {
        return preferencias(context).getBoolean("dark_mode", false);
    }
    public static void cambiar(Context context, boolean oscuro) {
        preferencias(context).edit().putBoolean("dark_mode", oscuro).apply();
        aplicar(context);
    }
    public static void aplicar(Context context) {
        int modo = oscuro(context) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        if (AppCompatDelegate.getDefaultNightMode() != modo) {
            AppCompatDelegate.setDefaultNightMode(modo);
        }
    }
}
