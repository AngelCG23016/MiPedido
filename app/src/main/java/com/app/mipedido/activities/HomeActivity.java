package com.app.mipedido.activities;

import android.os.Bundle;
import android.content.Context;
import com.app.mipedido.utils.TemaCloud;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.databinding.ActivityHomeBinding;
import com.app.mipedido.fragments.CarritoFragment;
import com.app.mipedido.fragments.InicioFragment;
import com.app.mipedido.fragments.MisPedidosFragment;
import com.app.mipedido.fragments.PerfilFragment;
import com.app.mipedido.fragments.ListaProductosFragment;
import com.app.mipedido.utils.PrefManager;
import com.app.mipedido.fragments.AdminPedidosFragment;
import com.app.mipedido.database.PedidoCloudSync;
import com.app.mipedido.database.ProductoRepository;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;

    @Override
    protected void attachBaseContext(Context newBase) {
        TemaCloud.aplicar(newBase);
        super.attachBaseContext(newBase);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        PedidoCloudSync.solicitar(this);

        PrefManager prefs = new PrefManager(this);
        binding.bottomNavigation.getMenu().clear();
        binding.bottomNavigation.inflateMenu(prefs.isAdmin() ? R.menu.home_menu_admin : R.menu.home_menu);

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                selectedFragment = new InicioFragment();
                actualizarCatalogo();
            } else if (id == R.id.nav_products) {
                selectedFragment = new ListaProductosFragment();
                actualizarCatalogo();
            } else if (id == R.id.nav_cart) {
                selectedFragment = new CarritoFragment();
            } else if (id == R.id.nav_orders) {
                selectedFragment = new MisPedidosFragment();
            } else if (id == R.id.nav_admin_orders) {
                selectedFragment = new AdminPedidosFragment();
            } else if (id == R.id.nav_profile) {
                selectedFragment = new PerfilFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            int destino = getIntent().getIntExtra("nav_target", 0);
            if (destino != 0) {
                binding.bottomNavigation.setSelectedItemId(destino);
            } else {
                loadFragment(new InicioFragment());
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarCatalogo();
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    public void irACarrito() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_cart);
    }

    public void irACatalogo() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_products);
    }

    public void irAPedidos() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_orders);
    }


    private void actualizarCatalogo() {

        ProductoRepository.solicitarSincronizacion(this);
    }

}
