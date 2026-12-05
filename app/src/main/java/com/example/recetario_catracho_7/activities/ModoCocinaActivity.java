package com.example.recetario_catracho_7.activities;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.utils.ControlVelocidad;
import com.example.recetario_catracho_7.utils.LectorVoz;
import com.example.recetario_catracho_7.utils.Pantalla;

import java.util.List;

/**
 * Modo cocina: muestra un paso a la vez en letra grande. Anterior, Siguiente y Repetir leen el paso
 * con texto a voz anunciando su número ("Paso 3 de 7: ..."), para seguir la receta sin tocar el
 * teléfono más de lo necesario. La pantalla se mantiene encendida mientras está abierta.
 */
public class ModoCocinaActivity extends AppCompatActivity implements LectorVoz.Listener {
    public static final String EXTRA_NOMBRE = "NOMBRE_RECETA";
    public static final String EXTRA_PASOS = "PASOS_RECETA";
    private static final String ESTADO_PASO = "paso_actual";

    private TextView tvNumeroPaso, tvPaso;
    private ProgressBar progressCocina;
    private Button btnAnterior, btnSiguiente, btnRepetir, btnDetener;

    private LectorVoz lector;
    private boolean lectorListo = false;
    private List<String> pasos;
    private int pasoActual = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_modo_cocina);
        Pantalla.ajustarABordes(this);
        // Con las manos sucias no se puede desbloquear el teléfono: la pantalla no se apaga.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        pasos = LectorVoz.separarLineas(getIntent().getStringExtra(EXTRA_PASOS));
        if (pasos.isEmpty()) {
            Toast.makeText(this, "Esta receta no tiene pasos.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (savedInstanceState != null) {
            pasoActual = Math.min(savedInstanceState.getInt(ESTADO_PASO, 0), pasos.size() - 1);
        }

        TextView tvReceta = findViewById(R.id.tvCocinaReceta);
        tvReceta.setText(getIntent().getStringExtra(EXTRA_NOMBRE));
        tvNumeroPaso = findViewById(R.id.tvCocinaNumeroPaso);
        tvPaso = findViewById(R.id.tvCocinaPaso);
        progressCocina = findViewById(R.id.progressCocina);
        btnAnterior = findViewById(R.id.btnCocinaAnterior);
        btnSiguiente = findViewById(R.id.btnCocinaSiguiente);
        btnRepetir = findViewById(R.id.btnCocinaRepetir);
        btnDetener = findViewById(R.id.btnCocinaDetener);
        progressCocina.setMax(pasos.size());

        lector = new LectorVoz(this, this);
        ControlVelocidad.configurar(this, lector);

        btnAnterior.setOnClickListener(v -> irAPaso(pasoActual - 1));
        btnSiguiente.setOnClickListener(v -> irAPaso(pasoActual + 1));
        btnRepetir.setOnClickListener(v -> leerPasoActual());
        btnDetener.setOnClickListener(v -> lector.detener());

        mostrarPaso();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(ESTADO_PASO, pasoActual);
    }

    @Override
    protected void onStop() {
        if (lector != null) lector.detener();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        // Libera el motor de texto a voz.
        if (lector != null) lector.liberar();
        super.onDestroy();
    }

    private void irAPaso(int indice) {
        if (indice < 0 || indice >= pasos.size()) return;
        pasoActual = indice;
        mostrarPaso();
        leerPasoActual();
    }

    private void mostrarPaso() {
        tvNumeroPaso.setText("Paso " + (pasoActual + 1) + " de " + pasos.size());
        tvPaso.setText(pasos.get(pasoActual));
        progressCocina.setProgress(pasoActual + 1);
        btnAnterior.setEnabled(pasoActual > 0);
        btnSiguiente.setEnabled(pasoActual < pasos.size() - 1);
    }

    /** Lee el paso anunciando su número, por ejemplo "Paso 3 de 7: Freír los frijoles". */
    private void leerPasoActual() {
        if (!lectorListo) return;
        lector.leer("Paso " + (pasoActual + 1) + " de " + pasos.size() + ": " + pasos.get(pasoActual));
    }

    @Override
    public void onListo(boolean listo, String mensajeError) {
        lectorListo = listo;
        btnRepetir.setEnabled(listo);
        if (!listo) {
            if (!isFinishing() && !isDestroyed()) {
                new AlertDialog.Builder(this)
                        .setTitle("Texto a voz")
                        .setMessage(mensajeError)
                        .setPositiveButton("Aceptar", null)
                        .show();
            }
            return;
        }
        // Al abrir el Modo cocina se lee el primer paso.
        leerPasoActual();
    }

    @Override
    public void onLeyendo(boolean leyendo) {
        if (isDestroyed()) return;
        btnDetener.setEnabled(leyendo);
    }
}
