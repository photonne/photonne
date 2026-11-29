using System.IO.Compression;
using System.Net;
using System.Net.Http.Json;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Assets;

/// <summary>
/// The trash offers "Download" on a selection. A photo in one's own trash is
/// still one's own file (it lives under /assets/users/{me}/_trash), so the ZIP
/// carries it, under the name it had before it was trashed.
/// </summary>
public sealed class TrashDownloadTests : IntegrationTestBase
{
    public TrashDownloadTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record IdsRequest(List<Guid> AssetIds);

    private async Task<Guid> CreatePhotoAsync(TestUser owner, string fileName, byte[] bytes)
    {
        var directory = Path.Combine(Factory.InternalAssetsPath, "users", owner.Username, "Camera");
        Directory.CreateDirectory(directory);
        await File.WriteAllBytesAsync(Path.Combine(directory, fileName), bytes);
        return await WithDbContextAsync(async db =>
        {
            var asset = new Asset
            {
                FileName = fileName,
                FullPath = $"/assets/users/{owner.Username}/Camera/{fileName}",
                FileSize = bytes.Length,
                Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                Type = AssetType.Image,
                Extension = ".jpg",
                FileCreatedAt = DateTime.UtcNow,
                FileModifiedAt = DateTime.UtcNow,
                CapturedAt = DateTime.UtcNow,
                OwnerId = owner.Id
            };
            db.Assets.Add(asset);
            await db.SaveChangesAsync();
            return asset.Id;
        });
    }

    private static async Task<List<(string Name, byte[] Bytes)>> EntriesAsync(HttpResponseMessage response)
    {
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        using var archive = new ZipArchive(new MemoryStream(await response.Content.ReadAsByteArrayAsync()), ZipArchiveMode.Read);
        return archive.Entries.Select(e =>
        {
            using var stream = e.Open();
            using var copy = new MemoryStream();
            stream.CopyTo(copy);
            return (e.FullName, copy.ToArray());
        }).ToList();
    }

    [Fact]
    public async Task Zip_OfMyTrash_CarriesThePhotosUnderTheirOriginalNames()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var first = await CreatePhotoAsync(alice, "IMG_1.jpg", [1, 2, 3]);
        var second = await CreatePhotoAsync(alice, "IMG_2.jpg", [4, 5]);
        var trashed = await client.PostAsJsonAsync("/api/assets/delete", new IdsRequest([first, second]));
        Assert.True(trashed.IsSuccessStatusCode);

        var response = await client.PostAsJsonAsync("/api/assets/download-zip", new IdsRequest([first, second]));

        var entries = await EntriesAsync(response);
        Assert.Equal(["IMG_1.jpg", "IMG_2.jpg"], entries.Select(e => e.Name).Order());
        Assert.Equal(new byte[] { 1, 2, 3 }, entries.Single(e => e.Name == "IMG_1.jpg").Bytes);
    }

    [Fact]
    public async Task Zip_OfAnotherUsersTrash_IsForbidden()
    {
        var (alice, aliceClient) = await CreateAuthenticatedUserAsync();
        var (_, bobClient) = await CreateAuthenticatedUserAsync();
        var photo = await CreatePhotoAsync(alice, "IMG_3.jpg", [9]);
        await aliceClient.PostAsJsonAsync("/api/assets/delete", new IdsRequest([photo]));

        var response = await bobClient.PostAsJsonAsync("/api/assets/download-zip", new IdsRequest([photo]));

        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    [Fact]
    public async Task SingleDownload_OfMyTrash_Works()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var photo = await CreatePhotoAsync(alice, "IMG_4.jpg", [7, 7]);
        await client.PostAsJsonAsync("/api/assets/delete", new IdsRequest([photo]));

        var response = await client.GetAsync($"/api/assets/{photo}/content?download=true");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal(new byte[] { 7, 7 }, await response.Content.ReadAsByteArrayAsync());
    }
}
