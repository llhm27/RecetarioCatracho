package com.example.recetario_catracho_7.activities;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.models.ArchivoGuardadoDto;
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.network.ProgresoRequestBody;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import com.example.recetario_catracho_7.utils.ImagenUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;

public class DetalleActivity extends AppCompatActivity {
    private static final String ESTADO_URI_FOTO = "uri_foto_camara";
    private static final String ESTADO_URI_VIDEO = "uri_video_camara";

    private TextView tvDetalleNombre, tvDetalleCategoria, tvDetalleDificultad, tvDetalleTiempo, tvDetallePorciones, tvDetalleIngredientes, tvDetallePasos;
    private Button btnEditar, btnEliminar, btnTomarFoto, btnElegirFoto;
    private ImageView ivDetalleImagen;
    private View layoutSubiendoImagen;
    private Button btnGrabarVideo, btnElegirVideo;
    private PlayerView playerVideo;
    private TextView tvEstadoVideo, tvProgresoVideo;
    private View layoutSubiendoVideo;
    private ProgressBar progressVideo;

    /** Reproductor Media3; se crea en onStart y se libera en onStop. */
    private ExoPlayer player;
    private boolean subiendoVideo = false;

    private Button btnEscuchar, btnDetenerLectura;
    private TextView tvVelocidad;
    private SeekBar seekVelocidad;

    /** Lee en voz alta el nombre, los ingredientes y los pasos de la receta. */
    private TextToSpeech tts;
    private boolean ttsListo = false;
    /** El texto se divide en partes (una por línea) para poder retomar la lectura al cambiar la velocidad. */
    private final List<String> partesLectura = new ArrayList<>();
    private volatile int parteActual = 0;
    private float velocidadLectura = 1.0f;

    private RecetaRepository repository;
    private int recetaId = -1;
    private RecetaDto recetaActual;

    /** Comprime la foto fuera del hilo principal. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Archivo donde la app de cámara guarda la foto tomada. */
    private Uri uriFotoCamara;
    /** Archivo donde la app de cámara guarda el video grabado. */
    private Uri uriVideoCamara;
    /** Acción que espera a que el usuario conceda el permiso de cámara. */
    private Runnable accionTrasPermiso;

    // ---------------------------------------------------------------- Resultados de otras pantallas

