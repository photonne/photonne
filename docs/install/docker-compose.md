# Instalación con Docker Compose

## Requisitos

- **Docker** con el plugin **Compose** (`docker compose version`). En Synology, Container Manager; en Windows y macOS, Docker Desktop.
- **RAM:** Postgres reserva 1 GB de caché al arrancar; en un host con 4 GB o menos, bájalo (ver [PostgreSQL](../postgres-operations.md#el-contenedor-de-postgres)). El servicio de ML carga sus modelos en memoria.
- **Disco:** el de tus fotos, más miniaturas y copias de vídeo (ver [Almacenamiento](storage.md)), y unos GB para las imágenes: la de ML trae los modelos dentro.
- **GPU:** opcional. Ver [GPU](gpu.md).

### Plataformas

Las imágenes se publican como *manifest list* multi-arquitectura: `docker compose pull` descarga la variante de tu hardware sin que tengas que indicarla.

| Sistema operativo | Arquitectura | Estado | Notas |
|---|---|---|---|
| Linux | amd64 (x86_64) | ✅ Nativo | NAS Intel/AMD, servidores x86 |
| Linux | arm64 (aarch64) | ✅ Nativo | Raspberry Pi 4/5, Synology DSM 7+ ARM, AWS Graviton |
| macOS | amd64 / arm64 | ✅ Nativo vía Docker Desktop | |
| Windows + WSL2 | amd64 | ✅ Nativo | |
| Windows | arm64 | ⚠️ Compatible, menos probado | |

La imagen de ML con GPU (`-gpu`) solo existe para `amd64`.

## Instalación

### 1. Descarga los dos ficheros

No hace falta clonar el repositorio: basta con `docker-compose.yml` y `.env`.

```bash
mkdir photonne && cd photonne
```

```bash
curl -fsSLO https://raw.githubusercontent.com/photonne/photonne/main/docker-compose.yml
```

```bash
curl -fsSL -o .env https://raw.githubusercontent.com/photonne/photonne/main/.env.example
```

> **Si clonas el repositorio**, la carpeta trae también `docker-compose.override.yml`, que Compose aplica solo y que **compila las imágenes desde el código** en lugar de descargar las publicadas. Para usar las imágenes publicadas desde un clon, indica el fichero de forma explícita: `docker compose -f docker-compose.yml up -d`.

### 2. Rellena `.env`

Lo imprescindible:

| Variable | Qué poner |
|---|---|
| `POSTGRES_PASSWORD` | Una contraseña larga y aleatoria (`openssl rand -base64 24`). Si la dejas vacía, se usa `photonne_password`. |
| `ASSETS_HOST_PATH` | Ruta **absoluta** de la carpeta donde vivirán tus fotos. |
| `THUMBNAILS_HOST_PATH` | Ruta **absoluta** para miniaturas y copias de vídeo. Mejor en un disco rápido. |
| `CONFIG_HOST_PATH` | Ruta **absoluta** para la configuración que genera el servidor (la clave JWT). |

Compose no expande `~` ni `${HOME}` dentro de `.env`: usa siempre rutas completas (`/home/ana/photonne/data/assets`, `C:/Users/Ana/photonne/data/assets`). Más detalles en [Almacenamiento](storage.md).

Lo opcional que suele interesar:

- `ADMIN_PASSWORD`: si la dejas vacía, se genera una (ver el paso 4).
- `JWT_KEY`: si la dejas vacía, el servidor genera una y la guarda en `CONFIG_HOST_PATH/jwt.key`.
- `API_PORT`: el puerto del host, `1107` por defecto.

El resto de variables está en [Configuración](configuration.md).

### 3. Arranca

```bash
docker compose up -d
```

La primera vez, Docker descarga las imágenes y la API aplica las migraciones de la base de datos antes de aceptar peticiones. Sigue el progreso con:

```bash
docker compose logs -f photonne-api
```

Un arranque sano incluye la línea `Database migrations applied successfully.`

### 4. Entra

Si no fijaste `ADMIN_PASSWORD`, la contraseña generada para el admin sale una sola vez en el log:

```bash
docker compose logs photonne-api | grep "Contraseña generada"
```

Abre `http://<ip-del-servidor>:1107` y entra con el usuario `admin` (o el que pusiste en `ADMIN_USERNAME`) y esa contraseña. Cámbiala en **Ajustes → Seguridad**.

Desde el panel de administración puedes crear más usuarios, añadir [bibliotecas externas](storage.md#bibliotecas-externas) y lanzar la primera indexación.

## Qué se levanta

| Servicio | Contenedor | Imagen | Puerto en el host | Para qué |
|---|---|---|---|---|
| `photonne-api` | `photonne-api` | `ghcr.io/photonne/photonne` | `API_PORT` (1107) → 8080 | La API y la web |
| `photonne-ml` | `photonne-ml` | `ghcr.io/photonne/photonne-ml` | `127.0.0.1:ML_PORT` (8000) | Caras, objetos, escenas, texto (OCR) y búsqueda semántica |
| `postgresql` | `photonne-db` | `pgvector/pgvector:pg17` | `127.0.0.1:POSTGRES_PORT` (5432) | Base de datos |
| `pgadmin` | `photonne-pgadmin` | `dpage/pgadmin4` | `127.0.0.1:PGADMIN_PORT` (5050) | Solo bajo demanda, para depurar |

Solo la API se publica hacia fuera. El servicio de ML y la base de datos escuchan solo en `127.0.0.1` del host, para `psql` o pruebas en el propio servidor; la API les habla por la red interna de Docker (ver [Proxy inverso → Puertos expuestos](reverse-proxy.md#puertos-expuestos)).

PgAdmin no arranca con `docker compose up`. Se activa con:

```bash
docker compose --profile pgadmin up -d
```

Escucha solo en `127.0.0.1` porque entra en la base de datos sin pedir contraseña maestra.

Los logs de cada contenedor rotan solos (driver `local`, 5 ficheros de 20 MB).

## Comandos útiles

```bash
docker compose ps
```

```bash
docker compose logs -f photonne-api photonne-ml
```

```bash
docker compose restart photonne-api
```

```bash
docker compose down
```

`docker compose down` para y borra los contenedores, pero **no** los volúmenes ni tus carpetas: la base de datos sigue en el volumen `postgresql_data`. No uses `docker compose down -v` salvo que quieras borrar la base de datos.

## Siguientes pasos

- [Poner Photonne detrás de un proxy con HTTPS](reverse-proxy.md), necesario para usar la app fuera de casa.
- [Programar copias de seguridad](backup-restore.md).
- [Activar la GPU](gpu.md), si tienes una NVIDIA.
