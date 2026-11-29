using System.Net;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Pgvector;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Albums;

/// <summary>
/// The batch endpoints behind the SPA's multi-select actions on albums,
/// folders and a person's photos: each id goes as its single-item endpoint
/// would, a failure doesn't stop the rest, and the answer says which went
/// and why the others didn't.
/// </summary>
public sealed class BatchOperationsTests : IntegrationTestBase
{
    public BatchOperationsTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record Failure(Guid Id, string Code);
    private sealed record Batch(List<Guid> Succeeded, List<Failure> Failed);

    private Task<Guid> AlbumAsync(TestUser owner, string name) => WithDbContextAsync(async db =>
    {
        var album = new Album { Name = name, OwnerId = owner.Id };
        db.Albums.Add(album);
        await db.SaveChangesAsync();
        return album.Id;
    });

    private Task ShareAlbumAsync(Guid albumId, TestUser with) => WithDbContextAsync(async db =>
    {
        db.AlbumPermissions.Add(new AlbumPermission { AlbumId = albumId, UserId = with.Id, CanRead = true });
        await db.SaveChangesAsync();
    });

    private async Task<Guid> FolderAsync(TestUser owner, string relative, Guid? parentId = null)
    {
        Directory.CreateDirectory(Path.Combine(Factory.InternalAssetsPath, "users", owner.Username, relative));
        return await WithDbContextAsync(async db =>
        {
            var folder = new Folder
            {
                Path = $"/assets/users/{owner.Username}/{relative}",
                Name = relative.Split('/').Last(),
                ParentFolderId = parentId
            };
            db.Folders.Add(folder);
            await db.SaveChangesAsync();
            return folder.Id;
        });
    }

    private static async Task<Batch> ReadAsync(HttpResponseMessage response)
    {
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        return (await response.Content.ReadFromJsonAsync<Batch>())!;
    }

    // ─── Albums ──────────────────────────────────────────────────────────

    [Fact]
    public async Task DeleteAlbums_DeletesMine_AndSaysWhyNotTheRest()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var (bob, _) = await CreateAuthenticatedUserAsync();
        var first = await AlbumAsync(alice, "Uno");
        var second = await AlbumAsync(alice, "Dos");
        var bobs = await AlbumAsync(bob, "De Bob");
        var missing = Guid.NewGuid();

        var batch = await ReadAsync(await client.PostAsJsonAsync("/api/albums/batch/delete",
            new { albumIds = new[] { first, bobs, second, missing } }));

