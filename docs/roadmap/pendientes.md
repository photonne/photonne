# Roadmap — lo que queda

Inventario de lo pendiente al cerrar las ideas mayores de la app nativa
(2026-11-30). Reúne lo que estaba repartido entre [ux-native.md](ux-native.md),
[spa.md](spa.md), [api-web.md](api-web.md) y [store-release.md](../development/store-release.md), agrupado por lo
que hace falta para retomarlo. El detalle de cada punto sigue en su roadmap
de origen.

## Verificación en dispositivo (lo primero)

Nada de lo nativo de las últimas tandas está probado en un teléfono: la CI
compila y pasa los tests de Android e iOS, y eso es todo lo que garantiza.
Lo que más merece la pena repasar:

- [ ] **Subida reanudable**: subir un vídeo grande, cortar la wifi a mitad y
  comprobar que continúa donde se quedó.
- [ ] **Píldora de operaciones**: lanzar un ZIP mientras corre la copia de
  seguridad, desplegar «+N» y cancelar cada una.
- [ ] **Criba en el visor**: archivar y borrar varias seguidas, borrar la
  última de una lista y probar los atajos con teclado (← →, Espacio, F, A,
  Supr).
- [ ] **Hoja «Compartir»**: escanear el QR de un enlace con otro móvil y
  crear un enlace para ver que se abre la hoja del sistema.
- [ ] **Carpetas**: portadas en lista y rejilla, orden de las fotos y
  scrubber en una carpeta grande con subcarpetas.
- [ ] **Línea de tiempo por días**: bajar rápido a meses antiguos y ver que
  no salta al cargar.
- [ ] **Gestos y permisos**: inercia del mapa, zoom y atrás por capas del
  visor, permisos de fotos y notificaciones en Android.

## Funciones que necesitan un cambio en el servidor

- [x] ~~**Ver las fotos que ha subido cada invitado** de una solicitud de
  fotos.~~ *Hecho (servidor 2.20, app 2.10): cada foto guarda el enlace por
  el que llegó (`Asset.UploadedViaShareLinkId`) y
  `GET /api/share/sent/{token}/uploads` las lista; «Ver las fotos» en la hoja
  Compartir del álbum, en la web y en la app. Las subidas anteriores no
  tienen la marca y solo cuentan como «no se pueden mostrar».*
- [x] ~~**Insignias de Live Photo y favorito en el mapa.**~~ *Hecho (servidor
  2.19, app 2.9): `MapPointResponse` trae `isFavorite` e `isLivePhoto`.*
- [x] ~~**Elegir a mano la portada de una carpeta.**~~ *Hecho (servidor 2.20,
  app 2.10): `PUT/DELETE /api/folders/{id}/cover`; «Usar como portada» con
  una foto seleccionada y «Volver a la portada automática» en el menú de la
  carpeta, en la web y en la app.*

## Trabajo de plataforma (androidMain / iosMain)

Lo más arriesgado de hacer sin un dispositivo delante: no se puede comprobar
más allá de que compila.

- [ ] **Vídeo**: silencio y estado de error del reproductor en los tres
  `VideoPlayback` (punto 27 de [ux-native.md](ux-native.md)).
- [ ] **Copia de seguridad**: «esperando Wi-Fi y carga» sale de las
  preferencias, no del estado real del teléfono (punto 35).
- [ ] **Teselas del mapa @2x**: obliga a reescalar la matemática mundo↔píxel
  que el mapa comparte con su ViewModel (punto 31).

## Deuda técnica pequeña (opcional)

- [x] ~~**Accesibilidad**: `Role.Button` en los `clickable` sin rol.~~ *Hecho:
  los 80 que quedaban dicen qué son (botón; casilla o botón de opción en las
  filas que alternan algo, ahora con `toggleable`/`selectable` y su estado),
  y `ClickableRolesTest` falla si se añade uno sin rol.*
- [x] ~~**Tokens**: `IconSize.` en los `.size(N.dp)` que son iconos.~~
  *Hecho: el último icono y los 24 indicadores de progreso que ocupan el
  sitio de un icono usan `IconSize`; los valores fuera de escala siguen
  siendo decisión de diseño (punto 46).*
- [x] ~~**Cromo**: el cromo acoplado de la vista previa del dispositivo y de
  Subir (punto 44).~~ *Hecho: cromo flotante en las dos.*
- [x] ~~**Diseño adaptable**: `WindowSizeClass` (dependencia nueva).~~
  *Hecho: `rememberWindowWidth()` (Material 3 adaptive) da la clase de
  ancho de la ventana en un solo sitio y la barra lateral la usa en lugar
  de su corte propio de 600 dp. Las pantallas que quieran otro diseño en
  tableta parten de ahí; sin tableta no se ha cambiado ninguna (punto 50).*

## Servidor (opcional)

- [ ] **Desfase horario del EXIF**: un campo con `OffsetTimeOriginal` cuando
  la foto lo trae. Las fechas de captura siguen yendo sin zona (ver
  [spa.md](spa.md)).
- [ ] **Descargar desde la papelera compartida**: necesita sus propias
  reglas de acceso; hoy el ZIP la rechaza.

## Publicación en las tiendas ([store-release.md](../development/store-release.md))

*Hecho: la app está publicada en las dos tiendas desde la versión 2.9.0.*

- [x] **Política de privacidad** en `docs/site/privacy/index.html`.
- [x] **Instancia de demo para los revisores** (Apple 2.1, Play «App
  access»).
- [x] **Probar en un dispositivo real el build de release** (Android con R8,
  iOS en Release).
