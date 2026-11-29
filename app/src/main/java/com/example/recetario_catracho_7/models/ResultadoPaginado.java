package com.example.recetario_catracho_7.models;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class ResultadoPaginado<T> {
    @SerializedName(value = "items", alternate = {"elementos"})
    private List<T> items;

    @SerializedName("total")
    private int total;

    @SerializedName("pagina")
    private int pagina;

    @SerializedName("tamanoPagina")
    private int tamanoPagina;

    public List<T> getElementos() { return items != null ? items : new ArrayList<>(); }
    public List<T> getItems() { return items != null ? items : new ArrayList<>(); }
    public int getTotal() { return total; }
    public int getPagina() { return pagina; }
    public int getTamanoPagina() { return tamanoPagina; }
}
