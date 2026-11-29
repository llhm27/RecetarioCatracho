package com.example.recetario_catracho_7.activities;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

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
import com.example.recetario_catracho_7.models.Dificultad;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.repository.RecetaRepository;
import com.example.recetario_catracho_7.utils.ImagenUtils;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetalleActivity extends AppCompatActivity {
    private static final String ESTADO_URI_FOTO = "uri_foto_camara";

    private TextView tvDetalleNombre, tvDetalleCategoria, tvDetalleDificultad, tvDetalleTiempo, tvDetallePorciones, tvDetalleIngredientes, tvDetallePasos;
    private Button btnEditar, btnEliminar, btnTomarFoto, btnElegirFoto;
    private ImageView ivDetalleImagen;
    private View layoutSubiendoImagen;

    private RecetaRepository repository;
    private int recetaId = -1;
    private RecetaDto recetaActual;

    /** Comprime la foto fuera del hilo principal. */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Archivo donde la app de cámara guarda la foto tomada. */
    private Uri uriFotoCamara;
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

        if (savedInstanceState != null) {
            // La app de cámara puede hacer que Android cierre esta pantalla; se recupera el archivo de la foto.
            String uriGuardada = savedInstanceState.getString(ESTADO_URI_FOTO);
            if (uriGuardada != null) uriFotoCamara = Uri.parse(uriGuardada);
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
    }

    @Override
    protected void onDestroy() {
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
