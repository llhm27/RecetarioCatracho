package com.example.recetario_catracho_7.utils;

import android.app.Activity;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Desde Android 15 las apps se dibujan de borde a borde: sin esto, el título quedaba debajo de la
 * barra de estado (la hora y la batería) y los últimos botones debajo de la barra de navegación.
 * Aplica como margen interno el espacio de las barras del sistema, del recorte de la cámara y del teclado.
 */
public final class Pantalla {

    private Pantalla() { }

    /** Llamar justo después de setContentView(). */
    public static void ajustarABordes(Activity pantalla) {
        View contenido = pantalla.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(contenido, (vista, insets) -> {
            Insets espacio = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            vista.setPadding(espacio.left, espacio.top, espacio.right, espacio.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(contenido);
    }
}
