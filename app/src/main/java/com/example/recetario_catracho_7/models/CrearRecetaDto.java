package com.example.recetario_catracho_7.models;

import com.google.gson.annotations.SerializedName;

public class CrearRecetaDto {
    @SerializedName("nombre")
    private String nombre;

    @SerializedName("categoriaId")
    private int categoriaId;

    @SerializedName("dificultad")
    private int dificultad;

    @SerializedName("tiempoPreparacionMin")
    private int tiempoPreparacionMin;

    @SerializedName("porciones")
    private int porciones;

    @SerializedName("ingredientes")
    private String ingredientes;

    @SerializedName("pasos")
    private String pasos;

    public CrearRecetaDto(String nombre, int categoriaId, int dificultad, int tiempoPreparacionMin, int porciones, String ingredientes, String pasos) {
        this.nombre = nombre;
        this.categoriaId = categoriaId;
        this.dificultad = dificultad;
        this.tiempoPreparacionMin = tiempoPreparacionMin;
        this.porciones = porciones;
        this.ingredientes = ingredientes;
        this.pasos = pasos;
    }

    public String getNombre() { return nombre; }
    public int getCategoriaId() { return categoriaId; }
    public int getDificultad() { return dificultad; }
    public int getTiempoPreparacionMin() { return tiempoPreparacionMin; }
    public int getPorciones() { return porciones; }
    public String getIngredientes() { return ingredientes; }
    public String getPasos() { return pasos; }
}
