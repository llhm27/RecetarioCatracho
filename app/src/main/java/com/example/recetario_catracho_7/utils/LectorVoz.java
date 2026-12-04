package com.example.recetario_catracho_7.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Envuelve TextToSpeech para el Detalle y el Modo cocina:
 * - lo configura en español de Honduras (es-HN) y usa es-ES como respaldo;
 * - guarda la velocidad elegida (lenta, normal o rápida) y la aplica con setSpeechRate;
 * - divide el texto en partes (una por línea) para no pasar el límite de speak();
 * - avisa a la pantalla cuándo empieza y termina la lectura para habilitar el botón Detener.
 * La pantalla debe llamar a liberar() en onDestroy() para apagar el motor.
 */
public class LectorVoz {

    /** Velocidades de lectura que ofrece la app. */
    public enum Velocidad {
        LENTA(0.7f), NORMAL(1.0f), RAPIDA(1.4f);

        public final float valor;

        Velocidad(float valor) {
            this.valor = valor;
        }
    }

    public interface Listener {
        /** El motor quedó listo (o no) para leer en español. */
        void onListo(boolean listo, String mensajeError);

        /** true cuando empieza a leer y false cuando termina o se detiene. */
        void onLeyendo(boolean leyendo);
    }

    private static final String PREFERENCIAS = "lectura_voz";
    private static final String CLAVE_VELOCIDAD = "velocidad";

    private final Context contexto;
    private final Listener listener;
    private final Handler hiloPrincipal = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean listo = false;
    private int totalPartes = 0;
    private Velocidad velocidad;

    public LectorVoz(Context contexto, Listener listener) {
        this.contexto = contexto.getApplicationContext();
        this.listener = listener;
        this.velocidad = leerVelocidadGuardada(this.contexto);
        this.tts = new TextToSpeech(this.contexto, this::alIniciar);
    }

    private void alIniciar(int estado) {
        if (estado != TextToSpeech.SUCCESS) {
            listener.onListo(false, "El motor de texto a voz no está disponible en este dispositivo.");
            return;
        }
        if (tts == null) return;

        // Español de Honduras; si el motor no lo tiene se usa el español de España.
        int resultado = tts.setLanguage(new Locale("es", "HN"));
        if (resultado == TextToSpeech.LANG_MISSING_DATA || resultado == TextToSpeech.LANG_NOT_SUPPORTED) {
            resultado = tts.setLanguage(new Locale("es", "ES"));
        }
        if (resultado == TextToSpeech.LANG_MISSING_DATA || resultado == TextToSpeech.LANG_NOT_SUPPORTED) {
            listener.onListo(false, "No hay una voz en español instalada. Instálela en Ajustes > Sistema > "
                    + "Idiomas > Salida de texto a voz y vuelva a abrir la receta.");
            return;
        }

        tts.setSpeechRate(velocidad.valor);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
                hiloPrincipal.post(() -> listener.onLeyendo(true));
            }

            @Override
            public void onDone(String utteranceId) {
                if (indiceDeParte(utteranceId) >= totalPartes - 1) {
                    hiloPrincipal.post(() -> listener.onLeyendo(false));
                }
            }

            @Override
            public void onError(String utteranceId) {
                hiloPrincipal.post(() -> listener.onLeyendo(false));
            }
        });

        listo = true;
        listener.onListo(true, null);
    }

    public boolean estaListo() {
        return listo && tts != null;
    }

    /** Lee un texto con varias líneas (por ejemplo, la lista de ingredientes), una línea tras otra. */
    public void leer(String titulo, String textoConLineas) {
        List<String> partes = new ArrayList<>();
        if (titulo != null && !titulo.isEmpty()) partes.add(titulo);
        agregarLineas(partes, textoConLineas);
        leerPartes(partes);
    }

    /** Lee un solo texto (por ejemplo, un paso del Modo cocina). */
    public void leer(String texto) {
        List<String> partes = new ArrayList<>();
        agregarLineas(partes, texto);
        leerPartes(partes);
    }

    private void leerPartes(List<String> partes) {
        if (!estaListo() || partes.isEmpty()) return;
        tts.stop();
        tts.setSpeechRate(velocidad.valor);
        totalPartes = partes.size();
        for (int i = 0; i < partes.size(); i++) {
            int modo = i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
            tts.speak(partes.get(i), modo, null, "parte_" + i);
        }
        listener.onLeyendo(true);
    }

    public void detener() {
        if (tts != null) tts.stop();
        listener.onLeyendo(false);
    }

    public Velocidad getVelocidad() {
        return velocidad;
    }

    /** Cambia la velocidad con setSpeechRate y la recuerda para las demás pantallas. */
    public void setVelocidad(Velocidad nueva) {
        velocidad = nueva;
        contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
                .edit().putString(CLAVE_VELOCIDAD, nueva.name()).apply();
        if (tts != null) tts.setSpeechRate(nueva.valor);
    }

    /** Apaga el motor. Se llama desde onDestroy() de la pantalla. */
    public void liberar() {
        listo = false;
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }

    private static Velocidad leerVelocidadGuardada(Context contexto) {
        SharedPreferences preferencias = contexto.getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
        try {
            return Velocidad.valueOf(preferencias.getString(CLAVE_VELOCIDAD, Velocidad.NORMAL.name()));
        } catch (IllegalArgumentException e) {
            return Velocidad.NORMAL;
        }
    }

    /** Separa el texto por líneas; cada parte debe caber en el límite de caracteres de speak(). */
    private static void agregarLineas(List<String> partes, String texto) {
        if (texto == null) return;
        int maximo = TextToSpeech.getMaxSpeechInputLength() - 1;
        for (String linea : texto.split("\\r?\\n")) {
            String limpia = linea.trim();
            while (limpia.length() > maximo) {
                partes.add(limpia.substring(0, maximo));
                limpia = limpia.substring(maximo);
            }
            if (!limpia.isEmpty()) partes.add(limpia);
        }
    }

    private static int indiceDeParte(String utteranceId) {
        try {
            return Integer.parseInt(utteranceId.substring("parte_".length()));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Separa los pasos de una receta (uno por línea) y quita las líneas vacías. */
    public static List<String> separarLineas(String texto) {
        List<String> lineas = new ArrayList<>();
        if (texto == null) return lineas;
        for (String linea : texto.split("\\r?\\n")) {
            String limpia = linea.trim();
            if (!limpia.isEmpty()) lineas.add(limpia);
        }
        return lineas;
    }
}
