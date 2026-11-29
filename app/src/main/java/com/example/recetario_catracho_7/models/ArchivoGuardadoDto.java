package com.example.recetario_catracho_7.models;

import com.google.gson.annotations.SerializedName;

/** Respuesta de la API al guardar la imagen o el video de una receta. */
public class ArchivoGuardadoDto {
    @SerializedName("ruta")
    private String ruta;

    public String getRuta() { return ruta; }
}
