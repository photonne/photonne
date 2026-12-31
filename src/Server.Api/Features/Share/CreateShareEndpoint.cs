using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.Share;

public class CreateShareEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapPost("/api/share", Handle)
            .WithName("CreateShareLink")
            .WithTags("Share")
            .WithDescription("Creates a public share link for an asset or album")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<ShareLinkResponse>, UnauthorizedHttpResult, BadRequest<ApiError>, NotFound<ApiError>, ForbidHttpResult>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromBody] CreateShareRequest request,
        ClaimsPrincipal user,
        HttpContext httpContext,
        CancellationToken ct)
    {
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (!Guid.TryParse(userIdClaim?.Value, out var userId))
            return TypedResults.Unauthorized();

        if (request.AlbumId == null)
            return TypedResults.BadRequest(new ApiError("AlbumId is required", "album_id_required"));

        // Verify ownership / access
        if (request.AlbumId.HasValue)
        {
            var album = await dbContext.Albums
                .Include(a => a.Permissions)
                .FirstOrDefaultAsync(a => a.Id == request.AlbumId, ct);
            if (album == null) return TypedResults.NotFound(new ApiError("Album not found", "album_not_found"));
            var canShare = album.OwnerId == userId ||
                           album.Permissions.Any(p => p.UserId == userId && p.CanWrite);
            if (!canShare) return TypedResults.Forbid();
        }

        var link = new SharedLink
        {
            Token = Guid.NewGuid().ToString("N"),
            AlbumId = request.AlbumId,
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
        await dbContext.SaveChangesAsync(ct);

        var publicBase = await ResolvePublicBaseUrlAsync(settingsService, httpContext);
        return TypedResults.Ok(ToResponse(link, publicBase));
    }

    /// <summary>
    /// Resolves the public base URL for share links. Prefers the admin-configured
    /// <c>ServerSettings.PublicUrl</c>; falls back to the current request's base URL.
    /// </summary>
    internal static async Task<string> ResolvePublicBaseUrlAsync(
        SettingsService settingsService, HttpContext httpContext)
    {
        var configured = await settingsService.GetSettingAsync(
            "ServerSettings.PublicUrl", Guid.Empty, "");

        if (!string.IsNullOrWhiteSpace(configured))
            return configured.TrimEnd('/');

        var request = httpContext.Request;
        return $"{request.Scheme}://{request.Host.Value}{request.PathBase}".TrimEnd('/');
    }

    internal static ShareLinkResponse ToResponse(SharedLink link, string publicBaseUrl = "") => new()
    {
        Token = link.Token,
        AlbumId = link.AlbumId,
        CreatedAt = link.CreatedAt,
        ExpiresAt = link.ExpiresAt,
        HasPassword = link.PasswordHash != null,
        AllowDownload = link.AllowDownload,
        MaxViews = link.MaxViews,
        ViewCount = link.ViewCount,
        AllowUpload = link.AllowUpload,
        UploadCount = link.UploadCount,
        ShareUrl = !string.IsNullOrEmpty(publicBaseUrl)
            ? $"{publicBaseUrl}/share/{link.Token}"
            : $"/share/{link.Token}"
    };
}

public class CreateShareRequest
{
    public Guid? AlbumId { get; set; }
    public DateTime? ExpiresAt { get; set; }
    public string? Password { get; set; }
    public bool AllowDownload { get; set; } = true;
    public int? MaxViews { get; set; }
    public bool AllowUpload { get; set; } = false;
}

public class ShareLinkResponse
{
    public string Token { get; set; } = string.Empty;
    public Guid? AlbumId { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime? ExpiresAt { get; set; }
    public bool HasPassword { get; set; }
    public bool AllowDownload { get; set; } = true;
    public int? MaxViews { get; set; }
    public int ViewCount { get; set; }
    public bool AllowUpload { get; set; }
    public int UploadCount { get; set; }
    /// <summary>
    /// Absolute URL (based on <c>ServerSettings.PublicUrl</c> when configured, otherwise
    /// the current request's base URL) that end users can open to view the shared content.
    /// </summary>
    public string ShareUrl { get; set; } = string.Empty;
}
