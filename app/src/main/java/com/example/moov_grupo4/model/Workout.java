package com.example.moov_grupo4.model;

public class Workout {
    public int id;
    public int utilizadorId;
    public String tipoAtividade; // Caminhada|Corrida|Ciclismo
    public double distanciaKm;
    public int duracaoSeg;
    public double velocidadeMedia;
    public double calorias;
    public String dataTreino; // ISO ou SQLite default

    public Workout() {}
}
