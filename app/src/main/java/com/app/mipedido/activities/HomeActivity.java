package com.app.mipedido.activities;

import android.content.Context;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.app.mipedido.R;
import com.app.mipedido.databinding.ActivityHomeBinding;

import com.app.mipedido.fragments.CarritoFragment;
import com.app.mipedido.fragments.InicioFragment;
import com.app.mipedido.fragments.MisPedidosFragment;
import com.app.mipedido.fragments.PerfilFragment;
import com.app.mipedido.fragments.ListaProductosFragment;
import com.app.mipedido.fragments.AdminPedidosFragment;

import com.app.mipedido.database.PedidoCloudSync;
import com.app.mipedido.database.ProductoRepository;

import com.app.mipedido.utils.PrefManager;
import com.app.mipedido.utils.TemaCloud;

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

        binding = ActivityHomeBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        configurarNavegacion();

        if (savedInstanceState == null) {

            int destino = getIntent().getIntExtra(
                    "nav_target",
                    R.id.nav_home
            );

            if (binding.bottomNavigation.getMenu()
                    .findItem(destino) == null) {

                destino = R.id.nav_home;
            }

            binding.bottomNavigation.setSelectedItemId(
                    destino
            );
        }
    }

    private void configurarNavegacion() {

        PrefManager prefs = new PrefManager(this);

        binding.bottomNavigation.getMenu().clear();

        binding.bottomNavigation.inflateMenu(

                prefs.isAdmin()

                        ? R.menu.home_menu_admin

                        : R.menu.home_menu
        );

        binding.bottomNavigation
                .setOnItemSelectedListener(item -> {

                    PrefManager sesion =
                            new PrefManager(this);

                    if (!sesion.isLoggedIn()) {
                        return false;
                    }

                    boolean admin = sesion.isAdmin();

                    Fragment selectedFragment = null;

                    int id = item.getItemId();

                    if (id == R.id.nav_home) {

                        selectedFragment =
                                new InicioFragment();

                        actualizarCatalogo();

                    } else if (id == R.id.nav_products) {

                        selectedFragment =
                                new ListaProductosFragment();

                        actualizarCatalogo();

                    } else if (id == R.id.nav_cart
                            && !admin) {

                        selectedFragment =
                                new CarritoFragment();

                    } else if (id == R.id.nav_orders
                            && !admin) {

                        selectedFragment =
                                new MisPedidosFragment();

                    } else if (id == R.id.nav_admin_orders
                            && admin) {

                        selectedFragment =
                                new AdminPedidosFragment();

                    } else if (id == R.id.nav_profile) {

                        selectedFragment =
                                new PerfilFragment();
                    }

                    if (selectedFragment != null) {

                        return loadFragment(selectedFragment);
                    }

                    return false;
                });

        binding.bottomNavigation
                .setOnItemReselectedListener(item -> {

                    Fragment actual =
                            getSupportFragmentManager()
                                    .findFragmentById(
                                            R.id.fragment_container
                                    );

                    if (item.getItemId() == R.id.nav_products
                            && !(actual instanceof ListaProductosFragment)) {

                        irACatalogo();
                    }
                });
    }

    @Override
    protected void onResume() {

        super.onResume();

        PrefManager prefs = new PrefManager(this);

        if (prefs.isLoggedIn()) {

            actualizarCatalogo();

            PedidoCloudSync.solicitar(this);
        }
    }

    private boolean loadFragment(Fragment fragment) {

        if (getSupportFragmentManager().isStateSaved()) {

            return false;
        }

        getSupportFragmentManager()
                .popBackStackImmediate(
                        null,
                        androidx.fragment.app.FragmentManager
                                .POP_BACK_STACK_INCLUSIVE
                );

        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.fragment_container,
                        fragment
                )
                .commit();

        return true;
    }


    public void irACarrito() {

        PrefManager prefs = new PrefManager(this);

        if (prefs.isLoggedIn() && !prefs.isAdmin()) {

            binding.bottomNavigation.setSelectedItemId(
                    R.id.nav_cart
            );
        }
    }

    public void irACatalogo() {

        if (!new PrefManager(this).isLoggedIn()) {
            return;
        }

        if (binding.bottomNavigation.getSelectedItemId()
                == R.id.nav_products) {

            if (loadFragment(new ListaProductosFragment())) {

                actualizarCatalogo();
            }

        } else {

            binding.bottomNavigation.setSelectedItemId(
                    R.id.nav_products
            );
        }
    }

    public void irAPedidos() {

        PrefManager prefs = new PrefManager(this);

        if (!prefs.isLoggedIn()) {
            return;
        }

        binding.bottomNavigation.setSelectedItemId(

                prefs.isAdmin()

                        ? R.id.nav_admin_orders

                        : R.id.nav_orders
        );
    }

    private void actualizarCatalogo() {

        ProductoRepository
                .solicitarActualizacionCatalogo(this);
    }
}
