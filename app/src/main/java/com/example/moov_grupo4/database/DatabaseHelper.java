package com.example.moov_grupo4.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // =====================================================
    // 🔹 Configuração do Banco de Dados
    // =====================================================
    private static final String DATABASE_NAME = "moov.db";
    private static final int DATABASE_VERSION = 2;

    // =====================================================
    // 🔹 Nomes das Tabelas
    // =====================================================
    public static final String TABLE_UTILIZADORES = "utilizadores";
    public static final String TABLE_TREINOS = "treinos";

    // =====================================================
    // 🔹 Construtor
    // =====================================================
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // =====================================================
    // 🔹 Criação das Tabelas
    // =====================================================
    @Override
    public void onCreate(SQLiteDatabase db) {
        // 🧍‍♂️ Tabela Utilizadores
        String CREATE_UTILIZADORES_TABLE = "CREATE TABLE " + TABLE_UTILIZADORES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nome TEXT, " +
                "email TEXT UNIQUE, " +
                "password TEXT, " +
                "sexo TEXT, " +
                "idade INTEGER, " +
                "peso REAL, " +
                "altura REAL, " +
                "foto_perfil TEXT" +
                ")";
        db.execSQL(CREATE_UTILIZADORES_TABLE);

        // 💪 Tabela Treinos
        String CREATE_TREINOS_TABLE = "CREATE TABLE " + TABLE_TREINOS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                "tipo_atividade TEXT, " +
                "distancia REAL, " +
                "duracao INTEGER, " +
                "velocidade_media REAL, " +
                "calorias REAL, " +
                "data_treino INTEGER, " +
                "FOREIGN KEY(user_id) REFERENCES " + TABLE_UTILIZADORES + "(id)" +
                ")";
        db.execSQL(CREATE_TREINOS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TREINOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_UTILIZADORES);
        onCreate(db);
    }
    // Apaga TODOS os treinos do usuário local (por user_id)
    public int limparTreinosDoUsuario(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_TREINOS, "user_id = ?", new String[]{String.valueOf(userId)});
    }

    // =====================================================
    // 🔹 INSERIR UTILIZADOR
    // =====================================================
    public long inserirUtilizador(String nome, String sexo, int idade, double peso, double altura, String email, String password, String fotoPerfil) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nome", nome);
        values.put("sexo", sexo);
        values.put("idade", idade);
        values.put("peso", peso);
        values.put("altura", altura);
        values.put("email", email);
        values.put("password", password);
        values.put("foto_perfil", fotoPerfil);

        long id = db.insert("utilizadores", null, values);
        db.close();
        return id;
    }
    public void atualizarUtilizador(int id, String nome, String sexo, int idade, double peso, double altura) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nome", nome);
        values.put("sexo", sexo);
        values.put("idade", idade);
        values.put("peso", peso);
        values.put("altura", altura);
        db.update("utilizadores", values, "id = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    // =====================================================
    // 🔹 LOGIN (Retorna ID se sucesso)
    // =====================================================
    public int getUserByEmailPass(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id FROM " + TABLE_UTILIZADORES +
                        " WHERE email=? AND password=?",
                new String[]{email, password});
        if (c.moveToFirst()) {
            int id = c.getInt(0);
            c.close();
            return id;
        }
        c.close();
        return -1;
    }

    // =====================================================
    // 🔹 BUSCAR NOME PELO ID
    // =====================================================
    public String getUserNameById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT nome FROM " + TABLE_UTILIZADORES +
                        " WHERE id=?",
                new String[]{String.valueOf(id)});
        if (c.moveToFirst()) {
            String nome = c.getString(0);
            c.close();
            return nome;
        }
        c.close();
        return null;
    }

    // =====================================================
    // 🔹 BUSCAR PERFIL DO UTILIZADOR
    // =====================================================
    public Cursor getUserById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_UTILIZADORES +
                        " WHERE id=?",
                new String[]{String.valueOf(id)});
    }
    public void limparDadosUsers() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete("utilizadores", null, null); // usa o nome correto da tabela
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }


    // =====================================================
    // 🔹 ATUALIZAR PERFIL DO UTILIZADOR
    // =====================================================
    public int updateUserProfile(int id, String nome, String sexo, int idade,
                                 double peso, double altura, String fotoPerfil) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nome", nome);
        values.put("sexo", sexo);
        values.put("idade", idade);
        values.put("peso", peso);
        values.put("altura", altura);
        if (fotoPerfil != null) values.put("foto_perfil", fotoPerfil);
        return db.update(TABLE_UTILIZADORES, values, "id=?", new String[]{String.valueOf(id)});
    }

    // =====================================================
    // 🔹 INSERIR TREINO
    // =====================================================
