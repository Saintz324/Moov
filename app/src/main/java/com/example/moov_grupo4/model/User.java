package com.example.moov_grupo4.model;

public class User {
    public int id;             // local SQLite ID
    public String uid;         // Firebase UID (opcional)
    public String nome, sexo, email, fotoPerfil;
    public int idade;
    public double peso, altura;

    public User() {}

    public User(String nome, String sexo, int idade, double peso, double altura, String email, String fotoPerfil) {
        this.nome = nome; this.sexo = sexo; this.idade = idade;
        this.peso = peso; this.altura = altura; this.email = email; this.fotoPerfil = fotoPerfil;
    }
}
