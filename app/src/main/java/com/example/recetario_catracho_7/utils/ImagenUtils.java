package com.example.recetario_catracho_7.utils;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Prepara una foto para enviarla a PUT api/recetas/{id}/imagen-base64: la reduce a un tamaño
 * razonable, la comprime en JPEG con Bitmap.compress (así pesa unos cientos de KB y no supera el
 * límite de 5 MB de la API) y la convierte a texto con Base64.encodeToString (NO_WRAP).
 * Se debe llamar fuera del hilo principal porque decodificar y comprimir toma tiempo.
 */
public final class ImagenUtils {
    /** Lado mayor de la imagen enviada, en píxeles. */
    private static final int LADO_MAXIMO = 1280;
    /** Calidad JPEG (0-100). 80 mantiene buena calidad con un tamaño de unos cientos de KB. */
    private static final int CALIDAD_JPEG = 80;

    private ImagenUtils() { }

    public static byte[] comprimirAJpeg(ContentResolver resolver, Uri uri) throws IOException {
        // 1. Leer solo las dimensiones para no cargar en memoria una foto de 12 MP completa.
        BitmapFactory.Options dimensiones = new BitmapFactory.Options();
        dimensiones.inJustDecodeBounds = true;
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) throw new IOException("No se pudo abrir la imagen seleccionada.");
            BitmapFactory.decodeStream(entrada, null, dimensiones);
        }
        if (dimensiones.outWidth <= 0 || dimensiones.outHeight <= 0) {
            throw new IOException("El archivo seleccionado no es una imagen válida.");
        }

        // 2. Decodificar ya reducida (inSampleSize) y ajustar al tamaño máximo.
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = calcularMuestreo(dimensiones.outWidth, dimensiones.outHeight);
        Bitmap bitmap;
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) throw new IOException("No se pudo abrir la imagen seleccionada.");
            bitmap = BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (bitmap == null) throw new IOException("El archivo seleccionado no es una imagen válida.");

        bitmap = escalar(bitmap);
        bitmap = corregirOrientacion(resolver, uri, bitmap);

        // 3. Comprimir en JPEG.
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida);
        bitmap.recycle();
        return salida.toByteArray();
    }

    /**
     * Comprime la foto (ver {@link #comprimirAJpeg}) y la convierte a texto Base64. NO_WRAP evita los
     * saltos de línea cada 76 caracteres, que romperían el JSON o la decodificación en la API.
     */
    public static String comprimirABase64(ContentResolver resolver, Uri uri) throws IOException {
        byte[] jpeg = comprimirAJpeg(resolver, uri);
        return Base64.encodeToString(jpeg, Base64.NO_WRAP);
    }

    private static int calcularMuestreo(int ancho, int alto) {
        int muestreo = 1;
        while (Math.max(ancho, alto) / (muestreo * 2) >= LADO_MAXIMO) {
            muestreo *= 2;
        }
        return muestreo;
    }

    private static Bitmap escalar(Bitmap original) {
        int ladoMayor = Math.max(original.getWidth(), original.getHeight());
        if (ladoMayor <= LADO_MAXIMO) return original;

        float factor = (float) LADO_MAXIMO / ladoMayor;
        int ancho = Math.round(original.getWidth() * factor);
        int alto = Math.round(original.getHeight() * factor);
        Bitmap escalado = Bitmap.createScaledBitmap(original, ancho, alto, true);
        if (escalado != original) original.recycle();
        return escalado;
    }

    /** Las cámaras guardan la rotación en los datos EXIF; se aplica para que la foto no quede de lado. */
    private static Bitmap corregirOrientacion(ContentResolver resolver, Uri uri, Bitmap bitmap) {
        int orientacion;
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) return bitmap;
            orientacion = new ExifInterface(entrada)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException e) {
            return bitmap;
        }

        int grados;
        switch (orientacion) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                grados = 90;
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                grados = 180;
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                grados = 270;
                break;
            default:
                return bitmap;
        }

        Matrix matriz = new Matrix();
        matriz.postRotate(grados);
        Bitmap rotado = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matriz, true);
        if (rotado != bitmap) bitmap.recycle();
        return rotado;
    }
}
