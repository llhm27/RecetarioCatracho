# Recetario Catracho

Recetario Catracho es una API y una app Android para consultar recetas hondureñas de la cafetería **Sabores de mi Tierra**. Es un proyecto de clase de **Programación para Dispositivos Móviles I**. La API está desarrollada con .NET 10, Entity Framework Core y SQL Server, y la app (carpeta `app/`) en Java con Retrofit.

## Requisitos

- SDK de .NET 10.
- SQL Server, por ejemplo SQL Server Express o LocalDB.
- Herramienta de Entity Framework Core 10: `dotnet tool install --global dotnet-ef --version 10.0.0`.

## Configurar la conexión

La cadena de conexión **no** está en `appsettings.json` ni en GitHub. Se guarda en User Secrets (en tu computadora, fuera del repositorio). Por ejemplo, para LocalDB:

```powershell
dotnet user-secrets set "ConnectionStrings:Default" "Server=(localdb)\MSSQLLocalDB;Database=RecetarioCatracho;Trusted_Connection=True;TrustServerCertificate=True" --project .\Recetario.Api\Recetario.Api.csproj
```

Si usas otra instancia (por ejemplo SQL Server Express o Docker), cambia el valor de `Server` y, si hace falta, agrega usuario y contraseña. También puedes usar la variable de entorno `ConnectionStrings__Default` (con dos guiones bajos), por ejemplo en un servidor. Si falta la cadena, la API no inicia y muestra un mensaje con este comando.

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
| PUT | `/api/recetas/{id}/imagen-base64` | JSON con `nombreArchivo` e `imagenBase64` (JPG, PNG o WebP en Base64). La API lo decodifica con `Convert.FromBase64String`. Es el que usa la app Android. Reemplaza la imagen anterior. |
| PUT | `/api/recetas/{id}/imagen` | `multipart/form-data` con el campo `archivo` (JPG, PNG o WebP). Reemplaza la imagen anterior. |
| GET | `/api/recetas/{id}/imagen` | Devuelve el archivo con su tipo de contenido (`image/jpeg`, `image/png` o `image/webp`). |
| DELETE | `/api/recetas/{id}/imagen` | Elimina la imagen del disco y su ruta de la base de datos. |
| PUT | `/api/recetas/{id}/video` | `multipart/form-data` con el campo `archivo` (MP4). Reemplaza el video anterior. |
| GET | `/api/recetas/{id}/video` | Devuelve el MP4 con soporte de rangos (`Range` → `206 Partial Content`) para reproducirlo. |
| DELETE | `/api/recetas/{id}/video` | Elimina el video del disco y su ruta de la base de datos. |

Al eliminar una receta (`DELETE /api/recetas/{id}`) también se borran su imagen y su video del disco.

### Validaciones

| Código | Cuándo |
|---|---|
| 400 | No se envió el archivo, está vacío o el texto no es un Base64 válido. |
| 413 | La imagen supera 5 MB o el video supera 30 MB. |
| 415 | La imagen no es JPG, PNG o WebP, o el video no es MP4. La API revisa la extensión, el tipo de contenido (`Content-Type`) y la firma del archivo (sus primeros bytes), no solo el nombre. |
| 404 | La receta no existe, o no tiene imagen o video. |

`GET /api/recetas/{id}` devuelve `imagenUrl` y `videoUrl` (o `null` si la receta no tiene archivo), y la lista devuelve `imagenUrl` para la miniatura. `PUT /api/recetas/{id}` responde 200 con la receta actualizada.

El archivo `Recetario.Api/Recetario.Api.http` también tiene ejemplos de subida de imagen y video; coloca los archivos de prueba en `Recetario.Api/pruebas/` (carpeta ignorada por Git).

### Pruebas en Postman

Importa `postman/Recetario-Multimedia.postman_collection.json`, ajusta las variables `baseUrl` y `recetaId`, y ejecuta las solicitudes en orden. En las solicitudes de imagen y de video elige el archivo en **Body → form-data → archivo → Select Files**.

