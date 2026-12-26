# Arquitectura

## Visión general

```
   Android / iOS          Navegador (web, PWA)
          │                       │
          └────────── HTTPS ──────┘
                      │
            ┌─────────▼──────────┐        ┌──────────────────┐
            │   photonne-api     │ HTTP   │   photonne-ml    │
            │  ASP.NET Core 10   ├───────►│  FastAPI + ONNX  │
            │  + la web (SPA)    │        │  caras, objetos, │
            └───┬────────────┬───┘        │  escenas, OCR,   │
                │            │            │  CLIP            │
       ┌────────▼───┐   ┌────▼──────────┐ └──────────────────┘
       │ PostgreSQL │   │ /data/assets  │
       │ + pgvector │   │ /data/thumbs  │
       └────────────┘   └───────────────┘
```

El servidor sirve la API y la web compilada desde el mismo puerto. El servicio de ML no tiene estado propio: recibe la ruta de una imagen (montada en solo lectura en su contenedor) y devuelve caras, objetos, escenas, texto o un embedding. El servidor guarda los resultados en PostgreSQL; los vectores, con pgvector.

## Stack

| Parte | Tecnología |
|---|---|
| Servidor | ASP.NET Core 10 (*minimal APIs*), EF Core con Npgsql, PostgreSQL + pgvector |
| Imágenes y vídeo | ImageSharp, Magick.NET, FFmpeg (vía Xabe.FFmpeg), MetadataExtractor (EXIF) |
| Autenticación | JWT + refresh tokens, OpenID Connect opcional, TOTP |
| ML | Python, FastAPI, ONNX Runtime; InsightFace (caras), YOLOv8 (objetos), Places365 (escenas), RapidOCR (texto), CLIP multilingüe (búsqueda) |
| Web | SvelteKit en modo SPA, Svelte 5, TypeScript, TanStack Query, Paraglide (i18n), cliente generado con `@hey-api/openapi-ts` |
| Apps | Kotlin Multiplatform + Compose Multiplatform (Android e iOS), Ktor, Koin, SQLDelight, Coil, Haze |
| Distribución | Docker (imágenes multi-arquitectura en GHCR), Docker Compose |

## Estructura del repositorio

```
Photonne.sln
Directory.Build.props    # Versión del servidor, mínimos app↔servidor y prefijo Photonne. de las DLL
├── src/
│   ├── Server.Api/      # API y servidor de la web (ASP.NET Core 10)
│   │   ├── Features/    # Un directorio por área: endpoints, peticiones, respuestas
│   │   ├── Shared/      # Modelos de EF Core, servicios, autorización, DTO comunes
│   │   ├── Migrations/  # Migraciones de EF Core
│   │   └── openapi/     # Contrato OpenAPI (v1.json)
│   ├── Server.Ml/       # Servicio de ML (Python, FastAPI)
│   ├── Client.SPA/      # Web (SvelteKit en modo SPA, PWA)
│   └── Client.Native/   # Apps de Android e iOS (KMP + Compose)
├── tests/
│   └── Server.Api.Tests/  # Tests de integración del servidor (Testcontainers)
└── docs/                # Índice en docs/README.md
    ├── install/         # Instalación y operación
    ├── development/     # Esta guía, y features/ con el diseño de algunas funcionalidades
    ├── adr/             # Decisiones de arquitectura
    ├── roadmap/         # Planes y pendientes
    ├── design/          # Guía visual Cristal
    ├── store-listing/   # Fichas de Google Play y App Store
    └── site/            # Política de privacidad antigua en GitHub Pages (la vigente, en photonne.app/privacy)
```

## Los proyectos

### `Server.Api`

