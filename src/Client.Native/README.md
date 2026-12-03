# Photonne.Client.Native

Cliente nativo de Photonne para Android e iOS, construido con
[Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) y
[Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/).

> Estado actual: **fuente principal de consumo** de Photonne. Cubre timeline,
> álbumes, carpetas, mapa, búsqueda, personas, favoritos, archivo, papelera,
> notificaciones, subida, copia de seguridad del dispositivo, compartir y
> detalle de asset, además de administración del servidor. El cliente web
> (`Photonne.Client.SPA`) ofrece lo mismo en el navegador, salvo la copia de
> seguridad del dispositivo.
>
> En el ordenador se usa la web, instalable como PWA: la app de escritorio
> (target JVM de Compose) se retiró en [ADR-005](../../docs/ADR-005-retirar-escritorio.md).

## Layout

```
composeApp/
├── src/commonMain         # UI Compose + dominio + cliente Ktor
├── src/commonTest         # Tests con MockEngine de Ktor (JVM de Android + simulador iOS)
├── src/androidMain        # MainActivity, EncryptedSharedPreferences, OkHttp engine
├── src/androidUnitTest    # Tests solo-JVM (runBlocking, SQLite JDBC en memoria)
├── src/iosMain            # MainViewController, NSUserDefaults, Darwin engine
└── src/iosTest            # Tests de interfaz (compose ui-test)
iosApp/                    # Wrapper Xcode para empaquetar el framework iOS
```

## Cromo flotante (cápsulas de cristal esmerilado)

Todo el cromo que flota sobre el contenido —la navegación inferior, las barras de
selección, la píldora superior del timeline, los scrubbers, el botón de subir, las
barras del visor, los controles de slideshow y los toasts del mapa— comparte **un
único estilo**: una cápsula de **cristal esmerilado** que difumina en tiempo real
el contenido que tiene debajo (blur real) y lo tiñe de gris, en vez de un color
plano translúcido.

