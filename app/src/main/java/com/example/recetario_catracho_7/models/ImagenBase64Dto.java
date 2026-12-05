package com.example.recetario_catracho_7.models;

import com.google.gson.annotations.SerializedName;

/** Cuerpo de PUT api/recetas/{id}/imagen-base64. */
public class ImagenBase64Dto {
    @SerializedName("nombreArchivo")
    private final String nombreArchivo;

    @SerializedName("imagenBase64")
    private final String imagenBase64;

    public ImagenBase64Dto(String nombreArchivo, String imagenBase64) {
        this.nombreArchivo = nombreArchivo;
        this.imagenBase64 = imagenBase64;
    }

    public String getNombreArchivo() { return nombreArchivo; }
    public String getImagenBase64() { return imagenBase64; }
}
