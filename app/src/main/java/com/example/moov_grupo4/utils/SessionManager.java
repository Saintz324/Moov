package com.example.moov_grupo4.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "moov_session";

    // 🔹 Chaves principais
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USER_ID = "user_id";             // ID local (SQLite)
    private static final String KEY_FIREBASE_UID = "firebase_uid";   // ID remoto (Firebase)
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "name";

    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    // -------------------------------------------------------------
    // 🔹 LOGIN LOCAL (SQLite)
    // -------------------------------------------------------------
    public void login(int userId, String email, String name) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putInt(KEY_USER_ID, userId);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_NAME, name);
        editor.apply();
    }

    // -------------------------------------------------------------
    // 🔹 LOGIN FIREBASE (quando autentica via FirebaseAuth)
    // -------------------------------------------------------------
    public void loginFirebase(String firebaseUid, String email, String name, int userLocalId) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_FIREBASE_UID, firebaseUid);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_NAME, name);
        editor.putInt(KEY_USER_ID, userLocalId);
        editor.apply();
    }

    // -------------------------------------------------------------
    // 🔹 SALVAR MANUALMENTE O ID LOCAL DO UTILIZADOR
    // (usado após o login Firebase para sincronizar com SQLite)
    // -------------------------------------------------------------
    public void saveUserLocalId(int id) {
        editor.putInt(KEY_USER_ID, id);
        editor.apply();
    }

    // -------------------------------------------------------------
    // 🔹 OBTÉM O ID LOCAL (SQLite)
    // -------------------------------------------------------------
    public int getUserLocalId() {
        return pref.getInt(KEY_USER_ID, -1);
    }

    // -------------------------------------------------------------
    // 🔹 OBTÉM O UID DO FIREBASE
    // -------------------------------------------------------------
    public String getFirebaseUid() {
        return pref.getString(KEY_FIREBASE_UID, null);
    }

    // -------------------------------------------------------------
    // 🔹 ESTADO DE LOGIN
    // -------------------------------------------------------------
    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    // -------------------------------------------------------------
    // 🔹 OBTÉM EMAIL E NOME
    // -------------------------------------------------------------
    public String getEmail() {
        return pref.getString(KEY_EMAIL, null);
    }

    public String getName() {
        return pref.getString(KEY_NAME, null);
    }

    // -------------------------------------------------------------
    // 🔹 LOGOUT COMPLETO (Firebase + Local)
    // -------------------------------------------------------------
    public void logout() {
        editor.clear();
        editor.apply();
    }
}
