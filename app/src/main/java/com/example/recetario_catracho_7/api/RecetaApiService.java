package com.example.recetario_catracho_7.api;

import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.models.ResultadoPaginado;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface RecetaApiService {

    @GET("api/recetas")
    Call<ResultadoPaginado<RecetaListaDto>> obtenerRecetas(
            @Query("search") String search,
            @Query("categoriaId") Integer categoriaId,
            @Query("page") int page,
            @Query("pageSize") int pageSize
    );

    @GET("api/recetas/{id}")
    Call<RecetaDto> obtenerRecetaPorId(@Path("id") int id);

    @POST("api/recetas")
    Call<RecetaDto> crearReceta(@Body CrearRecetaDto dto);

    @PUT("api/recetas/{id}")
    Call<Void> actualizarReceta(@Path("id") int id, @Body CrearRecetaDto dto);

    @DELETE("api/recetas/{id}")
    Call<Void> eliminarReceta(@Path("id") int id);

    @GET("api/categorias")
    Call<List<CategoriaDto>> obtenerCategorias();
}
