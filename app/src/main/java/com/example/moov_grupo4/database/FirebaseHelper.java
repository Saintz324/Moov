package com.example.moov_grupo4.database;

import android.util.Log;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class FirebaseHelper {

    private final FirebaseFirestore db;

    public FirebaseHelper() {
        db = FirebaseFirestore.getInstance();
    }

    // 🔹 Guardar utilizador
    public void guardarUtilizador(String userId, String nome, String email, String sexo,
                                  int idade, double peso, double altura, String fotoUrl) {
        Map<String, Object> user = new HashMap<>();
        user.put("nome", nome);
        user.put("email", email);
        user.put("sexo", sexo);
        user.put("idade", idade);
        user.put("peso", peso);
        user.put("altura", altura);
        user.put("foto_perfil", fotoUrl);

        db.collection("utilizadores").document(userId)
                .set(user)
                .addOnSuccessListener(a -> Log.d("FirebaseHelper", "✅ Utilizador salvo"))
                .addOnFailureListener(e -> Log.e("FirebaseHelper", "❌ Erro: " + e.getMessage()));
    }

    // 🔹 Guardar treino
    public void guardarTreino(String uid, String tipo, double km, int duracao,
                              double vel, double calorias, long dataTreino) {
        if (uid == null) {
            Log.e("FirebaseHelper", "❌ UID nulo, treino não guardado");
            return;
        }

        Map<String, Object> treino = new HashMap<>();
        treino.put("tipo", tipo);
        treino.put("km", km);
        treino.put("duracao", duracao);
        treino.put("vel", vel);
        treino.put("calorias", calorias);
        treino.put("data_treino", dataTreino);

        db.collection("utilizadores")
                .document(uid)
                .collection("treinos")
                .document(String.valueOf(dataTreino)) // ❗ evita duplicar (usa timestamp único)
                .set(treino)
                .addOnSuccessListener(r -> Log.d("FirebaseHelper", "✅ Treino guardado no Firebase"))
                .addOnFailureListener(e -> Log.e("FirebaseHelper", "❌ Erro ao guardar treino: " + e.getMessage()));
    }
}
