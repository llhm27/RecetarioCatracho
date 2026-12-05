package com.example.recetario_catracho_7.activities;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.example.recetario_catracho_7.R;
import com.example.recetario_catracho_7.models.ArchivoGuardadoDto;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.ImagenBase64Dto;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.network.ProgresoRequestBody;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import com.example.recetario_catracho_7.utils.ImagenUtils;
import com.example.recetario_catracho_7.utils.Pantalla;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;

/**
 * Crear y editar una receta. Además de los datos, permite tomar o elegir la foto y grabar o elegir
 * el video, con vista previa. Al tocar Guardar:
 * 1) se crea (POST) o actualiza (PUT) la receta;
 * 2) si hay foto nueva, se comprime en JPEG y se sube a PUT api/recetas/{id}/imagen (multipart);
 * 3) si hay video nuevo, se sube a PUT api/recetas/{id}/video (multipart) mostrando el porcentaje.
 */
public class FormularioActivity extends AppCompatActivity {
    private static final String ESTADO_URI_FOTO_CAMARA = "uri_foto_camara";
    private static final String ESTADO_URI_VIDEO_CAMARA = "uri_video_camara";
    private static final String ESTADO_FOTO_PENDIENTE = "foto_pendiente";
    private static final String ESTADO_VIDEO_PENDIENTE = "video_pendiente";
    private static final String ESTADO_RECETA_ID = "receta_id";

    /** Mismo límite que la API (LimitesArchivo.MaxVideoBytes); se revisa antes de enviar. */
    private static final long MAX_VIDEO_BYTES = 30L * 1024 * 1024;

    private TextView tvFormTitle;
    private TextInputEditText etNombre, etTiempo, etPorciones, etIngredientes, etPasos;
    private Spinner spinnerFormCategoria, spinnerFormDificultad;
    private Button btnGuardar, btnTomarFoto, btnElegirFoto, btnGrabarVideo, btnElegirVideo;
    private ImageView ivFoto;
    private VideoView vvVideo;
    private TextView tvVideoEstado, tvSubida;
    private View layoutSubiendo;
    private ProgressBar progressSubida;

    private RecetaRepository repository;
    private int recetaId = -1;
    private List<CategoriaDto> categoriasList = new ArrayList<>();
    private RecetaDto recetaEditando;

    /** Foto y video elegidos que todavía no se han subido. */
    private Uri fotoPendiente;
    private Uri videoPendiente;
    /** Archivos donde la app de cámara guarda la foto o el video. */
    private Uri uriFotoCamara;
    private Uri uriVideoCamara;
    /** Acción que espera a que el usuario conceda el permiso de cámara. */
    private Runnable accionTrasPermiso;

