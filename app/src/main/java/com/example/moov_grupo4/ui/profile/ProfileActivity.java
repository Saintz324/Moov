package com.example.moov_grupo4.ui.profile;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.moov_grupo4.R;
import com.example.moov_grupo4.database.DatabaseHelper;
import com.example.moov_grupo4.databinding.ActivityProfileBinding;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;


import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private FirebaseFirestore firestore;
    private FirebaseAuth auth;
    private DatabaseHelper db;

    private String uid;
    private int userId;
    private String userEmail;

    private Uri selectedImageUri;

    private double pesoInicial = 0;
    private double pesoMeta = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // ======== NAVBAR =========
        LinearLayout nav = findViewById(R.id.customNav);
        setActiveNavItem(3);

        for (int i = 0; i < nav.getChildCount(); i++) {
            final int index = i;
            View item = nav.getChildAt(i);
            item.setOnClickListener(v -> {
                setActiveNavItem(index);
                openActivity(index);
            });
        }

        // ======== FIREBASE / DB =========
        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        db = new DatabaseHelper(this);

        if (auth.getCurrentUser() == null) {
            showStyledSnack("Erro: Nenhum utilizador autenticado. Faz login novamente.", true);
            finish();
            return;
        }

        uid = auth.getCurrentUser().getUid();
        userEmail = auth.getCurrentUser().getEmail();
        userId = db.getUserIdByEmail(userEmail);

        binding.txtEmail.setText(userEmail);

        configurarPickerImagem();
        configurarClicks();
        carregarPerfil();
        carregarResumoTreinos();
    }

    // =====================================================
    // 🔹 Configurar botões
    // =====================================================
    private void configurarClicks() {
        binding.btnGuardar.setOnClickListener(v -> guardarAlteracoes());
        binding.btnChangePhoto.setOnClickListener(v -> abrirGaleria());
        binding.btnLogout.setOnClickListener(v -> realizarLogout());
    }

    private void realizarLogout() {
        FirebaseAuth.getInstance().signOut();
        db.limparDadosUsers(); // apaga os dados locais do utilizador

        Intent intent = new Intent(this, com.example.moov_grupo4.ui.auth.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();

        showStyledSnack("Sessão terminada com sucesso!", false);
    }


    // =====================================================
    // 🔹 Abrir galeria
    // =====================================================
// =====================================================
// 🔹 Selecionar imagem de perfil (compatível com Android 10+ e antigo)
// =====================================================
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    private void configurarPickerImagem() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            selectedImageUri = uri;

                            // Mostrar imediatamente a imagem selecionada
                            Glide.with(this)
                                    .load(uri)
                                    .circleCrop()
                                    .into(binding.imgProfile);

                            // Guardar localmente
                            uploadFotoPerfil(uri);
                        } else {
                            showStyledSnack("Nenhuma imagem selecionada.", true);
                        }
                    }
                }
        );
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }


    // =====================================================
    // 🔹 Carregar dados do perfil
    // =====================================================
    // =====================================================
// 🔹 Carregar dados do perfil (cria automaticamente se não existir)
// =====================================================
    private void carregarPerfil() {
        showStyledSnack("A carregar dados do perfil...", false);

        firestore.collection("utilizadores").document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        // 🔹 Documento encontrado → carrega dados normalmente
                        String nome = document.getString("nome");
                        binding.inputNome.setText(nome);
                        binding.inputSexo.setText(document.getString("sexo"));

                        Object idade = document.get("idade");
                        Object peso = document.get("peso");
                        Object altura = document.get("altura");
                        String fotoUrl = document.getString("foto_perfil");

                        binding.inputIdade.setText(idade != null ? idade.toString() : "");
                        binding.inputPeso.setText(peso != null ? peso.toString() : "");
                        binding.inputAltura.setText(altura != null ? altura.toString() : "");

                        if (peso != null) {
                            pesoInicial = Double.parseDouble(peso.toString());
                            pesoMeta = pesoInicial * 0.95;
                            binding.txtPesoInicial.setText(String.format("%.1fkg", pesoInicial));
                            binding.txtPesoMeta.setText(String.format("%.1fkg", pesoMeta));
                        }

                        if (fotoUrl != null && !fotoUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(fotoUrl)
                                    .placeholder(R.drawable.ic_user)
                                    .circleCrop()
                                    .into(binding.imgProfile);
                        }

                        showStyledSnack("Perfil carregado com sucesso!", false);

                    } else {
                        showStyledSnack("Perfil não encontrado. Verifica se o registo foi concluído corretamente.", true);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("Profile", "Erro Firestore: " + e.getMessage());
                    showStyledSnack("Falha ao carregar dados. Verifica tua conexão.", true);
                });
    }


    // =====================================================
    // 🔹 Estatísticas simples (apenas calorias)
    // =====================================================
    private void carregarResumoTreinos() {
        Cursor cursor = db.getHistoricoTreinos(userId);
        double totalCalorias = 0;

        if (cursor != null && cursor.moveToFirst()) {
            do {
                totalCalorias += cursor.getDouble(cursor.getColumnIndexOrThrow("calorias"));
            } while (cursor.moveToNext());
            cursor.close();
        }

        binding.txtCaloriasTotais.setText(String.format("%.0f kcal", totalCalorias));
    }

    // =====================================================
    // 🔹 Guardar alterações
    // =====================================================
    private void guardarAlteracoes() {
        String nome = binding.inputNome.getText().toString().trim();
        String sexo = binding.inputSexo.getText().toString().trim();
        String idadeStr = binding.inputIdade.getText().toString().trim();
        String pesoStr = binding.inputPeso.getText().toString().trim();
        String alturaStr = binding.inputAltura.getText().toString().trim();

        if (nome.isEmpty()) {
            showStyledSnack("O nome não pode estar vazio.", true);
            binding.inputNome.requestFocus();
            return;
        }

        int idade = idadeStr.isEmpty() ? 0 : Integer.parseInt(idadeStr);
        double peso = pesoStr.isEmpty() ? 0 : Double.parseDouble(pesoStr);
        double altura = alturaStr.isEmpty() ? 0 : Double.parseDouble(alturaStr);

        Map<String, Object> dadosAtualizados = new HashMap<>();
        dadosAtualizados.put("nome", nome);
        dadosAtualizados.put("sexo", sexo);
        dadosAtualizados.put("idade", idade);
        dadosAtualizados.put("peso", peso);
        dadosAtualizados.put("altura", altura);

        firestore.collection("utilizadores").document(uid)
                .update(dadosAtualizados)
                .addOnSuccessListener(aVoid -> {
                    db.updateUserProfile(userId, nome, sexo, idade, peso, altura, null);

                    if (peso > 0) {
                        pesoInicial = peso;
                        pesoMeta = peso * 0.95;
                        binding.txtPesoInicial.setText(String.format("%.1fkg", pesoInicial));
                        binding.txtPesoMeta.setText(String.format("%.1fkg", pesoMeta));
                    }

                    showStyledSnack("✓ Perfil atualizado com sucesso!", false);
                })
                .addOnFailureListener(e -> {
                    Log.e("Profile", "Erro ao guardar: " + e.getMessage());
                    showStyledSnack("Erro ao guardar alterações.", true);
                });
    }

    // =====================================================
