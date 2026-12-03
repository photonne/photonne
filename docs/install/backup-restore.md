# Copias de seguridad

## Qué guardar

| Qué | Dónde está | Importancia |
|---|---|---|
| **Fotos y vídeos** | `ASSETS_HOST_PATH` | Imprescindible: son los originales. |
| **Base de datos** | Volumen de Docker `postgresql_data` | Imprescindible: álbumes, personas, etiquetas, usuarios, enlaces compartidos, ajustes. |
| **Configuración** | `CONFIG_HOST_PATH`, `.env` y `docker-compose.yml` | Recomendable: sin la clave JWT se cierran todas las sesiones. |
| Miniaturas y copias de vídeo | `THUMBNAILS_HOST_PATH` | Opcional: se regeneran, aunque tarda. |
| Bibliotecas externas | Donde las tengas | Son tus carpetas: haz copia por tu cuenta. |

Para los ficheros, usa tu herramienta habitual (rsync, restic, Borg, Hyper Backup de Synology…). **No copies a mano la carpeta del volumen de Postgres con la base de datos en marcha**: haz un volcado como se explica abajo.

## Base de datos

### Volcado con `pg_dump` (recomendado)

Copia completa y coherente, con Photonne en marcha:

```bash
docker exec photonne-db pg_dump -U photonne_user -d photonne -Fc > photonne-$(date +%F).dump
```

Si cambiaste `POSTGRES_USER` o `POSTGRES_DB`, ajústalos. Guarda el fichero junto al resto de la copia: así es como vuelves atrás si una actualización sale mal.

Para automatizarlo, programa ese comando en cron (o en el Programador de tareas de Synology) antes de la copia de los ficheros, y borra los volcados antiguos.

### Restaurar un volcado

En una instalación con el mismo `docker-compose.yml` y `.env`:

```bash
docker compose stop photonne-api photonne-ml
```

```bash
docker compose up -d postgresql
```

```bash
docker exec photonne-db dropdb -U photonne_user photonne
```

```bash
docker exec photonne-db createdb -U photonne_user photonne
```

```bash
docker exec -i photonne-db pg_restore -U photonne_user -d photonne --no-owner < photonne-2026-12-01.dump
```

```bash
docker compose up -d
```

`dropdb` borra la base de datos actual: asegúrate de que el volcado es el bueno. La restauración reconstruye los índices vectoriales, así que tarda unos minutos en bibliotecas grandes.

Las rutas de los ficheros están guardadas en la base de datos: restaura las fotos en el mismo `ASSETS_HOST_PATH` (o monta la carpeta restaurada en ese mismo sitio).

### Exportar desde el panel de administración

En **Admin → Copia de seguridad** puedes exportar la base de datos a un fichero JSON y restaurarla, sin terminal. Hay tres niveles:

| Nivel | Incluye |
|---|---|
| Solo configuración | Ajustes, usuarios, estructura de carpetas, bibliotecas externas y permisos. Para llevar la instalación a otra máquina sin la biblioteca. |
| Esencial | Lo anterior más álbumes, fotos y vídeos, EXIF, etiquetas y enlaces compartidos. Los datos de IA se recalculan después de restaurar. |
| Completa (con IA) | Todo, también caras, personas, embeddings, texto reconocido, objetos y escenas. El fichero es bastante mayor. |

Restaurar **sustituye todo** el contenido de la base de datos por el de la copia.

Es cómodo para mover la configuración o para una copia puntual, pero en bibliotecas grandes el JSON pesa mucho y no guarda las sesiones. Para copias periódicas y para recuperarte de un desastre, usa `pg_dump`.

## Restaurar en un servidor nuevo

1. Copia `docker-compose.yml`, `.env` y la carpeta de `CONFIG_HOST_PATH`.
2. Restaura las fotos en la ruta de `ASSETS_HOST_PATH` (y las miniaturas, si las tienes).
3. Arranca solo la base de datos y restaura el volcado, como arriba.
4. `docker compose up -d`.

Si no restauras las miniaturas, genéralas desde el panel de administración con la tarea «Generar miniaturas».
