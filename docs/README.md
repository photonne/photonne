# Documentación de Photonne

## Instalar y operar

Para quien aloja Photonne en su servidor: [**docs/install/**](install/README.md), publicada en [docs.photonne.app](https://docs.photonne.app). Al cambiar algo aquí, la web hay que volver a generarla (ver `docs-site/` en [photonne-landing](https://github.com/photonne/photonne-landing)).

- [Instalación con Docker Compose](install/docker-compose.md)
- [Configuración](install/configuration.md) · [Almacenamiento](install/storage.md) · [GPU](install/gpu.md)
- [Proxy inverso y HTTPS](install/reverse-proxy.md) · [Actualizar](install/upgrading.md) · [Copias de seguridad](install/backup-restore.md)
- [PostgreSQL](install/postgres.md) · [Copia de seguridad móvil](install/mobile-backup.md)

## Desarrollar

Para quien trabaja en el código: [**docs/development/**](development/README.md)

- [Entorno local](development/getting-started.md) · [Arquitectura](development/architecture.md)
- [API](development/api.md) · [Compatibilidad de la API](development/api-compatibility.md)
- [Versionado y publicación](development/releasing.md) · [Publicación en las tiendas](development/store-release.md)
- Diseño de funcionalidades: [timeline por buckets](development/features/timeline-buckets.md), [álbumes inteligentes](development/features/smart-albums/README.md)

## Decisiones de arquitectura

[**docs/adr/**](adr). Una vez aceptado, un ADR no se reescribe: si una decisión cambia, se escribe otro que lo sustituye.

| ADR | Decisión | Estado |
|---|---|---|
| ADR-001 | Kotlin Multiplatform para el cliente nativo | Anterior al monorepo; no se conserva |
| [ADR-002](adr/ADR-002-pwa-admin-console.md) | La PWA pasa a ser el panel de administración | Sustituido por ADR-004 |
| [ADR-003](adr/ADR-003-user-workspace.md) | La web recupera una superficie de usuario | Sustituido por ADR-004 |
| [ADR-004](adr/ADR-004-client-spa-sveltekit.md) | Nuevo cliente web en SvelteKit (Client.SPA) | Aceptado |
| [ADR-005](adr/ADR-005-retirar-escritorio.md) | Se retira la app de escritorio | Aceptado |

## Roadmaps

[**docs/roadmap/**](roadmap)

| Roadmap | Qué recoge | Estado |
|---|---|---|
| [Lo que queda](roadmap/pendientes.md) | Inventario de lo pendiente en todos los clientes | **Abierto** |
| [Vídeos resumen](roadmap/video-summaries.md) | Fases de los vídeos resumen bajo demanda | Cerrado |
| [Client.SPA](roadmap/spa.md) | Construcción del cliente web | Cerrado |
| [API para la web](roadmap/api-web.md) | Adaptaciones de la API que pedía el navegador | Cerrado |
| [UX de Client.Native](roadmap/ux-native.md) | Auditoría y correcciones de UX de la app nativa | Cerrado |

Los cerrados se conservan como registro de qué se hizo y por qué.

## Otros

- [Guía de diseño Cristal](design/README.md): el lenguaje visual compartido por la app y la web.
- [Fichas de las tiendas](store-listing/README.md): textos de Google Play y App Store.
- [`site/`](site): redirecciones de las direcciones antiguas de GitHub Pages a `photonne.app`, donde está la política de privacidad.