## App Android

La app está en la carpeta `app/` (Java, Retrofit + OkHttp, Glide, Media3 ExoPlayer y TextToSpeech). Tiene cuatro pantallas:

- **Lista de recetas:** tarjetas con miniatura, nombre, categoría y tiempo; búsqueda por nombre, filtro por categoría y botón flotante para agregar. Muestra estados de cargando, lista vacía y error de conexión con botón Reintentar.
- **Detalle:** foto grande, datos generales, ingredientes y pasos, reproductor del video (Media3 ExoPlayer desde `videoUrl`, con soporte de rangos), botones **Escuchar ingredientes**, **Escuchar pasos** y **Detener**, velocidad de lectura **Lenta / Normal / Rápida** (`setSpeechRate`), botón **Modo cocina**, Editar y Eliminar (con confirmación).
- **Formulario (crear y editar):** valida los campos antes de enviarlos, elige la categoría con un Spinner y permite **Tomar foto** / **Elegir foto** y **Grabar video** / **Elegir video** con vista previa antes de subirlos. Al guardar, primero se crea o actualiza la receta. Después la foto se reduce a 1280 px, se comprime con `Bitmap.compress` (JPEG 80), se convierte con `Base64.encodeToString(..., Base64.NO_WRAP)` y se envía a `PUT /api/recetas/{id}/imagen-base64`. El video se sube a `PUT /api/recetas/{id}/video` como `MultipartBody.Part` (campo `archivo`). Ambas subidas muestran un indicador de carga (el video muestra el porcentaje).
- **Modo cocina:** un paso a la vez en letra grande, con **Anterior**, **Siguiente** y **Repetir**. Cada paso se lee en voz alta anunciando su número ("Paso 3 de 7: …"). La pantalla no se apaga mientras está abierta.

Detalles técnicos:

- El Photo Picker no necesita permisos de almacenamiento. El permiso de cámara se pide en tiempo de ejecución solo al tocar Tomar foto o Grabar video.
- El texto a voz usa español de Honduras (`es-HN`) y, si no está disponible, español de España (`es-ES`). El motor se libera en `onDestroy()`.
- La URL base de la API está en `BuildConfig.API_BASE_URL` (`app/build.gradle.kts`). `HttpLoggingInterceptor` solo se activa en la compilación debug.
- **Errores 400, 404, 413 y 415:** se muestran mensajes claros con el detalle que envía la API (por ejemplo, los límites de 5 MB para la imagen y 30 MB para el video).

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

1. Toca el botón **+** o abre una receta y toca **Editar Receta**.
2. Toca **Tomar foto** (acepta el permiso de cámara) o **Elegir foto**. La foto aparece en la vista previa.
3. Toca **Grabar video** o **Elegir video**. El video aparece en la vista previa; tócalo para ver los controles y reproducirlo.
4. Toca **Guardar Receta**. Verás "Subiendo foto..." y el porcentaje del video. Al terminar, el detalle muestra la foto y el video.
5. En el detalle toca **Escuchar ingredientes** o **Escuchar pasos**, cambia la velocidad (Lenta, Normal o Rápida) y toca **Detener**.
6. Toca **Modo cocina** y usa **Anterior**, **Siguiente** y **Repetir**.
7. Para ver los mensajes de error, elige un video de más de 30 MB o un video que no sea MP4 (la app avisa antes de subirlo), o prueba los casos 413 y 415 con la colección de Postman.

### Generar el APK

En Android Studio: **Build → Generate App Bundles or APKs → Build APK(s)**. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`. Súbelo como archivo adjunto de un Release de GitHub (pestaña **Releases → Draft a new release**) para entregarlo.

## Integrantes

- Leany Lizeth Hernandez Martinez
- David Alejandro Montoya Discua
- Cesia Samahi Flores Reconco
