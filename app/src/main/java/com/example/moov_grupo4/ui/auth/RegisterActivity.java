package com.example.moov_grupo4.ui.auth;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.moov_grupo4.R;
import com.example.moov_grupo4.databinding.ActivityRegisterBinding;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        // Botão principal de registro
        binding.btnRegister.setOnClickListener(v -> registerUser());

        // Link para ir ao login
        binding.linkLogin.setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));
    }

    private void registerUser() {
        String nome = binding.inputName.getText().toString().trim();
        String email = binding.inputEmail.getText().toString().trim();
        String password = binding.inputPassword.getText().toString().trim();
        String sexo = binding.spinnerSexo.getSelectedItem().toString();
        String idadeStr = binding.inputIdade.getText().toString().trim();
        String pesoStr = binding.inputPeso.getText().toString().trim();
        String alturaStr = binding.inputAltura.getText().toString().trim();

        if (nome.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showStyledSnack("⚠️ Preenche todos os campos obrigatórios.", true);
            return;
        }

        if (password.length() < 6) {
            showStyledSnack("🔒 A palavra-passe deve ter pelo menos 6 caracteres.", true);
            return;
        }

        showStyledSnack("⏳ A criar conta...", false);

        int idade = idadeStr.isEmpty() ? 0 : Integer.parseInt(idadeStr);
        double peso = pesoStr.isEmpty() ? 0 : Double.parseDouble(pesoStr);
        double altura = alturaStr.isEmpty() ? 0 : Double.parseDouble(alturaStr);

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    String uid = firebaseAuth.getCurrentUser().getUid();

                    Map<String, Object> userData = new HashMap<>();
                    userData.put("nome", nome);
                    userData.put("nome_completo", nome);
                    userData.put("email", email);
                    userData.put("sexo", sexo);
                    userData.put("idade", idade);
                    userData.put("peso", peso);
                    userData.put("altura", altura);


                    firestore.collection("utilizadores").document(uid)
                            .set(userData)
                            .addOnSuccessListener(aVoid -> {
                                showStyledSnack("🎉 Conta criada com sucesso! Redirecionando para o login...", false);

                                // 🔹 Aguardar antes de sair do Firebase (garante logout completo)
                                new Handler().postDelayed(() -> {
                                    firebaseAuth.signOut(); // Agora o logout acontece de forma segura

                                    Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                                    intent.putExtra("fromRegister", true);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(intent);
                                    finish();
                                }, 1800);
                            })
                            .addOnFailureListener(e ->
                                    showStyledSnack("❌ Erro ao guardar dados. Tenta novamente.", true));
                })
                .addOnFailureListener(e -> {
                    String mensagemErro;
                    String erro = e.getMessage() != null ? e.getMessage() : "";

                    if (erro.contains("email address is already in use")) {
                        mensagemErro = "⚠️ Este e-mail já está registado.";
                    } else if (erro.contains("badly formatted")) {
                        mensagemErro = "📧 E-mail inválido.";
                    } else if (erro.contains("network error")) {
                        mensagemErro = "📡 Verifica a tua conexão à internet.";
                    } else {
                        mensagemErro = "❌ Falha ao criar conta. " + erro;
                    }

                    showStyledSnack(mensagemErro, true);
                });
    }

    // 🔹 Snackbar estilizado com curvas e cores modernas
    private void showStyledSnack(String mensagem, boolean isError) {
        Snackbar snackbar = Snackbar.make(binding.getRoot(), mensagem, Snackbar.LENGTH_LONG);

        // Fundo arredondado com cor customizada
        View sbView = snackbar.getView();
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(50f);
        background.setColor(getResources().getColor(
                isError ? android.R.color.holo_red_dark : R.color.teal_700
        ));
        sbView.setBackground(background);
        sbView.setElevation(12f);

        // Texto estilizado
        TextView textView = sbView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        textView.setTextColor(getResources().getColor(android.R.color.white));
        textView.setTextSize(15);
        textView.setMaxLines(4);
        textView.setPadding(24, 16, 24, 16);
        textView.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

        snackbar.show();
    }
}
