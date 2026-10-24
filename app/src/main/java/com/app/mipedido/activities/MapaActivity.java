package com.app.mipedido.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.app.mipedido.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class MapaActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap mapa;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mapa);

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
}
