using System.Net;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Share;

/// <summary>
/// "My links": <c>GET /api/share/sent</c> lists the active links by default
/// (what the apps already expect), the expired and used-up ones on request, and
/// <c>DELETE /api/share/sent/inactive</c> clears those in one go.
/// </summary>
public sealed class SentSharesTests : IntegrationTestBase
{
    public SentSharesTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record SentLink(string Token, bool IsExpired, bool ViewLimitReached);
    private sealed record DeleteResp(int Deleted);

    private Task<Guid> CreateAlbumAsync(Guid ownerId) => WithDbContextAsync(async db =>
    {
        var album = new Album { Name = "Album", OwnerId = ownerId };
        db.Albums.Add(album);
        await db.SaveChangesAsync();
        return album.Id;
    });

    private Task<string> CreateLinkAsync(Guid albumId, Guid ownerId, DateTime? expiresAt = null, int? maxViews = null, int views = 0)
    {
        var token = Guid.NewGuid().ToString("N");
        return WithDbContextAsync(async db =>
        {
            db.SharedLinks.Add(new SharedLink
            {
                Token = token,
                AlbumId = albumId,
                CreatedById = ownerId,
                ExpiresAt = expiresAt,
                MaxViews = maxViews,
                ViewCount = views
            });
            await db.SaveChangesAsync();
            return token;
        });
    }

    private sealed record Links(string Active, string Expired, string UsedUp, string LastView);

    private async Task<Links> SeedAsync(Guid ownerId)
    {
        var albumId = await CreateAlbumAsync(ownerId);
        return new Links(
            Active: await CreateLinkAsync(albumId, ownerId, expiresAt: DateTime.UtcNow.AddDays(1)),
            Expired: await CreateLinkAsync(albumId, ownerId, expiresAt: DateTime.UtcNow.AddDays(-1)),
            UsedUp: await CreateLinkAsync(albumId, ownerId, maxViews: 3, views: 3),
            LastView: await CreateLinkAsync(albumId, ownerId, maxViews: 3, views: 2));
    }

    [Fact]
    public async Task List_ByDefault_OnlyHasActiveLinks()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var links = await SeedAsync(user.Id);

        var sent = await client.GetFromJsonAsync<List<SentLink>>("/api/share/sent");

        Assert.Equal(
            new[] { links.Active, links.LastView }.Order(),
            sent!.Select(l => l.Token).Order());
        Assert.All(sent!, l => Assert.False(l.IsExpired || l.ViewLimitReached));
    }

    [Fact]
    public async Task List_WithInactive_FlagsWhyEachLinkStoppedWorking()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var links = await SeedAsync(user.Id);

        var sent = (await client.GetFromJsonAsync<List<SentLink>>("/api/share/sent?includeInactive=true"))!
            .ToDictionary(l => l.Token);

        Assert.Equal(4, sent.Count);
        Assert.Equal(new SentLink(links.Active, false, false), sent[links.Active]);
        Assert.Equal(new SentLink(links.Expired, true, false), sent[links.Expired]);
        Assert.Equal(new SentLink(links.UsedUp, false, true), sent[links.UsedUp]);
        Assert.Equal(new SentLink(links.LastView, false, false), sent[links.LastView]);
    }

    [Fact]
    public async Task DeleteInactive_RemovesOnlyTheCallersInactiveLinks()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var links = await SeedAsync(user.Id);
        var other = await CreateUserAsync();
        var othersExpired = await CreateLinkAsync(await CreateAlbumAsync(other.Id), other.Id, expiresAt: DateTime.UtcNow.AddDays(-1));

        var response = await client.DeleteAsync("/api/share/sent/inactive");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal(2, (await response.Content.ReadFromJsonAsync<DeleteResp>())!.Deleted);

        var remaining = await WithDbContextAsync(db => db.SharedLinks.Select(l => l.Token).ToListAsync());
        Assert.Equal(
            new[] { links.Active, links.LastView, othersExpired }.Order(),
            remaining.Order());
    }

    [Fact]
    public async Task DeleteInactive_WithNothingToDelete_ReturnsZero()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        var response = await client.DeleteAsync("/api/share/sent/inactive");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal(0, (await response.Content.ReadFromJsonAsync<DeleteResp>())!.Deleted);
    }

    [Fact]
    public async Task DeleteInactive_RequiresAuthentication()
    {
        var response = await CreateClient().DeleteAsync("/api/share/sent/inactive");
        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }
}
