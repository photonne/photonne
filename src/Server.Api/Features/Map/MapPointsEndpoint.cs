using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Photonne.Server.Api.Features.Timeline;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.Map;

public class MapPointsEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapGet("/api/assets/map/points", Handle)
            .RequireAuthorization()
            .WithName("GetMapPoints")
            .WithTags("Assets")
            .WithDescription("Gets all assets with GPS coordinates as raw points for client-side clustering");
    }

    private async Task<Results<Ok<List<MapPointResponse>>, UnauthorizedHttpResult>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        [FromServices] AllowedFolderCache allowedFolders,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (!Guid.TryParse(userIdClaim?.Value, out var userId))
            return TypedResults.Unauthorized();
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();

        var userRootPath = $"/assets/users/{username}";

        var cacheKey = $"map:points:{userId}";
        if (!cache.TryGetValue(cacheKey, out List<MapPointResponse>? points) || points == null)
        {
            var allowedFolderIds = await allowedFolders.GetAllowedFolderIdsAsync(
                dbContext, userId, userRootPath, cancellationToken);
            // Projected in SQL: loading each geotagged asset with its EXIF and
            // every thumbnail to read five fields was slow on large libraries.
            points = await dbContext.Assets
                .AsNoTracking()
                .Where(a => a.DeletedAt == null &&
                           !a.IsFileMissing &&
                           a.Exif != null &&
                           a.Exif.Latitude.HasValue &&
                           a.Exif.Longitude.HasValue &&
                           // Excluir (0,0) — GPS vacío/corrupto en EXIF
                           (a.Exif.Latitude.Value > 0.0001 || a.Exif.Latitude.Value < -0.0001 ||
                            a.Exif.Longitude.Value > 0.0001 || a.Exif.Longitude.Value < -0.0001) &&
                           a.FolderId.HasValue && allowedFolderIds.Contains(a.FolderId.Value) &&
                           // The motion (.mov) half of a Live Photo is served
                           // through its still, as in the timeline: never a
                           // point of its own on top of the still's.
                           !a.Tags.Any(t => t.TagType == AssetTagType.MotionPhotoPart))
                .Select(a => new MapPointResponse
                {
                    Id = a.Id,
                    Latitude = a.Exif!.Latitude!.Value,
                    Longitude = a.Exif.Longitude!.Value,
                    HasThumbnail = a.Thumbnails.Any(),
                    Date = a.CapturedAt,
                    IsVideo = a.Type == AssetType.Video,
                    IsFavorite = a.IsFavorite,
                    IsLivePhoto = a.Tags.Any(t => t.TagType == AssetTagType.LivePhoto),
                    AspectRatio = a.Thumbnails
                        .Where(t => t.Size == ThumbnailSize.Small && t.Height > 0)
                        .Select(t => (double?)t.Width / t.Height)
                        .FirstOrDefault()
                })
                .ToListAsync(cancellationToken);

            cache.Set(cacheKey, points, TimeSpan.FromMinutes(5));
        }

        return TypedResults.Ok(points);
    }

}
