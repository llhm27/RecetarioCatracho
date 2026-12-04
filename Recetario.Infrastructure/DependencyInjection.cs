using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Recetario.Application.Archivos;
using Recetario.Application.Categorias;
using Recetario.Application.Recetas;
using Recetario.Infrastructure.Archivos;
using Recetario.Infrastructure.Categorias;
using Recetario.Infrastructure.Persistencia;
using Recetario.Infrastructure.Recetas;

namespace Recetario.Infrastructure;

public static class DependencyInjection
{
    public static IServiceCollection AddInfrastructure(this IServiceCollection services, IConfiguration configuracion,
        string rutaContenido)
    {
        // La cadena de conexión NO está en appsettings.json ni en GitHub: se lee de User Secrets (desarrollo)
        // o de la variable de entorno ConnectionStrings__Default.
        var cadenaConexion = configuracion.GetConnectionString("Default");
        if (string.IsNullOrWhiteSpace(cadenaConexion))
            throw new InvalidOperationException(
                "Falta la cadena ConnectionStrings:Default. Guárdela con: dotnet user-secrets set " +
                "\"ConnectionStrings:Default\" \"<cadena>\" --project Recetario.Api, " +
                "o en la variable de entorno ConnectionStrings__Default.");
        services.AddDbContext<AppDbContext>(opciones => opciones.UseSqlServer(cadenaConexion));
        services.AddScoped<ICategoriaRepository, CategoriaRepository>();
        services.AddScoped<IRecetaRepository, RecetaRepository>();

        // Carpeta donde se guardan imágenes y videos. Por defecto "Uploads" dentro de la carpeta del proyecto API;
        // se puede cambiar con Almacenamiento:RutaBase (ruta absoluta o relativa a la carpeta del proyecto).
        var rutaBase = Path.GetFullPath(configuracion["Almacenamiento:RutaBase"] ?? "Uploads", rutaContenido);
        services.AddSingleton<IFileStorage>(_ => new LocalFileStorage(rutaBase));
        return services;
    }
}
