using System.Net.Http.Json;
using Pgvector;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.People;

/// <summary>
/// The viewer's related strips (photos of the same person, photos of the same
/// day) carry when each Small thumbnail was made, like the timeline, so the
/// client can tell a regenerated thumbnail from the one it has cached.
/// </summary>
public sealed class RelatedAssetsThumbnailVersionTests : IntegrationTestBase
{
    public RelatedAssetsThumbnailVersionTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record Item(Guid Id, bool HasThumbnails, DateTime? ThumbnailsGeneratedAt);
    private sealed record Page(int Total, List<Item> Items);

    private static readonly DateTime Day = new(2026, 7, 14, 10, 0, 0, DateTimeKind.Utc);
    private static readonly DateTime Generated = new(2026, 8, 1, 9, 30, 0, DateTimeKind.Utc);

    private sealed record Seed(Guid PersonId, Guid WithThumbnail, Guid WithoutThumbnail, Guid Other);

    private Task<Seed> SeedAsync(TestUser owner) => WithDbContextAsync(async db =>
    {
        var path = $"/assets/users/{owner.Username}/Viajes";
        var folder = new Folder { Path = path, Name = "Viajes" };
        var person = new Person { OwnerId = owner.Id, Name = "Ana" };
        db.Folders.Add(folder);
        db.People.Add(person);

        Asset NewAsset(int minutes, bool withThumbnail, bool withFace)
        {
            var name = $"{Guid.NewGuid():N}.jpg";
            var asset = new Asset
            {
                FileName = name,
                FullPath = $"{path}/{name}",
                FileSize = 1,
                Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                Type = AssetType.Image,
                Extension = "jpg",
                FileCreatedAt = Day,
                FileModifiedAt = Day,
                CapturedAt = Day.AddMinutes(minutes),
                OwnerId = owner.Id,
                Folder = folder
            };
            db.Assets.Add(asset);
            if (withThumbnail)
            {
                db.AssetThumbnails.Add(new AssetThumbnail
                {
                    Asset = asset, Size = ThumbnailSize.Small, FilePath = $"/thumbs/{name}", CreatedAt = Generated
                });
            }
            if (withFace)
            {
                var face = new Face
                {
                    Asset = asset,
                    BoundingBoxX = 0.1f, BoundingBoxY = 0.1f, BoundingBoxW = 0.2f, BoundingBoxH = 0.2f,
                    Confidence = 0.99f,
                    Embedding = new Vector(new float[512])
                };
                db.Faces.Add(face);
                db.UserFaceAssignments.Add(new UserFaceAssignment { Face = face, UserId = owner.Id, Person = person });
            }
            return asset;
        }

        var withThumbnail = NewAsset(1, withThumbnail: true, withFace: true);
        var withoutThumbnail = NewAsset(2, withThumbnail: false, withFace: true);
        var other = NewAsset(3, withThumbnail: false, withFace: false);
        await db.SaveChangesAsync();
        return new Seed(person.Id, withThumbnail.Id, withoutThumbnail.Id, other.Id);
    });

    private static void AssertVersions(Seed seed, IEnumerable<Item> items)
    {
        var byId = items.ToDictionary(i => i.Id);
        Assert.True(byId[seed.WithThumbnail].HasThumbnails);
        Assert.Equal(Generated, byId[seed.WithThumbnail].ThumbnailsGeneratedAt!.Value.ToUniversalTime());
        Assert.False(byId[seed.WithoutThumbnail].HasThumbnails);
        Assert.Null(byId[seed.WithoutThumbnail].ThumbnailsGeneratedAt);
    }

    [Fact]
    public async Task PersonAssets_CarryTheThumbnailVersion()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var seed = await SeedAsync(alice);

        var page = await client.GetFromJsonAsync<Page>($"/api/search/people/{seed.PersonId}/assets");

        Assert.Equal(2, page!.Total);
        AssertVersions(seed, page.Items);
    }

    [Fact]
    public async Task SameDayAssets_CarryTheThumbnailVersion()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var seed = await SeedAsync(alice);

        var page = await client.GetFromJsonAsync<Page>($"/api/assets/{seed.Other}/same-day");

        Assert.Equal(2, page!.Total);
        AssertVersions(seed, page.Items);
    }
}
