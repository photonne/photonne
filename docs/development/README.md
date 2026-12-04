# Desarrollo

Guías para quien trabaja en el código de Photonne. Para instalarlo y operarlo, ve a la [guía de instalación](../install/README.md).

| Guía | Qué cubre |
|---|---|
| [Entorno local](getting-started.md) | Requisitos, levantar el servidor con y sin Docker, el cliente web y los tests |
| [Arquitectura](architecture.md) | Estructura del repositorio, qué hace cada proyecto, indexación y enriquecimiento |
| [API](api.md) | Organización por features, el contrato OpenAPI y cómo cambiarlo sin romper las apps |
| [Compatibilidad de la API](api-compatibility.md) | Qué se puede cambiar en la API sin romper apps publicadas y versiones mínimas entre app y servidor |
| [Versionado y publicación](releasing.md) | release-please, componentes, etiquetas, imágenes y workflows de CI/CD |
| [Publicación en las tiendas](store-release.md) | Google Play y App Store: requisitos, formularios y lo que queda fuera del código |

Cada componente tiene además su propio README con lo específico:

- [`src/Client.SPA`](../../src/Client.SPA/README.md): comandos, tests y cómo está montada la web.
- [`src/Client.Native`](../../src/Client.Native/README.md): apps de Android e iOS, cápsulas de cristal, builds de release.
- [`src/Server.Ml`](../../src/Server.Ml/README.md): servicio de ML, variables de cada modelo y GPU.

Las decisiones de arquitectura (ADR), los roadmaps y la guía de diseño están en el [índice de `docs/`](../README.md).

## Diseño de funcionalidades

Documentos de diseño que el código cita como referencia:

- [Timeline por buckets](features/timeline-buckets.md): el modelo de meses del timeline, en servidor y app.
- [Álbumes inteligentes](features/smart-albums/README.md): reglas, su [esquema JSON](features/smart-albums/rule-schema.md) y la [UX de creación](features/smart-albums/creation-ux.md).

## Contribuir

- **Ramas:** `<tipo>/<área>-<descripción>` en kebab-case, por ejemplo `fix/spa-viewer-video-controls` o `feat/native-map-tiles`.
- **Commits:** [Conventional Commits](https://www.conventionalcommits.org/) en español, con el componente como ámbito: `feat(spa): …`, `fix(native): …`, `fix(server): …`, `build(ml): …`. El tipo decide la versión de la siguiente release (ver [Versionado](releasing.md#cómo-se-calcula-la-versión)).
- **Pull requests:** el título, como el del commit; la descripción, en español.
- **No toques las versiones a mano:** las suben las PR de release.
- **Si cambias la API**, regenera el contrato y revisa [las reglas de compatibilidad](api.md#el-contrato).
