package com.app.mipedido.activities;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.app.mipedido.utils.TemaCloud;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.MapStyleOptions;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import android.view.View;
import android.view.WindowManager;

public class MapaActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap mapa;

    @Override
    protected void attachBaseContext(Context newBase) {

        TemaCloud.aplicar(newBase);

        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mapa);

        configurarBarraEstado();

        findViewById(R.id.btnVolverMapa)
                .setOnClickListener(v -> finish());

        SupportMapFragment mapFragment =
                (SupportMapFragment)
                        getSupportFragmentManager()
                                .findFragmentById(R.id.mapa);

        if (mapFragment != null) {

            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {

        mapa = googleMap;

        aplicarTemaMapa();

        LatLng ubicacionTienda =
                new LatLng(13.6929, -89.2182);

        mapa.addMarker(
                new MarkerOptions()
                        .position(ubicacionTienda)
                        .title("MiPedido")
                        .snippet("Nuestra tienda de ropa")
        );

        mapa.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        ubicacionTienda,
                        15f
                )
        );

        mapa.getUiSettings()
                .setZoomControlsEnabled(true);

        mapa.getUiSettings()
                .setZoomGesturesEnabled(true);

        mapa.getUiSettings()
                .setScrollGesturesEnabled(true);
    }

    private void aplicarTemaMapa() {

        if (mapa == null) {
            return;
        }

        int modo =
                getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK;

        boolean modoOscuro =
                modo == Configuration.UI_MODE_NIGHT_YES;

        try {

            if (modoOscuro) {

                boolean aplicado = mapa.setMapStyle(
                        MapStyleOptions.loadRawResourceStyle(
                                this,
                                R.raw.mapa_oscuro
                        )
                );

                if (!aplicado) {

                    Log.w(
                            "MiPedidoMapa",
                            "No se pudo aplicar el estilo oscuro"
                    );
                }

            } else {

                mapa.setMapStyle(null);
            }

        } catch (Exception e) {

            Log.e(
                    "MiPedidoMapa",
                    "Error aplicando tema del mapa",
                    e
            );
        }
    }

    @Override
    protected void onResume() {

        super.onResume();

        aplicarTemaMapa();
    }


    private void configurarBarraEstado() {

        getWindow().clearFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        WindowCompat.setDecorFitsSystemWindows(
                getWindow(), false
        );

        View toolbar = findViewById(R.id.toolbarUbicacion);

        int alturaOriginal = toolbar.getLayoutParams().height;
        int paddingOriginal = toolbar.getPaddingTop();

        ViewCompat.setOnApplyWindowInsetsListener(
                toolbar,
                (view, insets) -> {

                    int superior = insets.getInsets(
                            WindowInsetsCompat.Type.statusBars()
                    ).top;

                    view.getLayoutParams().height =
                            alturaOriginal + superior;

                    view.setPadding(
                            view.getPaddingLeft(),
                            paddingOriginal + superior,
                            view.getPaddingRight(),
                            view.getPaddingBottom()
                    );

                    view.requestLayout();

                    return insets;
                }
        );

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        getWindow(),
                        getWindow().getDecorView()
                );

        int modo = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;

        boolean oscuro =
                modo == Configuration.UI_MODE_NIGHT_YES;

        controller.show(
                WindowInsetsCompat.Type.statusBars()
        );

        controller.setAppearanceLightStatusBars(!oscuro);

        ViewCompat.requestApplyInsets(toolbar);

        int colorBarra = oscuro
                ? android.graphics.Color.BLACK
                : android.graphics.Color.WHITE;

        int colorToolbar =
                com.google.android.material.color.MaterialColors.getColor(
                        toolbar,
                        com.google.android.material.R.attr.colorPrimary
                );

        android.graphics.drawable.GradientDrawable fondo =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{
                                colorBarra,
                                colorBarra,
                                colorToolbar,
                                colorToolbar
                        }
                );

        ViewCompat.setOnApplyWindowInsetsListener(
                toolbar,
                (view, insets) -> {

                    int superior = insets.getInsets(
                            WindowInsetsCompat.Type.statusBars()
                    ).top;

                    int altura = alturaOriginal + superior;

                    view.getLayoutParams().height = altura;

                    view.setPadding(
                            view.getPaddingLeft(),
                            paddingOriginal + superior,
                            view.getPaddingRight(),
                            view.getPaddingBottom()
                    );

                    float limite = (float) superior / altura;

                    fondo.setColors(
                            new int[]{
                                    colorBarra,
                                    colorBarra,
                                    colorToolbar,
                                    colorToolbar
                            },
                            new float[]{
                                    0f, limite, limite, 1f
                            }
                    );

                    view.setBackground(fondo);

                    view.requestLayout();

                    return insets;
                }
        );
    }

}