    /** Comprime la foto fuera del hilo principal. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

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
                if (uri != null) mostrarFoto(uri);
            });

    private final ActivityResultLauncher<Uri> tomarFotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), guardada -> {
                if (Boolean.TRUE.equals(guardada) && uriFotoCamara != null) mostrarFoto(uriFotoCamara);
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> elegirVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) mostrarVideo(uri);
            });

    private final ActivityResultLauncher<Uri> grabarVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.CaptureVideo(), guardado -> {
                if (Boolean.TRUE.equals(guardado) && uriVideoCamara != null) mostrarVideo(uriVideoCamara);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario);
        Pantalla.ajustarABordes(this);

        repository = new RecetaRepository();
        tvFormTitle = findViewById(R.id.tvFormTitle);
        etNombre = findViewById(R.id.etNombre);
        etTiempo = findViewById(R.id.etTiempo);
        etPorciones = findViewById(R.id.etPorciones);
        etIngredientes = findViewById(R.id.etIngredientes);
        etPasos = findViewById(R.id.etPasos);
        spinnerFormCategoria = findViewById(R.id.spinnerFormCategoria);
        spinnerFormDificultad = findViewById(R.id.spinnerFormDificultad);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnTomarFoto = findViewById(R.id.btnFormTomarFoto);
        btnElegirFoto = findViewById(R.id.btnFormElegirFoto);
        btnGrabarVideo = findViewById(R.id.btnFormGrabarVideo);
        btnElegirVideo = findViewById(R.id.btnFormElegirVideo);
        ivFoto = findViewById(R.id.ivFormFoto);
        vvVideo = findViewById(R.id.vvFormVideo);
        tvVideoEstado = findViewById(R.id.tvFormVideoEstado);
        layoutSubiendo = findViewById(R.id.layoutSubiendo);
        progressSubida = findViewById(R.id.progressSubida);
        tvSubida = findViewById(R.id.tvSubida);

        String[] dificultades = new String[Dificultad.values().length];
        for (int i = 0; i < Dificultad.values().length; i++) {
            dificultades[i] = Dificultad.values()[i].getDisplayName();
        }
        ArrayAdapter<String> difAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, dificultades);
        difAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFormDificultad.setAdapter(difAdapter);

        configurarSpinnerFormCategoria();

        MediaController controles = new MediaController(this);
        controles.setAnchorView(vvVideo);
        vvVideo.setMediaController(controles);

        recetaId = getIntent().getIntExtra("RECETA_ID", -1);
        if (savedInstanceState != null) {
            // La app de cámara puede hacer que Android cierre esta pantalla; se recupera lo elegido.
            recetaId = savedInstanceState.getInt(ESTADO_RECETA_ID, recetaId);
            uriFotoCamara = leerUri(savedInstanceState, ESTADO_URI_FOTO_CAMARA);
            uriVideoCamara = leerUri(savedInstanceState, ESTADO_URI_VIDEO_CAMARA);
            Uri foto = leerUri(savedInstanceState, ESTADO_FOTO_PENDIENTE);
            Uri video = leerUri(savedInstanceState, ESTADO_VIDEO_PENDIENTE);
            if (foto != null) mostrarFoto(foto);
            if (video != null) mostrarVideo(video);
        }

        if (recetaId != -1) {
            tvFormTitle.setText("Editar Receta");
            cargarRecetaExistente();
        }
        cargarCategorias();

        btnElegirFoto.setOnClickListener(v -> elegirFotoLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        btnTomarFoto.setOnClickListener(v -> conPermisoDeCamara(this::abrirCamaraFoto));
        btnElegirVideo.setOnClickListener(v -> elegirVideoLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                .build()));
        btnGrabarVideo.setOnClickListener(v -> conPermisoDeCamara(this::abrirCamaraVideo));
        btnGuardar.setOnClickListener(v -> validarYGuardar());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(ESTADO_RECETA_ID, recetaId);
        guardarUri(outState, ESTADO_URI_FOTO_CAMARA, uriFotoCamara);
        guardarUri(outState, ESTADO_URI_VIDEO_CAMARA, uriVideoCamara);
        guardarUri(outState, ESTADO_FOTO_PENDIENTE, fotoPendiente);
        guardarUri(outState, ESTADO_VIDEO_PENDIENTE, videoPendiente);
    }

    @Override
    protected void onPause() {
        if (vvVideo.isPlaying()) vvVideo.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    // ---------------------------------------------------------------- Datos de la receta

    private void cargarCategorias() {
        repository.obtenerCategorias(new RecetaRepository.RepositoryCallback<List<CategoriaDto>>() {
            @Override
            public void onSuccess(List<CategoriaDto> result) {
                if (result != null && !result.isEmpty()) {
                    categoriasList = result;
                    configurarSpinnerFormCategoria();
                }
            }

            @Override
            public void onError(String message) {
                Toast.makeText(FormularioActivity.this,
                        "No se pudieron cargar las categorías: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void configurarSpinnerFormCategoria() {
        ArrayAdapter<CategoriaDto> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoriasList);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFormCategoria.setAdapter(catAdapter);
        if (recetaEditando != null) seleccionarCategoriaActual(recetaEditando.getCategoriaId());
    }

    private void cargarRecetaExistente() {
        repository.obtenerRecetaPorId(recetaId, new RecetaRepository.RepositoryCallback<RecetaDto>() {
            @Override
            public void onSuccess(RecetaDto result) {
                if (isDestroyed()) return;
                recetaEditando = result;
                etNombre.setText(result.getNombre());
                etTiempo.setText(String.valueOf(result.getTiempoPreparacionMin()));
                etPorciones.setText(String.valueOf(result.getPorciones()));
                etIngredientes.setText(result.getIngredientes());
                etPasos.setText(result.getPasos());
                seleccionarDificultad(result.getDificultad());
                seleccionarCategoriaActual(result.getCategoriaId());

                // Foto y video actuales (si no se eligió uno nuevo).
                if (fotoPendiente == null && result.getImagenUrl() != null) {
                    Glide.with(FormularioActivity.this)
                            .load(result.getImagenUrl())
                            .signature(new ObjectKey(RecetaRepository.getVersionImagenes()))
                            .placeholder(R.drawable.ic_receta_sin_imagen)
                            .error(R.drawable.ic_receta_sin_imagen)
                            .centerCrop()
                            .into(ivFoto);
                }
                if (videoPendiente == null) {
                    tvVideoEstado.setText(result.getVideoUrl() != null
                            ? "La receta ya tiene video. Grabe o elija otro para reemplazarlo."
                            : "Sin video seleccionado.");
                }
            }

            @Override
            public void onError(String message) {
                Toast.makeText(FormularioActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void seleccionarCategoriaActual(int categoriaId) {
        for (int i = 0; i < categoriasList.size(); i++) {
            if (categoriasList.get(i).getId() == categoriaId) {
                spinnerFormCategoria.setSelection(i);
                return;
            }
        }
    }

    private void seleccionarDificultad(int valorApi) {
        Dificultad dificultad = Dificultad.fromValue(valorApi);
        spinnerFormDificultad.setSelection(dificultad.ordinal());
    }

    // ---------------------------------------------------------------- Foto y video (vista previa)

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

    /** Vista previa de la foto; se sube al guardar. */
    private void mostrarFoto(Uri uri) {
        fotoPendiente = uri;
        Glide.with(this).load(uri).centerCrop().into(ivFoto);
    }

