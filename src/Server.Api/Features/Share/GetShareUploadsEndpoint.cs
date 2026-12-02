using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Features.Timeline;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;

namespace Photonne.Server.Api.Features.Share;

/// <summary>
/// The photos guests uploaded through one of my photo request links, newest
/// first, so I can see who sent what instead of only how many. Only the
/// link's creator, like listing or revoking it. Photos uploaded before the
/// server recorded the link, or since trashed, aren't listed:
/// <see cref="ShareUploadsResponse.NotShown"/> says how many of the link's
/// count that leaves out.
/// </summary>
public class GetShareUploadsEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapGet("/api/share/sent/{token}/uploads", Handle)
            .WithName("GetShareLinkUploads")
            .WithTags("Share")
            .WithDescription("Lists the photos guests uploaded through one of the caller's photo request links, newest first")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<ShareUploadsResponse>, UnauthorizedHttpResult, NotFound<ApiError>>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        [FromRoute] string token,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (!Guid.TryParse(userIdClaim?.Value, out var userId))
            return TypedResults.Unauthorized();

        // Someone else's link is a 404, not a 403: it doesn't tell which tokens exist.
        var link = await dbContext.SharedLinks.AsNoTracking()
            .FirstOrDefaultAsync(l => l.Token == token && l.CreatedById == userId, ct);
        if (link == null)
            return TypedResults.NotFound(new ApiError("Share link not found", "share_link_not_found"));

        var assets = await dbContext.Assets
            .AsNoTracking()
            .Include(a => a.Thumbnails)
            .Include(a => a.Exif)
            .Where(a => a.UploadedViaShareLinkId == link.Id && a.DeletedAt == null)
            .Where(a => !a.Tags.Any(t => t.TagType == AssetTagType.MotionPhotoPart))
            .OrderByDescending(a => a.ScannedAt)
            .ToListAsync(ct);

        var items = assets.Select(asset => new TimelineResponse
        {
            Id = asset.Id,
            FileName = asset.FileName,
            FullPath = asset.FullPath,
            FileSize = asset.FileSize,
            FileCreatedAt = asset.CapturedAt,
            FileModifiedAt = asset.FileModifiedAt,
            Extension = asset.Extension,
            ScannedAt = asset.ScannedAt,
            Type = asset.Type.ToString(),
            Checksum = asset.Checksum,
            HasExif = asset.Exif != null,
            HasThumbnails = asset.Thumbnails.Any(),
            IsFavorite = asset.IsFavorite,
            IsReadOnly = asset.ExternalLibraryId.HasValue
        }.WithThumbnailShape(asset)).ToList();
        await TimelineQuery.HydrateTagsAsync(dbContext, items, ct);

        return TypedResults.Ok(new ShareUploadsResponse(
            link.UploadCount,
            Math.Max(0, link.UploadCount - items.Count),
            items));
    }
}

/// <param name="UploadCount">All the link has received, as its row says.</param>
/// <param name="NotShown">Of those, the ones not in <paramref name="Items"/>:
/// uploaded before the server recorded the link, or trashed since.</param>
/// <param name="Items">The photos, newest first.</param>
public sealed record ShareUploadsResponse(int UploadCount, int NotShown, List<TimelineResponse> Items);
