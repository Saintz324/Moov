package com.example.moov_grupo4.ui.dashboard;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.moov_grupo4.R;
import com.example.moov_grupo4.database.DatabaseHelper;
import com.example.moov_grupo4.ui.history.HistoryActivity;
import com.example.moov_grupo4.ui.profile.ProfileActivity;
import com.example.moov_grupo4.ui.workout.WorkoutActivity;
import com.example.moov_grupo4.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {
    LinearLayout nav;

    private TextView txtHello, txtDate, txtLastType, txtLastDetail;
    private TextView txtDistanciaHoje, txtCaloriasHoje, txtChallengeStatus;
    private ProgressBar progressChallenge;
    private MaterialButton btnStartNow;
    private ImageView btnBell, imgAvatar;
    private LinearLayout rowDays; // 🟣 adicionado para o calendário

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private DatabaseHelper db;
    private SessionManager session;
    private String uid;

    private final android.content.BroadcastReceiver receiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, android.content.Intent intent) {
            if (intent != null && "UPDATE_DASHBOARD".equals(intent.getAction())) {
                carregarUltimoTreino();
                carregarMetricasHoje();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        nav = findViewById(R.id.customNav);
        setActiveNavItem(0);

        for (int i = 0; i < nav.getChildCount(); i++) {
            final int index = i;
            View item = nav.getChildAt(i);
            item.setOnClickListener(v -> {
                setActiveNavItem(index);
                openActivity(index);
            });
        }

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        db = new DatabaseHelper(this);
        session = new SessionManager(this);

        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, com.example.moov_grupo4.ui.auth.LoginActivity.class));
            finish();
            return;
        }

        uid = auth.getCurrentUser().getUid();

        // Referências do layout
        txtHello = findViewById(R.id.txtHello);
        txtDate = findViewById(R.id.txtDate);
        txtLastType = findViewById(R.id.txtLastType);
        txtLastDetail = findViewById(R.id.txtLastDetail);
        txtDistanciaHoje = findViewById(R.id.txtDistanciaHoje);
        txtCaloriasHoje = findViewById(R.id.txtCaloriasHoje);
        txtChallengeStatus = findViewById(R.id.txtChallengeStatus);
        progressChallenge = findViewById(R.id.progressChallenge);
        btnStartNow = findViewById(R.id.btnStartNow);
        btnBell = findViewById(R.id.btnBell);
        imgAvatar = findViewById(R.id.imgAvatar);
        rowDays = findViewById(R.id.rowDays); // 🟣 container do calendário

        carregarHeader();
        gerarDiasDaSemana(); // 🟣 chama o calendário
        carregarUltimoTreino();
        carregarMetricasHoje();

        btnStartNow.setOnClickListener(v -> {
            startActivity(new Intent(this, WorkoutActivity.class));
        });

        btnBell.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(
                receiver,
                new android.content.IntentFilter("UPDATE_DASHBOARD"),
                android.content.Context.RECEIVER_NOT_EXPORTED
        );
        carregarUltimoTreino();
        carregarMetricasHoje();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(receiver);
    }

    // =====================================================
    // 🗓️ GERAR DIAS DA SEMANA (CALENDÁRIO)
    // =====================================================
    private void gerarDiasDaSemana() {
        if (rowDays == null) return;

        rowDays.removeAllViews();

        Calendar hoje = Calendar.getInstance();
        SimpleDateFormat sdfDia = new SimpleDateFormat("EEE", Locale.getDefault());
        SimpleDateFormat sdfNum = new SimpleDateFormat("dd", Locale.getDefault());

        for (int i = -3; i <= 3; i++) {
            Calendar dia = (Calendar) hoje.clone();
            dia.add(Calendar.DAY_OF_MONTH, i);

            View chip = getLayoutInflater().inflate(R.layout.item_day_chip, rowDays, false);
            TextView txtDay = chip.findViewById(R.id.txtDay);
            TextView txtNum = chip.findViewById(R.id.txtNum);

            txtDay.setText(sdfDia.format(dia.getTime()));
            txtNum.setText(sdfNum.format(dia.getTime()));

            if (i == 0) {
                chip.setBackgroundResource(R.drawable.bg_day_selected);
                txtDay.setTextColor(Color.WHITE);
                txtNum.setTextColor(Color.WHITE);
            }

            rowDays.addView(chip);
        }
    }

    private void setActiveNavItem(int index) {
        if (nav == null) return;

        for (int i = 0; i < nav.getChildCount(); i++) {
            FrameLayout item = (FrameLayout) nav.getChildAt(i);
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
                return; // Já estamos na Dashboard
            case 1:
                intent = new Intent(this, HistoryActivity.class);
                break;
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

    private void carregarHeader() {
        firestore.collection("utilizadores").document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    String nomeFinal = "Atleta";
                    String fotoUrl = null;

                    if (documentSnapshot.exists()) {
                        String nomeCompleto = documentSnapshot.getString("nome_completo");
                        String nome = documentSnapshot.getString("nome");
                        nomeFinal = (nomeCompleto != null && !nomeCompleto.isEmpty())
                                ? nomeCompleto
                                : (nome != null && !nome.isEmpty() ? nome : "Atleta");

                        fotoUrl = documentSnapshot.getString("foto_perfil");
                    }

                    if (fotoUrl == null || fotoUrl.isEmpty()) {
                        try {
                            int userIdLocal = session.getUserLocalId();
                            android.database.Cursor c = db.getUserById(userIdLocal);

                            if (c != null && c.moveToFirst()) {
                                int index = c.getColumnIndex("foto_perfil");
                                if (index != -1) {
                                    fotoUrl = c.getString(index);
                                }
                                c.close();
                            }
                        } catch (Exception e) {
                            Log.e("Dashboard", "Erro ao buscar foto local: " + e.getMessage());
                        }
                    }

                    txtHello.setText("Olá, " + nomeFinal);

                    if (fotoUrl != null && !fotoUrl.isEmpty()) {
                        java.io.File file = new java.io.File(fotoUrl);
                        if (file.exists()) {
                            Glide.with(this)
                                    .load(file)
                                    .circleCrop()
                                    .into(imgAvatar);
                        } else {
                            Glide.with(this)
                                    .load(fotoUrl)
                                    .circleCrop()
                                    .into(imgAvatar);
                        }
                    } else {
                        imgAvatar.setImageResource(R.drawable.ic_user);
                    }

                })
                .addOnFailureListener(e -> {
                    txtHello.setText("Olá, atleta");
                    Log.e("Dashboard", "Erro ao carregar dados: " + e.getMessage());
                });

        String dataAtual = new SimpleDateFormat("EEEE, dd MMM", new Locale("pt", "PT"))
                .format(Calendar.getInstance().getTime());
        txtDate.setText("Hoje " + dataAtual);
    }

    private void carregarUltimoTreino() {
        android.database.Cursor c = db.getHistoricoTreinos(session.getUserLocalId());
        if (c != null && c.moveToFirst()) {
            String tipo = c.getString(c.getColumnIndexOrThrow("tipo_atividade"));
            double km = c.getDouble(c.getColumnIndexOrThrow("distancia"));
            int duracao = c.getInt(c.getColumnIndexOrThrow("duracao"));

            txtLastType.setText(tipo);

            if (duracao < 60) {
                txtLastDetail.setText(String.format(Locale.getDefault(),
                        "%.1f km • %d seg", km, duracao));
            } else {
                int minutos = duracao / 60;
                txtLastDetail.setText(String.format(Locale.getDefault(),
                        "%.1f km • %d min", km, minutos));
            }
            c.close();
        } else {
            txtLastType.setText("Nenhum treino ainda");
            txtLastDetail.setText("Começa um treino hoje!");
        }
    }

    private void carregarMetricasHoje() {
        // Data de hoje às 00:00
        Calendar hoje = Calendar.getInstance();
        hoje.set(Calendar.HOUR_OF_DAY, 0);
        hoje.set(Calendar.MINUTE, 0);
        hoje.set(Calendar.SECOND, 0);
        hoje.set(Calendar.MILLISECOND, 0);
        long hojeTimestamp = hoje.getTimeInMillis();

        // Primeiro tenta buscar do Firebase
        firestore.collection("utilizadores")
                .document(uid)
                .collection("treinos")
                .whereGreaterThanOrEqualTo("data_treino", hojeTimestamp)
                .get()
                .addOnSuccessListener(query -> {
                    double totalKmHoje = 0;
                    double totalCaloriasHoje = 0;
                    int treinosHoje = query.size();

                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Double km = doc.getDouble("km");
                        Double calorias = doc.getDouble("calorias");

                        if (km != null) totalKmHoje += km;
                        if (calorias != null) totalCaloriasHoje += calorias;
                    }

                    atualizarUIMetricas(totalKmHoje, totalCaloriasHoje, treinosHoje);
                })
                .addOnFailureListener(e -> {
                    Log.e("Dashboard", "Erro Firebase, tentando local: " + e.getMessage());
                    carregarMetricasLocal(hojeTimestamp);
                });
    }

    private void carregarMetricasLocal(long hojeTimestamp) {
        android.database.Cursor c = db.getHistoricoTreinos(session.getUserLocalId());

        double totalKmHoje = 0;
        double totalCaloriasHoje = 0;
        int treinosHoje = 0;

        if (c != null && c.moveToFirst()) {
            do {
                long dataTreino = c.getLong(c.getColumnIndexOrThrow("data_treino"));

                if (dataTreino >= hojeTimestamp) {
                    double km = c.getDouble(c.getColumnIndexOrThrow("distancia"));
                    double calorias = c.getDouble(c.getColumnIndexOrThrow("calorias"));

                    totalKmHoje += km;
                    totalCaloriasHoje += calorias;
                    treinosHoje++;
                }
            } while (c.moveToNext());
            c.close();
        }

        atualizarUIMetricas(totalKmHoje, totalCaloriasHoje, treinosHoje);
    }

    private void atualizarUIMetricas(double km, double calorias, int treinos) {
        txtDistanciaHoje.setText(String.format(Locale.getDefault(), "%.1f", km));
        txtCaloriasHoje.setText(String.format(Locale.getDefault(), "%.0f", calorias));

        // Daily Challenge - Máximo 3 treinos por dia
        int metaTreinos = 3;
        int treinosLimitados = Math.min(treinos, metaTreinos); // Não passa de 3

        txtChallengeStatus.setText(String.format(Locale.getDefault(), "%d/%d", treinosLimitados, metaTreinos));

        int progresso = Math.min((treinosLimitados * 100) / metaTreinos, 100);
        progressChallenge.setProgress(progresso);

        // Muda texto e estado do botão
        if (treinosLimitados >= metaTreinos) {
            btnStartNow.setText("✓ META CONCLUÍDA");
            btnStartNow.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50")));
            btnStartNow.setEnabled(false);
        } else {
            btnStartNow.setText("INICIAR TREINO");
            btnStartNow.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#6A47A3")));
            btnStartNow.setEnabled(true);
        }
    }
}