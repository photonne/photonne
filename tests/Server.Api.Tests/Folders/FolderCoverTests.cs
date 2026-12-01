using System.Net;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Folders;

/// <summary>
/// PUT/DELETE /api/folders/{id}/cover: a folder's cover is its newest photo
/// unless one of its photos was chosen. The chosen one shows in the list, the
/// detail and the trees, only counts while it is still a live photo of the
/// folder, and clearing it goes back to the automatic one.
/// </summary>
public sealed class FolderCoverTests : IntegrationTestBase
{
    public FolderCoverTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record FolderDto(Guid Id, Guid? FirstAssetId, bool HasCustomCover, List<FolderDto>? SubFolders);
    private sealed record CoverBody(Guid FolderId, Guid? FirstAssetId, bool HasCustomCover);

    private Task<Guid> CreateFolderAsync(string path, Guid? parentId = null) =>
        WithDbContextAsync(async db =>
        {
            var folder = new Folder { Path = path, Name = path.Split('/').Last(), ParentFolderId = parentId };
            db.Folders.Add(folder);
            await db.SaveChangesAsync();
            return folder.Id;
        });

    private Task<Guid> CreateAssetAsync(TestUser owner, Guid folderId, string folderPath, DateTime scannedAt) =>
        WithDbContextAsync(async db =>
        {
            var fileName = Guid.NewGuid().ToString("N")[..8] + ".jpg";
            var asset = new Asset
            {
                FileName = fileName,
                FullPath = $"{folderPath}/{fileName}",
                FileSize = 1,
                Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                Type = AssetType.Image,
                Extension = "jpg",
                FileCreatedAt = scannedAt,
                FileModifiedAt = scannedAt,
                CapturedAt = scannedAt,
                ScannedAt = scannedAt,
                OwnerId = owner.Id,
                FolderId = folderId
            };
            db.Assets.Add(asset);
            await db.SaveChangesAsync();
            return asset.Id;
        });

    private static FolderDto? Find(IEnumerable<FolderDto> folders, Guid id)
    {
        foreach (var folder in folders)
        {
            if (folder.Id == id) return folder;
            if (folder.SubFolders is { } subs && Find(subs, id) is { } found) return found;
        }
        return null;
    }

    private async Task<(TestUser Alice, HttpClient Client, Guid FolderId, Guid Older, Guid Newest, string Path)> FolderWithTwoPhotosAsync()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var path = $"/assets/users/{alice.Username}/Viajes";
        var folderId = await CreateFolderAsync(path);
        var start = new DateTime(2026, 1, 1, 0, 0, 0, DateTimeKind.Utc);
        var older = await CreateAssetAsync(alice, folderId, path, start);
        var newest = await CreateAssetAsync(alice, folderId, path, start.AddDays(1));
        return (alice, client, folderId, older, newest, path);
    }

    [Fact]
    public async Task ChosenCover_ShowsInListDetailAndTree()
    {
        var (_, client, folderId, older, newest, _) = await FolderWithTwoPhotosAsync();

        var before = await client.GetFromJsonAsync<FolderDto>($"/api/folders/{folderId}");
        Assert.Equal(newest, before!.FirstAssetId);
        Assert.False(before.HasCustomCover);

        var response = await client.PutAsJsonAsync($"/api/folders/{folderId}/cover", new { assetId = older });
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<CoverBody>();
        Assert.Equal(older, body!.FirstAssetId);
        Assert.True(body.HasCustomCover);

        var detail = await client.GetFromJsonAsync<FolderDto>($"/api/folders/{folderId}");
        Assert.Equal(older, detail!.FirstAssetId);
        Assert.True(detail.HasCustomCover);

        foreach (var url in new[] { "/api/folders", "/api/folders/tree" })
        {
            var folder = Find((await client.GetFromJsonAsync<List<FolderDto>>(url))!, folderId);
            Assert.Equal(older, folder!.FirstAssetId);
            Assert.True(folder.HasCustomCover);
        }
    }

    [Fact]
    public async Task ClearingTheCover_GoesBackToTheNewestPhoto()
    {
        var (_, client, folderId, older, newest, _) = await FolderWithTwoPhotosAsync();
        await client.PutAsJsonAsync($"/api/folders/{folderId}/cover", new { assetId = older });

        var response = await client.DeleteAsync($"/api/folders/{folderId}/cover");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<CoverBody>();
        Assert.Equal(newest, body!.FirstAssetId);
        Assert.False(body.HasCustomCover);
        var detail = await client.GetFromJsonAsync<FolderDto>($"/api/folders/{folderId}");
        Assert.Equal(newest, detail!.FirstAssetId);
        Assert.False(detail.HasCustomCover);
    }

    [Fact]
    public async Task ACoverThatLeftTheFolder_FallsBackToTheAutomaticOne()
    {
        var (_, client, folderId, older, newest, _) = await FolderWithTwoPhotosAsync();
        await client.PutAsJsonAsync($"/api/folders/{folderId}/cover", new { assetId = older });

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.FirstAsync(a => a.Id == older);
            asset.DeletedAt = DateTime.UtcNow;
            await db.SaveChangesAsync();
            return 0;
        });

        var detail = await client.GetFromJsonAsync<FolderDto>($"/api/folders/{folderId}");
        Assert.Equal(newest, detail!.FirstAssetId);
        Assert.False(detail.HasCustomCover);
    }

    [Fact]
    public async Task APhotoFromAnotherFolder_IsRefused()
    {
        var (alice, client, folderId, _, _, path) = await FolderWithTwoPhotosAsync();
        var childPath = $"{path}/Roma";
        var childId = await CreateFolderAsync(childPath, folderId);
        var childPhoto = await CreateAssetAsync(alice, childId, childPath, DateTime.UtcNow);

        var response = await client.PutAsJsonAsync($"/api/folders/{folderId}/cover", new { assetId = childPhoto });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task SomeoneWhoCantSeeTheFolder_CantChangeItsCover()
    {
        var (_, _, folderId, older, _, _) = await FolderWithTwoPhotosAsync();
        var (_, bob) = await CreateAuthenticatedUserAsync();

        Assert.Equal(HttpStatusCode.NotFound,
            (await bob.PutAsJsonAsync($"/api/folders/{folderId}/cover", new { assetId = older })).StatusCode);
        Assert.Equal(HttpStatusCode.NotFound,
            (await bob.DeleteAsync($"/api/folders/{folderId}/cover")).StatusCode);
    }
}
