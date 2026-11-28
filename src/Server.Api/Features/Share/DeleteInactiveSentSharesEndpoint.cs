using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Interfaces;

namespace Photonne.Server.Api.Features.Share;

/// <summary>Deletes, in one go, the current user's share links that no longer
/// open: the expired ones and those that reached their view limit. Active
/// links are left alone, and so are other users' links. Each link goes the way
/// <see cref="RevokeShareEndpoint"/> takes it.</summary>
public class DeleteInactiveSentSharesEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapDelete("/api/share/sent/inactive", Handle)
            .WithName("DeleteInactiveSentShareLinks")
            .WithTags("Share")
            .WithDescription("Deletes the current user's expired share links and those that reached their view limit")
            .RequireAuthorization();
    }

    private static async Task<Results<Ok<DeleteInactiveSharesResponse>, UnauthorizedHttpResult>> Handle(
        [FromServices] ApplicationDbContext dbContext,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (!Guid.TryParse(userIdClaim?.Value, out var userId))
            return TypedResults.Unauthorized();

        // Filtered in C#, like the listing, to avoid Npgsql DateTime kind issues.
        var now = DateTime.UtcNow;
        var inactive = (await dbContext.SharedLinks
                .Where(l => l.CreatedById == userId && (l.ExpiresAt != null || l.MaxViews != null))
                .ToListAsync(ct))
            .Where(l => GetSentSharesEndpoint.IsExpired(l, now) || GetSentSharesEndpoint.ViewLimitReached(l))
            .ToList();

        if (inactive.Count > 0)
        {
            dbContext.SharedLinks.RemoveRange(inactive);
            await dbContext.SaveChangesAsync(ct);
        }

        return TypedResults.Ok(new DeleteInactiveSharesResponse(inactive.Count));
    }
}

/// <summary>How many share links were deleted.</summary>
public sealed record DeleteInactiveSharesResponse(int Deleted);
