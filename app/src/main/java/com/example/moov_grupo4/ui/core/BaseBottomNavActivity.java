package com.example.moov_grupo4.ui.core;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.moov_grupo4.R;
import com.example.moov_grupo4.ui.dashboard.DashboardActivity;
import com.example.moov_grupo4.ui.history.HistoryActivity;
import com.example.moov_grupo4.ui.profile.ProfileActivity;
import com.example.moov_grupo4.ui.workout.WorkoutActivity;

public abstract class BaseBottomNavActivity extends AppCompatActivity {

    protected LinearLayout customNav;

    protected abstract int getContentLayoutRes();
    protected abstract int getSelectedItemId();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);

        customNav = findViewById(R.id.customNav);
        if (customNav == null) {
            android.util.Log.e("BaseBottomNavActivity", "❌ customNav == null! Verifique o layout.");
            return;
        }

        setupNavigation();
        setActiveNavItem(getSelectedItemId());
    }

    private void setupNavigation() {
        for (int i = 0; i < customNav.getChildCount(); i++) {
            final int index = i;
            View item = customNav.getChildAt(i);
            item.setOnClickListener(v -> {
                setActiveNavItem(index);
                openActivity(index);
            });
        }
    }

    protected void setActiveNavItem(int index) {
        if (customNav == null) return;

        for (int i = 0; i < customNav.getChildCount(); i++) {
            FrameLayout item = (FrameLayout) customNav.getChildAt(i);
            View circle = item.findViewById(R.id.circleBg);
            ImageView icon = item.findViewById(R.id.icon);
            ImageView iconProfile = item.findViewById(R.id.iconProfile);
            TextView label = item.findViewById(R.id.label);

            ImageView currentIcon = (icon != null) ? icon : iconProfile;
            if (currentIcon == null || label == null) continue;

            if (i == index) {
                if (circle != null) circle.setVisibility(View.VISIBLE);
                currentIcon.setColorFilter(Color.BLACK);
                label.setTextColor(Color.BLACK);
            } else {
                if (circle != null) circle.setVisibility(View.GONE);
                currentIcon.setColorFilter(Color.WHITE);
                label.setTextColor(Color.WHITE);
            }
        }
    }

    private void openActivity(int index) {
        Intent intent = null;

        switch (index) {
            case 0: // Início
                intent = new Intent(this, DashboardActivity.class);
                break;
            case 1: // Histórico
                intent = new Intent(this, HistoryActivity.class);
                break;
            case 2: // Treino
                intent = new Intent(this, WorkoutActivity.class);
                break;
            case 3: // Perfil
                intent = new Intent(this, ProfileActivity.class);
                break;
        }

        if (intent != null && !this.getClass().equals(intent.getComponent().getClassName())) {
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        }
    }
}