# Configuración

Photonne se configura con variables en el fichero `.env`, junto a `docker-compose.yml`. El compose las traduce a la configuración de cada contenedor. Tras cambiar `.env`, aplica los cambios con:

```bash
docker compose up -d
```

`docker compose restart` **no** relee `.env`: hay que recrear los contenedores con `up -d`.

Muchas opciones se cambian además en caliente desde el panel de administración (Admin → Servidor y los ajustes de cada capacidad de ML). Las de esta página son las de arranque.

## Base de datos

| Variable | Descripción | Por defecto |
|---|---|---|
| `POSTGRES_PASSWORD` | Contraseña de PostgreSQL. **Cámbiala.** | `photonne_password` |
| `POSTGRES_DB` | Nombre de la base de datos | `photonne` |
| `POSTGRES_USER` | Usuario de PostgreSQL | `photonne_user` |
| `POSTGRES_TAG` | Versión de la imagen: `pg17`, o `pg18` en una instalación nueva. Pasar una base existente a 18 requiere volcarla y restaurarla: ver [PostgreSQL](../postgres-operations.md#pasar-a-postgresql-18) | `pg17` |
| `POSTGRES_PORT` | Puerto del host donde se publica Postgres, solo en `127.0.0.1` | `5432` |

Estos valores se leen al **crear** la base de datos. Cambiar `POSTGRES_USER` o `POSTGRES_PASSWORD` después no cambia los de una base ya creada: hay que cambiarlos también dentro de Postgres (`ALTER USER … PASSWORD …`).

## Rutas y permisos

| Variable | Descripción | Por defecto en el compose |
|---|---|---|
| `ASSETS_HOST_PATH` | Carpeta del host con las fotos y vídeos, montada en `/data/assets` | `./data/photos` |
| `THUMBNAILS_HOST_PATH` | Carpeta del host para miniaturas y copias de vídeo, montada en `/data/thumbnails` | `./data/thumbnails` |
| `CONFIG_HOST_PATH` | Carpeta del host para la configuración generada (la clave JWT), montada en `/data/config` | `./data/config` |
| `PUID` / `PGID` | uid/gid con el que corre el servidor y con el que se crean los ficheros | `1654` |
| `PHOTONNE_SKIP_CHOWN` | A `1`, el arranque no corrige la propiedad de las carpetas de datos | `0` |

Detalles, organización en disco y permisos en [Almacenamiento](storage.md).

## Servidor

| Variable | Descripción | Por defecto |
|---|---|---|
| `API_PORT` | Puerto del host de la API y la web. En macOS evita el 5000 y el 7000, que ocupa AirPlay | `1107` |
| `JWT_KEY` | Clave para firmar las sesiones (mín. 32 caracteres; `openssl rand -base64 48`). Vacía o de ejemplo: se genera y se guarda en `CONFIG_HOST_PATH/jwt.key` | *(generada)* |
| `HTTPS_REDIRECT` | Redirige HTTP a HTTPS. Solo si el TLS lo termina el propio contenedor; **detrás de un proxy, déjalo en `false`** | `false` |
| `TRUSTED_PROXIES` | Proxies inversos de los que se cree `X-Forwarded-For` y `X-Forwarded-Proto`: IP o rangos CIDR separados por comas. Vacío = cualquier dirección privada (otro contenedor, la red local, Tailscale). Ver [Proxy inverso](reverse-proxy.md) | *(redes privadas)* |

Si cambias o pierdes la clave JWT, todas las sesiones se cierran y hay que volver a entrar en cada dispositivo.

## Administrador inicial

| Variable | Descripción | Por defecto |
|---|---|---|
| `ADMIN_USERNAME` | Usuario | `admin` |
| `ADMIN_EMAIL` | Correo | `admin@photonne.local` |
| `ADMIN_PASSWORD` | Contraseña. Vacía o de ejemplo: se genera una y se escribe **una sola vez** en el log | *(generada)* |
| `ADMIN_FIRSTNAME` | Nombre | `Administrador` |
| `ADMIN_LASTNAME` | Apellido | `Sistema` |

Estas variables solo se aplican en el **primer arranque sobre una base de datos sin administradores**. Después se ignoran: renombrar el admin o cambiar su contraseña desde la web no crea duplicados, y editar `ADMIN_*` más tarde no tiene efecto.

El primer admin queda marcado como **admin principal**: no se puede borrar, desactivar ni quitarle el rol, así que siempre existe al menos un administrador.

El nombre de usuario solo admite `a-z A-Z 0-9 . _ -` (hasta 64 caracteres), porque es el nombre de su carpeta en disco. Con un `ADMIN_USERNAME` no válido, el arranque lo registra en el log y no crea el admin.

**Si pierdes la contraseña del admin:** otro administrador puede restablecerla desde Admin → Usuarios. Si no hay otro, el último recurso es borrar los administradores en la base de datos y reiniciar con `ADMIN_*` en `.env`, para que se vuelva a crear.

## Inicio de sesión con OpenID Connect

Para entrar con Authentik, Keycloak, Authelia, Google u otro proveedor OpenID Connect. Registra en el proveedor la URI de redirección `<OIDC_PUBLIC_URL>/api/auth/oidc/callback`.

| Variable | Descripción | Por defecto |
|---|---|---|
| `OIDC_ENABLED` | Activa el botón «Entrar con …» | `false` |
| `OIDC_AUTHORITY` | URL del emisor del proveedor (la que publica `/.well-known/openid-configuration`) | *(vacío)* |
| `OIDC_CLIENT_ID` / `OIDC_CLIENT_SECRET` | Credenciales del cliente registrado en el proveedor | *(vacío)* |
| `OIDC_DISPLAY_NAME` | Texto del botón: «Entrar con …» | `SSO` |
| `OIDC_AUTO_CREATE_USERS` | Crea la cuenta a quien el proveedor reconoce con correo verificado y no tiene una. Si es `false`, solo entran las cuentas que ya existen con ese correo | `false` |
| `OIDC_PUBLIC_URL` | Dirección pública del servidor (`https://fotos.example.com`). Necesaria si el proxy no envía `X-Forwarded-Proto` o no está en `TRUSTED_PROXIES` | *(de la petición)* |

## Vídeo

Photonne genera copias H.264 (hasta 1080p) de los vídeos que no se reproducen en todos los navegadores y móviles: HEVC del iPhone, 4K, AVI, MKV…

| Variable | Descripción | Por defecto |
|---|---|---|
| `VIDEO_PLAYBACK_COPIES` | Genera las copias, de una en una. `false` en un servidor sin potencia para transcodificar: se reproducen los originales | `true` |
| `VIDEO_ENCODER` | `software` (libx264, CPU) o `nvenc` (GPU NVIDIA; ver [GPU](gpu.md)). Si la GPU falla en un vídeo, ese vídeo se hace en la CPU | `software` |
| `VIDEO_THREADS` | Hilos de ffmpeg. `0` usa todos los núcleos del host aunque el contenedor tenga un límite de `cpus` menor; en un servidor compartido, ponlo a ese límite | `0` |
| `VIDEO_MIN_FREE_SPACE_GB` | Las copias se paran mientras a su disco le queden menos de estos GB libres, contando cada copia tan grande como su original. `0` = sin límite | `10` |
| `VIDEO_PLAYBACK_PATH` | Carpeta de las copias **dentro** del contenedor. Vacío = `/data/thumbnails/playback`. Ver [Almacenamiento](storage.md#copias-de-vídeo-en-otro-disco) | *(vacío)* |

## Aprendizaje automático (ML)

Cada capacidad se puede desactivar. Las variables `*_ENABLED` llegan a la vez a la API y al servicio de ML.

| Variable | Qué hace | Por defecto |
|---|---|---|
| `FACE_RECOGNITION_ENABLED` | Detección y reconocimiento de caras (InsightFace) | `true` |
| `OBJECT_DETECTION_ENABLED` | Detección de objetos (YOLOv8). Alias antiguo: `OBJECT_RECOGNITION_ENABLED` | `true` |
| `SCENE_CLASSIFICATION_ENABLED` | Clasificación de escenas (Places365). Alias antiguo: `SCENE_RECOGNITION_ENABLED` | `true` |
| `TEXT_RECOGNITION_ENABLED` | Reconocimiento de texto en las fotos (OCR) | `true` |
| `IMAGE_EMBEDDING_ENABLED` | Embeddings CLIP para la búsqueda en lenguaje natural | `true` |
| `ML_SERVICE_URL` | URL del servicio de ML vista desde la API | `http://photonne-ml:8000` |
| `ML_PORT` | Puerto del host donde se publica el servicio de ML, solo en `127.0.0.1` | `8000` |
| `ML_ONNX_PROVIDERS` | Proveedores de ONNX Runtime. Con la imagen por defecto, solo CPU; para GPU usa el [overlay de GPU](gpu.md) | `CPUExecutionProvider` |
| `FACE_ONNX_PROVIDERS`, `OBJECT_ONNX_PROVIDERS`, `SCENE_ONNX_PROVIDERS`, `TEXT_ONNX_PROVIDERS`, `EMBEDDING_ONNX_PROVIDERS` | Proveedores de cada tarea. Vacías = los globales. Ver [GPU](gpu.md#ajustes) | *(vacío)* |
| `CUDA_GPU_MEM_LIMIT_MB` | Límite de memoria de GPU por modelo, para tarjetas justas | *(vacío)* |

Ajustes finos de cada modelo (umbrales y tamaños; los valores por defecto son los recomendados):

| Variable | Descripción | Por defecto |
|---|---|---|
| `FACE_MODEL_NAME` | Modelo de InsightFace | `buffalo_l` |
| `FACE_DET_SIZE` | Tamaño de entrada del detector de caras | `640` |
| `FACE_MIN_SIZE` | Tamaño mínimo de cara, en píxeles | `40` |
| `FACE_MIN_DET_SCORE` | Puntuación mínima del detector (0–1) | `0.5` |
| `OBJECT_MODEL_PATH` | Modelo YOLO en ONNX | `/app/models/yolov8n.onnx` |
| `OBJECT_MIN_SCORE` | Puntuación mínima por clase (0–1) | `0.25` |
| `OBJECT_IOU` | Umbral IoU de Non-Max Suppression | `0.45` |
| `SCENE_MODEL_PATH` | Modelo de escenas en ONNX | `/app/models/scene_classifier.onnx` |
| `SCENE_TOP_K` | Escenas que se guardan por foto | `3` |
| `SCENE_MIN_SCORE` | Probabilidad mínima a partir de la segunda escena | `0.15` |
| `TEXT_MIN_SCORE` | Confianza mínima por línea de texto (0–1) | `0.5` |
| `TEXT_MAX_LINES` | Máximo de líneas reconocidas por imagen | `200` |
| `IMAGE_EMBEDDING_MODEL_VERSION` | Versión del modelo CLIP | `mclip-vit-b32-v1` |

Más detalle sobre el servicio de ML en su [README](../../src/Server.Ml/README.md).

## PgAdmin

Solo si lo levantas con `docker compose --profile pgadmin up -d`.

| Variable | Descripción | Por defecto |
|---|---|---|
| `PGADMIN_PORT` | Puerto, solo en `127.0.0.1` | `5050` |
| `PGADMIN_EMAIL` | Correo de acceso | `admin@example.com` |
| `PGADMIN_PASSWORD` | Contraseña de acceso | `admin` |
