package com.example.recetario_catracho_7.models;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

public class RecetaListaDto {
    @SerializedName("id")
    private int id;

    @SerializedName("nombre")
    private String nombre;

    @SerializedName("categoriaId")
    private int categoriaId;

    @SerializedName("categoriaNombre")
    private String categoriaNombre;

    @SerializedName("dificultad")
    private JsonElement dificultadElement;

    @SerializedName("tiempoPreparacionMin")
    private int tiempoPreparacionMin;

    @SerializedName("porciones")
    private int porciones;

    /** URL de la miniatura; null si la receta no tiene foto. */
    @SerializedName("imagenUrl")
    private String imagenUrl;

    public String getImagenUrl() { return imagenUrl; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public int getCategoriaId() { return categoriaId; }
    public void setCategoriaId(int categoriaId) { this.categoriaId = categoriaId; }

    public String getCategoriaNombre() { return categoriaNombre; }
    public void setCategoriaNombre(String categoriaNombre) { this.categoriaNombre = categoriaNombre; }

    public int getDificultad() {
        if (dificultadElement == null) return 0;
        if (dificultadElement.isJsonPrimitive()) {
            if (dificultadElement.getAsJsonPrimitive().isNumber()) {
                return dificultadElement.getAsInt();
            } else {
                String val = dificultadElement.getAsString();
                if (val.equalsIgnoreCase("Media") || val.equals("1")) return 1;
                if (val.equalsIgnoreCase("Dificil") || val.equalsIgnoreCase("Difícil") || val.equals("2")) return 2;
                return 0;
            }
        }
        return 0;
    }

    public int getTiempoPreparacionMin() { return tiempoPreparacionMin; }
    public void setTiempoPreparacionMin(int tiempoPreparacionMin) { this.tiempoPreparacionMin = tiempoPreparacionMin; }

    public int getPorciones() { return porciones; }
    public void setPorciones(int porciones) { this.porciones = porciones; }
}
