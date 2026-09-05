package com.app.mipedido;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.app.mipedido.util.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        BottomNavigationView bottom = findViewById(R.id.bottomNav);
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHost);
        NavController nav = navHost.getNavController();

        if ("ADMIN".equals(SessionManager.getInstance(this).getRole())) {
            bottom.inflateMenu(R.menu.menu_admin);
            nav.setGraph(R.navigation.nav_graph_admin);
        } else {
            bottom.inflateMenu(R.menu.menu_client);
            nav.setGraph(R.navigation.nav_graph_cliente);
        }
        NavigationUI.setupWithNavController(bottom, nav);
    }
}