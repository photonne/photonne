using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.Share;

/// <summary>Returns the public share links sent by the current user: the
/// active ones by default, and with <c>includeInactive=true</c> also the
/// expired ones and those that ran out of views, so a client can list them for
/// cleaning up (<see cref="DeleteInactiveSentSharesEndpoint"/>).</summary>
public class GetSentSharesEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapGet("/api/share/sent", Handle)
            .WithName("GetSentShareLinks")
            .WithTags("Share")
            .WithDescription("Lists the active public share links created by the current user; with includeInactive=true, also the expired ones and those that reached their view limit")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<List<SentShareLinkDto>>, UnauthorizedHttpResult>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        ClaimsPrincipal user,
        HttpContext httpContext,
        CancellationToken ct,
        [FromQuery] bool includeInactive = false)
    {
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (!Guid.TryParse(userIdClaim?.Value, out var userId))
            return TypedResults.Unauthorized();

        var allLinks = await dbContext.SharedLinks
            .Include(l => l.Asset)
            .Include(l => l.Album)
                .ThenInclude(a => a!.AlbumAssets.OrderBy(aa => aa.Order).Take(1))
            .Where(l => l.CreatedById == userId)
            .OrderByDescending(l => l.CreatedAt)
            .ToListAsync(ct);

        // Filter in C# to avoid Npgsql DateTime kind issues
        var now = DateTime.UtcNow;
        var links = includeInactive
            ? allLinks
            : allLinks.Where(l => !IsExpired(l, now) && !ViewLimitReached(l)).ToList();

        var publicBase = await CreateShareEndpoint.ResolvePublicBaseUrlAsync(settingsService, httpContext);

        var result = links.Select(l =>
        {
            string? albumCoverUrl = null;
            if (l.Album != null)
            {
                var coverId = l.Album.CoverAssetId ?? l.Album.AlbumAssets.FirstOrDefault()?.AssetId;
                if (coverId.HasValue)
                    albumCoverUrl = $"/api/assets/{coverId}/thumbnail?size=Medium";
            }

            return new SentShareLinkDto
            {
                Token = l.Token,
                CreatedAt = l.CreatedAt,
                ExpiresAt = l.ExpiresAt,
                HasPassword = l.PasswordHash != null,
                AllowDownload = l.AllowDownload,
                MaxViews = l.MaxViews,
                ViewCount = l.ViewCount,
                AllowUpload = l.AllowUpload,
                UploadCount = l.UploadCount,
                AssetId = l.AssetId,
                AssetFileName = l.Asset?.FileName,
                AssetType = l.Asset?.Type.ToString(),
                AssetThumbnailUrl = l.AssetId.HasValue ? $"/api/assets/{l.AssetId}/thumbnail?size=Medium" : null,
                AlbumId = l.AlbumId,
                AlbumName = l.Album?.Name,
                AlbumCoverUrl = albumCoverUrl,
                ShareUrl = $"{publicBase}/share/{l.Token}",
                IsExpired = IsExpired(l, now),
                ViewLimitReached = ViewLimitReached(l)
            };
        }).ToList();

        return TypedResults.Ok(result);
    }

    internal static bool IsExpired(SharedLink link, DateTime now) =>
        link.ExpiresAt != null && link.ExpiresAt <= now;

    internal static bool ViewLimitReached(SharedLink link) =>
        link.MaxViews != null && link.ViewCount >= link.MaxViews;
}

public class SentShareLinkDto
{
    public string Token { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
    public DateTime? ExpiresAt { get; set; }
    public bool HasPassword { get; set; }
    public bool AllowDownload { get; set; } = true;
    public int? MaxViews { get; set; }
    public int ViewCount { get; set; }
    public bool AllowUpload { get; set; }
    public int UploadCount { get; set; }
    public Guid? AssetId { get; set; }
    public string? AssetFileName { get; set; }
    public string? AssetType { get; set; }
    public string? AssetThumbnailUrl { get; set; }
    public Guid? AlbumId { get; set; }
    public string? AlbumName { get; set; }
    public string? AlbumCoverUrl { get; set; }
    /// <summary>
    /// Absolute URL (based on <c>ServerSettings.PublicUrl</c> when configured, otherwise
    /// the current request's base URL) that end users can open to view the shared content.
    /// </summary>
    public string ShareUrl { get; set; } = string.Empty;
    /// <summary>The link's <see cref="ExpiresAt"/> has passed: it no longer opens.</summary>
    public bool IsExpired { get; set; }
    /// <summary>The link reached <see cref="MaxViews"/>: it no longer opens.</summary>
    public bool ViewLimitReached { get; set; }
}
