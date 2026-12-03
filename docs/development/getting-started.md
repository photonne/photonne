# Entorno local

## Requisitos

- [.NET 10 SDK](https://dotnet.microsoft.com/download) (la versión exacta está en `global.json`)
- [Node.js 22](https://nodejs.org/), para el cliente web
- [Docker](https://www.docker.com/) con Compose, para PostgreSQL, el servicio de ML y los tests del servidor
- FFmpeg: si no está en el `PATH`, el servidor descarga uno al arrancar. Los tests de vídeo sí necesitan `ffmpeg` y `ffprobe` instalados.
- Para las apps nativas: JDK y Android SDK, y Xcode en macOS para iOS. Ver [`src/Client.Native/README.md`](../../src/Client.Native/README.md).

Clona el repositorio y crea tu `.env`:

```bash
git clone https://github.com/photonne/photonne.git && cd photonne
```

```bash
cp .env.example .env
```

## Opción A: todo con Docker, compilando desde el código

```bash
docker compose up -d --build
```

En un clon, Compose aplica solo `docker-compose.override.yml`, que compila la imagen de la API desde `src/Server.Api/Dockerfile` y la de ML desde `src/Server.Ml`, con `ASPNETCORE_ENVIRONMENT=Development`. La API y la web quedan en `http://localhost:1107` (el `API_PORT` de `.env`). PostgreSQL y el ML quedan en `127.0.0.1:5432` y `127.0.0.1:8000`.

La build de ML se adapta a la arquitectura (`ARG TARGETARCH`): en `amd64` usa los wheels `+cpu` de PyTorch, y en `arm64` los nativos de PyPI, también solo CPU.

Es la opción más parecida a producción, pero cada cambio obliga a reconstruir la imagen. Para trabajar en el servidor o en la web, usa la B.

## Opción B: la API con `dotnet run`

Levanta con Docker solo la base de datos y el ML:

```bash
docker compose up -d postgresql photonne-ml
```

Copia la configuración de desarrollo (está en `.gitignore`, así que es solo tuya) y ajusta las rutas, la contraseña de Postgres y lo que necesites:

```bash
cp src/Server.Api/appsettings.Development.json.example src/Server.Api/appsettings.Development.json
```

Arranca la API:

```bash
cd src/Server.Api && dotnet run
```

Queda en `http://localhost:5030` (perfil `http` de `Properties/launchSettings.json`; el perfil `https` añade `https://localhost:7255`). La documentación interactiva de la API está en `http://localhost:5030/scalar`, solo en `Development`.

La API aplica las migraciones pendientes al arrancar. Para crear una nueva tras cambiar el modelo, con la herramienta `dotnet-ef` (`dotnet tool install --global dotnet-ef`):

```bash
dotnet ef migrations add <Nombre> --project src/Server.Api
```

### El cliente web

Con la API en marcha:

```bash
cd src/Client.SPA && npm install && npm run dev
```

Abre `http://localhost:5173`. Vite hace de proxy de `/api` hacia `http://localhost:5030`, así que el navegador ve un único origen, como en producción. Para otra API: `PHOTONNE_API_URL=http://192.168.1.10:1107 npm run dev`.

Lint, tipos, tests y el resto de comandos están en [`src/Client.SPA/README.md`](../../src/Client.SPA/README.md).

### Las apps nativas

Apúntalas a `http://<ip-de-tu-equipo>:5030` (o al `1107` con la opción A). Configuración y builds en [`src/Client.Native/README.md`](../../src/Client.Native/README.md).

## Tests

### Servidor

```bash
dotnet test tests/Server.Api.Tests
```

Son tests de integración: cada ejecución levanta un PostgreSQL con pgvector mediante Testcontainers, así que necesitan Docker en marcha. `PHOTONNE_TEST_POSTGRES_IMAGE` cambia la imagen (por ejemplo, `pgvector/pgvector:pg18`). Los de vídeo necesitan `ffmpeg` y `ffprobe` en el `PATH`.

Dos tests guardan el contrato de la API: `OpenApiContractTests` falla si `src/Server.Api/openapi/v1.json` no coincide con lo que genera el código, y `EndpointAuthorizationTests`, si algún endpoint no declara su autorización. Ver [API](api.md).

### Servicio de ML

```bash
cd src/Server.Ml && python -m pytest tests
```

### Web y apps

Ver los README de [`src/Client.SPA`](../../src/Client.SPA/README.md) y [`src/Client.Native`](../../src/Client.Native/README.md).
