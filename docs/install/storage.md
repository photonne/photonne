# Almacenamiento

## Las tres carpetas del host

| Variable en `.env` | Dentro del contenedor | Qué guarda | Si se pierde… |
|---|---|---|---|
| `ASSETS_HOST_PATH` | `/data/assets` | Tus fotos y vídeos: subidas, copias del móvil y papelera | Se pierden los originales. **Haz copia.** |
| `THUMBNAILS_HOST_PATH` | `/data/thumbnails` | Miniaturas y copias de vídeo para reproducir | Se regeneran (tarda) |
| `CONFIG_HOST_PATH` | `/data/config` | Configuración que genera el servidor: la clave JWT si no defines `JWT_KEY` | Se cierran las sesiones; se genera otra |

La base de datos no va en ninguna de ellas: vive en el volumen de Docker `postgresql_data`. Ver [Copias de seguridad](backup-restore.md).

Usa siempre **rutas absolutas**: Compose no expande `~` ni `${HOME}` en `.env`. Si las carpetas no existen, Docker las crea al arrancar.

| SO | Ejemplo |
|---|---|
| Linux | `/home/<usuario>/photonne/data/assets` |
| macOS | `/Users/<usuario>/photonne/data/assets` |
| Windows | `C:/Users/<usuario>/photonne/data/assets` |
| Synology | `/volume1/photonne/assets` |

En macOS, Docker Desktop comparte `/Users` por defecto; en Windows con WSL2, `C:/Users`. Para otras rutas, autorízalas en Docker Desktop (Settings → Resources → File Sharing).

Las miniaturas se leen constantemente al navegar: si puedes, pon `THUMBNAILS_HOST_PATH` en un SSD aunque las fotos estén en discos mecánicos.

## Cómo se organiza el disco

Cada usuario tiene su carpeta, con el **nombre de usuario** (no un identificador), para que se sepa de un vistazo de quién es cada una:

```
<ASSETS_HOST_PATH>/
├── shared/                          ← espacio compartido, una carpeta por espacio
│   └── Vacaciones/
└── users/
    ├── ana/
    │   ├── Uploads/                 ← subidas desde la web o la app
    │   ├── MobileBackup/            ← copia de seguridad automática del móvil
    │   │   ├── Pixel_8_Pro/         ← una subcarpeta por dispositivo
    │   │   └── iPhone_de_Ana/
    │   └── _trash/
    └── bruno/
        └── Uploads/
```

- `Uploads/` recibe lo que el usuario sube a mano: arrastrar a la web, el botón de subir de la app o compartir desde otra app.
- `MobileBackup/<dispositivo>/` recibe la copia automática del móvil, con una carpeta por dispositivo para no mezclarlos. El servidor limpia el nombre del dispositivo antes de usarlo como carpeta.
- `_trash/` guarda lo borrado hasta que se vacía la papelera.
- `shared/` es el espacio compartido de la casa, que suelen llenar los administradores. No cuenta en la cuota de nadie.

Los nombres de usuario solo admiten `a-z A-Z 0-9 . _ -` (hasta 64 caracteres), para ser válidos en cualquier sistema de archivos. Cambiar el nombre de un usuario renombra su carpeta y actualiza todas las referencias de la base de datos de una vez; la web enseña antes qué se va a mover y pide confirmación.

No muevas ni renombres a mano lo que hay dentro de `users/` y `shared/` con Photonne en marcha: la base de datos guarda las rutas.

## Permisos

El contenedor de la API arranca como root, corrige la propiedad de `/data/assets`, `/data/thumbnails` y `/data/config` (solo de lo que tiene otro dueño) y después ejecuta el servidor como un usuario sin privilegios.

| Variable | Por defecto | Para qué |
|---|---|---|
| `PUID` / `PGID` | `1654` | uid/gid con el que corre el servidor y con el que quedan los ficheros. En un NAS, pon los de tu usuario si otras aplicaciones comparten las carpetas. |
| `PHOTONNE_SKIP_CHOWN` | `0` | A `1`, no se toca la propiedad al arrancar. Útil en bibliotecas enormes donde prefieres gestionar tú los permisos. |

Con `PHOTONNE_SKIP_CHOWN=1`, si las subidas fallan con `Access to the path '/data/assets/…' is denied`, corrige la propiedad en el host:

```bash
sudo chown -R 1654:1654 /ruta/de/assets /ruta/de/thumbnails /ruta/de/config
```

(o tu `PUID:PGID`).

## Bibliotecas externas

Una biblioteca externa indexa una carpeta que ya tienes, sin moverla ni copiarla a `users/`. Por ejemplo, un archivo antiguo de fotos en otro disco.

1. Monta la carpeta en **los dos** contenedores, `photonne-api` y `photonne-ml`, **en la misma ruta**. El servicio de ML recibe la ruta del fichero y lo lee él mismo cuando no hay miniatura grande. En `docker-compose.yml`:

   ```yaml
   services:
     photonne-api:
       volumes:
         # …las que ya hay…
         - /mnt/archivo/fotos:/external/archivo
     photonne-ml:
       volumes:
         # …las que ya hay…
         - /mnt/archivo/fotos:/external/archivo:ro
   ```

2. Aplica el cambio con `docker compose up -d`.
3. En Admin → Bibliotecas externas, crea una con la ruta **del contenedor** (`/external/archivo`), elige si incluye subcarpetas y, si quieres, una programación para volver a escanearla.
4. Da permiso a los usuarios que deban verla.

## Copias de vídeo en otro disco

Las copias de vídeo para reproducir (ver [Configuración](configuration.md#vídeo)) van por defecto a `/data/thumbnails/playback` y pueden ocupar bastante. Para llevarlas a otro disco:

```yaml
services:
  photonne-api:
    volumes:
      # …las que ya hay…
      - /mnt/hdd/playback:/data/playback
```

y en `.env`:

```env
VIDEO_PLAYBACK_PATH=/data/playback
```

Si mueves también las copias que ya había a la carpeta nueva, se conservan; si no, se vuelven a generar. La carpeta antigua no se vacía sola: bórrala a mano.

`VIDEO_MIN_FREE_SPACE_GB` (10 por defecto) para las copias mientras a su disco le quede menos espacio libre que ese.
