package com.example.recetario_catracho_7.utils;

import org.json.JSONArray;
import org.json.JSONObject;
import retrofit2.Response;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ErrorUtils {
    public static String parseError(Response<?> response) {
        int codigo = response.code();
        if (codigo == 413 || codigo == 415) return mensajeArchivo(codigo, leerDetalle(response));
        if (response.errorBody() == null) return mensajePorCodigo(codigo);

        try {
            String cuerpo = response.errorBody().string();
            if (cuerpo == null || cuerpo.trim().isEmpty()) return mensajePorCodigo(codigo);

            JSONObject json = new JSONObject(cuerpo);
            if (json.has("errors") && !json.isNull("errors")) {
                String validaciones = leerErrores(json.getJSONObject("errors"));
                if (!validaciones.isEmpty()) return validaciones;
            }
            if (json.has("detail") && !json.isNull("detail")) {
                String detalle = json.getString("detail").trim();
                if (!detalle.isEmpty()) return detalle;
            }
            if (json.has("title") && !json.isNull("title")) {
                String titulo = json.getString("title").trim();
                if (!titulo.isEmpty()) return titulo;
            }
            return mensajePorCodigo(codigo);
        } catch (Exception e) {
            return mensajePorCodigo(codigo);
        }
    }

    /**
     * 413 y 415 los devuelve la API al subir la imagen o el video. Siempre se muestra un mensaje
     * claro con los límites, y si el servidor envió un detalle (ProblemDetails.detail) se agrega.
     */
    private static String mensajeArchivo(int codigo, String detalle) {
        String mensaje = codigo == 413
                ? "El archivo es demasiado grande (error 413). La imagen puede pesar hasta 5 MB y el video hasta 30 MB. "
                        + "Elija un archivo más pequeño o grabe un video más corto."
                : "Formato de archivo no permitido (error 415). La imagen debe ser JPG, PNG o WebP y el video debe ser MP4.";
        return detalle != null ? mensaje + "\n\nDetalle del servidor: " + detalle : mensaje;
    }

    private static String leerDetalle(Response<?> response) {
        if (response.errorBody() == null) return null;
        try {
            String cuerpo = response.errorBody().string();
            if (cuerpo == null || cuerpo.trim().isEmpty()) return null;
            JSONObject json = new JSONObject(cuerpo);
            if (json.has("detail") && !json.isNull("detail")) {
                String detalle = json.getString("detail").trim();
                if (!detalle.isEmpty()) return detalle;
            }
        } catch (Exception e) {
            // El cuerpo no es JSON (por ejemplo, una respuesta vacía del servidor web).
        }
        return null;
    }

    private static String leerErrores(JSONObject errores) {
        List<String> mensajes = new ArrayList<>();
        Iterator<String> claves = errores.keys();
        while (claves.hasNext()) {
            Object valor = errores.opt(claves.next());
            if (valor instanceof JSONArray) {
                JSONArray elementos = (JSONArray) valor;
                for (int i = 0; i < elementos.length(); i++) {
                    String mensaje = elementos.optString(i, "").trim();
                    if (!mensaje.isEmpty()) mensajes.add(mensaje);
                }
            } else if (valor != null && !JSONObject.NULL.equals(valor)) {
                String mensaje = String.valueOf(valor).trim();
                if (!mensaje.isEmpty()) mensajes.add(mensaje);
            }
        }
        return String.join("\n", mensajes);
    }

    private static String mensajePorCodigo(int codigo) {
        switch (codigo) {
            case 400:
                return "Revise los datos ingresados.";
            case 404:
                return "No se encontr\u00f3 la receta solicitada.";
            case 409:
                return "La receta ya existe o hay un conflicto con los datos.";
            case 413:
                return "El archivo es demasiado grande.";
            case 415:
                return "Formato de archivo no permitido.";
            default:
                return "Ocurri\u00f3 un error al comunicarse con el servidor (c\u00f3digo " + codigo + ").";
        }
    }
}