- La API REST, organizada por features (ver [API](api.md)).
- Indexación de bibliotecas y enriquecimiento en segundo plano (abajo).
- Usuarios, permisos, cuotas y sesiones.
- Aplica las migraciones de EF Core al arrancar ([detalles](../install/postgres.md#migraciones-al-arrancar)).
- Sirve la web desde `/`: la imagen Docker compila la SPA en una etapa de Node y la copia a `wwwroot`.

### `Server.Ml`

Un servicio FastAPI sin estado, con un endpoint por capacidad. Los modelos van dentro de la imagen y se copian al volumen `ml_models` en el primer arranque. Cada capacidad elige su dispositivo (CPU o GPU), también en caliente desde el panel de administración. Ver su [README](../../src/Server.Ml/README.md).

### `Client.SPA`

La web: todo lo que ofrecen las apps salvo la copia de seguridad del dispositivo, más la administración del servidor, y pensada para escritorio (selección con ratón y teclado, arrastrar y soltar, atajos). Español e inglés. Decisión en [ADR-004](../adr/ADR-004-client-spa-sveltekit.md); desarrollo en su [README](../../src/Client.SPA/README.md).

### `Client.Native`

Las apps de Android e iOS, con la UI compartida en Compose Multiplatform. Son el cliente principal para ver la biblioteca y las únicas que hacen copia de seguridad del dispositivo. La app de escritorio se retiró ([ADR-005](../adr/ADR-005-retirar-escritorio.md)); en el ordenador se usa la web. Ver su [README](../../src/Client.Native/README.md).

## Indexación

La indexación recorre `/data/assets` (o una biblioteca externa) y registra lo que encuentra. **No** procesa las fotos: solo las da de alta y encola su enriquecimiento.

1. **Recorrido.** Lista los ficheros compatibles de la carpeta.
2. **Alta o actualización.** Por cada fichero, en su propio ámbito y su propio `SaveChanges`:
   - si su ruta ya existe, actualiza la fila;
   - si no, busca por checksum un asset cuyo fichero haya desaparecido del disco (un movimiento o renombrado) y le cambia la ruta;
   - si no, crea un `Asset` nuevo, con el propietario sacado del nombre de usuario de la ruta (o el admin principal, para `shared/`).
3. **Encola el enriquecimiento** que le falte al asset (abajo).
4. **Ficheros desaparecidos.** Los assets cuyo fichero ya no está se marcan `IsFileMissing`; no se borran, para que una pasada que no encuentre nada (un disco sin montar) no vacíe la base de datos.

El progreso se emite por Server-Sent Events (`/api/assets/index/stream`). Si ya hay una pasada en marcha, una petición nueva se engancha a esa en lugar de lanzar otra. Se lanza desde el panel de administración (tarea «Indexar»), y cada biblioteca externa se escanea igual con su propia programación.

## Enriquecimiento

Cada asset tiene una fila en `AssetEnrichmentTasks` por cada trabajo pendiente:

| Tarea | Qué hace |
|---|---|
| `Exif` | Lee los metadatos: fecha, GPS, cámara… |
| `Thumbnails` | Genera las tres miniaturas |
| `MediaRecognition` | Detecta panorámicas, capturas de pantalla, Live Photos, ráfagas, HDR |
| `FaceRecognition`, `ObjectDetection`, `SceneClassification`, `TextRecognition`, `ImageEmbedding` | Las tareas de ML, una por capacidad |

El `EnrichmentWorker` las procesa en segundo plano. Cada tarea se reintenta con espera creciente (`1m, 5m, 15m, 1h, 6h`) y, tras 5 intentos, queda como fallida hasta que alguien la reintente. El usuario ve el estado y reintenta las fallidas desde la pantalla «Estado de enriquecimiento» de la app.

Esto es lo que desacopla la **copia de seguridad del móvil** del procesado: subir (`/api/assets/upload`) o sincronizar (`/api/assets/sync`) solo garantiza que el fichero está a salvo (copiado a su ruta final, con su fila `Asset` y el checksum SHA-256 verificado) y responde enseguida. Nunca falla por culpa del enriquecimiento.

Modelo de datos, configuración de los workers y resolución de problemas: [Copia de seguridad móvil](../install/mobile-backup.md).
