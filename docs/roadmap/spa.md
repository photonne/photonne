# Roadmap — Photonne.Client.SPA

Plan de construcción del nuevo cliente web decidido en [ADR-004](../adr/ADR-004-client-spa-sveltekit.md): SvelteKit en modo SPA, que sustituye a `Photonne.Client.Web` (Blazor). El alcance es el del cliente nativo sin el backup del dispositivo, más el workspace de gestión y la administración de Client.Web, adaptado a escritorio: selección cómoda, arrastrar y soltar, atajos de teclado y lotes.

Cada fase termina en un commit (o varios) que deja la rama compilando, con lint, comprobación de tipos y tests en verde.

## Fases

- [x] **1. Base.** Proyecto, i18n (es/en), cliente generado del contrato, sesión (login, refresh en cookie, logout, cookie de media), shell con navegación, tokens de diseño claro/oscuro, CI.
- [x] **2. Timeline.** Rejilla justificada sobre el modelo de buckets, virtualizada; scrubber por meses; miniaturas versionadas; selección con teclado y ratón (Shift, Ctrl/Cmd, arrastre).
- [x] **3. Visor.** Overlay con URL propia, anterior/siguiente, zoom, vídeo y Live Photo, panel de información editable, descarga, atajos.
- [x] **4. Acciones en lote.** Favorito, archivar, papelera con deshacer, añadir a álbum, mover a carpeta, descargar zip, compartir; arrastrar a álbumes y carpetas.
- [x] **5. Álbumes y carpetas.** CRUD, álbumes inteligentes con editor de reglas, compartición y permisos; árbol de carpetas, permisos y movimientos.
- [x] **6. Colecciones y descubrimiento.** Favoritos, archivados, papelera, recuerdos, explorar (etiquetas, objetos, escenas), personas, mapa.
- [x] **7. Búsqueda y gestión.** Búsqueda con filtros y semántica, organizar (bandeja y reglas), duplicados, utilidades.
- [x] **8. Subida, notificaciones, ajustes y enlaces públicos.** Subida por arrastre, notificaciones, perfil, seguridad, apariencia e idioma, página pública de enlaces compartidos.
- [x] **9. Administración.** Usuarios, bibliotecas externas, estadísticas, tareas y colas, mantenimiento, copia de seguridad, ajustes del servidor y de ML, sistema.
- [x] **10. Sustitución.** El SPA se sirve desde el contenedor del servidor en `/`, PWA, se retira Client.Web y se actualiza la documentación.

## Huecos de la API detectados al construir el SPA

El SPA los rodea en el cliente; resolverlos en la API simplificaría el cliente o mejoraría el resultado.

