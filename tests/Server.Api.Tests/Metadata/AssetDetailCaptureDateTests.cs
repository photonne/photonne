using System.Net.Http.Json;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Metadata;

/// <summary>
/// The asset detail says where the capture date came from and whether a date
/// edit could reach the file, so the date editor doesn't have to ask the
/// suggestion endpoint or guess.
/// </summary>
public sealed class AssetDetailCaptureDateTests : IntegrationTestBase
{
    public AssetDetailCaptureDateTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record DetailBody(Guid Id, string CapturedAtSource, bool CanEdit, bool IsReadOnly, bool CanWriteDateToFile);

    private Task<Guid> CreateAssetAsync(TestUser owner, CaptureDateSource source, bool externalLibrary = false) =>
        WithDbContextAsync(async db =>
        {
            var name = $"{Guid.NewGuid():N}.jpg";
            var asset = new Asset
            {
                FileName = name,
                FullPath = $"/assets/users/{owner.Username}/{name}",
                FileSize = 3,
                Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                Type = AssetType.Image,
                Extension = "jpg",
                FileCreatedAt = new DateTime(2024, 6, 12, 18, 42, 0),
                FileModifiedAt = new DateTime(2024, 6, 12, 18, 42, 0),
                CapturedAt = new DateTime(2024, 6, 12, 18, 42, 0),
                CapturedAtSource = source,
                OwnerId = owner.Id,
                ExternalLibrary = externalLibrary
                    ? new ExternalLibrary { Name = "NAS", Path = "/data/nas", OwnerId = owner.Id }
                    : null
            };
            db.Assets.Add(asset);
            await db.SaveChangesAsync();
            return asset.Id;
        });

    [Theory]
    [InlineData(CaptureDateSource.FileSystem, "FileSystem")]
    [InlineData(CaptureDateSource.Inferred, "Inferred")]
    [InlineData(CaptureDateSource.Exif, "Exif")]
    [InlineData(CaptureDateSource.Manual, "Manual")]
    public async Task Detail_SaysWhereTheCaptureDateCameFrom(CaptureDateSource source, string expected)
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var assetId = await CreateAssetAsync(user, source);

        var detail = await client.GetFromJsonAsync<DetailBody>($"/api/assets/{assetId}");

        Assert.Equal(expected, detail!.CapturedAtSource);
    }

    [Fact]
    public async Task OwnPhoto_CanTakeTheDateInTheFile()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var assetId = await CreateAssetAsync(user, CaptureDateSource.Exif);

        var detail = await client.GetFromJsonAsync<DetailBody>($"/api/assets/{assetId}");

        Assert.True(detail!.CanEdit);
        Assert.True(detail.CanWriteDateToFile);
    }

    [Fact]
    public async Task ExternalLibraryPhoto_KeepsTheDateInTheDatabaseOnly()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var assetId = await CreateAssetAsync(user, CaptureDateSource.Exif, externalLibrary: true);

        var detail = await client.GetFromJsonAsync<DetailBody>($"/api/assets/{assetId}");

        Assert.True(detail!.IsReadOnly);
        Assert.False(detail.CanWriteDateToFile);
    }
}