// INSERIR TREINO (corrigido: usa user_id e grava data_treino)
    public long inserirTreino(int userId, String tipo, double distancia, int duracao, double velocidade, double calorias, Long dataTreino) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("tipo_atividade", tipo);
        cv.put("distancia", distancia);
        cv.put("duracao", duracao);
        cv.put("velocidade_media", velocidade);
        cv.put("calorias", calorias);
        cv.put("data_treino", dataTreino != null ? dataTreino : System.currentTimeMillis());
        long result = db.insert("treinos", null, cv);
        db.close();
        return result;
    }

    // 🔹 Versão simplificada para chamadas locais (sem dataTreino explícita)
    public long inserirTreino(int userId, String tipo, double distancia, int duracao, double velocidade, double calorias) {
        return inserirTreino(userId, tipo, distancia, duracao, velocidade, calorias, null);
    }






    // =====================================================
    // 🔹 BUSCAR HISTÓRICO DE TREINOS
    // =====================================================
    public Cursor getHistoricoTreinos(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        // 🔹 Retorna apenas os treinos do utilizador logado
        return db.rawQuery(
                "SELECT * FROM treinos WHERE user_id = ? ORDER BY data_treino DESC",
                new String[]{String.valueOf(userId)}
        );
    }



    // =====================================================
    // 🔹 BUSCAR TREINO PELO ID
    // =====================================================
    public Cursor getTreinoById(int treinoId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_TREINOS + " WHERE id=?",
                new String[]{String.valueOf(treinoId)}
        );
    }
    // =====================================================
// 🔹 VERIFICAR SE EMAIL JÁ EXISTE
// =====================================================
    public boolean emailExiste(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id FROM " + TABLE_UTILIZADORES + " WHERE email = ?",
                new String[]{email}
        );
        boolean existe = c.moveToFirst();
        c.close();
        return existe;
    }
    // =====================================================
// 🔹 OBTER O ÚLTIMO TREINO DO UTILIZADOR
// =====================================================
    public Cursor getUltimoTreino(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_TREINOS + " WHERE user_id = ? ORDER BY id DESC LIMIT 1",
                new String[]{String.valueOf(userId)}
        );
    }
    // =====================================================
// 🔹 OBTER ID DO UTILIZADOR PELO EMAIL
// =====================================================
    public int getUserIdByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id FROM " + TABLE_UTILIZADORES + " WHERE email = ?",
                new String[]{email}
        );
        if (c.moveToFirst()) {
            int id = c.getInt(0);
            c.close();
            return id;
        }
        c.close();
        return -1; // não encontrado
    }
    public boolean treinoExiste(int userId, Long dataTreino) {
        if (dataTreino == null) return false;

        SQLiteDatabase db = this.getReadableDatabase();
        // Busca treinos do usuário e compara se algum tem data próxima
        Cursor c = db.rawQuery(
                "SELECT data_treino FROM treinos WHERE user_id = ?",
                new String[]{String.valueOf(userId)}
        );

        boolean existe = false;
        if (c.moveToFirst()) {
            do {
                long dataLocal = c.getLong(0);
                // ✅ Considera duplicado se a diferença for menor que 10 segundos
                if (Math.abs(dataLocal - dataTreino) < 10000) {
                    existe = true;
                    break;
                }
            } while (c.moveToNext());
        }


        c.close();
        db.close();
        return existe;
    }



}
