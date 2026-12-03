# Desarrollo

Guía para quien trabaja en el código de Photonne. Para instalarlo y operarlo, ve a la [guía de instalación](../install/README.md).

> Este documento reúne lo que antes estaba en el README. Se dividirá en guías más pequeñas (entorno local, arquitectura, API, publicación).

## Stack tecnológico

| Capa | Tecnología |
|---|---|
| Backend | ASP.NET Core 10, EF Core, PostgreSQL |
| Apps nativas | Kotlin Multiplatform + Compose Multiplatform (Android, iOS) |
| Web | SvelteKit (SPA, PWA), Svelte 5, TypeScript, TanStack Query |
| Imágenes | ImageSharp, Magick.NET |
| Video | FFmpeg (vía Xabe.FFmpeg) |
| EXIF | MetadataExtractor |
| Auth | JWT Bearer + Refresh Tokens |
| Contenedores | Docker, Docker Compose |

## Estructura del proyecto

```
Photonne.sln
Directory.Build.props    # Versión del servidor, mínimos app↔servidor y prefijo Photonne. de las DLL
├── src/
│   ├── Server.Api/      # API REST ASP.NET Core 10
│   ├── Server.Ml/       # Servicio ML en Python (FastAPI)
│   ├── Client.SPA/      # Cliente web (SvelteKit en modo SPA, PWA)
│   └── Client.Native/   # Apps nativas (Android, iOS) en KMP + Compose
├── tests/
│   └── Server.Api.Tests/
└── docs/
    ├── install/         # Instalación y operación (self-hosting)
    ├── development/     # Esta guía
    ├── design/          # Guía visual Cristal
    ├── store-listing/   # Fichas de Google Play y App Store
    └── site/            # Página pública de GitHub Pages (política de privacidad)
```

### Responsabilidades por proyecto

**`Server.Api`** — Backend completo:
- API REST con endpoints por feature (`/api/assets`, `/api/albums`, `/api/users`, etc.)
- Indexación incremental de assets con extracción EXIF, miniaturas y jobs ML
- Autenticación JWT + Refresh Tokens, gestión de usuarios y permisos
- Migraciones de base de datos (EF Core + PostgreSQL)

**`Client.SPA`** — Cliente web (SvelteKit + Svelte 5, TypeScript, PWA):
- Todo lo que ofrece la app nativa salvo la copia de seguridad del dispositivo, más la administración del servidor; pensado para escritorio (selección con ratón y teclado, arrastrar y soltar, atajos).
- Lo sirve el propio servidor desde `/` (la imagen lo compila en una etapa de Node y lo copia a `wwwroot`).
- Cliente de API generado del contrato OpenAPI (`src/Server.Api/openapi/v1.json`); i18n en español e inglés.
- Decisión técnica documentada en [`docs/ADR-004-client-spa-sveltekit.md`](../ADR-004-client-spa-sveltekit.md); desarrollo y tests en [`src/Client.SPA/README.md`](../../src/Client.SPA/README.md).

**`Client.Native`** — Apps nativas (fuente principal de consumo):
- Kotlin Multiplatform + Compose Multiplatform.
- Targets Android e iOS con UI compartida. En el ordenador se usa la web (PWA); la app de escritorio se retiró ([ADR-005](../ADR-005-retirar-escritorio.md)).
- Cliente Ktor con refresh-on-401.

## Entorno local

### Requisitos