// 🔹 Guardar foto de perfil localmente (sem Firebase)
// =====================================================
    private void uploadFotoPerfil(Uri imageUri) {
        if (imageUri == null) {
            showStyledSnack("Nenhuma imagem selecionada.", true);
            return;
        }

        try {
            // Caminho do arquivo local
            java.io.File diretorio = new java.io.File(getFilesDir(), "profile_photos");
            if (!diretorio.exists()) diretorio.mkdirs();

            String fileName = uid + "_" + System.currentTimeMillis() + ".jpg";
            java.io.File destino = new java.io.File(diretorio, fileName);
// Remove versões antigas (limpeza opcional)
            for (java.io.File file : diretorio.listFiles()) {
                if (file.getName().startsWith(uid + "_") && !file.getName().equals(fileName)) {
                    file.delete();
                }
            }

            // Copia a imagem escolhida para o diretório do app
            try (java.io.InputStream input = getContentResolver().openInputStream(imageUri);
                 java.io.OutputStream output = new java.io.FileOutputStream(destino)) {
                byte[] buffer = new byte[1024];
                int length;
                while ((length = input.read(buffer)) > 0) {
                    output.write(buffer, 0, length);
                }
            }

            // Guarda o caminho local no Firestore (opcional)
            String caminhoLocal = destino.getAbsolutePath();
            Map<String, Object> update = new HashMap<>();
            update.put("foto_perfil", caminhoLocal);
            firestore.collection("utilizadores").document(uid).update(update);

            // Atualiza também no SQLite
            db.updateUserProfile(userId, null, null, 0, 0, 0, caminhoLocal);

            // Mostra imagem imediatamente
            Glide.with(this)
                    .load(destino)
                    .circleCrop()
                    .into(binding.imgProfile);
                    Glide.get(this).clearMemory();
                    new Thread(() -> Glide.get(this).clearDiskCache()).start();

            showStyledSnack("✓ Foto de perfil atualizada localmente!", false);

        } catch (Exception e) {
            Log.e("Profile", "Erro ao salvar foto: " + e.getMessage());
            showStyledSnack("Erro ao salvar foto localmente.", true);
        }
    }



    // =====================================================
    // 🔹 Navbar
    // =====================================================
    private void setActiveNavItem(int index) {
        LinearLayout nav = findViewById(R.id.customNav);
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
                intent = new Intent(this, com.example.moov_grupo4.ui.dashboard.DashboardActivity.class);
                break;
            case 1:
                intent = new Intent(this, com.example.moov_grupo4.ui.history.HistoryActivity.class);
                break;
            case 2:
                intent = new Intent(this, com.example.moov_grupo4.ui.workout.WorkoutActivity.class);
                break;
            case 3:
                return;
        }
        if (intent != null) {
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        }
    }

    // =====================================================
    // 🔹 Snackbar estilizada
    // =====================================================
    private void showStyledSnack(String mensagem, boolean isError) {
        Snackbar snackbar = Snackbar.make(binding.getRoot(), mensagem, Snackbar.LENGTH_SHORT);

        View sbView = snackbar.getView();
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(60f);
        background.setColor(isError ? Color.parseColor("#FF5252") : Color.parseColor("#4CAF50"));
        sbView.setBackground(background);
        sbView.setElevation(16f);

        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) sbView.getLayoutParams();
        params.gravity = android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL;
        params.topMargin = 100;
        params.leftMargin = 32;
        params.rightMargin = 32;
        sbView.setLayoutParams(params);

        TextView textView = sbView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        textView.setTextColor(Color.WHITE);
        textView.setTextSize(14);
        textView.setMaxLines(3);
        textView.setPadding(32, 12, 32, 12);
        textView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        snackbar.show();
    }
}
