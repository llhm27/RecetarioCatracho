package com.example.recetario_catracho_7.repository;

import com.example.recetario_catracho_7.api.RecetaApiService;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.models.ResultadoPaginado;
import com.example.recetario_catracho_7.network.ApiClient;
import com.example.recetario_catracho_7.utils.ErrorUtils;

import java.util.List;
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

    public void actualizarReceta(int id, CrearRecetaDto dto, RepositoryCallback<Void> callback) {
        // PUT responde 204 No Content: no hay cuerpo que leer.
        apiService.actualizarReceta(id, dto).enqueue(new ApiCallback<>(callback, false));
    }

    public void eliminarReceta(int id, RepositoryCallback<Void> callback) {
        // DELETE responde 204 No Content: no hay cuerpo que leer.
        apiService.eliminarReceta(id).enqueue(new ApiCallback<>(callback, false));
    }

    public void obtenerCategorias(RepositoryCallback<List<CategoriaDto>> callback) {
        apiService.obtenerCategorias().enqueue(new ApiCallback<>(callback, true));
    }

    /** Traduce la respuesta de Retrofit a onSuccess u onError con un mensaje claro. */
    private static class ApiCallback<T> implements Callback<T> {
        private final RepositoryCallback<T> callback;
        private final boolean requiereCuerpo;

        ApiCallback(RepositoryCallback<T> callback, boolean requiereCuerpo) {
            this.callback = callback;
            this.requiereCuerpo = requiereCuerpo;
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
            callback.onError(MENSAJE_SIN_CONEXION);
        }
    }
}
