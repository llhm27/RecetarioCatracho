package com.example.recetario_catracho_7.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import com.example.recetario_catracho_7.utils.ControlVelocidad;
import com.example.recetario_catracho_7.utils.LectorVoz;
import com.example.recetario_catracho_7.utils.Pantalla;

/**
 * Detalle de la receta: foto grande, datos generales, ingredientes, pasos, video de preparación
 * (Media3 ExoPlayer), lectura en voz alta (Escuchar ingredientes / Escuchar pasos) y acceso al
 * Modo cocina. La foto y el video se toman o eligen en el Formulario (Editar receta).
 */
public class DetalleActivity extends AppCompatActivity implements LectorVoz.Listener {

    private TextView tvDetalleNombre, tvDetalleCategoria, tvDetalleDificultad, tvDetalleTiempo,
            tvDetallePorciones, tvDetalleIngredientes, tvDetallePasos, tvEstadoVideo;
    private Button btnEditar, btnEliminar, btnEscucharIngredientes, btnEscucharPasos, btnDetenerLectura,
            btnModoCocina;
    private ImageView ivDetalleImagen;
    private PlayerView playerVideo;

    /** Reproductor Media3; se crea en onStart y se libera en onStop. */
    private ExoPlayer player;

    /** TextToSpeech en español; se libera en onDestroy. */
    private LectorVoz lector;
    private boolean lectorListo = false;