    /** Revisa el video (MP4 y hasta 30 MB) y lo muestra en la vista previa; se sube al guardar. */
    private void mostrarVideo(Uri uri) {
        String tipo = getContentResolver().getType(uri);
        if (tipo != null && !tipo.equals("video/mp4")) {
            mostrarError("Video", "El video debe estar en formato MP4.");
            return;
        }
        long tamano = leerTamano(uri);
        if (tamano > MAX_VIDEO_BYTES) {
            mostrarError("Video", "El video pesa " + formatearMegas(tamano)
                    + " y el máximo es 30 MB. Grabe un video más corto (se recomienda hasta 60 segundos).");
            return;
        }
        videoPendiente = uri;
        vvVideo.setVisibility(View.VISIBLE);
        vvVideo.setVideoURI(uri);
        // Muestra el primer cuadro; con los controles se puede reproducir la vista previa.
        vvVideo.setOnPreparedListener(mp -> vvVideo.seekTo(1));
        tvVideoEstado.setText(tamano > 0
                ? "Video listo para subir (" + formatearMegas(tamano) + "). Toque el video para ver los controles."
                : "Video listo para subir. Toque el video para ver los controles.");
    }

    // ---------------------------------------------------------------- Validar y guardar

    private void validarYGuardar() {
        if (!btnGuardar.isEnabled()) return;
        limpiarErrores();

        String nombre = texto(etNombre);
        String tiempoTexto = texto(etTiempo);
        String porcionesTexto = texto(etPorciones);
        String ingredientes = texto(etIngredientes);
        String pasos = texto(etPasos);
        boolean valido = true;

        if (nombre.isEmpty()) {
            etNombre.setError("El nombre es obligatorio.");
            valido = false;
        } else if (nombre.length() > 100) {
            etNombre.setError("El nombre no puede superar 100 caracteres.");
            valido = false;
        }

        Integer tiempo = leerEntero(etTiempo, tiempoTexto, "El tiempo es obligatorio.", 1, 600);
        Integer porciones = leerEntero(etPorciones, porcionesTexto,
                "Las porciones son obligatorias.", 1, 50);
        if (tiempo == null || porciones == null) valido = false;

        if (ingredientes.isEmpty()) {
            etIngredientes.setError("Los ingredientes son obligatorios.");
            valido = false;
        } else if (ingredientes.length() > 2000) {
            etIngredientes.setError("Los ingredientes no pueden superar 2000 caracteres.");
            valido = false;
        }

        if (pasos.isEmpty()) {
            etPasos.setError("Los pasos son obligatorios.");
            valido = false;
        } else if (pasos.length() > 4000) {
            etPasos.setError("Los pasos no pueden superar 4000 caracteres.");
            valido = false;
        }

        if (!valido) {
            enfocarPrimerError();
            return;
        }
        if (spinnerFormCategoria.getSelectedItem() == null) {
            Toast.makeText(this, "Seleccione una categoría.", Toast.LENGTH_SHORT).show();
            return;
        }

        CategoriaDto categoria = (CategoriaDto) spinnerFormCategoria.getSelectedItem();
        Dificultad dificultad = Dificultad.values()[spinnerFormDificultad.getSelectedItemPosition()];
        CrearRecetaDto dto = new CrearRecetaDto(nombre, categoria.getId(), dificultad.getValue(),
                tiempo, porciones, ingredientes, pasos);
        guardar(dto);
    }

