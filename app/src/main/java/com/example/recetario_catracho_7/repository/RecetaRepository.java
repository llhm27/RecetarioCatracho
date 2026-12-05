package com.example.recetario_catracho_7.repository;

import com.example.recetario_catracho_7.api.RecetaApiService;
import com.example.recetario_catracho_7.models.ArchivoGuardadoDto;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.ImagenBase64Dto;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.models.ResultadoPaginado;
import com.example.recetario_catracho_7.network.ApiClient;
import com.example.recetario_catracho_7.utils.ErrorUtils;

import android.util.Log;

import java.util.List;
import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Accede a la API del Recetario. Todos los datos vienen del servidor: si la API responde con un
 * error (400, 404, 409...) o no hay conexión, se avisa a la pantalla con onError para que muestre
 * el mensaje correspondiente y el botón Reintentar.
 */
public class RecetaRepository {
    private static final String MENSAJE_SIN_CONEXION =
            "No se pudo conectar con el servidor. Revise su conexión e intente de nuevo.";
    private static final String MENSAJE_SUBIDA_INTERRUMPIDA =
            "No se pudo completar la subida del archivo. Revise su conexión y que el archivo no supere el tamaño permitido.";

    /**
     * Cambia cada vez que se sube una imagen. Glide guarda las imágenes en caché por URL y la URL de
     * la imagen de una receta no cambia, así que se usa este valor como firma para pedir la nueva.
     */
    private static long versionImagenes = System.currentTimeMillis();

    private final RecetaApiService apiService;

    public RecetaRepository() {
        apiService = ApiClient.getClient().create(RecetaApiService.class);
    }

    public interface RepositoryCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    public void obtenerRecetas(String search, Integer categoriaId, int page, int pageSize,
                               RepositoryCallback<ResultadoPaginado<RecetaListaDto>> callback) {
        apiService.obtenerRecetas(search, categoriaId, page, pageSize).enqueue(new ApiCallback<>(callback, true));
    }

    public void obtenerRecetaPorId(int id, RepositoryCallback<RecetaDto> callback) {
        apiService.obtenerRecetaPorId(id).enqueue(new ApiCallback<>(callback, true));
    }

    public void crearReceta(CrearRecetaDto dto, RepositoryCallback<RecetaDto> callback) {
        apiService.crearReceta(dto).enqueue(new ApiCallback<>(callback, true));
    }

    public void actualizarReceta(int id, CrearRecetaDto dto, RepositoryCallback<RecetaDto> callback) {
        // PUT responde 200 con la receta actualizada; si la API responde 204 (sin cuerpo) también
        // es un éxito y result llega como null.
        apiService.actualizarReceta(id, dto).enqueue(new ApiCallback<>(callback, false));
    }

    public void eliminarReceta(int id, RepositoryCallback<Void> callback) {
        // DELETE responde 204 No Content: no hay cuerpo que leer.
        apiService.eliminarReceta(id).enqueue(new ApiCallback<>(callback, false));
    }

    public void obtenerCategorias(RepositoryCallback<List<CategoriaDto>> callback) {
        apiService.obtenerCategorias().enqueue(new ApiCallback<>(callback, true));
    }

    /** Envía la foto como texto Base64 a PUT api/recetas/{id}/imagen-base64. */
    public void subirImagenBase64(int id, ImagenBase64Dto dto, RepositoryCallback<ArchivoGuardadoDto> callback) {
        apiService.subirImagenBase64(id, dto)
                .enqueue(new ApiCallback<>(new RepositoryCallback<ArchivoGuardadoDto>() {
                    @Override
                    public void onSuccess(ArchivoGuardadoDto result) {
                        versionImagenes = System.currentTimeMillis();
                        callback.onSuccess(result);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onError(message);
                    }
                }, true, MENSAJE_SUBIDA_INTERRUMPIDA));
    }

    public void subirImagen(int id, MultipartBody.Part archivo, RepositoryCallback<ArchivoGuardadoDto> callback) {
        apiService.subirImagen(id, archivo)
                .enqueue(new ApiCallback<>(new RepositoryCallback<ArchivoGuardadoDto>() {
                    @Override
                    public void onSuccess(ArchivoGuardadoDto result) {
                        versionImagenes = System.currentTimeMillis();
                        callback.onSuccess(result);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onError(message);
                    }
                }, true, MENSAJE_SUBIDA_INTERRUMPIDA));
    }

    public void subirVideo(int id, MultipartBody.Part archivo, RepositoryCallback<ArchivoGuardadoDto> callback) {
        apiService.subirVideo(id, archivo).enqueue(new ApiCallback<>(callback, true, MENSAJE_SUBIDA_INTERRUMPIDA));
    }

    public static long getVersionImagenes() {
        return versionImagenes;
    }

    /** Traduce la respuesta de Retrofit a onSuccess u onError con un mensaje claro. */
    private static class ApiCallback<T> implements Callback<T> {
        private final RepositoryCallback<T> callback;
        private final boolean requiereCuerpo;
        private final String mensajeSinConexion;

        ApiCallback(RepositoryCallback<T> callback, boolean requiereCuerpo) {
            this(callback, requiereCuerpo, MENSAJE_SIN_CONEXION);
        }

        ApiCallback(RepositoryCallback<T> callback, boolean requiereCuerpo, String mensajeSinConexion) {
            this.callback = callback;
            this.requiereCuerpo = requiereCuerpo;
            this.mensajeSinConexion = mensajeSinConexion;
        }

        @Override
        public void onResponse(Call<T> call, Response<T> response) {
            if (!response.isSuccessful()) {
                callback.onError(ErrorUtils.parseError(response));
            } else if (requiereCuerpo && response.body() == null) {
                callback.onError("El servidor respondió sin datos.");
            } else {
                callback.onSuccess(response.body());
            }
        }

        @Override
        public void onFailure(Call<T> call, Throwable t) {
            // La causa real (tiempo agotado, conexión rechazada, JSON inválido...) queda en Logcat.
            Log.e("RecetaRepository", "Falló " + call.request().method() + " " + call.request().url(), t);
            callback.onError(mensajeSinConexion);
        }
    }
}