- **Visor**
  - ~~`FaceDto` no trae el nombre de la persona (una petición por persona).~~ *Resuelto: trae `personName` y `suggestedPersonName`, y el visor ya no pide cada persona.*
  - ~~No hay endpoint de "fotos con las mismas personas".~~ *Descartado: el visor ya lo resuelve con una sola petición (`search/people/{id}/assets` de la primera persona de la foto) con las caras que ya tiene cargadas, la misma regla que la app nativa. Mirar la intersección de todas las personas sería un cambio de producto.*
  - ~~El detalle no indica el origen de la fecha (`capturedAtSource`) ni si se puede escribir la fecha en el archivo.~~ *Resuelto: el detalle trae `capturedAtSource` y `canWriteDateToFile`, y el editor de fecha los usa.*
  - Las fechas de captura llegan sin zona. *Evaluado, sin hacer: son la hora de reloj de la cámara (el EXIF casi nunca trae zona) y los dos clientes ya las leen como UTC (`asUtc` en el SPA, `FlexibleInstantSerializer` en la app). Mandarlas con `Z` sería un conversor JSON global que cambia el formato de todas las fechas de la API a la vez; antes hay que revisar cada sitio de la app que lee fechas con `Instant.parse` sin alternativa y probarla en dispositivo. Lo que sí aportaría es un campo nuevo con el desfase del EXIF (`OffsetTimeOriginal`) cuando lo hay.*
  - ~~`PersonAssetDto` no trae versión de miniatura.~~ *Resuelto: trae `thumbnailsGeneratedAt` (también en `same-day`), y las tiras del visor lo ponen en la URL de la miniatura.*
  - ~~Guardar un fotograma de Live Photo solo devuelve el id.~~ *Descartado: el SPA y la app solo necesitan el id (para «Abrir»), y recién guardado el asset aún no tiene miniatura ni EXIF que devolver.*
  - ~~Los endpoints de caras no tienen `operationId`.~~ *Resuelto (PR #206): las 8 rutas de caras tienen nombre (`listAssetFaces`, `assignFace`, `rejectFace`…) y el SPA los usa.*
- ~~**Análisis**: `enrichment/retry-all` solo reintenta los fallidos de una foto; no hay "reintentar todos mis fallidos".~~ *Resuelto: `POST /api/assets/enrichment/retry-failed` reintenta de una vez todo lo que la página de análisis cuenta como fallido.*
- ~~**Lotes**: no hay borrado o salida en lote de álbumes, ni borrado o movimiento en lote de carpetas (el cliente los hace uno a uno).~~ *Resuelto (PR #208): `POST /api/albums/batch/{delete,leave}`, `POST /api/folders/batch/{delete,move}` (una carpeta dentro de otra del lote va con ella) y `POST /api/people/{id}/assets/unlink` para quitar varias fotos de una persona.*
- **Compartir**
  - ~~Crear álbum y enlace son tres peticiones, sin atomicidad.~~ *Resuelto (PR #209): `POST /api/share/assets` crea el álbum, sus fotos y el enlace en una sola transacción.*
  - ~~`GET /api/share/sent` omite los enlaces caducados o agotados, así que no se pueden limpiar.~~ *Resuelto: `?includeInactive=true` los incluye, cada enlace trae `isExpired` y `viewLimitReached`, y `DELETE /api/share/sent/inactive` los borra de una vez.*
  - ~~El parámetro `format` de descarga es un string libre.~~ *Resuelto (PR #207): el contrato lo declara como enum (`original`, `jpeg`); el servidor sigue aceptando `jpg`.*
- **Línea de tiempo**
  - ~~Los buckets son mensuales, sin recuentos por día.~~ *Resuelto (PR #210): `?includeDays=true` añade los días de cada mes con su recuento, y el SPA estima con ellos los meses sin cargar cuando agrupa por días.*
  - ~~`timeline/years` muestrea un máximo de 100 fotos repartidas por el año.~~ *Resuelto: el máximo pasa a 240, lo que llenan tres filas de las miniaturas más pequeñas en 4K, y la muestra trae exactamente las fotos pedidas.*
- **Papelera**
  - ~~La lista no trae `deletedAt`.~~ *Resuelto: la papelera personal ya lo traía; la compartida trae ahora también la fecha de captura, la forma y la versión de la miniatura (PR #207).*
  - ~~`download-zip` ignora los elementos en la papelera.~~ *Resuelto (PR #207): incluye los de la papelera propia con su nombre de antes; uno de fuera de la carpeta del usuario (la papelera compartida) se rechaza en vez de quedarse fuera sin avisar. Descargar desde la papelera compartida sigue pendiente: necesita sus propias reglas de acceso.*
- ~~**Personas**: el endpoint de fotos de una persona no devuelve `TimelineResponse`.~~ *Descartado: el buscador con `personId` ya devuelve `TimelineResponse` paginado, que es lo que usa la página de la persona; otro endpoint lo duplicaría.*
- ~~**Mapa**: `MapPointResponse` no trae tipo ni proporción.~~ *Resuelto: trae `isVideo` y `aspectRatio`, y también `isFavorite` e `isLivePhoto`; la rejilla de un grupo del mapa pinta las tres insignias. La mitad en vídeo de una Live Photo ya no sale como un punto aparte.*
