using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Extensions.Options;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Extensions;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Services;
using Photonne.Server.Api.Shared.Services.Auth;

namespace Photonne.Server.Api.Features.Auth;

public record TonneosConfigResponse(bool Enabled);

/// <summary><paramref name="Base"/> is where the web hangs from when TonneOS serves it under its own address.</summary>
public record TonneosStatusResponse(string? Base);

public record TonneosPeopleRequest(List<TonneosPerson> People);

public record TonneosTicketResponse(string Ticket);

/// <summary>
/// What TonneOS asks when Photonne is its "Fotos" (<see cref="TonneosOptions"/>).
/// Only TonneOS calls these, with the key in <c>X-Tonneos-Key</c>, so they are
/// left out of the contract the apps are generated from. The ticket is the
/// same one an OpenID sign-in ends with: the web takes it at
/// <c>/login?oidc_ticket=…</c> (under <see cref="SpaHosting.TonneosBase"/> when it is served there) and the app at <c>photonne://oidc?ticket=…</c>.
/// </summary>
public class TonneosEndpoint : IEndpoint
{
    public const string KeyHeader = "X-Tonneos-Key";

    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapGet("/api/tonneos", Config)
            .WithTags("Authentication")
            .AllowAnonymous()
            .WithName("GetTonneosConfig")
            .WithDescription("Whether this server is the Fotos of a TonneOS, which then owns the accounts");

        var group = app.MapGroup("/api/tonneos").AllowAnonymous().ExcludeFromDescription()
            .AddEndpointFilter(async (context, next) =>
            {
                var http = context.HttpContext;
                var options = http.RequestServices.GetRequiredService<IOptions<TonneosOptions>>().Value;
                if (!options.Enabled) return TypedResults.NotFound();
                return options.Accepts(http.Request.Headers[KeyHeader]) ? await next(context) : TypedResults.Unauthorized();
            });
        group.MapGet("status", Status);
        group.MapPut("people", Sync);
        group.MapPost("ticket", Ticket);
        group.MapPost("people/{id}/sign-out", SignOut);
    }

    private static Ok<TonneosConfigResponse> Config([FromServices] IOptions<TonneosOptions> options) =>
        TypedResults.Ok(new TonneosConfigResponse(options.Value.Enabled));

    private static Ok<TonneosStatusResponse> Status([FromServices] IWebHostEnvironment environment) =>
        TypedResults.Ok(new TonneosStatusResponse(
            SpaHosting.TonneosFiles(environment) is null ? null : SpaHosting.TonneosBase));

    // The id names a folder: anything a path could trip on is refused, "." and ".." included.
    private static bool Valid(TonneosPerson? person) =>
        person is not null && UserStorageService.ValidateUsername(person.Id).IsValid && person.Id.Trim('.').Length > 0;

    private static async Task<Results<NoContent, BadRequest<ApiError>>> Sync(
        [FromBody] TonneosPeopleRequest request,
        [FromServices] TonneosAccounts accounts,
        CancellationToken ct)
    {
        if (request.People is null || !request.People.All(Valid)
            || request.People.DistinctBy(p => p.Id).Count() != request.People.Count)
            return TypedResults.BadRequest(new ApiError("Each person needs a valid id, once", "invalid_request"));
        await accounts.SyncAsync(request.People, ct);
        return TypedResults.NoContent();
    }

    private static async Task<Results<Ok<TonneosTicketResponse>, BadRequest<ApiError>>> Ticket(
        [FromBody] TonneosPerson person,
        [FromServices] TonneosAccounts accounts,
        [FromServices] OidcFlowStore flows,
        CancellationToken ct)
    {
        if (!Valid(person)) return TypedResults.BadRequest(new ApiError("The person needs a valid id", "invalid_request"));
        var user = await accounts.SignInAsync(person, ct);
        return TypedResults.Ok(new TonneosTicketResponse(flows.IssueTicket(user.Id)));
    }

    private static async Task<NoContent> SignOut(string id, [FromServices] TonneosAccounts accounts, CancellationToken ct)
    {
        await accounts.SignOutAsync(id, ct);
        return TypedResults.NoContent();
    }
}