    private Integer leerEntero(TextInputEditText campo, String valor, String mensajeObligatorio,
                               int minimo, int maximo) {
        if (valor.isEmpty()) {
            campo.setError(mensajeObligatorio);
            return null;
        }
        final int numero;
        try {
            numero = Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            campo.setError("Ingrese un número válido.");
            return null;
        }
        if (numero < minimo || numero > maximo) {
            campo.setError("El valor debe estar entre " + minimo + " y " + maximo + ".");
            return null;
        }
        return numero;
    }

    private String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    private void limpiarErrores() {
        etNombre.setError(null);
        etTiempo.setError(null);
        etPorciones.setError(null);
        etIngredientes.setError(null);
        etPasos.setError(null);
    }

    private void enfocarPrimerError() {
        if (etNombre.getError() != null) etNombre.requestFocus();
        else if (etTiempo.getError() != null) etTiempo.requestFocus();
        else if (etPorciones.getError() != null) etPorciones.requestFocus();
        else if (etIngredientes.getError() != null) etIngredientes.requestFocus();
        else if (etPasos.getError() != null) etPasos.requestFocus();
    }

    private void guardar(CrearRecetaDto dto) {
        mostrarSubiendo(true, "Guardando la receta...");
        RecetaRepository.RepositoryCallback<RecetaDto> alGuardar = new RecetaRepository.RepositoryCallback<RecetaDto>() {
            @Override
            public void onSuccess(RecetaDto result) {
                if (isDestroyed()) return;
                boolean eraNueva = recetaId == -1;
                // Desde aquí la receta ya existe: si falla la subida, volver a Guardar la actualiza.
                // Al editar, la API puede responder 204 sin cuerpo; entonces se mantiene el id actual.
                if (result != null) recetaId = result.getId();
                tvFormTitle.setText("Editar Receta");
                Toast.makeText(FormularioActivity.this,
                        eraNueva ? "Receta creada exitosamente." : "Receta actualizada exitosamente.",
                        Toast.LENGTH_SHORT).show();
                subirFotoPendiente();
            }

            @Override
            public void onError(String message) {
                if (isDestroyed()) return;
                mostrarSubiendo(false, null);
                mostrarError("No se pudo guardar la receta", message);
            }
        };
        if (recetaId == -1) {
            repository.crearReceta(dto, alGuardar);
        } else {
            repository.actualizarReceta(recetaId, dto, alGuardar);
        }
    }

    /**
     * Paso 2: en segundo plano reduce la foto, la comprime con Bitmap.compress y la convierte a Base64
     * (NO_WRAP); después la envía como JSON a PUT api/recetas/{id}/imagen-base64.
     */
    private void subirFotoPendiente() {
        if (fotoPendiente == null) {
            subirVideoPendiente();
            return;
        }
        mostrarSubiendo(true, "Subiendo foto...");
        Uri uri = fotoPendiente;
        executor.execute(() -> {
            try {
                String base64 = ImagenUtils.comprimirABase64(getContentResolver(), uri);
                runOnUiThread(() -> enviarFoto(base64));
            } catch (IOException | OutOfMemoryError e) {
                String mensaje = e instanceof IOException && e.getMessage() != null
                        ? e.getMessage()
                        : "No se pudo procesar la imagen seleccionada.";
                runOnUiThread(() -> errorDeSubida("No se pudo procesar la foto", mensaje));
            }
        });
    }

