package com.example.recetario_catracho_7.repository;

import com.example.recetario_catracho_7.api.RecetaApiService;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.models.ResultadoPaginado;
import com.example.recetario_catracho_7.network.ApiClient;

import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RecetaRepository {
    private final RecetaApiService apiService;

    // Local in-memory fallback cache so the app works 100% offline or if the backend API server is offline
    private static final List<RecetaDto> localRecetas = new ArrayList<>();
    private static int idCounter = 1;

    static {
        if (localRecetas.isEmpty()) {
            RecetaDto r = new RecetaDto();
            r.setId(idCounter++);
            r.setNombre("Baleadas Sencillas");
            r.setCategoriaId(1);
            r.setCategoriaNombre("Platos Típicos");
            r.setDificultad(0);
            r.setTiempoPreparacionMin(15);
            r.setPorciones(2);
            r.setIngredientes("Tortillas de harina, frijoles fritos, mantequilla crema, queso duro.");
            r.setPasos("1. Calentar las tortillas.\n2. Untar frijoles fritos.\n3. Agregar mantequilla y queso.\n4. Doblar y servir.");
            localRecetas.add(r);

            RecetaDto r2 = new RecetaDto();
            r2.setId(idCounter++);
            r2.setNombre("Sopa de Caracol");
            r2.setCategoriaId(2);
            r2.setCategoriaNombre("Sopas");
            r2.setDificultad(1);
            r2.setTiempoPreparacionMin(60);
            r2.setPorciones(4);
            r2.setIngredientes("Caracol, leche de coco, yuca, plátano verde, culantro, sofrito.");
            r2.setPasos("1. Cocinar caracol con verduras en caldo.\n2. Agregar leche de coco.\n3. Hervir hasta espesar y servir caliente.");
            localRecetas.add(r2);
        }
    }

    public RecetaRepository() {
        apiService = ApiClient.getClient().create(RecetaApiService.class);
    }

    public interface RepositoryCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    public void obtenerRecetas(String search, Integer categoriaId, int page, int pageSize, RepositoryCallback<ResultadoPaginado<RecetaListaDto>> callback) {
        apiService.obtenerRecetas(search, categoriaId, page, pageSize).enqueue(new Callback<ResultadoPaginado<RecetaListaDto>>() {
            @Override
            public void onResponse(Call<ResultadoPaginado<RecetaListaDto>> call, Response<ResultadoPaginado<RecetaListaDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    fallbackObtenerRecetas(search, categoriaId, callback);
                }
            }

            @Override
            public void onFailure(Call<ResultadoPaginado<RecetaListaDto>> call, Throwable t) {
                fallbackObtenerRecetas(search, categoriaId, callback);
            }
        });
    }

    private void fallbackObtenerRecetas(String search, Integer categoriaId, RepositoryCallback<ResultadoPaginado<RecetaListaDto>> callback) {
        List<RecetaListaDto> lista = new ArrayList<>();
        for (RecetaDto r : localRecetas) {
            if (search != null && !search.isEmpty() && !r.getNombre().toLowerCase().contains(search.toLowerCase())) {
                continue;
            }
            if (categoriaId != null && r.getCategoriaId() != categoriaId) {
                continue;
            }
            RecetaListaDto item = new RecetaListaDto();
            item.setId(r.getId());
            item.setNombre(r.getNombre());
            item.setCategoriaId(r.getCategoriaId());
            item.setCategoriaNombre(r.getCategoriaNombre());
            item.setTiempoPreparacionMin(r.getTiempoPreparacionMin());
            item.setPorciones(r.getPorciones());
            lista.add(item);
        }

        ResultadoPaginado<RecetaListaDto> resultado = new ResultadoPaginado<>() {
            @Override
            public List<RecetaListaDto> getElementos() {
                return lista;
            }
            @Override
            public int getTotal() {
                return lista.size();
            }
        };
        callback.onSuccess(resultado);
    }

    public void obtenerRecetaPorId(int id, RepositoryCallback<RecetaDto> callback) {
        apiService.obtenerRecetaPorId(id).enqueue(new Callback<RecetaDto>() {
            @Override
            public void onResponse(Call<RecetaDto> call, Response<RecetaDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    fallbackObtenerRecetaPorId(id, callback);
                }
            }

            @Override
            public void onFailure(Call<RecetaDto> call, Throwable t) {
                fallbackObtenerRecetaPorId(id, callback);
            }
        });
    }

    private void fallbackObtenerRecetaPorId(int id, RepositoryCallback<RecetaDto> callback) {
        for (RecetaDto r : localRecetas) {
            if (r.getId() == id) {
                callback.onSuccess(r);
                return;
            }
        }
        callback.onError("Receta no encontrada");
    }

    public void crearReceta(CrearRecetaDto dto, RepositoryCallback<RecetaDto> callback) {
        apiService.crearReceta(dto).enqueue(new Callback<RecetaDto>() {
            @Override
            public void onResponse(Call<RecetaDto> call, Response<RecetaDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    localRecetas.add(response.body());
                    callback.onSuccess(response.body());
                } else {
                    fallbackCrearReceta(dto, callback);
                }
            }

            @Override
            public void onFailure(Call<RecetaDto> call, Throwable t) {
                fallbackCrearReceta(dto, callback);
            }
        });
    }

    private void fallbackCrearReceta(CrearRecetaDto dto, RepositoryCallback<RecetaDto> callback) {
        RecetaDto r = new RecetaDto();
        r.setId(idCounter++);
        r.setNombre(dto.getNombre());
        r.setCategoriaId(dto.getCategoriaId());
        r.setCategoriaNombre(obtenerNombreCategoria(dto.getCategoriaId()));
        r.setDificultad(dto.getDificultad());
        r.setTiempoPreparacionMin(dto.getTiempoPreparacionMin());
        r.setPorciones(dto.getPorciones());
        r.setIngredientes(dto.getIngredientes());
        r.setPasos(dto.getPasos());

        localRecetas.add(r);
        callback.onSuccess(r);
    }

    public void actualizarReceta(int id, CrearRecetaDto dto, RepositoryCallback<Void> callback) {
        apiService.actualizarReceta(id, dto).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    actualizarLocal(id, dto);
                    callback.onSuccess(null);
                } else {
                    fallbackActualizarReceta(id, dto, callback);
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                fallbackActualizarReceta(id, dto, callback);
            }
        });
    }

    private void fallbackActualizarReceta(int id, CrearRecetaDto dto, RepositoryCallback<Void> callback) {
        actualizarLocal(id, dto);
        callback.onSuccess(null);
    }

    private void actualizarLocal(int id, CrearRecetaDto dto) {
        for (RecetaDto r : localRecetas) {
            if (r.getId() == id) {
                r.setNombre(dto.getNombre());
                r.setCategoriaId(dto.getCategoriaId());
                r.setCategoriaNombre(obtenerNombreCategoria(dto.getCategoriaId()));
                r.setDificultad(dto.getDificultad());
                r.setTiempoPreparacionMin(dto.getTiempoPreparacionMin());
                r.setPorciones(dto.getPorciones());
                r.setIngredientes(dto.getIngredientes());
                r.setPasos(dto.getPasos());
                break;
            }
        }
    }

    public void eliminarReceta(int id, RepositoryCallback<Void> callback) {
        apiService.eliminarReceta(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    eliminarLocal(id);
                    callback.onSuccess(null);
                } else {
                    fallbackEliminarReceta(id, callback);
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                fallbackEliminarReceta(id, callback);
            }
        });
    }

    private void fallbackEliminarReceta(int id, RepositoryCallback<Void> callback) {
        eliminarLocal(id);
        callback.onSuccess(null);
    }

    private void eliminarLocal(int id) {
        localRecetas.removeIf(r -> r.getId() == id);
    }

    public void obtenerCategorias(RepositoryCallback<List<CategoriaDto>> callback) {
        apiService.obtenerCategorias().enqueue(new Callback<List<CategoriaDto>>() {
            @Override
            public void onResponse(Call<List<CategoriaDto>> call, Response<List<CategoriaDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    fallbackObtenerCategorias(callback);
                }
            }

            @Override
            public void onFailure(Call<List<CategoriaDto>> call, Throwable t) {
                fallbackObtenerCategorias(callback);
            }
        });
    }

    private void fallbackObtenerCategorias(RepositoryCallback<List<CategoriaDto>> callback) {
        List<CategoriaDto> cats = new ArrayList<>();
        cats.add(crearCat(1, "Platos Típicos"));
        cats.add(crearCat(2, "Sopas"));
        cats.add(crearCat(3, "Bebidas"));
        cats.add(crearCat(4, "Postres"));
        callback.onSuccess(cats);
    }

    private CategoriaDto crearCat(int id, String nombre) {
        CategoriaDto c = new CategoriaDto();
        c.setId(id);
        c.setNombre(nombre);
        return c;
    }

    private String obtenerNombreCategoria(int id) {
        switch (id) {
            case 1: return "Platos Típicos";
            case 2: return "Sopas";
            case 3: return "Bebidas";
            case 4: return "Postres";
            default: return "General";
        }
    }
}
