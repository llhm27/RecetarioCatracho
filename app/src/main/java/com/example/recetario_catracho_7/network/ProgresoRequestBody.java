package com.example.recetario_catracho_7.network;

import android.content.ContentResolver;
import android.net.Uri;

import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.BufferedSink;

/**
 * Cuerpo de la parte "archivo" del multipart. Lee el video directamente del Uri (sin copiarlo
 * completo a memoria) y avisa el avance para mostrar el porcentaje mientras se sube.
 */
public class ProgresoRequestBody extends RequestBody {

    public interface ProgresoListener {
        /** Se llama desde el hilo de OkHttp; total es -1 si no se conoce el tamaño. */
        void onProgreso(long enviados, long total);
    }

    private static final int TAMANO_BLOQUE = 8 * 1024;

    private final ContentResolver resolver;
    private final Uri uri;
    private final MediaType tipo;
    private final long tamano;
    private final ProgresoListener listener;

    public ProgresoRequestBody(ContentResolver resolver, Uri uri, MediaType tipo, long tamano,
                               ProgresoListener listener) {
        this.resolver = resolver;
        this.uri = uri;
        this.tipo = tipo;
        this.tamano = tamano;
        this.listener = listener;
    }

    @Override
    public MediaType contentType() {
        return tipo;
    }

    @Override
    public long contentLength() {
        return tamano;
    }

    /** El archivo se lee una sola vez; así el registro de OkHttp no lo lee de nuevo. */
    @Override
    public boolean isOneShot() {
        return true;
    }

    @Override
    public void writeTo(BufferedSink sink) throws IOException {
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) throw new IOException("No se pudo abrir el video.");
            byte[] bloque = new byte[TAMANO_BLOQUE];
            long enviados = 0;
            int ultimoPorcentaje = -1;
            int leidos;
            while ((leidos = entrada.read(bloque)) != -1) {
                sink.write(bloque, 0, leidos);
                enviados += leidos;
                int porcentaje = tamano > 0 ? (int) (enviados * 100 / tamano) : -1;
                if (porcentaje != ultimoPorcentaje || tamano <= 0) {
                    ultimoPorcentaje = porcentaje;
                    listener.onProgreso(enviados, tamano);
                }
            }
        }
    }
}
