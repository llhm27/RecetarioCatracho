package com.example.recetario_catracho_7.utils;

import android.app.Activity;

import com.example.recetario_catracho_7.R;
import com.google.android.material.button.MaterialButtonToggleGroup;

/** Conecta los botones Lenta, Normal y Rápida (layout view_velocidad) con el LectorVoz. */
public final class ControlVelocidad {

    private ControlVelocidad() { }

    public static void configurar(Activity pantalla, LectorVoz lector) {
        MaterialButtonToggleGroup grupo = pantalla.findViewById(R.id.grupoVelocidad);
        grupo.check(idDeBoton(lector.getVelocidad()));
        grupo.addOnButtonCheckedListener((g, idBoton, marcado) -> {
            if (!marcado) return;
            if (idBoton == R.id.btnVelocidadLenta) {
                lector.setVelocidad(LectorVoz.Velocidad.LENTA);
            } else if (idBoton == R.id.btnVelocidadRapida) {
                lector.setVelocidad(LectorVoz.Velocidad.RAPIDA);
            } else {
                lector.setVelocidad(LectorVoz.Velocidad.NORMAL);
            }
        });
    }

    private static int idDeBoton(LectorVoz.Velocidad velocidad) {
        switch (velocidad) {
            case LENTA:
                return R.id.btnVelocidadLenta;
            case RAPIDA:
                return R.id.btnVelocidadRapida;
            default:
                return R.id.btnVelocidadNormal;
        }
    }
}
