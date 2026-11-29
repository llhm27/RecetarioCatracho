package com.example.recetario_catracho_7.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.repository.RecetaRepository;

public class DetalleActivity extends AppCompatActivity {
    private TextView tvDetalleNombre, tvDetalleCategoria, tvDetalleDificultad, tvDetalleTiempo, tvDetallePorciones, tvDetalleIngredientes, tvDetallePasos;
    private Button btnEditar, btnEliminar;

    private RecetaRepository repository;
    private int recetaId = -1;
    private RecetaDto recetaActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle);

        repository = new RecetaRepository();

        tvDetalleNombre = findViewById(R.id.tvDetalleNombre);
        tvDetalleCategoria = findViewById(R.id.tvDetalleCategoria);
        tvDetalleDificultad = findViewById(R.id.tvDetalleDificultad);
        tvDetalleTiempo = findViewById(R.id.tvDetalleTiempo);
        tvDetallePorciones = findViewById(R.id.tvDetallePorciones);
        tvDetalleIngredientes = findViewById(R.id.tvDetalleIngredientes);
        tvDetallePasos = findViewById(R.id.tvDetallePasos);
        btnEditar = findViewById(R.id.btnEditar);
        btnEliminar = findViewById(R.id.btnEliminar);

        recetaId = getIntent().getIntExtra("RECETA_ID", -1);
        if (recetaId == -1) {
            Toast.makeText(this, "Receta no encontrada", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnEditar.setOnClickListener(v -> {
            Intent intent = new Intent(DetalleActivity.this, FormularioActivity.class);
            intent.putExtra("RECETA_ID", recetaId);
            startActivity(intent);
        });

        btnEliminar.setOnClickListener(v -> confirmarEliminacion());
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDetalle();
    }

    private void cargarDetalle() {
        repository.obtenerRecetaPorId(recetaId, new RecetaRepository.RepositoryCallback<RecetaDto>() {
            @Override
            public void onSuccess(RecetaDto result) {
                recetaActual = result;
                tvDetalleNombre.setText(result.getNombre());
                tvDetalleCategoria.setText(result.getCategoriaNombre());
                
                Dificultad dif = Dificultad.fromValue(result.getDificultad());
                tvDetalleDificultad.setText("Dificultad: " + dif.getDisplayName());
                
                tvDetalleTiempo.setText("Tiempo: " + result.getTiempoPreparacionMin() + " min");
                tvDetallePorciones.setText("Porciones: " + result.getPorciones());
                tvDetalleIngredientes.setText(result.getIngredientes());
                tvDetallePasos.setText(result.getPasos());
            }

            @Override
            public void onError(String message) {
                Toast.makeText(DetalleActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void confirmarEliminacion() {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar Receta")
                .setMessage("¿Está seguro de que desea eliminar esta receta?")
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarReceta())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarReceta() {
        repository.eliminarReceta(recetaId, new RecetaRepository.RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(DetalleActivity.this, "Receta eliminada exitosamente", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(DetalleActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
