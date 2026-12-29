# Photonne

Gestor de fotos y vídeos auto-hospedado. Indexa, organiza y visualiza tu biblioteca multimedia desde el móvil y el navegador, en tu propio servidor.

## Características

**Biblioteca**
- **Línea de tiempo** — Vista cronológica de toda la biblioteca
- **Álbumes** — Álbumes propios, compartidos con otros usuarios y compartibles mediante enlaces públicos
- **Carpetas** — Navegación por espacio propio y espacio compartido
- **Buscador** — Búsqueda por nombre, fecha, etiquetas, metadatos y lenguaje natural
- **Mapa** — Visualización geográfica por metadatos de ubicación
- **Personas** — Reconocimiento facial y agrupación de caras
- **Favoritos y etiquetas** — Tags automáticos por ML y tags manuales de usuario
- **Memorias** — Revive fotos y vídeos de este mismo día en años anteriores
- **Constelación** — Las personas de tus fotos como estrellas a lo largo del tiempo, por relación (familia, pareja, amistades…)
- **Vídeos resumen** — Monta bajo demanda un vídeo de 1 a 10 minutos con lo mejor de un año o de un álbum y lo guarda en tu biblioteca

**Gestión**
- **Copia de seguridad del móvil** — Subida automática desde Android e iOS, por dispositivo
- **Compartir** — Con otros usuarios o mediante enlaces públicos
- **Archivo y papelera** — Oculta sin borrar; borrado con restauración
- **Duplicados y archivos pesados** — Encuentra lo que sobra en la biblioteca

**Administración**
- **Usuarios y permisos**, con inicio de sesión mediante un proveedor OpenID Connect (Authentik, Keycloak, Authelia…)
- **Bibliotecas externas** — Indexa carpetas que ya tienes sin moverlas
- **Copia de seguridad de la base de datos** — Exportación y restauración desde el panel
- **Aceleración por GPU** (NVIDIA) para el ML y las copias de vídeo

**Clientes**
- **Apps nativas** para Android e iOS
- **Web** instalable como PWA, pensada para escritorio (selección, arrastrar y soltar, atajos) y con la administración del servidor

## Instalación con Docker Compose

Necesitas Docker con el plugin Compose. Las imágenes son multi-arquitectura (`amd64` y `arm64`): sirven en un NAS, un servidor x86, una Raspberry Pi 4/5 o un Mac.

```bash
mkdir photonne && cd photonne
```

```bash
curl -fsSLO https://raw.githubusercontent.com/tonnelab/photonne/main/docker-compose.yml
```

```bash
curl -fsSL -o .env https://raw.githubusercontent.com/tonnelab/photonne/main/.env.example
```

Edita `.env`: pon una contraseña en `POSTGRES_PASSWORD` y, en `ASSETS_HOST_PATH`, `THUMBNAILS_HOST_PATH` y `CONFIG_HOST_PATH`, rutas **absolutas** del host donde guardar fotos, miniaturas y configuración. Después:

```bash
docker compose up -d
```

```bash
docker compose logs photonne-api | grep "Contraseña generada"
```

Si no fijaste `ADMIN_PASSWORD`, el segundo comando muestra la contraseña que el primer arranque genera para el usuario `admin`. Solo sale una vez. Abre `http://<ip-del-servidor>:1107`, entra con ella y cámbiala en Ajustes → Seguridad.

La primera vez tarda unos minutos: la imagen de ML trae los modelos dentro y la base de datos aplica sus migraciones.

Para el resto (todas las variables, GPU, proxy inverso con HTTPS, actualizaciones y copias de seguridad), ve a la **[documentación](https://docs.photonne.app)**.

## Apps

- **Web**: la sirve el propio servidor en `http://<servidor>:1107`.
- **Android e iOS**: indica la dirección del servidor al iniciar sesión.

## Documentación

| | |
|---|---|
| [Instalación y operación](https://docs.photonne.app) | Docker Compose, configuración, almacenamiento, GPU, proxy inverso, actualizaciones, copias de seguridad, PostgreSQL. Se escribe en [`docs/install/`](docs/install/README.md) |
| [Desarrollo](docs/development/README.md) | Arquitectura, entorno local, API, versionado y CI/CD |
| [Índice de `docs/`](docs/README.md) | Todo lo anterior, más decisiones de arquitectura (ADR), roadmaps y guía de diseño |

## Licencia

GNU Affero General Public License v3.0 — ver [LICENSE](LICENSE) para más detalles.

### Nombre y logotipo

La AGPL cubre el código, no el nombre ni el logotipo de Photonne. Si publicas una versión modificada, ponle otro
nombre y otro logotipo. Puedes decir que está basada en Photonne.

### Aportaciones

Son bienvenidas. Antes de enviar código, lee [CONTRIBUTING.md](CONTRIBUTING.md).

### Datos de terceros

La imagen del servidor incluye el dataset **cities500** de [GeoNames](https://www.geonames.org/),
usado para resolver nombres de lugar sin conexión a partir de las coordenadas GPS de las fotos.

> Datos de lugares © GeoNames, bajo licencia [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

La atribución es una condición de la licencia, no una cortesía: redistribuir el dataset dentro
de la imagen solo está permitido si se acredita. El servidor la expone además en
`GET /api/attributions` (público) y la app la muestra en la pestaña Más.

--

Created by: Marc Caralps Fontrubí
