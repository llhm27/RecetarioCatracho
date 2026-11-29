package com.example.recetario_catracho_7.models;

import com.google.gson.annotations.SerializedName;

public enum Dificultad {
    @SerializedName("0")
    FACIL(0, "F\u00e1cil"),
    @SerializedName("1")
    MEDIA(1, "Media"),
    @SerializedName("2")
    DIFICIL(2, "Dif\u00edcil");

    private final int value;
    private final String displayName;

    Dificultad(int value, String displayName) {
        this.value = value;
        this.displayName = displayName;
    }

    public int getValue() { return value; }
    public String getDisplayName() { return displayName; }

    public static Dificultad fromValue(int value) {
        for (Dificultad dificultad : values()) {
            if (dificultad.value == value) return dificultad;
        }
        return FACIL;
    }
}