package com.example.moov_grupo4.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;

import com.example.moov_grupo4.R;
import com.example.moov_grupo4.databinding.ActivityMainBinding;
import com.example.moov_grupo4.utils.SessionManager;
import com.example.moov_grupo4.ui.auth.LoginActivity;
import com.example.moov_grupo4.ui.dashboard.DashboardActivity;
import com.example.moov_grupo4.ui.history.HistoryActivity;
import com.example.moov_grupo4.ui.profile.ProfileActivity;
import com.example.moov_grupo4.ui.workout.WorkoutActivity;
import com.google.android.material.navigation.NavigationView;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityMainBinding b;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        // Configurar toolbar
        setSupportActionBar(b.toolbar);

        // Iniciar sessão
        session = new SessionManager(this);

        // Se o utilizador não estiver logado, volta ao Login
        if (!session.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Configurar Drawer
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                b.drawer,
                b.toolbar,
                R.string.app_name,
                R.string.app_name
        );
        b.drawer.addDrawerListener(toggle);
        toggle.syncState();

        // Listener do menu lateral

        // Abre o Dashboard por defeito
        startActivity(new Intent(this, DashboardActivity.class));
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_dashboard) {
            startActivity(new Intent(this, DashboardActivity.class));
        } else if (id == R.id.menu_history) {
            startActivity(new Intent(this, HistoryActivity.class));
        } else if (id == R.id.menu_workout) {
            startActivity(new Intent(this, WorkoutActivity.class));
        } else if (id == R.id.menu_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
        } else if (id == R.id.menu_logout) {
            session.logout();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }

        b.drawer.close();
        return true;
    }
}
