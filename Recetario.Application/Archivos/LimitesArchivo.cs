namespace Recetario.Application.Archivos;

public static class LimitesArchivo
{
    public const int MaxImagenBytes = 5 * 1024 * 1024;
    public const long MaxVideoBytes = 30L * 1024 * 1024;

    // Límites del cuerpo completo de la solicitud (con margen para los encabezados multipart). Si el cuerpo
    // pasa de este tamaño, Kestrel lo corta y el middleware responde 413.
    public const long MaxCuerpoImagenBytes = 6L * 1024 * 1024;

    // Base64 aumenta el tamaño en aproximadamente un tercio: 5 MB de imagen son cerca de 7 MB de texto JSON.
    public const long MaxCuerpoImagenBase64Bytes = 10L * 1024 * 1024;
    public const long MaxCuerpoVideoBytes = 35L * 1024 * 1024;
}
