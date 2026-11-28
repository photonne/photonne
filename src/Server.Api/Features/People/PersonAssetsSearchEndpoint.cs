using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;

namespace Photonne.Server.Api.Features.People;

public record PersonAssetDto(
    Guid Id,
    string FileName,
    string Type,
    DateTime FileCreatedAt,
    bool HasThumbnails,
    string? DominantColor,
    // When the Small thumbnail was generated, like the timeline's field of the
    // same name: clients put it in the thumbnail URL so a regenerated
    // thumbnail (after a rotation, say) isn't served from their cache.
    DateTime? ThumbnailsGeneratedAt = null);

/// <summary>Lists assets that contain at least one face linked to the given person.
/// Returns enough fields to populate a TimelineItem so the SPA can reuse AssetCard.</summary>
public class PersonAssetsSearchEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapGet("/api/search/people/{personId:guid}/assets", Handle)
            .WithTags("People")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<PersonAssetsPageResponse>, UnauthorizedHttpResult, NotFound>> Handle(
        [FromServices] ApplicationDbContext db,
        Guid personId,
        [FromQuery] int? limit,
        [FromQuery] int? offset,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!ListPeopleEndpoint.TryGetUserId(user, out var userId)) return TypedResults.Unauthorized();

        var person = await db.People.AsNoTracking()
            .FirstOrDefaultAsync(p => p.Id == personId && p.OwnerId == userId, ct);
        if (person == null) return TypedResults.NotFound();

        // Distinct asset ids that contain at least one face the current user
        // has confirmed for this Person. Identity is per-user (UserFaceAssignment);
        // visibility is implicit: a confirmed assignment requires the user
        // had read access at assignment time.
        var assetIdsQuery = db.UserFaceAssignments.AsNoTracking()
            .Where(uf => uf.UserId == userId
                        && uf.PersonId == personId
                        && !uf.IsRejected
                        && uf.Face.Asset.DeletedAt == null
                        && !uf.Face.Asset.IsFileMissing)
            .Select(uf => uf.Face.AssetId)
            .Distinct();

        var total = await assetIdsQuery.CountAsync(ct);

        var pagedIds = await assetIdsQuery
            .Take(int.MaxValue)
            .ToListAsync(ct);

        // Fetch the full asset rows for the page (ordered by CapturedAt desc to
        // match the timeline; FileCreatedAt is unreliable on Linux hosts).
        var page = await db.Assets.AsNoTracking()
            .Where(a => pagedIds.Contains(a.Id))
            .OrderByDescending(a => a.CapturedAt)
            .Skip(offset ?? 0)
            .Take(Math.Clamp(limit ?? 50, 1, 200))
            .Select(a => new PersonAssetDto(
                a.Id,
                a.FileName,
                a.Type == AssetType.Image ? "Image" : "Video",
                a.CapturedAt,
                a.Thumbnails.Any(),
                a.Thumbnails
                    .Where(t => t.Size == ThumbnailSize.Small)
                    .Select(t => t.DominantColor)
                    .FirstOrDefault(),
                a.Thumbnails
                    .Where(t => t.Size == ThumbnailSize.Small)
                    .Select(t => (DateTime?)t.CreatedAt)
                    .FirstOrDefault()))
            .ToListAsync(ct);

        return TypedResults.Ok(new PersonAssetsPageResponse(total, page));
    }
}

public sealed record PersonAssetsPageResponse(int Total, List<PersonAssetDto> Items);
