package com.example.recetario_catracho_7.models;

import com.google.gson.annotations.SerializedName;

public class CategoriaDto {
    @SerializedName("id")
    private int id;

    @SerializedName("nombre")
    private String nombre;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    @Override
    public String toString() {
        return nombre != null ? nombre : "Todas las categorías";
    }
}
