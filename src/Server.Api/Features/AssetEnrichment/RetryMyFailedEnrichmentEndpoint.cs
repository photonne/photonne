using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Features.Organize;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.AssetEnrichment;

/// <summary>
/// "Retry all my failed": resets, in one request, every task of the caller's
/// that ran out of attempts — the same rows <see cref="ListPendingEnrichmentEndpoint"/>
/// counts as failed — back to Pending and re-enqueues them. Rows with a retry
/// still scheduled are left to the queue, and those an admin suppressed stay
/// suppressed. The per-asset <see cref="RetryAllEnrichmentTasksEndpoint"/>
/// did this one photo at a time, and only for the photos a client had loaded.
/// </summary>
public class RetryMyFailedEnrichmentEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapPost("/api/assets/enrichment/retry-failed", Handle)
            .WithName("RetryMyFailedEnrichmentTasks")
            .WithTags("Assets")
            .WithDescription("Resets every enrichment task of the caller's backup photos that ran out of attempts back to Pending and re-enqueues them.")
            .RequireAuthorization()
            .RequireRateLimiting("demo-upload");
    }

    private static async Task<Results<Ok<RetryMyFailedEnrichmentResponse>, UnauthorizedHttpResult>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IEnrichmentService enrichmentService,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (userIdClaim == null || !Guid.TryParse(userIdClaim.Value, out var userId))
            return TypedResults.Unauthorized();
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();

        var current = ListPendingEnrichmentEndpoint.CurrentTasks(
            dbContext, userId, OrganizeQuery.MobileBackupPrefix(username));
        var failed = await ListPendingEnrichmentEndpoint.Definitive(current)
            .AsNoTracking()
            .Select(t => new { t.Id, t.AssetId })
            .ToListAsync(cancellationToken);

        var retried = await enrichmentService.ResetAndEnqueueManyAsync(
            failed.Select(t => t.Id).ToList(), cancellationToken);

        return TypedResults.Ok(new RetryMyFailedEnrichmentResponse(
            retried, failed.Select(t => t.AssetId).Distinct().Count()));
    }
}

/// <param name="Retried">Tasks reset and queued again.</param>
/// <param name="Assets">Photos those tasks belong to.</param>
public sealed record RetryMyFailedEnrichmentResponse(int Retried, int Assets);
