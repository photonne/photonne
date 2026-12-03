# Actualizar

## Actualizar a la última versión

```bash
docker compose pull
```

```bash
docker compose up -d
```

Si usas el [overlay de GPU](gpu.md), incluye los dos `-f` (o define `COMPOSE_FILE` en `.env`).

Al arrancar, la API aplica sola las migraciones de la base de datos. Algunas construyen índices sobre tablas enteras y tardan varios minutos en bibliotecas grandes: mientras, la web no responde. Sigue el progreso con `docker compose logs -f photonne-api` hasta ver `Database migrations applied successfully.`

Si una migración falla, la API no arranca y se reinicia en bucle; el motivo está en su log. Ver [PostgreSQL → Migraciones al arrancar](../postgres-operations.md#migraciones-al-arrancar).

**Antes de actualizar, haz una [copia de la base de datos](backup-restore.md#base-de-datos).** Las migraciones no se deshacen solas: volver a una versión anterior del servidor con la base ya migrada no está soportado, así que la copia es tu forma de volver atrás.

Para liberar el espacio de las imágenes antiguas:

```bash
docker image prune
```

## Qué cambia en cada versión

Photonne publica dos imágenes con versiones independientes:

| Imagen | Etiquetas de release | Notas |
|---|---|---|
| `ghcr.io/photonne/photonne` (API y web) | `server-vX.Y.Z` | [Releases del servidor](https://github.com/photonne/photonne/releases?q=server-v&expanded=true) |
| `ghcr.io/photonne/photonne-ml` | `ml-vX.Y.Z` | [Releases de ML](https://github.com/photonne/photonne/releases?q=ml-v&expanded=true) |

El panel de administración avisa cuando hay una versión nueva del servidor.

Las apps de Android e iOS se actualizan desde las tiendas por su cuenta. El servidor y las apps se mantienen compatibles durante un tiempo en ambas direcciones; si una app es demasiado antigua para el servidor (o al revés), lo dice al iniciar sesión.

## Etiquetas de imagen

| Etiqueta | Qué es |
|---|---|
| `:latest` | La última release publicada. Es la del compose por defecto. |
| `:X.Y.Z` | Una versión concreta. Nunca cambia. |
| `:X.Y` | La última corrección de esa versión menor. |
| `:edge` | Lo último de la rama `main`, sin publicar. Para probar, no para tu biblioteca. |
| `-gpu` | Variante de ML con CUDA: `:latest-gpu`, `:X.Y.Z-gpu`, `:edge-gpu`. |

### Fijar una versión

Para actualizar solo cuando tú decidas, cambia `:latest` por una versión en tu `docker-compose.yml`:

```yaml
services:
  photonne-api:
    image: ghcr.io/photonne/photonne:2.20.0
  photonne-ml:
    image: ghcr.io/photonne/photonne-ml:1.201.4
```

y para actualizar, sube los números y haz `docker compose pull && docker compose up -d`.

## Mantener al día `docker-compose.yml`

De vez en cuando, una versión nueva añade variables o ajustes al compose (por ejemplo, una opción nueva de vídeo). Las imágenes funcionan con un compose antiguo, pero para usar lo nuevo conviene comparar el tuyo con el del repositorio:

```bash
curl -fsSL https://raw.githubusercontent.com/photonne/photonne/main/docker-compose.yml | diff docker-compose.yml -
```

Haz lo mismo con `.env.example` para ver variables nuevas. Las notas de cada release indican cuándo hay que cambiar algo.

## Cambiar de versión de PostgreSQL

Pasar de PostgreSQL 17 a 18 no es una actualización normal: hay que volcar y restaurar. Ver [PostgreSQL → Pasar a PostgreSQL 18](../postgres-operations.md#pasar-a-postgresql-18).
