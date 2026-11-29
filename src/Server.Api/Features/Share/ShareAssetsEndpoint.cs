using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Photonne.Server.Api.Shared.Authorization;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.Share;

/// <summary>
/// "Share these photos as a link": a public link points at an album, so loose
/// photos go into a new album first. This does the three steps (album, photos,
/// link) in one request and one database transaction, so a failure leaves
/// nothing behind — the client used to make three calls and delete the album
/// itself when a later one failed. The photos go in as with
/// <c>POST /api/albums/{id}/assets/batch</c>: only those the caller can read,
/// the rest skipped and counted.
/// </summary>
public class ShareAssetsEndpoint : IEndpoint
{
    /// <summary>The album name column's length.</summary>
    internal const int MaxNameLength = 200;

    /// <summary>Most photos one share takes; more is a 400.</summary>
    internal const int MaxAssets = 1000;

    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapPost("/api/share/assets", Handle)
            .WithName("ShareAssetsAsLink")
            .WithTags("Share")
            .WithDescription("Puts photos in a new album and creates its public link, in one request and one transaction")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<ShareAssetsResponse>, UnauthorizedHttpResult, BadRequest<ApiError>>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] AssetVisibilityService visibility,
        [FromServices] IMemoryCache cache,
        [FromBody] ShareAssetsRequest request,
        ClaimsPrincipal user,
        HttpContext httpContext,
        CancellationToken ct)
    {
        if (!Guid.TryParse(user.FindFirst(ClaimTypes.NameIdentifier)?.Value, out var userId))
            return TypedResults.Unauthorized();

        var name = request.Name?.Trim();
        if (string.IsNullOrEmpty(name))
            return TypedResults.BadRequest(new ApiError("Album name is required", "album_name_required"));
        if (name.Length > MaxNameLength)
            return TypedResults.BadRequest(new ApiError(
                $"Album name is longer than {MaxNameLength} characters", "album_name_too_long"));
        var requested = (request.AssetIds ?? []).Distinct().ToList();
        if (requested.Count > MaxAssets)
            return TypedResults.BadRequest(new ApiError(
                $"A share takes at most {MaxAssets} photos", "batch_too_large"));

        // Only what the caller can read: the link shows it to anyone.
        var scope = await visibility.GetScopeAsync(userId, ct);
        var readable = (await dbContext.Assets
                .Where(scope.AssetPredicate())
                .Where(a => requested.Contains(a.Id) && a.DeletedAt == null)
                .Select(a => a.Id)
                .ToListAsync(ct))
            .ToHashSet();
        var added = requested.Where(readable.Contains).ToList(); // in the order asked

        var now = DateTime.UtcNow;
        var album = new Album
        {
            Name = name,
            OwnerId = userId,
            CreatedAt = now,
            UpdatedAt = now,
            CoverAssetId = added.Count > 0 ? added[0] : null
        };
        dbContext.Albums.Add(album);
        var order = 0;
        foreach (var assetId in added)
            dbContext.AlbumAssets.Add(new AlbumAsset { Album = album, AssetId = assetId, Order = ++order });

        var link = new SharedLink
        {
            Token = Guid.NewGuid().ToString("N"),
            Album = album,
            CreatedById = userId,
            ExpiresAt = request.ExpiresAt,
            PasswordHash = !string.IsNullOrWhiteSpace(request.Password)
                ? SharePasswordHasher.Hash(request.Password)
                : null,
            AllowDownload = request.AllowDownload,
            MaxViews = request.MaxViews,
            AllowUpload = request.AllowUpload
        };
        dbContext.SharedLinks.Add(link);

        // One SaveChanges: EF wraps it in a single transaction.
        await dbContext.SaveChangesAsync(ct);
        cache.Remove($"albums:{userId}");

        var publicBase = await CreateShareEndpoint.ResolvePublicBaseUrlAsync(settingsService, httpContext);
        return TypedResults.Ok(new ShareAssetsResponse(
            album.Id, added.Count, requested.Count - added.Count,
            CreateShareEndpoint.ToResponse(link, publicBase)));
    }
}

/// <summary>The photos to share, the new album's name and the link's options
/// (the same as <see cref="CreateShareRequest"/>).</summary>
public class ShareAssetsRequest
{
    public string Name { get; set; } = string.Empty;
    public List<Guid> AssetIds { get; set; } = new();
    public DateTime? ExpiresAt { get; set; }
    public string? Password { get; set; }
    public bool AllowDownload { get; set; } = true;
    public int? MaxViews { get; set; }
    public bool AllowUpload { get; set; } = false;
}

/// <param name="AlbumId">The album made for the photos.</param>
/// <param name="Added">Photos that went in.</param>
/// <param name="Skipped">Photos left out: not found, in the trash or not readable.</param>
/// <param name="Link">The album's public link.</param>
public sealed record ShareAssetsResponse(Guid AlbumId, int Added, int Skipped, ShareLinkResponse Link);