        Assert.Equal(new[] { first, second }, batch.Succeeded);
        Assert.Equal(new[] { new Failure(bobs, "forbidden"), new Failure(missing, "forbidden") }, batch.Failed);
        var left = await WithDbContextAsync(db => db.Albums.Select(a => a.Id).ToListAsync());
        Assert.Equal(new[] { bobs }, left);
    }

    [Fact]
    public async Task LeaveAlbums_LeavesTheSharedOnes_NotMyOwn()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var (bob, _) = await CreateAuthenticatedUserAsync();
        var shared = await AlbumAsync(bob, "Compartido");
        await ShareAlbumAsync(shared, alice);
        var mine = await AlbumAsync(alice, "Mío");

        var batch = await ReadAsync(await client.PostAsJsonAsync("/api/albums/batch/leave",
            new { albumIds = new[] { shared, mine } }));

        Assert.Equal(new[] { shared }, batch.Succeeded);
        Assert.Equal(new[] { new Failure(mine, "owner_cannot_leave") }, batch.Failed);
        Assert.False(await WithDbContextAsync(db => db.AlbumPermissions.AnyAsync(p => p.UserId == alice.Id)));
    }

    [Fact]
    public async Task ABatchOverTheLimit_IsRefused()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var ids = Enumerable.Range(0, 1001).Select(_ => Guid.NewGuid()).ToArray();

        var response = await client.PostAsJsonAsync("/api/albums/batch/delete", new { albumIds = ids });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    // ─── Folders ─────────────────────────────────────────────────────────

    [Fact]
    public async Task DeleteFolders_AFolderInsideAnotherOfTheBatch_GoesWithIt()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var parent = await FolderAsync(alice, "Viajes");
        var child = await FolderAsync(alice, "Viajes/Roma", parent);
        var other = await FolderAsync(alice, "Trabajo");
        var kept = await FolderAsync(alice, "Familia");

        var batch = await ReadAsync(await client.PostAsJsonAsync("/api/folders/batch/delete",
            new { folderIds = new[] { child, parent, other } }));

        Assert.Equal(new[] { child, other, parent }.Order(), batch.Succeeded.Order());
        Assert.Empty(batch.Failed);
        var left = await WithDbContextAsync(db => db.Folders.Where(f => f.Path.StartsWith($"/assets/users/{alice.Username}/"))
            .Select(f => f.Id).ToListAsync());
        Assert.Contains(kept, left);
        Assert.DoesNotContain(parent, left);
        Assert.DoesNotContain(child, left);
        Assert.DoesNotContain(other, left);
    }

    [Fact]
    public async Task MoveFolders_KeepsTheirNames_AndANestedOneStaysInItsParent()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var target = await FolderAsync(alice, "Archivo");
        var parent = await FolderAsync(alice, "Viajes");
        var child = await FolderAsync(alice, "Viajes/Roma", parent);
        var loose = await FolderAsync(alice, "Sueltas");

        var batch = await ReadAsync(await client.PostAsJsonAsync("/api/folders/batch/move",
            new { folderIds = new[] { parent, child, loose }, parentFolderId = target }));

        Assert.Equal(new[] { child, loose, parent }.Order(), batch.Succeeded.Order());
        Assert.Empty(batch.Failed);
        var folders = await WithDbContextAsync(db => db.Folders.AsNoTracking()
            .Where(f => f.Id == parent || f.Id == child || f.Id == loose)
            .ToDictionaryAsync(f => f.Id));
        Assert.Equal(target, folders[parent].ParentFolderId);
        Assert.Equal(target, folders[loose].ParentFolderId);
        Assert.Equal(parent, folders[child].ParentFolderId); // travelled with its parent
        Assert.Equal("Viajes", folders[parent].Name);
        Assert.Equal("Roma", folders[child].Name);
    }

    [Fact]
    public async Task MoveFolders_IntoItself_FailsThatOne_AndMovesTheRest()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var target = await FolderAsync(alice, "Destino");
        var other = await FolderAsync(alice, "Otra");

        var batch = await ReadAsync(await client.PostAsJsonAsync("/api/folders/batch/move",
            new { folderIds = new[] { target, other }, parentFolderId = target }));

        Assert.Equal(new[] { other }, batch.Succeeded);
        Assert.Equal(new[] { new Failure(target, "invalid_parent_folder") }, batch.Failed);
    }

    // ─── A person's photos ───────────────────────────────────────────────

    [Fact]
    public async Task UnlinkAssets_TakesThePhotosOutOfThePerson()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();
        var (personId, photos) = await WithDbContextAsync(async db =>
        {
            var person = new Person { OwnerId = alice.Id, Name = "Ana" };
            db.People.Add(person);
            var ids = new List<Guid>();
            for (var i = 0; i < 3; i++)
            {
                var name = $"{Guid.NewGuid():N}.jpg";
                var asset = new Asset
                {
                    FileName = name,
                    FullPath = $"/assets/users/{alice.Username}/{name}",
                    FileSize = 1,
                    Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                    Type = AssetType.Image,
                    Extension = "jpg",
                    FileCreatedAt = DateTime.UtcNow,
                    FileModifiedAt = DateTime.UtcNow,
                    OwnerId = alice.Id
                };
                // Two faces of Ana in the first photo.
                for (var f = 0; f < (i == 0 ? 2 : 1); f++)
                {
                    var face = new Face
                    {
                        Asset = asset,
                        BoundingBoxX = 0.1f * f, BoundingBoxY = 0.1f, BoundingBoxW = 0.2f, BoundingBoxH = 0.2f,
                        Confidence = 0.99f,
                        Embedding = new Vector(new float[512])
                    };
                    db.Faces.Add(face);
                    db.UserFaceAssignments.Add(new UserFaceAssignment { Face = face, UserId = alice.Id, Person = person });
                }
                ids.Add(asset.Id);
            }
            await db.SaveChangesAsync();
            return (person.Id, ids);
        });

        var response = await client.PostAsJsonAsync($"/api/people/{personId}/assets/unlink",
            new { assetIds = new[] { photos[0], photos[1], Guid.NewGuid() } });

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<UnlinkBody>();
        Assert.Equal(new UnlinkBody(Assets: 2, FacesDetached: 3), body);
        var stillLinked = await WithDbContextAsync(db => db.UserFaceAssignments
            .Where(uf => uf.PersonId == personId).Select(uf => uf.Face.AssetId).ToListAsync());
        Assert.Equal(new[] { photos[2] }, stillLinked);
    }

    [Fact]
    public async Task UnlinkAssets_FromSomeoneElsesPerson_IsNotFound()
    {
        var (bob, _) = await CreateAuthenticatedUserAsync();
        var (_, client) = await CreateAuthenticatedUserAsync();
        var bobsPerson = await WithDbContextAsync(async db =>
        {
            var person = new Person { OwnerId = bob.Id, Name = "Luis" };
            db.People.Add(person);
            await db.SaveChangesAsync();
            return person.Id;
        });

        var response = await client.PostAsJsonAsync($"/api/people/{bobsPerson}/assets/unlink",
            new { assetIds = new[] { Guid.NewGuid() } });

        Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
    }

    private sealed record UnlinkBody(int Assets, int FacesDetached);
}
