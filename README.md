# Recetario Catracho

Recetario Catracho es una API y una app Android para consultar recetas hondureñas de la cafetería **Sabores de mi Tierra**. Es un proyecto de clase de **Programación para Dispositivos Móviles I**. La API está desarrollada con .NET 10, Entity Framework Core y SQL Server, y la app (carpeta `app/`) en Java con Retrofit.

## Requisitos

- SDK de .NET 10.
- SQL Server, por ejemplo SQL Server Express o LocalDB.
- Herramienta de Entity Framework Core 10: `dotnet tool install --global dotnet-ef --version 10.0.0`.

## Configurar la conexión

La cadena de conexión está en `Recetario.Api/appsettings.json`, en `ConnectionStrings:Default`, y apunta a LocalDB:

```json
"ConnectionStrings": {
  "Default": "Server=(localdb)\\MSSQLLocalDB;Database=RecetarioCatracho;Trusted_Connection=True;TrustServerCertificate=True"
}
```

Si usas otra instancia (por ejemplo SQL Server Express), cambia el valor de `Server`. Si tu servidor necesita usuario y contraseña, no los subas al repositorio: guárdalos en User Secrets, que tienen prioridad sobre `appsettings.json` en desarrollo:

```powershell
dotnet user-secrets set "ConnectionStrings:Default" "<tu cadena de conexión>" --project .\Recetario.Api\Recetario.Api.csproj
```

## Preparar y ejecutar el proyecto

Restaura los paquetes y compila la solución:

```powershell
dotnet restore .\Recetario.sln
dotnet build .\Recetario.sln
```

Aplica la migración existente para crear o actualizar la base de datos. Las migraciones están en `Recetario.Infrastructure/Persistencia/Migrations`:

```powershell
dotnet ef database update --project .\Recetario.Infrastructure\Recetario.Infrastructure.csproj --startup-project .\Recetario.Api\Recetario.Api.csproj
```

Inicia la API en el puerto 5009:

```powershell
dotnet run --project .\Recetario.Api\Recetario.Api.csproj --urls http://localhost:5009
```

