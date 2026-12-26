# Versionado y publicación

## Componentes

Photonne es un monorepo con **tres componentes que se versionan y se publican
por separado**. La versión de cada uno la gestiona
[release-please](https://github.com/googleapis/release-please) a partir de los
[Conventional Commits](https://www.conventionalcommits.org/):

| Componente | Qué incluye | Versión en | Etiqueta | Publica |
|---|---|---|---|---|
| `server` | `src/Server.Api` y `src/Client.SPA` (la SPA va dentro de la imagen) | `Directory.Build.props` (`<Version>`), `version.txt` | `server-vX.Y.Z` | `ghcr.io/photonne/photonne` |
| `ml` | `src/Server.Ml` | `src/Server.Ml/version.txt` | `ml-vX.Y.Z` | `ghcr.io/photonne/photonne-ml` (+ `-gpu`) |
| `native` | `src/Client.Native` (Android, iOS) | `src/Client.Native/version.txt` | `native-vX.Y.Z` | solo la release con sus notas (las tiendas, a mano desde la etiqueta) |

Los commits **no** tocan la versión. En cada push a `main` release-please
mantiene abierta **una PR de release por componente con cambios**
(`chore: release server X.Y.Z`, `chore: release native X.Y.Z`...). Un commit
cuenta para los componentes cuyos ficheros toca: un cambio solo en la SPA abre
(o actualiza) la PR de `server`, nunca la de `native`. Lo que no es de ML ni de
la app nativa (workflows, docs...) cuenta para `server`. Cada PR acumula el
changelog de su componente y calcula su siguiente versión.

## Cómo se calcula la versión

| Commits del componente desde su última release | Bump (semver) |
|---|---|
| algún `<tipo>!: ...` o footer `BREAKING CHANGE:` | major |
| algún `feat: ...` / `feat(scope): ...` | minor |
| solo `fix:`, `perf:`, `refactor:`, `revert:`, `build:` | patch |

`build:` son las actualizaciones de dependencias (Dependabot) y salen en la
sección "Dependencias" del changelog. `docs:`, `chore:`, `ci:`, `test:` y
`style:` por sí solos no abren release.

## Publicar

**Publicar un componente = hacer merge de su PR**, cuando quieras y sin tocar
los demás. Al hacerlo, release-please etiqueta el commit y crea la release como
borrador; `release.yml` construye solo ese componente desde la etiqueta
(imágenes `:X.Y.Z`, `:X.Y`, `:latest`; `native` no construye nada) y,
cuando todo está subido, publica la release. Solo las del servidor se marcan
como *Latest* en GitHub. Para probar antes de publicar están las imágenes
`:edge`, que salen de cada push a `main` (ver [CI/CD](#cicd)).

Cada PR actualiza el `CHANGELOG.md` y los ficheros de versión de su
componente. En `native`, `version.txt` cascada a Android
(`versionName`/`versionCode`) y la constante `PhotonneVersion`; iOS no
deriva de ahí, así que el workflow sincroniza también `MARKETING_VERSION` y
`CURRENT_PROJECT_VERSION` en el `project.pbxproj` dentro de esa PR. No edites
las versiones a mano.

El aviso de actualización del panel de administración compara con la última
release `server-v*`.
Las etiquetas `vX.Y.Z` de antes de separar los componentes valen para todos.

## Configuración del repositorio

Para que el workflow pueda abrir las PR hace falta activar *Allow GitHub
Actions to create and approve pull requests* (primero en los ajustes de la
organización, luego en los del repo) o crear el secret `RELEASE_PLEASE_TOKEN`
con un PAT fine-grained del repo (Contents y Pull requests en lectura/escritura).

## Versiones mínimas entre app y servidor

Los mínimos de compatibilidad `PhotonneMinClientVersion` (en versiones de la
app) y `PhotonneMinServerVersion` (en versiones del servidor) de
`Directory.Build.props` se siguen subiendo a mano (ver el comentario del
fichero y [Compatibilidad de la API](api-compatibility.md#versiones-mínimas)).

## Si una PR de release tiene conflictos

Las PR de release de los distintos componentes tocan líneas contiguas de `.release-please-manifest.json`. Al fusionar una, las demás pueden quedar en conflicto, y release-please no las rehace mientras no cambie su contenido (título y cuerpo). Se arregla sola con el siguiente commit que cuente para ese componente. Para no esperar: edita el cuerpo de la PR (por ejemplo, añade una línea) y lanza el workflow **Release** a mano (Actions → Release → Run workflow). release-please rehará la rama desde `main`.

## Publicar en las tiendas

La release de `native` solo crea la etiqueta y las notas. Subir las apps a Google Play y App Store se hace a mano desde la etiqueta: ver [Publicación en Google Play y App Store](store-release.md). Las fichas de las tiendas están en [`docs/store-listing/`](../store-listing).

## CI/CD

| Workflow | Cuándo | Qué hace |
|---|---|---|
| `api-contract.yml` | PR que toca el servidor o sus tests | Tests del servidor, contrato OpenAPI al día (`snapshot`) y sin cambios incompatibles (`breaking`). Ver [API](api.md#el-contrato) |
| `spa.yml` | PR y push a `main` que tocan la web o el contrato | Lint, tipos, tests unitarios y de componentes, e2e con la API simulada y build de producción |
| `native-build.yml` | PR y push a `main` que tocan `src/Client.Native` | Compila Android e iOS y pasa los tests. En las PR, los tests del simulador de iOS se saltan: los mismos tests comunes corren en la JVM |
| `api-image.yml` | Push a `main` que toca el servidor o la web | Publica `ghcr.io/photonne/photonne:edge` y `:sha-<commit>` |
| `ml-image.yml` | Push a `main` que toca `src/Server.Ml` | Publica `ghcr.io/photonne/photonne-ml:edge`, `:edge-gpu` y `:sha-<commit>[-gpu]` |
| `release.yml` | Cada push a `main` (mantiene las PR de release); merge de una de ellas | Publica solo ese componente: `:X.Y.Z`, `:X.Y` y `:latest` de su imagen (`-gpu` también en ML) y su release de GitHub |
| `pages.yml` | Push a `main` que toca `docs/site` | Publica en GitHub Pages la copia antigua de la política de privacidad (la vigente, en `photonne.app/privacy`) |

Las imágenes Docker se construyen para `linux/amd64` y `linux/arm64`, cada arquitectura en su runner nativo; la variante GPU de ML, solo para `amd64`. Las etiquetas que ve quien instala Photonne están en [Actualizar](../install/upgrading.md#etiquetas-de-imagen).
