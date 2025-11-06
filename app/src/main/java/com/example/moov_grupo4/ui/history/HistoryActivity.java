package com.example.moov_grupo4.ui.history;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.moov_grupo4.R;
import com.example.moov_grupo4.database.DatabaseHelper;
import com.example.moov_grupo4.ui.dashboard.DashboardActivity;
import com.example.moov_grupo4.ui.profile.ProfileActivity;
import com.example.moov_grupo4.ui.workout.WorkoutActivity;
import com.example.moov_grupo4.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private LinearLayout containerHistory;
    private TextView txtTotalTreinos, txtTotalKm;

    private com.google.firebase.firestore.ListenerRegistration listener;

    private LinearLayout nav;
    private DatabaseHelper db;
    private SessionManager session;
    private FirebaseFirestore firestore;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        nav = findViewById(R.id.customNav);
        containerHistory = findViewById(R.id.containerHistory);
        txtTotalTreinos = findViewById(R.id.txtTotalTreinos);
        txtTotalKm = findViewById(R.id.txtTotalKm);

        db = new DatabaseHelper(this);
        session = new SessionManager(this);
        firestore = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;

        configurarNavbar();
        carregarTreinosLocais();
        calcularEstatisticas();
    }

    @Override
    protected void onStart() {
        super.onStart();
        sincronizarFirebase();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (listener != null) {
            listener.remove();
        }
    }

    private void configurarNavbar() {
        if (nav == null) return;

        setActiveNavItem(1);

        for (int i = 0; i < nav.getChildCount(); i++) {
            final int index = i;
            View item = nav.getChildAt(i);
            item.setOnClickListener(v -> {
                setActiveNavItem(index);
                openActivity(index);
            });
        }
    }

    private void setActiveNavItem(int index) {
        if (nav == null) return;

        for (int i = 0; i < nav.getChildCount(); i++) {
            FrameLayout item = (FrameLayout) nav.getChildAt(i);
            if (item == null) continue;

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
            case 0:
                intent = new Intent(this, DashboardActivity.class);
                break;
            case 1:
                return; // Já estamos no History
            case 2:
                intent = new Intent(this, WorkoutActivity.class);
                break;
            case 3:
                intent = new Intent(this, ProfileActivity.class);
                break;
        }

        if (intent != null) {
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        }
    }

    private void carregarTreinosLocais() {
        containerHistory.removeAllViews();
        int userId = session.getUserLocalId();
        android.database.Cursor c = db.getHistoricoTreinos(userId);

        if (c != null && c.moveToFirst()) {
            do {
                int id = c.getInt(c.getColumnIndexOrThrow("id"));
                String tipo = c.getString(c.getColumnIndexOrThrow("tipo_atividade"));
                double km = c.getDouble(c.getColumnIndexOrThrow("distancia"));
                int duracao = c.getInt(c.getColumnIndexOrThrow("duracao"));
                double calorias = c.getDouble(c.getColumnIndexOrThrow("calorias"));

                adicionarCard(id, tipo, km, duracao, calorias);
            } while (c.moveToNext());
            c.close();
        } else {
            adicionarTextoVazio();
        }
    }

    private void calcularEstatisticas() {
        int userId = session.getUserLocalId();
        android.database.Cursor c = db.getHistoricoTreinos(userId);

        int totalTreinos = 0;
        double totalKm = 0.0;

        if (c != null && c.moveToFirst()) {
            do {
                totalTreinos++;
                double km = c.getDouble(c.getColumnIndexOrThrow("distancia"));
                totalKm += km;
            } while (c.moveToNext());
            c.close();
        }

        txtTotalTreinos.setText(String.valueOf(totalTreinos));
        txtTotalKm.setText(String.format(Locale.getDefault(), "%.1f", totalKm));
    }

    private boolean sincronizando = false;

    private void sincronizarFirebase() {
        if (uid == null || sincronizando) return;

        sincronizando = true;

        firestore.collection("utilizadores")
                .document(uid)
                .collection("treinos")
                .get()
                .addOnSuccessListener(query -> {
                    int userId = session.getUserLocalId();
                    boolean novos = false;

                    for (DocumentSnapshot doc : query.getDocuments()) {
                        String tipo = doc.getString("tipo");
                        Double km = doc.getDouble("km");
                        Long duracao = doc.getLong("duracao");
                        Double vel = doc.getDouble("vel");
                        Double calorias = doc.getDouble("calorias");
                        Long dataTreino = doc.getLong("data_treino");

                        if (tipo == null || km == null || duracao == null || dataTreino == null)
                            continue;

                        if (!db.treinoExiste(userId, dataTreino)) {
                            db.inserirTreino(userId, tipo, km, duracao.intValue(), vel, calorias, dataTreino);
                            novos = true;
                        }
                    }

                    if (novos) {
                        carregarTreinosLocais();
                        calcularEstatisticas();
                    }
                    sincronizando = false;
                })
                .addOnFailureListener(e -> {
                    Log.e("HistoryActivity", "Erro ao sincronizar Firebase: " + e.getMessage());
                    sincronizando = false;
                });
    }

    private void adicionarCard(int id, String tipo, double km, int duracao, double calorias) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_workout_card, containerHistory, false);

        ImageView iconTipo = card.findViewById(R.id.iconTipo);
        TextView txtTipo = card.findViewById(R.id.txtTipo);
        TextView txtDuracao = card.findViewById(R.id.txtDuracao);
        TextView txtKm = card.findViewById(R.id.txtKm);
        TextView txtKcal = card.findViewById(R.id.txtKcal);

        // Define ícone baseado no tipo
        String tipoLower = tipo.toLowerCase();
        if (tipoLower.contains("corr")) {
            iconTipo.setImageResource(R.drawable.ic_steps);
        } else if (tipoLower.contains("caminh")) {
            iconTipo.setImageResource(R.drawable.ic_steps);
        } else if (tipoLower.contains("bici") || tipoLower.contains("bike")) {
            iconTipo.setImageResource(R.drawable.ic_speed);
        } else {
            iconTipo.setImageResource(R.drawable.ic_steps); // default
        }

        txtTipo.setText(tipo);
        txtDuracao.setText(formatarTempo(duracao));
        txtKm.setText(String.format(Locale.getDefault(), "%.2f km", km));
        txtKcal.setText(String.format(Locale.getDefault(), "%.0f kcal", calorias));

        card.setOnClickListener(v -> {
            Intent intent = new Intent(this, com.example.moov_grupo4.ui.workout.WorkoutDetailsActivity.class);
            intent.putExtra("workout_id", id);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        containerHistory.addView(card);
    }

    private void adicionarTextoVazio() {
        TextView t = new TextView(this);
        t.setText("Nenhum treino encontrado\n\nComece o seu primeiro treino hoje!");
        t.setTextColor(Color.GRAY);
        t.setTextSize(15f);
        t.setPadding(0, 60, 0, 0);
        t.setGravity(android.view.Gravity.CENTER);
        containerHistory.addView(t);

        // Stats vazios
        txtTotalTreinos.setText("0");
        txtTotalKm.setText("0.0");
    }

    private String formatarTempo(int segundos) {
        return String.format(Locale.getDefault(), "%02d:%02d:%02d",
                segundos / 3600, (segundos % 3600) / 60, segundos % 60);
    }
}