package com.example.moov_grupo4.ui.auth;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.moov_grupo4.R;
import com.example.moov_grupo4.databinding.ActivityLoginBinding;
import com.example.moov_grupo4.ui.dashboard.DashboardActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseAuth = FirebaseAuth.getInstance();

        // 🔹 1. Se já estiver logado, pula direto para o Dashboard
        if (firebaseAuth.getCurrentUser() != null) {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            return;
        }

        // 🔹 Mensagem ao vir do RegisterActivity
        if (getIntent().getBooleanExtra("fromRegister", false)) {
            showStyledSnack("🎉 Conta criada! Faz login para continuar.", false);
        }

        // 🔹 Clique do botão de login
        binding.btnLogin.setOnClickListener(v -> loginUser());

        // 🔹 Link para recuperar senha
        binding.linkForgot.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        // 🔹 Link para registrar nova conta
        binding.linkRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void loginUser() {
        String email = binding.inputEmail.getText().toString().trim();
        String password = binding.inputPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            showStyledSnack("⚠️ Preenche o e-mail e a palavra-passe.", true);
            return;
        }

        showStyledSnack("⏳ A iniciar sessão...", false);

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    com.example.moov_grupo4.database.DatabaseHelper db =
                            new com.example.moov_grupo4.database.DatabaseHelper(this);
                    com.example.moov_grupo4.utils.SessionManager session =
                            new com.example.moov_grupo4.utils.SessionManager(this);

                    // 🔹 1. Verifica se o utilizador existe no SQLite
                    int userId = db.getUserIdByEmail(email);

                    // 🔹 2. Se não existir, cria-o automaticamente
                    if (userId == -1) {
                        long novoId = db.inserirUtilizador(
                                "Utilizador",     // nome padrão
                                "N/A",            // sexo
                                0,                // idade
                                0,                // peso
                                0,                // altura
                                email,
                                password,
                                null              // sem foto
                        );
                        userId = (int) novoId;
                    }

                    // 🔹 3. Salva o ID local na sessão
                    session.saveUserLocalId(userId);

                    showStyledSnack("✅ Login realizado com sucesso!", false);

                    // 🔹 4. Redireciona para o Dashboard
                    binding.getRoot().postDelayed(() -> {
                        Intent intent = new Intent(this, DashboardActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }, 1000);
                })
                .addOnFailureListener(e -> {
                    String mensagemErro;
                    String erro = e.getMessage() != null ? e.getMessage() : "";

                    if (erro.contains("password is invalid")) {
                        mensagemErro = "🔒 Palavra-passe incorreta.";
                    } else if (erro.contains("no user record")) {
                        mensagemErro = "📭 Conta não encontrada. Cria uma nova conta.";
                    } else if (erro.contains("network error")) {
                        mensagemErro = "📡 Sem conexão à internet.";
                    } else if (erro.contains("invalid email")) {
                        mensagemErro = "📧 E-mail inválido.";
                    } else {
                        mensagemErro = "❌ Erro ao fazer login. Verifica os dados e tenta novamente.";
                    }

                    showStyledSnack(mensagemErro, true);
                });
    }

    // 🔹 Snackbar moderno e estilizado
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