El blur lo aporta [Haze](https://github.com/chrisbanes/haze)
(`dev.chrisbanes.haze:haze` + `dev.chrisbanes.haze:haze-blur`, serie 2.x). Desde Haze 2
el blur vive en su propio módulo: el cristal se pinta con `hazeBlur(HazeInput.Sources(state),
HazeBlurStyle { … })` en lugar del antiguo `hazeEffect(state) { … }`.

### Núcleo: `ui/main/ChromeBackdropTint.kt`

Es la fuente de verdad de todo el estilo:

- `LocalChromeHazeState` — publica el `HazeState` compartido (la fuente de blur).
  Las cápsulas lo consumen aunque vivan en slots distintos del árbol.
- `Modifier.chromeCapsuleBackdrop(baseColor, hazeState)` — pinta el cristal: si hay
  fuente, un `hazeBlur` (blur + tinte); si no, cae a un gris sólido de reserva.
- `chromeBaseGray()` / `ChromeBaseGrayDark` (`0xFF242428`) / `ChromeBaseGrayLight`
  (`0xFFE9E9EE`) — el gris base del tinte, por tema.
- `chromeActivePillColor()` — el velo del ítem activo de la nav.
- Perillas: `ChromeBlurRadius = 30.dp`, `ChromeTintAlpha = 0.6f`,
  `ChromeFallbackAlpha = 0.92f`.

### Patrón de cápsula (aplícalo a TODA cápsula nueva)

```kotlin
Surface(shape = <forma>, color = Color.Transparent, shadowElevation = <n>.dp) {
    Box {
        Box(Modifier.matchParentSize().chromeCapsuleBackdrop(/* baseColor/hazeState */))
        // contenido en onSurface (blanco en oscuro)
    }
}
```

La `Surface` transparente aporta **forma + sombra** y **recorta el blur** a la
cápsula; el `Box` de fondo pinta el cristal; el contenido va encima en `onSurface`.

### Regla crítica de Haze (fuente ≠ descendiente)

Un `hazeEffect` **no puede colgar de su propia fuente `hazeSource`** (leería una
capa a medio grabar y saldría transparente). Por eso:

- Cada pantalla con scroll propio marca **solo** lo que scrollea/dibuja por detrás
  con `Modifier.hazeSource(state)` (la rejilla, el pager de la foto, el mapa… no el
  contenedor entero) y pasa ese `state` a sus cápsulas **por parámetro**, de modo
  que estas queden **hermanas** de la fuente y no descendientes.
- `MainScaffold` es la excepción: publica un `HazeState` global vía
  `LocalChromeHazeState` y marca su `content` como fuente; la nav vive en el slot
  del `Scaffold` (hermana del contenido), así que lo hereda por el composition
  local sin romper la regla.
- Donde una cápsula es descendiente de la fuente (el badge de Live Photo, dentro
  del pager) o no tiene nada detrás (barras acopladas de admin), el mismo helper
  cae al gris sólido y solo unifica color.

### Tamaño y color estandarizados

- **Vertical**: todas las cápsulas miden lo mismo, `CompactNavBarContentHeight`
  (`64.dp`). Lo único que cambia es el **ancho**, según cuántos ítems tengan.
- **Ítems**: los de la nav y los de las barras de selección (asset, tarjeta de
  álbum, tarjeta de carpeta) comparten la misma pareja `widthIn(min =
  FloatingNavItemMinWidth)` + `padding(horizontal = FloatingNavItemContentPadding)`,
  y un `EqualWidthRow` a medida los **iguala entre sí** dentro de cada barra (mide
  el `maxIntrinsicWidth` y aplica el mayor a todos, encogiendo en proporción si no
  caben en vez de desbordar). El ítem activo de la nav se marca con el icono relleno
  y un velo concéntrico (`chromeActivePillColor()`), no con color de acento.
- **Color**: el gris base oscuro es único (`ChromeBaseGrayDark`). El cromo del
  visor lo reusa como su base **fija en ambos temas** (sus iconos son blancos sobre
  la foto, así que en claro no puede coger el gris claro del tema), de modo que la
  barra del visor destaca sobre una foto oscura igual que la nav principal.
- Sin bordes de otro color: la cápsula destaca solo por blur + tinte + los blancos.

Para afinar cuánto destaca sobre fondos oscuros hay dos diales: subir
`ChromeBaseGrayDark` (más claro) o `ChromeTintAlpha` (más sólido).

### Inventario de cápsulas

| Cápsula | Fichero | Fuente de blur |
|---------|---------|----------------|
| Nav inferior + barras de selección | `ui/main/MainScaffold.kt` | `content` de `MainScaffold` (via `LocalChromeHazeState`) |
| Píldora superior + scrubber + pill de subir (timeline) | `ui/timeline/TimelineScreen.kt` · `TimelineScrubber.kt` · `ui/main/ScrollToTopPill.kt` | `GroupedAssetGrid` (`gridHazeState`, por parámetro) |
| Barra superior + scrubber + pill de subir (álbum) | `ui/album/AlbumDetailScreen.kt` · `ui/grid/AlbumGridScrubber.kt` · `ui/main/ScrollToTopPill.kt` | el `AssetGrid` del álbum (`albumHazeState`) |
| Cromo superior + pill de subir (Personas · Escenas · Objetos · Para organizar · Recuerdos) | `ui/main/SubscreenChrome.kt` | la lista/rejilla de cada pantalla (`hazeState`, por parámetro) |
| Cromo superior (mapa) | `ui/main/SubscreenChrome.kt` · `ui/map/MapScreen.kt` | `OsmMap` (`mapHazeState`) |
| Cápsulas superiores + acciones + slideshow (visor) | `ui/asset/AssetDetailScreen.kt` | el `HorizontalPager` de la foto (`viewerHazeState`, por parámetro) |
| Badge de Live Photo (visor) | `ui/asset/AssetDetailScreen.kt` | ninguna (descendiente del pager → gris sólido) |
| Toasts del mapa (loading/empty) | `ui/map/MapScreen.kt` | `OsmMap` (`mapHazeState`) |

Tres piezas del cromo flotante están extraídas a `ui/main/` y las comparten el
timeline, el detalle de álbum y las subpantallas: el pill de "volver arriba"
(`ScrollToTopPill`), el driver de ocultar/mostrar el cromo con el scroll
(`ImmersiveChromeEffect`) y el cromo entero de una subpantalla
(`SubscreenFloatingChrome`, que junta barra + scrim + pill). Sus accesores al
estado de scroll son lambdas, para servir igual a un `LazyListState` (timeline,
Recuerdos) que a un `LazyGridState` (álbum, Personas…), que no comparten supertipo.

El cromo superior se acopla arriba del todo (fondo opaco) y se disuelve en cápsulas
al scrollear. El fondo acoplado va **detrás** de las mismas cápsulas y no es una
`TopAppBar`: dos filas de iconos que se relevan se deslizan de lado, porque M3 inseta
el icono de navegación 4dp y la cápsula 10dp. El mapa nunca se acopla (no scrollea).

Toda pantalla que pinte su propio cromo flotante tiene que ir además en
`edgeToEdgeTop` (`App.kt`): un `Scaffold` con el slot `topBar` vacío **no** deja el
hueco a cero, lo rellena con el inset del sistema, y el cromo lo aplicaría por
segunda vez.

**Fuera de este estilo a propósito**: la `SelectionActionBar` de
`ui/admin/AdminSharedTrashScreen.kt` (barra acoplada de texto + botones), el toast
de error del mapa (`errorContainer`, el rojo pierde legibilidad sobre cristal) y
los FABs del mapa (son botones de acción, no cromo translúcido).

## Requisitos

| Target | Toolchain |
|--------|-----------|
| Todos | JDK 21, Kotlin 2.1, Gradle 8.10 (vendored vía wrapper) |
| Android | Android SDK 35, NDK opcional, AGP 8.7 |
| iOS | macOS + Xcode 16, CocoaPods opcional |

El JDK lo proporciona el wrapper o se puede instalar con `brew install --cask temurin@21`.

## Comandos habituales

Desde `src/Client.Native/`:

```sh
# Tests unitarios (commonTest + androidUnitTest sobre la JVM)
./gradlew :composeApp:testDebugUnitTest

# Los mismos tests comunes en el simulador de iOS (necesita macOS)
./gradlew :composeApp:iosSimulatorArm64Test

# Compilar sólo el módulo Android (sin firmar)
./gradlew :composeApp:assembleDebug

# Generar el framework de iOS (necesita macOS)
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
```

## Configuración del API

La URL del servidor la gobierna el asistente de inicio de sesión: el usuario
la escribe en el paso 1 (URL pública + URL local opcional) y `ServerUrlStore`
la persiste y elige la efectiva según la sonda de alcanzabilidad local
(`LocalReachabilityProbe`). Los valores de build son solo el PRERRELLENO del
campo cuando aún no hay URL guardada:

1. `-PApiBaseUrl=...` al ejecutar Gradle (Android).
2. `BuildConfig.API_BASE_URL` (Android): en debug, `-PApiBaseUrl` o, si no se
   pasa, `http://10.0.2.2:1107` (el host visto desde el emulador); en release
   solo el valor pasado explícitamente, nunca una dirección de desarrollo.
3. `PhotonneApiBaseUrl` en `Info.plist` (iOS, ver `iosApp/Configuration/Config.xcconfig`).
4. Por defecto: `http://localhost:1107` (puerto definido en `.env.example`).

El cliente añade automáticamente `Authorization: Bearer <jwt>` en cada
petición, y reintenta una sola vez tras un `401` llamando a
`/api/auth/refresh`.

## Android: build de release

`./gradlew :composeApp:assembleRelease` minimiza con R8 (reglas en
`composeApp/proguard-rules.pro`; el mapping queda en
`composeApp/build/outputs/mapping/release/`). La firma se toma de propiedades de
Gradle o variables de entorno; sin ellas el APK sale sin firmar:

| Variable | Contenido |
| --- | --- |
| `PHOTONNE_KEYSTORE_FILE` | Ruta al keystore |
| `PHOTONNE_KEYSTORE_PASSWORD` | Contraseña del keystore |
| `PHOTONNE_KEY_ALIAS` | Alias de la clave |
| `PHOTONNE_KEY_PASSWORD` | Contraseña de la clave |

## iOS: cómo crear el proyecto Xcode

El `.xcodeproj` no está versionado todavía. La forma recomendada de generarlo:

1. Abre `src/Client.Native/` con **Android Studio + KMP plugin** o
   **Fleet**, que detecta el proyecto KMP y ofrece "Add iOS App".
2. Alternativamente, en macOS:
   ```sh
   ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
   open iosApp/   # arrastra ContentView.swift e iOSApp.swift a un nuevo proyecto Xcode
   ```
3. Enlaza el framework `ComposeApp.framework` generado en
   `composeApp/build/bin/iosSimulatorArm64/debugFramework/`.

Una vez generado el `iosApp.xcodeproj`, comítelo dentro de `iosApp/` para
fijar la configuración compartida.

## Versionado

No edites las versiones a mano. La app es el componente `native` y versiona
aparte del servidor: `versionName`/`versionCode` (Android) se leen en
configuración de Gradle desde
`version.txt` (en esta carpeta); iOS (`MARKETING_VERSION` /
`CURRENT_PROJECT_VERSION` en `iosApp.xcodeproj/project.pbxproj`, ambos = la
versión semver) lo sincroniza `release.yml` en la PR de release de `native`.
La versión solo cambia al publicar una release con release-please — ver
[Versionado en la guía de desarrollo](../../docs/development/README.md#versionado). Los builds para las
tiendas salen de la etiqueta de una release de la app
(`git checkout native-vX.Y.Z`; las anteriores a separar los componentes son
`vX.Y.Z`).

## Generación del cliente del API desde OpenAPI

Hoy las DTOs están escritas a mano (ver
`composeApp/src/commonMain/kotlin/com/photonne/app/data/models/`). Cuando
el contrato se estabilice, se puede migrar al plugin
[`org.openapitools.generator`](https://openapi-generator.tech/) apuntando a
`http://localhost:1107/openapi/v1.json`.

## Verificación end-to-end

```sh
docker compose up -d photonne-api
cd src/Client.Native
./gradlew :composeApp:testDebugUnitTest
./gradlew :composeApp:installDebug   # emulador: el login se prerrellena con http://10.0.2.2:1107
```

Loguea con `admin` / `${ADMIN_PASSWORD}` y deberías llegar a
`HomeScreen` con el saludo.
