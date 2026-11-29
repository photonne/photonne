using System.Net;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Share;

/// <summary>
/// POST /api/share/assets: loose photos shared as a link go into a new album
/// and get its link in one request. Only photos the caller can read go in, and
/// a request that fails leaves no album behind.
/// </summary>
public sealed class ShareAssetsTests : IntegrationTestBase
{
    public ShareAssetsTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record LinkBody(string Token, Guid? AlbumId, bool HasPassword, bool AllowDownload, int? MaxViews, bool AllowUpload, string ShareUrl);
    private sealed record ShareBody(Guid AlbumId, int Added, int Skipped, LinkBody Link);

    private Task<Guid> PhotoAsync(TestUser owner, bool trashed = false) => WithDbContextAsync(async db =>
    {
        var name = $"{Guid.NewGuid():N}.jpg";
        var asset = new Asset
        {
            FileName = name,
            FullPath = $"/assets/users/{owner.Username}/{name}",
            FileSize = 1,
            Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
            Type = AssetType.Image,
            Extension = "jpg",
            FileCreatedAt = DateTime.UtcNow,
            FileModifiedAt = DateTime.UtcNow,
            OwnerId = owner.Id,
            DeletedAt = trashed ? DateTime.UtcNow : null
        };
        db.Assets.Add(asset);
        await db.SaveChangesAsync();
        return asset.Id;
    });

    [Fact]
    public async Task Share_PutsThePhotosInANewAlbum_AndReturnsItsLink()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var (bob, _) = await CreateAuthenticatedUserAsync();
        var first = await PhotoAsync(alice);
        var second = await PhotoAsync(alice);
        var trashed = await PhotoAsync(alice, trashed: true);
        var bobs = await PhotoAsync(bob);

        var response = await client.PostAsJsonAsync("/api/share/assets", new
        {
            name = "  Vacaciones  ",
            assetIds = new[] { second, first, trashed, bobs, first },
            password = "secreto",
            allowDownload = false,
            maxViews = 10
        });

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = (await response.Content.ReadFromJsonAsync<ShareBody>())!;
        Assert.Equal(2, body.Added);
        Assert.Equal(2, body.Skipped); // trashed and someone else's; the repeat counts once
        Assert.Equal(body.AlbumId, body.Link.AlbumId);
        Assert.True(body.Link.HasPassword);
        Assert.False(body.Link.AllowDownload);
        Assert.Equal(10, body.Link.MaxViews);
        Assert.EndsWith($"/share/{body.Link.Token}", body.Link.ShareUrl);

        await WithDbContextAsync(async db =>
        {
            var album = await db.Albums.AsNoTracking().SingleAsync(a => a.Id == body.AlbumId);
            Assert.Equal("Vacaciones", album.Name);
            Assert.Equal(alice.Id, album.OwnerId);
            Assert.Equal(second, album.CoverAssetId);
            var members = await db.AlbumAssets.AsNoTracking().Where(aa => aa.AlbumId == album.Id)
                .OrderBy(aa => aa.Order).Select(aa => aa.AssetId).ToListAsync();
            Assert.Equal(new[] { second, first }, members); // in the order asked
            Assert.True(await db.SharedLinks.AnyAsync(l => l.Token == body.Link.Token && l.AlbumId == album.Id));
        });
    }

    [Fact]
    public async Task Share_WithoutPhotos_MakesAnEmptyAlbum_ForAPhotoRequest()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        var response = await client.PostAsJsonAsync("/api/share/assets", new
        {
            name = "Fotos de la boda",
            assetIds = Array.Empty<Guid>(),
            allowUpload = true
        });

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = (await response.Content.ReadFromJsonAsync<ShareBody>())!;
        Assert.Equal(0, body.Added);
        Assert.True(body.Link.AllowUpload);
    }

    [Theory]
    [InlineData("   ", "album_name_required")]
    [InlineData(null, "album_name_too_long")]
    public async Task Share_WithABadName_LeavesNothingBehind(string? name, string code)
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var photo = await PhotoAsync(alice);

        var response = await client.PostAsJsonAsync("/api/share/assets", new
        {
            name = name ?? new string('x', 201),
            assetIds = new[] { photo }
        });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
        Assert.Contains(code, await response.Content.ReadAsStringAsync());
        Assert.False(await WithDbContextAsync(db => db.Albums.AnyAsync(a => a.OwnerId == alice.Id)));
        Assert.False(await WithDbContextAsync(db => db.SharedLinks.AnyAsync(l => l.CreatedById == alice.Id)));
    }

    [Fact]
    public async Task Share_RequiresAuthentication()
    {
        var response = await CreateClient().PostAsJsonAsync("/api/share/assets", new { name = "x", assetIds = Array.Empty<Guid>() });
        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }
}
