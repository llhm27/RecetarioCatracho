package com.example.recetario_catracho_7.api;

import com.example.recetario_catracho_7.models.ArchivoGuardadoDto;
import com.example.recetario_catracho_7.models.CategoriaDto;
import com.example.recetario_catracho_7.models.CrearRecetaDto;
import com.example.recetario_catracho_7.models.ImagenBase64Dto;
import com.example.recetario_catracho_7.models.RecetaDto;
import com.example.recetario_catracho_7.models.RecetaListaDto;
import com.example.recetario_catracho_7.models.ResultadoPaginado;

import java.util.List;
import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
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
    Call<RecetaDto> actualizarReceta(@Path("id") int id, @Body CrearRecetaDto dto);

    @DELETE("api/recetas/{id}")
    Call<Void> eliminarReceta(@Path("id") int id);

    /** Imagen comprimida en JPEG y convertida a Base64 (NO_WRAP), enviada como JSON. */
    @PUT("api/recetas/{id}/imagen-base64")
    Call<ArchivoGuardadoDto> subirImagenBase64(@Path("id") int id, @Body ImagenBase64Dto dto);

    /** Imagen (JPG, PNG o WebP) en multipart/form-data, en el campo "archivo". */
    @Multipart
    @PUT("api/recetas/{id}/imagen")
    Call<ArchivoGuardadoDto> subirImagen(@Path("id") int id, @Part MultipartBody.Part archivo);

    /** Video MP4 en multipart/form-data, en el campo "archivo". */
    @Multipart
    @PUT("api/recetas/{id}/video")
    Call<ArchivoGuardadoDto> subirVideo(@Path("id") int id, @Part MultipartBody.Part archivo);

    @GET("api/categorias")
    Call<List<CategoriaDto>> obtenerCategorias();
}