    private RecetaRepository repository;
    private int recetaId = -1;
    private RecetaDto recetaActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle);
        Pantalla.ajustarABordes(this);

        repository = new RecetaRepository();

        tvDetalleNombre = findViewById(R.id.tvDetalleNombre);
        tvDetalleCategoria = findViewById(R.id.tvDetalleCategoria);
        tvDetalleDificultad = findViewById(R.id.tvDetalleDificultad);
        tvDetalleTiempo = findViewById(R.id.tvDetalleTiempo);
        tvDetallePorciones = findViewById(R.id.tvDetallePorciones);
        tvDetalleIngredientes = findViewById(R.id.tvDetalleIngredientes);
        tvDetallePasos = findViewById(R.id.tvDetallePasos);
        tvEstadoVideo = findViewById(R.id.tvEstadoVideo);
        btnEditar = findViewById(R.id.btnEditar);
        btnEliminar = findViewById(R.id.btnEliminar);
        btnEscucharIngredientes = findViewById(R.id.btnEscucharIngredientes);
        btnEscucharPasos = findViewById(R.id.btnEscucharPasos);
        btnDetenerLectura = findViewById(R.id.btnDetenerLectura);
        btnModoCocina = findViewById(R.id.btnModoCocina);
        ivDetalleImagen = findViewById(R.id.ivDetalleImagen);
        playerVideo = findViewById(R.id.playerVideo);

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

        lector = new LectorVoz(this, this);
        ControlVelocidad.configurar(this, lector);
        btnEscucharIngredientes.setOnClickListener(v -> {
            if (recetaActual != null) lector.leer("Ingredientes:", recetaActual.getIngredientes());
        });
        btnEscucharPasos.setOnClickListener(v -> {
            if (recetaActual != null) lector.leer("Pasos de preparación:", recetaActual.getPasos());
        });
        btnDetenerLectura.setOnClickListener(v -> lector.detener());
        btnModoCocina.setOnClickListener(v -> abrirModoCocina());
    }

    @Override
    protected void onStart() {
        super.onStart();
        inicializarReproductor();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Se recarga al volver del Formulario para mostrar los cambios, la foto y el video nuevos.
        cargarDetalle();
    }

    @Override
    protected void onStop() {
        liberarReproductor();
        // Al salir de la pantalla se deja de leer.
        if (lector != null) lector.detener();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        // Libera el motor de texto a voz.
        if (lector != null) lector.liberar();
        super.onDestroy();
    }

    private void cargarDetalle() {
        repository.obtenerRecetaPorId(recetaId, new RecetaRepository.RepositoryCallback<RecetaDto>() {
            @Override
            public void onSuccess(RecetaDto result) {
                if (isDestroyed()) return;
                recetaActual = result;
                tvDetalleNombre.setText(result.getNombre());
                tvDetalleCategoria.setText(result.getCategoriaNombre());

                Dificultad dif = Dificultad.fromValue(result.getDificultad());
                tvDetalleDificultad.setText("Dificultad: " + dif.getDisplayName());

                tvDetalleTiempo.setText("Tiempo: " + result.getTiempoPreparacionMin() + " min");
                tvDetallePorciones.setText("Porciones: " + result.getPorciones());
                tvDetalleIngredientes.setText(result.getIngredientes());
                tvDetallePasos.setText(result.getPasos());

                cargarImagen();
                cargarVideo();
                actualizarBotonesLectura(false);
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                Toast.makeText(DetalleActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    // ---------------------------------------------------------------- Foto

    /** Descarga la foto desde imagenUrl; si la receta no tiene foto queda el ícono por defecto. */
    private void cargarImagen() {
        Glide.with(this)
                .load(recetaActual != null ? recetaActual.getImagenUrl() : null)
                .signature(new ObjectKey(RecetaRepository.getVersionImagenes()))
                .placeholder(R.drawable.ic_receta_sin_imagen)
                .error(R.drawable.ic_receta_sin_imagen)
                .centerCrop()
                .into(ivDetalleImagen);
    }

    // ---------------------------------------------------------------- Video

    private void inicializarReproductor() {
        if (player != null) return;
        player = new ExoPlayer.Builder(this).build();
        playerVideo.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int estado) {
                if (estado == Player.STATE_READY) {
                    playerVideo.setVisibility(View.VISIBLE);
                    tvEstadoVideo.setVisibility(View.GONE);
                }
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                playerVideo.setVisibility(View.GONE);
                tvEstadoVideo.setVisibility(View.VISIBLE);
                tvEstadoVideo.setText("No se pudo reproducir el video. Revise su conexión con el servidor.");
            }
        });
        cargarVideo();
    }

    /** Prepara el video desde videoUrl; la API admite rangos, así que se puede adelantar y retroceder. */
    private void cargarVideo() {
        if (player == null || recetaActual == null) return;
        String url = recetaActual.getVideoUrl();
        tvEstadoVideo.setVisibility(View.VISIBLE);
        if (url == null) {
            player.clearMediaItems();
            playerVideo.setVisibility(View.GONE);
            tvEstadoVideo.setText("Esta receta todavía no tiene video. Puede agregarlo con Editar receta.");
            return;
        }
        tvEstadoVideo.setText("Cargando video...");
        player.setMediaItem(MediaItem.fromUri(url));
        player.setPlayWhenReady(false);
        player.prepare();
    }

    private void liberarReproductor() {
        if (player == null) return;
        playerVideo.setPlayer(null);
        player.release();
        player = null;
    }

    // ---------------------------------------------------------------- Texto a voz

    @Override
    public void onListo(boolean listo, String mensajeError) {
        lectorListo = listo;
        if (!listo) mostrarError("Texto a voz", mensajeError);
        actualizarBotonesLectura(false);
    }

    @Override
    public void onLeyendo(boolean leyendo) {
        actualizarBotonesLectura(leyendo);
    }

    private void actualizarBotonesLectura(boolean leyendo) {
        if (isDestroyed()) return;
        boolean disponible = lectorListo && recetaActual != null;
        btnEscucharIngredientes.setEnabled(disponible);
        btnEscucharPasos.setEnabled(disponible);
        btnDetenerLectura.setEnabled(leyendo);
        // El Modo cocina también funciona sin voz (muestra los pasos), solo necesita la receta.
        btnModoCocina.setEnabled(recetaActual != null);
    }

    private void abrirModoCocina() {
        if (recetaActual == null) return;
        if (LectorVoz.separarLineas(recetaActual.getPasos()).isEmpty()) {
            Toast.makeText(this, "Esta receta no tiene pasos.", Toast.LENGTH_SHORT).show();
            return;
        }
        lector.detener();
        Intent intent = new Intent(this, ModoCocinaActivity.class);
        intent.putExtra(ModoCocinaActivity.EXTRA_NOMBRE, recetaActual.getNombre());
        intent.putExtra(ModoCocinaActivity.EXTRA_PASOS, recetaActual.getPasos());
        startActivity(intent);
    }

    // ---------------------------------------------------------------- Eliminar

    private void confirmarEliminacion() {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar Receta")
                .setMessage("¿Está seguro de que desea eliminar esta receta? También se borrarán su foto y su video.")
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarReceta())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarReceta() {
        btnEliminar.setEnabled(false);
        repository.eliminarReceta(recetaId, new RecetaRepository.RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(DetalleActivity.this, "Receta eliminada exitosamente", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                btnEliminar.setEnabled(true);
                mostrarError("No se pudo eliminar", message);
            }
        });
    }

    private void mostrarError(String titulo, String mensaje) {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton("Aceptar", null)
                .show();
    }
}