Con la aplicación en ejecución, abre Scalar en [http://localhost:5009/scalar/](http://localhost:5009/scalar/).

## Capas del proyecto

- **Recetario.Domain** contiene las entidades y reglas del negocio, sin depender de las demás capas.
- **Recetario.Application** define los casos de uso, contratos, servicios y DTO.
- **Recetario.Infrastructure** implementa el acceso a SQL Server, la persistencia con EF Core y los repositorios.
- **Recetario.Api** expone los endpoints HTTP y configura el middleware y las dependencias de la aplicación.

## Imagen y video de las recetas

Cada receta puede tener una imagen y un video. Los archivos se guardan en disco, en la carpeta `Uploads/` del proyecto API (se puede cambiar con `Almacenamiento:RutaBase` en `appsettings.json`), con un nombre generado con `Guid`. En la base de datos solo se registra la ruta (`ImagenRuta` y `VideoRuta`), nunca el contenido.

| Método | Ruta | Descripción |
|---|---|---|
| PUT | `/api/recetas/{id}/imagen-base64` | Recibe JSON `{ "nombreArchivo": "foto.jpg", "imagenBase64": "..." }`. Reemplaza la imagen anterior. |
| GET | `/api/recetas/{id}/imagen` | Devuelve el archivo con su tipo de contenido (`image/jpeg`, `image/png` o `image/webp`). |
| DELETE | `/api/recetas/{id}/imagen` | Elimina la imagen del disco y su ruta de la base de datos. |
| PUT | `/api/recetas/{id}/video` | `multipart/form-data` con el campo `archivo` (MP4). Reemplaza el video anterior. |
| GET | `/api/recetas/{id}/video` | Devuelve el MP4 con soporte de rangos (`Range` → `206 Partial Content`) para reproducirlo. |
| DELETE | `/api/recetas/{id}/video` | Elimina el video del disco y su ruta de la base de datos. |

Al eliminar una receta (`DELETE /api/recetas/{id}`) también se borran su imagen y su video del disco.

### Validaciones

| Código | Cuándo |
|---|---|
| 400 | El texto no es Base64 válido, o el archivo está vacío. |
| 413 | La imagen supera 5 MB o el video supera 30 MB. |
| 415 | La imagen no es JPG, PNG o WebP, o el video no es MP4. El formato se comprueba con los primeros bytes del archivo, no solo con su nombre. |
| 404 | La receta no existe, o no tiene imagen o video. |

El video se envía como `multipart/form-data` porque en Base64 el tamaño aumentaría aproximadamente un tercio.

### Pruebas en Postman

Importa `postman/Recetario-Multimedia.postman_collection.json`, ajusta las variables `baseUrl` y `recetaId`, y ejecuta las solicitudes en orden. En las solicitudes de video elige el archivo en **Body → form-data → archivo → Select Files**.

## App Android

La app está en la carpeta `app/` (Java, Retrofit, Glide, Media3 ExoPlayer y TextToSpeech). Lista las recetas con su foto, permite crearlas, editarlas y eliminarlas, y en el detalle de cada receta se puede:

- **Foto:** "Elegir foto" abre el Photo Picker del sistema (no pide permisos de almacenamiento) y "Tomar foto" abre la cámara; el permiso de cámara se pide solo al tocar el botón. La foto se reduce a 1280 px, se comprime en JPEG con `Bitmap.compress`, se convierte a texto con `Base64.encodeToString(..., Base64.NO_WRAP)` y se envía a `PUT /api/recetas/{id}/imagen-base64`.
- **Ver la imagen:** la lista y el detalle la cargan desde `GET /api/recetas/{id}/imagen` con Glide. Si la receta no tiene foto se muestra un ícono.
- **Video:** "Grabar video" abre la cámara y "Elegir video" abre el Photo Picker. El video se envía como `MultipartBody.Part` (campo `archivo`) a `PUT /api/recetas/{id}/video` mostrando el porcentaje de subida, y se reproduce en el detalle con Media3 ExoPlayer desde `GET /api/recetas/{id}/video`.
- **Texto a voz:** "Escuchar" lee en español el nombre, los datos, los ingredientes y los pasos de la receta. La barra de velocidad va de 0.5x a 2.0x (`setSpeechRate`); si se cambia mientras lee, sigue desde la línea actual con la nueva velocidad. "Detener" corta la lectura.
- **Errores 413 y 415:** si la API rechaza el archivo se muestra un diálogo que explica el límite (imagen 5 MB, video 30 MB) o los formatos permitidos (JPG, PNG, WebP y MP4), junto con el detalle que envía la API.

### Requisitos

- Android Studio reciente (el proyecto usa Android Gradle Plugin 9.4, `compileSdk` 37 y `minSdk` 26).
- Un emulador con cámara. En el Device Manager, edita el dispositivo y en **Advanced Settings → Camera** elige `VirtualScene` o `Emulated` para la cámara trasera.
- Una voz en español para el texto a voz. En el emulador: **Ajustes → Sistema → Idiomas → Salida de texto a voz**, y en el motor de Google instala los datos de voz de español.

### Ejecutar la API y la app

1. Inicia la API como se explica arriba, en el puerto 5009:

   ```powershell
   dotnet run --project .\Recetario.Api\Recetario.Api.csproj --urls http://localhost:5009
   ```

2. Abre la carpeta raíz del repositorio en Android Studio y espera a que termine la sincronización de Gradle.
3. Ejecuta la configuración **app** en el emulador. La app llama a `http://10.0.2.2:5009/`, que en el emulador apunta al `localhost` de tu computadora. La URL está en `app/build.gradle.kts` (`API_BASE_URL`).
4. Si usas un teléfono físico, cambia `API_BASE_URL` por la IP de tu computadora en la red (por ejemplo `http://192.168.1.50:5009/`), inicia la API con `--urls http://0.0.0.0:5009` y permite el puerto en el firewall.

### Probar la foto, el video y la voz

1. Crea una receta o abre una existente.
2. Toca **Tomar foto**, acepta el permiso de cámara y toma la foto. Verás "Enviando imagen..." y luego la foto en el detalle; al volver, también aparece en la lista.
3. Toca **Grabar video** (o **Elegir video**) y graba unos segundos. Verás el porcentaje de subida y luego el video en el reproductor del detalle.
4. Toca **Escuchar**, mueve la barra de velocidad y escucha cómo cambia.
5. Para ver los mensajes de error, elige un video de más de 30 MB (413) o un video que no sea MP4, por ejemplo `.webm` o `.3gp` (415).

## Integrantes

- Leany Lizeth Hernandez Martinez
- David Alejandro Montoya Discua
- Cesia Samahi Flores Reconco
