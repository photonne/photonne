# API

## Organización

La API es ASP.NET Core 10 con *minimal APIs*, organizada por features: cada carpeta de `src/Server.Api/Features/` (`Albums`, `Timeline`, `Search`, `People`…) agrupa sus endpoints, peticiones y respuestas. Lo compartido (modelos de EF Core, servicios, autorización, DTO comunes) vive en `src/Server.Api/Shared/`.

Cada endpoint es una clase que implementa `IEndpoint`:

```csharp
public class AlbumsEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        var group = app.MapGroup("/api/albums").RequireAuthorization();
        group.MapGet("", ListAlbums);
        // …
    }
}
```

`DependencyInjection.cs` las descubre por reflexión al arrancar: no hay que registrarlas en ningún sitio.

Convenciones:

- **Autorización explícita.** Todo endpoint declara `RequireAuthorization(...)` o `AllowAnonymous()`. Lo comprueba `EndpointAuthorizationTests`.
- **Respuestas tipadas** (`TypedResults`, `Results<Ok<T>, NotFound>`…), para que el contrato OpenAPI las recoja.
- **Errores** con `ApiError(Error, Code)`: un texto legible y un código estable que los clientes pueden traducir.
- **Tiempo real:** el progreso de las tareas largas va por Server-Sent Events (`/api/events`, `/api/tasks/{id}/stream`).

## Documentación interactiva

En `Development`, Scalar sirve la API navegable en `/scalar` y el documento OpenAPI en `/openapi/v1.json`.

## El contrato

Las apps de Android e iOS se actualizan cuando cada usuario quiere, así que durante semanas conviven servidores nuevos con apps antiguas: la API es un **contrato público**. Su forma está en [`src/Server.Api/openapi/v1.json`](../../src/Server.Api/openapi/v1.json), versionado en el repositorio.

Si cambias un endpoint, regenera el documento y súbelo en la misma PR:

```bash
UPDATE_OPENAPI_SNAPSHOT=1 dotnet test tests/Server.Api.Tests --filter OpenApiContractTests
```

En cada PR que toca el servidor, el workflow `api-contract.yml` comprueba que el documento está al día (`snapshot`) y que no hay cambios incompatibles con la rama base (`breaking`, con oasdiff).

Qué se puede cambiar, cómo hacer un cambio incompatible y cómo funcionan las versiones mínimas entre app y servidor: **[Compatibilidad de la API](../api-compatibilidad.md)**.

## Clientes

- **Web:** el cliente TypeScript se **genera** del contrato con `@hey-api/openapi-ts` al hacer `npm install`, o a mano con `npm run api:generate` en `src/Client.SPA`. Si el contrato cambia, la comprobación de tipos de la SPA lo detecta.
- **Apps nativas:** los DTO están **escritos a mano** en `src/Client.Native/composeApp/src/commonMain/kotlin/com/photonne/app/data/models/`. Un cambio en la API que use la app hay que reflejarlo ahí.
