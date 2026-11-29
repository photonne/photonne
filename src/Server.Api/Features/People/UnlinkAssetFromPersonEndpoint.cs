using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Services.FaceRecognition;

namespace Photonne.Server.Api.Features.People;

public sealed record UnlinkAssetResponse(int FacesDetached);

/// <summary>The photos to take out of a person.</summary>
public sealed record UnlinkAssetsRequest(List<Guid> AssetIds);

/// <param name="Assets">Photos that had at least one face of the person.</param>
/// <param name="FacesDetached">Faces left without a person.</param>
public sealed record UnlinkAssetsResponse(int Assets, int FacesDetached);

/// <summary>Detaches every face on a given asset that's currently linked to
/// a given person, leaving them as orphans. Used by the bulk-unassign action
/// on PersonDetail (a person can have several faces in the same photo, so
/// we operate at asset granularity, not face).</summary>
public class UnlinkAssetFromPersonEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapPost("/api/people/{personId:guid}/assets/{assetId:guid}/unlink", Handle)
            .WithTags("People")
            .RequireAuthorization();

        app.MapPost("/api/people/{personId:guid}/assets/unlink", HandleMany)
            .WithName("UnlinkAssetsFromPerson")
            .WithTags("People")
            .WithDescription("Takes several photos out of a person in one request: the same as the single-photo unlink, with the face counts recomputed once")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<UnlinkAssetsResponse>, UnauthorizedHttpResult, NotFound, BadRequest<ApiError>>> HandleMany(
        [FromServices] ApplicationDbContext db,
        [FromServices] FaceClusteringService clustering,
        Guid personId,
        [FromBody] UnlinkAssetsRequest request,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!ListPeopleEndpoint.TryGetUserId(user, out var userId)) return TypedResults.Unauthorized();
        if (request.AssetIds is { Count: > BatchResults.MaxItems })
            return TypedResults.BadRequest(new ApiError(
                $"A batch takes at most {BatchResults.MaxItems} photos", "batch_too_large"));

        var person = await db.People.AsNoTracking()
            .FirstOrDefaultAsync(p => p.Id == personId && p.OwnerId == userId, ct);
        if (person == null) return TypedResults.NotFound();

        var assetIds = (request.AssetIds ?? []).Distinct().ToList();
        var assignments = await db.UserFaceAssignments
            .Include(uf => uf.Face)
            .Where(uf => uf.UserId == userId
                         && uf.PersonId == personId
                         && assetIds.Contains(uf.Face.AssetId))
            .ToListAsync(ct);

        if (assignments.Count == 0) return TypedResults.Ok(new UnlinkAssetsResponse(0, 0));

        Detach(assignments);
        await db.SaveChangesAsync(ct);

        await clustering.RecomputeFaceCountsForUserAsync(userId, ct);
        await clustering.CleanupEmptyPersonsAsync(userId, ct);

        return TypedResults.Ok(new UnlinkAssetsResponse(
            assignments.Select(uf => uf.Face.AssetId).Distinct().Count(), assignments.Count));
    }

    /// <summary>Leaves the faces without a person, for good: marked manual so
    /// the online clusterer doesn't re-attach them.</summary>
    private static void Detach(IEnumerable<UserFaceAssignment> assignments)
    {
        var now = DateTime.UtcNow;
        foreach (var uf in assignments)
        {
            uf.PersonId = null;
            uf.IsManuallyAssigned = true;
            uf.IsRejected = false;
            uf.UpdatedAt = now;
        }
    }

    private static async Task<Results<Ok<UnlinkAssetResponse>, UnauthorizedHttpResult, NotFound>> Handle(
        [FromServices] ApplicationDbContext db,
        [FromServices] FaceClusteringService clustering,
        Guid personId,
        Guid assetId,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!ListPeopleEndpoint.TryGetUserId(user, out var userId)) return TypedResults.Unauthorized();

        var person = await db.People.AsNoTracking()
            .FirstOrDefaultAsync(p => p.Id == personId && p.OwnerId == userId, ct);
        if (person == null) return TypedResults.NotFound();

        // Operate on the user's per-face assignments, not the shared Face row.
        // Other users keep their identity for the same face.
        var assignments = await db.UserFaceAssignments
            .Where(uf => uf.UserId == userId
                         && uf.PersonId == personId
                         && uf.Face.AssetId == assetId)
            .ToListAsync(ct);

        if (assignments.Count == 0) return TypedResults.Ok(new UnlinkAssetResponse(0));

        Detach(assignments);
        await db.SaveChangesAsync(ct);

        await clustering.RecomputeFaceCountsForUserAsync(userId, ct);
        await clustering.CleanupEmptyPersonsAsync(userId, ct);

        return TypedResults.Ok(new UnlinkAssetResponse(assignments.Count));
    }
}
