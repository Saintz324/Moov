package com.example.moov_grupo4.ui.workout;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.example.moov_grupo4.R;
import com.example.moov_grupo4.database.DatabaseHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Locale;

public class WorkoutDetailsActivity extends AppCompatActivity {
    private DatabaseHelper db;
    private FirebaseFirestore firestore;
    private TextView txtTipo, txtDist, txtDur, txtVel, txtCal, txtData, txtRitmo, txtPassos;
    private LinearLayout layoutPassos;
    private CardView btnDeleteWorkout;
    private int workoutId;
    private long dataTreino;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_workout_details);

        // Configurar status bar transparente
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        // Botão voltar
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        db = new DatabaseHelper(this);
        firestore = FirebaseFirestore.getInstance();

        // Inicializar views
        txtTipo = findViewById(R.id.txtTipo);
        txtDist = findViewById(R.id.txtDist);
        txtDur = findViewById(R.id.txtDur);
        txtVel = findViewById(R.id.txtVel);
        txtCal = findViewById(R.id.txtCal);
        txtData = findViewById(R.id.txtData);
        txtRitmo = findViewById(R.id.txtRitmo);
        txtPassos = findViewById(R.id.txtPassos);
        layoutPassos = findViewById(R.id.layoutPassos);
        btnDeleteWorkout = findViewById(R.id.btnDeleteWorkout);

        // Carregar detalhes do treino
        workoutId = getIntent().getIntExtra("workout_id", -1);
        if (workoutId != -1) {
            carregarDetalhesTreino(workoutId);
        }

        // Configurar botão de deletar
        btnDeleteWorkout.setOnClickListener(v -> mostrarDialogoDeletar());
    }

    private void carregarDetalhesTreino(int id) {
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT * FROM " + DatabaseHelper.TABLE_TREINOS + " WHERE id=?",
                new String[]{String.valueOf(id)}
        );

        if (c.moveToFirst()) {
            // Tipo de atividade
            String tipo = c.getString(c.getColumnIndexOrThrow("tipo_atividade"));
            txtTipo.setText(tipo);

            // Distância
            double distanciaKm = c.getDouble(c.getColumnIndexOrThrow("distancia"));
            txtDist.setText(String.format(Locale.getDefault(), "%.2f km", distanciaKm));

            // Duração
            int duracaoSeg = c.getInt(c.getColumnIndexOrThrow("duracao"));
            txtDur.setText(formatSeg(duracaoSeg));

            // Velocidade média
            double velocidade = c.getDouble(c.getColumnIndexOrThrow("velocidade_media"));
            txtVel.setText(String.format(Locale.getDefault(), "%.1f km/h", velocidade));

            // Calorias
            double calorias = c.getDouble(c.getColumnIndexOrThrow("calorias"));
            txtCal.setText(String.format(Locale.getDefault(), "%.0f kcal", calorias));

            // Data
            dataTreino = c.getLong(c.getColumnIndexOrThrow("data_treino"));
            txtData.setText(c.getString(c.getColumnIndexOrThrow("data_treino")));

            // Calcular ritmo médio (min/km) com validação
            if (distanciaKm > 0.1 && duracaoSeg > 0) {
                double minutosPorKm = (duracaoSeg / 60.0) / distanciaKm;

                if (minutosPorKm >= 2.0 && minutosPorKm <= 20.0) {
                    int minutos = (int) minutosPorKm;
                    int segundos = (int) ((minutosPorKm - minutos) * 60);
                    txtRitmo.setText(String.format(Locale.getDefault(), "%d:%02d min/km", minutos, segundos));
                } else if (minutosPorKm < 2.0) {
                    txtRitmo.setText("< 2:00 min/km");
                } else {
                    txtRitmo.setText("> 20:00 min/km");
                }
            } else {
                txtRitmo.setText("-- : -- min/km");
            }

            // Mostrar passos apenas para corrida e caminhada
            if (tipo.equalsIgnoreCase("Corrida") || tipo.equalsIgnoreCase("Caminhada")) {
                layoutPassos.setVisibility(View.VISIBLE);
                double passoPorKm = tipo.equalsIgnoreCase("Corrida") ? 1176 : 1282;
                int passosEstimados = (int) (distanciaKm * passoPorKm);

                if (passosEstimados > 0) {
                    txtPassos.setText(String.format(Locale.getDefault(), "%,d passos", passosEstimados));
                } else {
                    txtPassos.setText("0 passos");
                }
            } else {
                layoutPassos.setVisibility(View.GONE);
            }
        }
        c.close();
    }

    private void mostrarDialogoDeletar() {
        new AlertDialog.Builder(this)
                .setTitle("Deletar Treino")
                .setMessage("Tem certeza que deseja deletar este treino? Esta ação não pode ser desfeita.")
                .setPositiveButton("Deletar", (dialog, which) -> deletarTreino())
                .setNegativeButton("Cancelar", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void deletarTreino() {
        // Deletar do banco local
        int linhasAfetadas = db.getWritableDatabase().delete(
                DatabaseHelper.TABLE_TREINOS,
                "id = ?",
                new String[]{String.valueOf(workoutId)}
        );

        if (linhasAfetadas > 0) {
            // Deletar do Firebase se o usuário estiver logado
            String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                    ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                    : null;

            if (uid != null && dataTreino > 0) {
                // ✅ Deleta diretamente usando o timestamp como ID do documento
                firestore.collection("utilizadores")
                        .document(uid)
                        .collection("treinos")
                        .document(String.valueOf(dataTreino)) // ← ID do documento é o timestamp!
                        .delete()
                        .addOnSuccessListener(aVoid -> {
                            android.util.Log.d("WorkoutDetails", "✅ Treino deletado do Firebase");
                        })
                        .addOnFailureListener(e -> {
                            android.util.Log.e("WorkoutDetails", "❌ Erro ao deletar do Firebase: " + e.getMessage());
                        });
            }

            Toast.makeText(this, "Treino deletado com sucesso!", Toast.LENGTH_SHORT).show();
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        } else {
            Toast.makeText(this, "Erro ao deletar treino", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatSeg(int s) {
        int h = s / 3600;
        int m = (s % 3600) / 60;
        int sec = s % 60;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, sec);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}