    private final ActivityResultLauncher<String> permisoCamaraLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                Runnable accion = accionTrasPermiso;
                accionTrasPermiso = null;
                if (concedido) {
                    if (accion != null) accion.run();
                } else {
                    mostrarError("Permiso de cámara",
                            "Sin el permiso de cámara no se puede usar esta opción. Puede elegir un archivo de la galería "
                                    + "o activar el permiso en Ajustes > Aplicaciones > Recetario Catracho > Permisos.");
                }
            });

    /** Photo Picker del sistema: no necesita permisos de almacenamiento. */
    private final ActivityResultLauncher<PickVisualMediaRequest> elegirFotoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) enviarFoto(uri);
            });

    private final ActivityResultLauncher<Uri> tomarFotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), guardada -> {
                if (Boolean.TRUE.equals(guardada) && uriFotoCamara != null) {
                    enviarFoto(uriFotoCamara);
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> elegirVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) enviarVideo(uri);
            });

    private final ActivityResultLauncher<Uri> grabarVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.CaptureVideo(), guardado -> {
                if (Boolean.TRUE.equals(guardado) && uriVideoCamara != null) {
                    enviarVideo(uriVideoCamara);
                }
            });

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
        ivDetalleImagen = findViewById(R.id.ivDetalleImagen);
        btnTomarFoto = findViewById(R.id.btnTomarFoto);
        btnElegirFoto = findViewById(R.id.btnElegirFoto);
        layoutSubiendoImagen = findViewById(R.id.layoutSubiendoImagen);
        btnGrabarVideo = findViewById(R.id.btnGrabarVideo);
        btnElegirVideo = findViewById(R.id.btnElegirVideo);
        playerVideo = findViewById(R.id.playerVideo);
        tvEstadoVideo = findViewById(R.id.tvEstadoVideo);
        tvProgresoVideo = findViewById(R.id.tvProgresoVideo);
        layoutSubiendoVideo = findViewById(R.id.layoutSubiendoVideo);
        progressVideo = findViewById(R.id.progressVideo);
        btnEscuchar = findViewById(R.id.btnEscuchar);
        btnDetenerLectura = findViewById(R.id.btnDetenerLectura);
        tvVelocidad = findViewById(R.id.tvVelocidad);
        seekVelocidad = findViewById(R.id.seekVelocidad);

        if (savedInstanceState != null) {
            // La app de cámara puede hacer que Android cierre esta pantalla; se recupera el archivo de la foto.
            String uriGuardada = savedInstanceState.getString(ESTADO_URI_FOTO);
            if (uriGuardada != null) uriFotoCamara = Uri.parse(uriGuardada);
            String uriVideoGuardada = savedInstanceState.getString(ESTADO_URI_VIDEO);
            if (uriVideoGuardada != null) uriVideoCamara = Uri.parse(uriVideoGuardada);
        }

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

        btnElegirFoto.setOnClickListener(v -> elegirFotoLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        btnTomarFoto.setOnClickListener(v -> conPermisoDeCamara(this::abrirCamaraFoto));

        btnElegirVideo.setOnClickListener(v -> elegirVideoLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                .build()));
        btnGrabarVideo.setOnClickListener(v -> conPermisoDeCamara(this::abrirCamaraVideo));

        configurarLectura();
    }

    @Override
    protected void onStart() {
        super.onStart();
        inicializarReproductor();
    }

    @Override
    protected void onStop() {
        liberarReproductor();
        // Al salir de la pantalla se deja de leer.
        detenerLectura();
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDetalle();
        cargarImagen();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (uriFotoCamara != null) outState.putString(ESTADO_URI_FOTO, uriFotoCamara.toString());
        if (uriVideoCamara != null) outState.putString(ESTADO_URI_VIDEO, uriVideoCamara.toString());
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        executor.shutdownNow();
        super.onDestroy();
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

    // ---------------------------------------------------------------- Foto

    /** Descarga la imagen desde la API. Si la receta no tiene foto (404) queda el ícono por defecto. */
    private void cargarImagen() {
        Glide.with(this)
                .load(RecetaRepository.urlImagen(recetaId))
                .signature(new ObjectKey(RecetaRepository.getVersionImagenes()))
                .placeholder(R.drawable.ic_receta_sin_imagen)
                .error(R.drawable.ic_receta_sin_imagen)
                .centerCrop()
                .into(ivDetalleImagen);
    }

    /** Pide el permiso de cámara solo en el momento en que se necesita. */
    private void conPermisoDeCamara(Runnable accion) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            accion.run();
            return;
        }
        accionTrasPermiso = accion;
        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            new AlertDialog.Builder(this)
                    .setTitle("Permiso de cámara")
                    .setMessage("La app usa la cámara solo para tomar la foto o grabar el video de la receta.")
                    .setPositiveButton("Continuar", (dialog, which) -> permisoCamaraLauncher.launch(Manifest.permission.CAMERA))
                    .setNegativeButton("Cancelar", (dialog, which) -> accionTrasPermiso = null)
                    .show();
        } else {
            permisoCamaraLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void abrirCamaraFoto() {
        try {
            uriFotoCamara = crearArchivoTemporal("foto_", ".jpg");
            tomarFotoLauncher.launch(uriFotoCamara);
        } catch (IOException e) {
            mostrarError("Foto", "No se pudo preparar el archivo para la foto.");
        } catch (ActivityNotFoundException e) {
            mostrarError("Foto", "No hay una aplicación de cámara disponible en este dispositivo.");
        }
    }

    /** Reduce y comprime la foto en segundo plano y la envía en Base64 a la API. */
    private void enviarFoto(Uri uri) {
        mostrarSubiendoImagen(true);
        executor.execute(() -> {
            try {
                String base64 = ImagenUtils.comprimirABase64(getContentResolver(), uri);
                runOnUiThread(() -> subirImagen(base64));
            } catch (IOException | OutOfMemoryError e) {
                String mensaje = e instanceof IOException && e.getMessage() != null
                        ? e.getMessage()
                        : "No se pudo procesar la imagen seleccionada.";
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    mostrarSubiendoImagen(false);
                    mostrarError("Foto", mensaje);
                });
            }
        });
    }

    private void subirImagen(String base64) {
        if (isDestroyed()) return;
        repository.subirImagenBase64(recetaId, "receta_" + recetaId + ".jpg", base64,
                new RecetaRepository.RepositoryCallback<ArchivoGuardadoDto>() {
                    @Override
                    public void onSuccess(ArchivoGuardadoDto result) {
                        if (isDestroyed()) return;
                        mostrarSubiendoImagen(false);
                        Toast.makeText(DetalleActivity.this, "Imagen guardada", Toast.LENGTH_SHORT).show();
                        cargarImagen();
                    }

                    @Override
                    public void onError(String message) {
                        if (isDestroyed()) return;
                        mostrarSubiendoImagen(false);
                        mostrarError("No se pudo guardar la imagen", message);
                    }
                });
    }

    private void mostrarSubiendoImagen(boolean subiendo) {
        layoutSubiendoImagen.setVisibility(subiendo ? View.VISIBLE : View.GONE);
        btnTomarFoto.setEnabled(!subiendo);
        btnElegirFoto.setEnabled(!subiendo);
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
                // La API responde 404 cuando la receta no tiene video.
                tvEstadoVideo.setText(error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                        ? "Esta receta todavía no tiene video."
                        : "No se pudo reproducir el video. Revise su conexión con el servidor.");
            }
        });
        cargarVideo();
    }

    /** Prepara el video desde la API; la API admite rangos, así que se puede adelantar y retroceder. */
    private void cargarVideo() {
        if (player == null) return;
        tvEstadoVideo.setVisibility(View.VISIBLE);
        tvEstadoVideo.setText("Cargando video...");
        player.setMediaItem(MediaItem.fromUri(RecetaRepository.urlVideo(recetaId)));
        player.setPlayWhenReady(false);
        player.prepare();
    }

    private void liberarReproductor() {
        if (player == null) return;
        playerVideo.setPlayer(null);
        player.release();
        player = null;
    }

    private void abrirCamaraVideo() {
        try {
            uriVideoCamara = crearArchivoTemporal("video_", ".mp4");
            grabarVideoLauncher.launch(uriVideoCamara);
        } catch (IOException e) {
            mostrarError("Video", "No se pudo preparar el archivo para el video.");
        } catch (ActivityNotFoundException e) {
            mostrarError("Video", "No hay una aplicación de cámara disponible en este dispositivo.");
        }
    }

    /** Envía el video como multipart/form-data (campo "archivo") mostrando el avance. */
    private void enviarVideo(Uri uri) {
        if (subiendoVideo) return;

        String nombre = "video_receta.mp4";
        long tamano = -1;
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int columnaNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int columnaTamano = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (columnaNombre >= 0 && !cursor.isNull(columnaNombre)) nombre = cursor.getString(columnaNombre);
                if (columnaTamano >= 0 && !cursor.isNull(columnaTamano)) tamano = cursor.getLong(columnaTamano);
            }
        } catch (Exception e) {
            // Si el proveedor no da el nombre o el tamaño se usan los valores por defecto.
        }

        String tipo = getContentResolver().getType(uri);
        if (tipo == null) tipo = "video/mp4";
        if (!nombre.contains(".")) {
            // La API revisa la extensión .mp4; se completa según el tipo real del archivo.
            String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(tipo);
            nombre = nombre + "." + (extension != null ? extension : "mp4");
        }

        ProgresoRequestBody cuerpo = new ProgresoRequestBody(getContentResolver(), uri, MediaType.parse(tipo), tamano,
                (enviados, total) -> runOnUiThread(() -> mostrarProgresoVideo(enviados, total)));
        MultipartBody.Part parte = MultipartBody.Part.createFormData("archivo", nombre, cuerpo);

        mostrarSubiendoVideo(true);
        mostrarProgresoVideo(0, tamano);
        repository.subirVideo(recetaId, parte, new RecetaRepository.RepositoryCallback<ArchivoGuardadoDto>() {
            @Override
            public void onSuccess(ArchivoGuardadoDto result) {
                if (isDestroyed()) return;
                mostrarSubiendoVideo(false);
                Toast.makeText(DetalleActivity.this, "Video guardado", Toast.LENGTH_SHORT).show();
                cargarVideo();
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                mostrarSubiendoVideo(false);
                mostrarError("No se pudo guardar el video", message);
            }
        });
    }

    private void mostrarSubiendoVideo(boolean subiendo) {
        subiendoVideo = subiendo;
        layoutSubiendoVideo.setVisibility(subiendo ? View.VISIBLE : View.GONE);
        btnGrabarVideo.setEnabled(!subiendo);
        btnElegirVideo.setEnabled(!subiendo);
    }

    private void mostrarProgresoVideo(long enviados, long total) {
        if (isDestroyed() || !subiendoVideo) return;
        if (total > 0) {
            int porcentaje = (int) Math.min(100, enviados * 100 / total);
            progressVideo.setIndeterminate(false);
            progressVideo.setProgress(porcentaje);
            tvProgresoVideo.setText(porcentaje < 100
                    ? "Subiendo video... " + porcentaje + "% de " + formatearMegas(total)
                    : "Procesando el video en el servidor...");
        } else {
            progressVideo.setIndeterminate(true);
            tvProgresoVideo.setText("Subiendo video... " + formatearMegas(enviados));
        }
    }

    private static String formatearMegas(long bytes) {
        return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    // ---------------------------------------------------------------- Texto a voz

    private void configurarLectura() {
        tts = new TextToSpeech(this, this::alIniciarTextoAVoz);

        btnEscuchar.setOnClickListener(v -> leerReceta());
        btnDetenerLectura.setOnClickListener(v -> detenerLectura());

        seekVelocidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progreso, boolean delUsuario) {
                velocidadLectura = 0.5f + progreso * 0.1f;
                tvVelocidad.setText(String.format(Locale.US, "Velocidad: %.1fx", velocidadLectura));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (tts == null || !ttsListo) return;
                tts.setSpeechRate(velocidadLectura);
                // setSpeechRate se aplica a lo que se envíe después: si ya está leyendo,
                // se retoma desde la parte actual con la nueva velocidad.
                if (tts.isSpeaking()) hablarDesde(parteActual);
            }
        });
    }

    private void alIniciarTextoAVoz(int estado) {
        if (estado != TextToSpeech.SUCCESS) {
            mostrarError("Texto a voz", "El motor de texto a voz no está disponible en este dispositivo.");
            return;
        }
        if (tts == null) return;

        // Español de Honduras; si el motor no lo tiene usa el español general.
        int resultado = tts.setLanguage(Locale.forLanguageTag("es-HN"));
        if (resultado == TextToSpeech.LANG_MISSING_DATA || resultado == TextToSpeech.LANG_NOT_SUPPORTED) {
            resultado = tts.setLanguage(Locale.forLanguageTag("es"));
        }
        if (resultado == TextToSpeech.LANG_MISSING_DATA || resultado == TextToSpeech.LANG_NOT_SUPPORTED) {
            mostrarError("Texto a voz", "No hay una voz en español instalada. Instálela en Ajustes > Sistema > "
                    + "Idiomas > Salida de texto a voz y vuelva a abrir la receta.");
            return;
        }

        tts.setSpeechRate(velocidadLectura);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
                parteActual = indiceDeParte(utteranceId);
                runOnUiThread(() -> actualizarBotonesLectura(true));
            }

            @Override
            public void onDone(String utteranceId) {
                if (indiceDeParte(utteranceId) >= partesLectura.size() - 1) {
                    runOnUiThread(() -> actualizarBotonesLectura(false));
                }
            }

            @Override
            public void onError(String utteranceId) {
                runOnUiThread(() -> actualizarBotonesLectura(false));
            }
        });

        ttsListo = true;
        btnEscuchar.setEnabled(true);
    }

    private void leerReceta() {
        if (!ttsListo || tts == null) return;
        if (recetaActual == null) {
            Toast.makeText(this, "Espere a que cargue la receta", Toast.LENGTH_SHORT).show();
            return;
        }
        partesLectura.clear();
        partesLectura.addAll(armarTextoReceta(recetaActual));
        hablarDesde(0);
    }

    /** Nombre, datos generales, ingredientes y pasos, una parte por línea. */
    private static List<String> armarTextoReceta(RecetaDto receta) {
        List<String> partes = new ArrayList<>();
        partes.add("Receta: " + receta.getNombre() + ".");
        partes.add("Categoría: " + receta.getCategoriaNombre()
                + ". Dificultad: " + Dificultad.fromValue(receta.getDificultad()).getDisplayName()
                + ". Tiempo de preparación: " + receta.getTiempoPreparacionMin() + " minutos"
                + ". Porciones: " + receta.getPorciones() + ".");
        partes.add("Ingredientes:");
        agregarLineas(partes, receta.getIngredientes());
        partes.add("Pasos de preparación:");
        agregarLineas(partes, receta.getPasos());
        return partes;
    }

    private static void agregarLineas(List<String> partes, String texto) {
        if (texto == null) return;
        int maximo = TextToSpeech.getMaxSpeechInputLength() - 1;
        for (String linea : texto.split("\\r?\\n")) {
            String limpia = linea.trim();
            // Cada parte debe caber en el límite de caracteres que acepta speak().
            while (limpia.length() > maximo) {
                partes.add(limpia.substring(0, maximo));
                limpia = limpia.substring(maximo);
            }
            if (!limpia.isEmpty()) partes.add(limpia);
        }
    }

    private void hablarDesde(int inicio) {
        if (tts == null || partesLectura.isEmpty()) return;
        int desde = Math.max(0, Math.min(inicio, partesLectura.size() - 1));
        tts.stop();
        tts.setSpeechRate(velocidadLectura);
        for (int i = desde; i < partesLectura.size(); i++) {
            int modo = i == desde ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
            tts.speak(partesLectura.get(i), modo, null, "parte_" + i);
        }
        actualizarBotonesLectura(true);
    }

    private void detenerLectura() {
        if (tts != null) tts.stop();
        actualizarBotonesLectura(false);
    }

    private void actualizarBotonesLectura(boolean leyendo) {
        if (isDestroyed()) return;
        btnEscuchar.setText(leyendo ? "Leer de nuevo" : "Escuchar");
        btnDetenerLectura.setEnabled(leyendo);
    }

    private static int indiceDeParte(String utteranceId) {
        try {
            return Integer.parseInt(utteranceId.substring("parte_".length()));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    // ---------------------------------------------------------------- Utilidades

    /** Archivo en la caché de la app, compartido con la cámara mediante el FileProvider. */
    private Uri crearArchivoTemporal(String prefijo, String extension) throws IOException {
        File carpeta = new File(getCacheDir(), "multimedia");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta temporal.");
        }
        File archivo = new File(carpeta, prefijo + System.currentTimeMillis() + extension);
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archivo);
    }

    private void mostrarError(String titulo, String mensaje) {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setPositiveButton("Aceptar", null)
                .show();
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