    private void enviarFoto(String base64) {
        if (isDestroyed()) return;
        ImagenBase64Dto dto = new ImagenBase64Dto("receta_" + recetaId + ".jpg", base64);
        repository.subirImagenBase64(recetaId, dto, new RecetaRepository.RepositoryCallback<ArchivoGuardadoDto>() {
            @Override
            public void onSuccess(ArchivoGuardadoDto result) {
                if (isDestroyed()) return;
                fotoPendiente = null;
                subirVideoPendiente();
            }

            @Override
            public void onError(String message) {
                errorDeSubida("No se pudo subir la foto", message);
            }
        });
    }

    /** Paso 3: envía el video como multipart/form-data (campo "archivo") mostrando el porcentaje. */
    private void subirVideoPendiente() {
        if (videoPendiente == null) {
            terminar();
            return;
        }
        Uri uri = videoPendiente;
        long tamano = leerTamano(uri);
        ProgresoRequestBody cuerpo = new ProgresoRequestBody(getContentResolver(), uri, MediaType.parse("video/mp4"),
                tamano, (enviados, total) -> runOnUiThread(() -> mostrarProgresoVideo(enviados, total)));
        MultipartBody.Part parte = MultipartBody.Part.createFormData("archivo", "receta_" + recetaId + ".mp4", cuerpo);

        mostrarSubiendo(true, "Subiendo video...");
        mostrarProgresoVideo(0, tamano);
        repository.subirVideo(recetaId, parte, new RecetaRepository.RepositoryCallback<ArchivoGuardadoDto>() {
            @Override
            public void onSuccess(ArchivoGuardadoDto result) {
                if (isDestroyed()) return;
                videoPendiente = null;
                terminar();
            }

            @Override
            public void onError(String message) {
                errorDeSubida("No se pudo subir el video", message);
            }
        });
    }

    private void terminar() {
        mostrarSubiendo(false, null);
        finish();
    }

    /** La receta ya quedó guardada; se queda en la pantalla para corregir el archivo y reintentar. */
    private void errorDeSubida(String titulo, String mensaje) {
        if (isDestroyed()) return;
        mostrarSubiendo(false, null);
        mostrarError(titulo, mensaje + "\n\nLos datos de la receta sí se guardaron. Puede elegir otro archivo "
                + "y tocar Guardar de nuevo.");
    }

    private void mostrarSubiendo(boolean subiendo, String mensaje) {
        layoutSubiendo.setVisibility(subiendo ? View.VISIBLE : View.GONE);
        progressSubida.setIndeterminate(true);
        if (mensaje != null) tvSubida.setText(mensaje);
        btnGuardar.setEnabled(!subiendo);
        btnTomarFoto.setEnabled(!subiendo);
        btnElegirFoto.setEnabled(!subiendo);
        btnGrabarVideo.setEnabled(!subiendo);
        btnElegirVideo.setEnabled(!subiendo);
    }

    private void mostrarProgresoVideo(long enviados, long total) {
        if (isDestroyed() || layoutSubiendo.getVisibility() != View.VISIBLE) return;
        if (total > 0) {
            int porcentaje = (int) Math.min(100, enviados * 100 / total);
            progressSubida.setIndeterminate(false);
            progressSubida.setProgress(porcentaje);
            tvSubida.setText(porcentaje < 100
                    ? "Subiendo video... " + porcentaje + "% de " + formatearMegas(total)
                    : "Procesando el video en el servidor...");
        } else {
            progressSubida.setIndeterminate(true);
            tvSubida.setText("Subiendo video... " + formatearMegas(enviados));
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

    /** Tamaño del archivo en bytes, o -1 si el proveedor no lo informa. */
    private long leerTamano(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int columna = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (columna >= 0 && !cursor.isNull(columna)) return cursor.getLong(columna);
            }
        } catch (Exception e) {
            // Si el proveedor no da el tamaño, se deja que la API lo valide (413).
        }
        return -1;
    }

    private static String formatearMegas(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static Uri leerUri(Bundle estado, String clave) {
        String valor = estado.getString(clave);
        return valor != null ? Uri.parse(valor) : null;
    }

    private static void guardarUri(Bundle estado, String clave, Uri uri) {
        if (uri != null) estado.putString(clave, uri.toString());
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
