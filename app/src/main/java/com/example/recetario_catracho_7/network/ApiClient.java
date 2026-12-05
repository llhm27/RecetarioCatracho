package com.example.recetario_catracho_7.network;

import android.util.Log;
import com.example.recetario_catracho_7.BuildConfig;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.concurrent.TimeUnit;

public class ApiClient {
    private static Retrofit retrofit = null;

    public static Retrofit getClient() {
        if (retrofit == null) {
            Log.d("API_CONFIG", ">>> API_BASE_URL configurada: " + BuildConfig.API_BASE_URL);

            HttpLoggingInterceptor loggingCompleto = new HttpLoggingInterceptor();
            loggingCompleto.setLevel(HttpLoggingInterceptor.Level.BODY);

            // La imagen y el video pesan varios MB: en esas rutas solo se registran los
            // encabezados para no llenar el Logcat ni leer el archivo dos veces.
            HttpLoggingInterceptor loggingEncabezados = new HttpLoggingInterceptor();
            loggingEncabezados.setLevel(HttpLoggingInterceptor.Level.HEADERS);

            Interceptor logging = chain -> {
                String ruta = chain.request().url().encodedPath();
                boolean esMultimedia = ruta.endsWith("/imagen") || ruta.endsWith("/imagen-base64") || ruta.endsWith("/video");
                return esMultimedia ? loggingEncabezados.intercept(chain) : loggingCompleto.intercept(chain);
            };

            OkHttpClient.Builder constructor = new OkHttpClient.Builder();
            // El registro de las peticiones solo se activa en la compilación debug, no en el APK release.
            if (BuildConfig.DEBUG) constructor.addInterceptor(logging);

            OkHttpClient client = constructor
                    .connectTimeout(30, TimeUnit.SECONDS)
                    // Lectura y escritura con mas margen para subir videos de hasta 30 MB.
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.API_BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}