- [.NET 10 SDK](https://dotnet.microsoft.com/download)
- [Node.js 22](https://nodejs.org/) (para el cliente web)
- [Docker](https://www.docker.com/) y Docker Compose (para PostgreSQL y el servicio de ML)
- FFmpeg (se descarga automáticamente si no está disponible)
- Para las apps nativas: JDK y Android SDK; Xcode en macOS para iOS. Ver [`src/Client.Native/README.md`](../../src/Client.Native/README.md).

### Todo con Docker, compilando desde el código

En un clon del repositorio, con `.env` creado a partir de `.env.example`:

```bash
docker compose up -d --build
```

`docker-compose.override.yml` se aplica automáticamente: compila la imagen de la API desde `src/Server.Api/Dockerfile` y la de ML desde `src/Server.Ml`, con `ASPNETCORE_ENVIRONMENT=Development`. La API queda en `http://localhost:1107` (el mismo `API_PORT` que en producción) y PostgreSQL en `localhost:5432`.

La build de `photonne-ml` se adapta a la arquitectura (`ARG TARGETARCH`): en `amd64` usa los wheels `+cpu` de PyTorch; en `arm64`, los nativos de PyPI, también solo CPU.

### API sin Docker

Levanta solo la base de datos y el ML con Docker:

```bash
docker compose up -d postgresql photonne-ml
```

Copia `src/Server.Api/appsettings.Development.json.example` a `appsettings.Development.json` (está en `.gitignore`) y ajusta rutas y contraseña. Después:

```bash
cd src/Server.Api
dotnet run
```

La API queda en `http://localhost:5030` (perfil `http` de `launchSettings.json`; el perfil `https` añade `https://localhost:7255`). La documentación interactiva está en `/scalar`, solo en `Development`.

### Cliente web

Con la API en marcha (por defecto en `http://localhost:5030`; otra con `PHOTONNE_API_URL`):

```bash
cd src/Client.SPA
npm install
npm run dev
```

El servidor de desarrollo de Vite hace de proxy de `/api`, así que el navegador ve un único origen como en producción. Comandos, tests y estructura en [`src/Client.SPA/README.md`](../../src/Client.SPA/README.md).

### Tests del servidor

```bash
dotnet test tests/Server.Api.Tests
```

Necesitan Docker: levantan un PostgreSQL con pgvector mediante Testcontainers. `PHOTONNE_TEST_POSTGRES_IMAGE` cambia la imagen (por ejemplo, `pgvector/pgvector:pg18`).

## API

La API está organizada por features (`src/Server.Api/Features/<Feature>`). El contrato es el documento OpenAPI de [`src/Server.Api/openapi/v1.json`](../../src/Server.Api/openapi/v1.json), del que se generan los clientes de la web y de las apps; las reglas para cambiarlo sin romper apps antiguas están en [api-compatibilidad.md](../api-compatibilidad.md). En `Development`, Scalar lo sirve navegable en `/scalar`.

## Indexación

El proceso de indexación es incremental y transmite progreso en tiempo real vía streaming:

1. **Descubrimiento** — Escaneo recursivo del directorio `/data/assets`
2. **Comparación** — Detección de archivos nuevos, modificados y huérfanos
3. **Extracción EXIF** — Metadatos de imagen/video (fecha, GPS, cámara, etc.)
4. **Detección de tags** — Clasificación automática por ML
5. **Miniaturas** — Generación paralela (small/medium/large)
6. **Base de datos** — Persistencia y limpieza de huérfanos

Accesible desde: `Admin > Colas > Indexar`

## Copia de seguridad móvil

El flujo de backup desde el móvil está **desacoplado del enriquecimiento**:

- **Backup** (`/api/assets/upload?destination=mobile-backup` o `/api/assets/sync`):
  garantiza síncronamente que el archivo está físicamente a salvo —
  copiado a su ruta final, fila `Asset` en BD, checksum SHA-256 verificado
  (en `/sync` se compara source↔destination tras el copy). Responde 200 con
  `assetId` inmediatamente. Nunca falla por culpa del enriquecimiento.
- **Enriquecimiento** (`AssetEnrichmentTasks` + `EnrichmentWorker`):
  EXIF, miniaturas, detección de tipo de medio y las 5 tareas de ML
  (rostros, objetos, escenas, OCR, embeddings CLIP) corren en segundo
  plano. Cada tarea se reintenta con backoff exponencial
  (`1m, 5m, 15m, 1h, 6h`) hasta 5 intentos antes de quedar Failed
  permanente. El usuario puede consultar el estado y reintentar fallidas
  desde la pantalla "Estado de enriquecimiento" en la app.

Detalles de arquitectura, modelo de datos, configuración de workers y
troubleshooting: [`docs/mobile-backup.md`](../mobile-backup.md).

## Versionado

Photonne es un monorepo con **tres componentes que se versionan y se publican
por separado**. La versión de cada uno la gestiona
[release-please](https://github.com/googleapis/release-please) a partir de los
[Conventional Commits](https://www.conventionalcommits.org/):

| Componente | Qué incluye | Versión en | Etiqueta | Publica |
|---|---|---|---|---|
| `server` | `src/Server.Api` y `src/Client.SPA` (la SPA va dentro de la imagen) | `Directory.Build.props` (`<Version>`), `version.txt` | `server-vX.Y.Z` | `ghcr.io/photonne/photonne` |
| `ml` | `src/Server.Ml` | `src/Server.Ml/version.txt` | `ml-vX.Y.Z` | `ghcr.io/photonne/photonne-ml` (+ `-gpu`) |
| `native` | `src/Client.Native` (Android, iOS) | `src/Client.Native/version.txt` | `native-vX.Y.Z` | solo la release con sus notas (las tiendas, a mano desde la etiqueta) |

Los commits **no** tocan la versión. En cada push a `main` release-please
mantiene abierta **una PR de release por componente con cambios**
(`chore: release server X.Y.Z`, `chore: release native X.Y.Z`...). Un commit
cuenta para los componentes cuyos ficheros toca: un cambio solo en la SPA abre
(o actualiza) la PR de `server`, nunca la de `native`. Lo que no es de ML ni de
la app nativa (workflows, docs...) cuenta para `server`. Cada PR acumula el
changelog de su componente y calcula su siguiente versión:

| Commits del componente desde su última release | Bump (semver) |
|---|---|
| algún `<tipo>!: ...` o footer `BREAKING CHANGE:` | major |
| algún `feat: ...` / `feat(scope): ...` | minor |
| solo `fix:`, `perf:`, `refactor:`, `revert:`, `build:` | patch |

`build:` son las actualizaciones de dependencias (Dependabot) y salen en la
sección "Dependencias" del changelog. `docs:`, `chore:`, `ci:`, `test:` y
`style:` por sí solos no abren release.

**Publicar un componente = hacer merge de su PR**, cuando quieras y sin tocar
los demás. Al hacerlo, release-please etiqueta el commit y crea la release como
borrador; `release.yml` construye solo ese componente desde la etiqueta
(imágenes `:X.Y.Z`, `:X.Y`, `:latest`; `native` no construye nada) y,
cuando todo está subido, publica la release. Solo las del servidor se marcan
como *Latest* en GitHub. Para probar antes de publicar están las imágenes
`:edge`, que salen de cada push a `main` (ver [CI/CD](#cicd)).

Cada PR actualiza el `CHANGELOG.md` y los ficheros de versión de su
componente. En `native`, `version.txt` cascada a Android
(`versionName`/`versionCode`) y la constante `PhotonneVersion`; iOS no
deriva de ahí, así que el workflow sincroniza también `MARKETING_VERSION` y
`CURRENT_PROJECT_VERSION` en el `project.pbxproj` dentro de esa PR. No edites
las versiones a mano.

El aviso de actualización del panel de administración compara con la última
release `server-v*`.
Las etiquetas `vX.Y.Z` de antes de separar los componentes valen para todos.

Para que el workflow pueda abrir las PR hace falta activar *Allow GitHub
Actions to create and approve pull requests* (primero en los ajustes de la
organización, luego en los del repo) o crear el secret `RELEASE_PLEASE_TOKEN`
con un PAT fine-grained del repo (Contents y Pull requests en lectura/escritura).

Los mínimos de compatibilidad `PhotonneMinClientVersion` (en versiones de la
app) y `PhotonneMinServerVersion` (en versiones del servidor) de
`Directory.Build.props` se siguen subiendo a mano (ver el comentario del
fichero y [docs/api-compatibilidad.md](../api-compatibilidad.md)).

## CI/CD

| Workflow | Cuándo | Qué publica |
|---|---|---|
| `api-image.yml` | push a `main` que toca el servidor/cliente web | `ghcr.io/photonne/photonne:edge` y `:sha-<commit>` |
| `ml-image.yml` | push a `main` que toca `src/Server.Ml` | `ghcr.io/photonne/photonne-ml:edge`, `:edge-gpu` y `:sha-<commit>[-gpu]` |
| `release.yml` | cada push a `main` (mantiene una PR de release por componente); merge de una de ellas | solo el componente publicado: `:X.Y.Z`, `:X.Y`, `:latest` de su imagen (+ `-gpu` en ML) y su release de GitHub |
| `native-build.yml` | cambios en `src/Client.Native` | solo compila y prueba (en las PR, los tests del simulador de iOS se saltan: los mismos tests comunes corren en la JVM) |

Las imágenes Docker se construyen para `linux/amd64` y `linux/arm64`, cada
arquitectura en su runner nativo; la variante GPU de ML solo para `amd64`.

