using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Photonne.Server.Api.Shared.Services;
using Photonne.Server.Api.Tests.Fixtures;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.UploadAssets;

/// <summary>
/// The resumable upload (/api/assets/uploads): open a session, send the file
/// in chunks at the offset the server has, complete it. It files the result
/// exactly as POST /api/assets/upload does.
/// </summary>
public sealed class ResumableUploadTests : IntegrationTestBase
{
    public ResumableUploadTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record Session(string UploadId, string FileName, long Size, long Received, int MaxChunkBytes);
    private sealed record Uploaded(string Message, Guid AssetId);
    private sealed record ErrorBody(string Error, string Code);

    private static async Task<Session> OpenAsync(HttpClient client, string fileName, long size, object? extra = null)
    {
        var response = await client.PostAsJsonAsync("/api/assets/uploads", new
        {
            fileName,
            size,
            fileModifiedAt = "1700000000000",
            fileCreatedAt = "1700000000000"
        });
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        return (await response.Content.ReadFromJsonAsync<Session>())!;
    }

    private static Task<HttpResponseMessage> SendAsync(HttpClient client, string uploadId, long offset, byte[] bytes)
    {
        var content = new ByteArrayContent(bytes);
        content.Headers.ContentType = new MediaTypeHeaderValue("application/octet-stream");
        return client.PutAsync($"/api/assets/uploads/{uploadId}?offset={offset}", content);
    }

    [Fact]
    public async Task AFileSentInChunks_IsFiledLikeASingleUpload()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var bytes = await File.ReadAllBytesAsync(FixturePaths.WithExif);
        var half = bytes.Length / 2;

        var session = await OpenAsync(client, "IMG_0001.jpg", bytes.Length);
        Assert.Equal(0, session.Received);

        var first = await SendAsync(client, session.UploadId, 0, bytes[..half]);
        Assert.Equal(HttpStatusCode.OK, first.StatusCode);
        Assert.Equal(half, (await first.Content.ReadFromJsonAsync<Session>())!.Received);

        // Asking where it stands, as a client resuming after a dropped connection does.
        var status = await client.GetFromJsonAsync<Session>($"/api/assets/uploads/{session.UploadId}");
        Assert.Equal(half, status!.Received);

        var second = await SendAsync(client, session.UploadId, half, bytes[half..]);
        Assert.Equal(bytes.Length, (await second.Content.ReadFromJsonAsync<Session>())!.Received);

        var completed = await client.PostAsync($"/api/assets/uploads/{session.UploadId}/complete", null);
        Assert.Equal(HttpStatusCode.OK, completed.StatusCode);
        var uploaded = (await completed.Content.ReadFromJsonAsync<Uploaded>())!;
        Assert.Equal("Asset uploaded successfully", uploaded.Message);

        var asset = await WithDbContextAsync(db => db.Assets.AsNoTracking().SingleAsync(a => a.Id == uploaded.AssetId));
        Assert.Equal(user.Id, asset.OwnerId);
        Assert.Equal("IMG_0001.jpg", asset.FileName);
        Assert.Equal($"/assets/users/{user.Username}/Uploads/IMG_0001.jpg", asset.FullPath);
        Assert.Equal(new DateTime(2023, 11, 14, 22, 13, 20, DateTimeKind.Utc), asset.FileModifiedAt.ToUniversalTime());
        var onDisk = Path.Combine(Factory.InternalAssetsPath, "users", user.Username, "Uploads", "IMG_0001.jpg");
        Assert.Equal(bytes, await File.ReadAllBytesAsync(onDisk));
        Assert.True(await WithDbContextAsync(db => db.AssetEnrichmentTasks.AnyAsync(t => t.AssetId == asset.Id)));

        // The session is gone once filed.
        var after = await client.GetAsync($"/api/assets/uploads/{session.UploadId}");
        Assert.Equal(HttpStatusCode.NotFound, after.StatusCode);
    }

    [Fact]
    public async Task AChunkAtTheWrongOffset_SaysWhereToGoOnFrom()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var session = await OpenAsync(client, "clip.mp4", 10);
        await SendAsync(client, session.UploadId, 0, new byte[4]);

        // The same chunk again (its answer was lost): nothing is appended twice.
        var repeated = await SendAsync(client, session.UploadId, 0, new byte[4]);

        Assert.Equal(HttpStatusCode.Conflict, repeated.StatusCode);
        Assert.Equal(4, (await repeated.Content.ReadFromJsonAsync<Session>())!.Received);
        var status = await client.GetFromJsonAsync<Session>($"/api/assets/uploads/{session.UploadId}");
        Assert.Equal(4, status!.Received);
    }

    [Fact]
    public async Task AChunkPastTheEnd_IsRefused_AndLeavesWhatWasThere()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var session = await OpenAsync(client, "clip.mp4", 10);
        await SendAsync(client, session.UploadId, 0, new byte[6]);

        var response = await SendAsync(client, session.UploadId, 6, new byte[5]);

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
        Assert.Equal("chunk_past_end", (await response.Content.ReadFromJsonAsync<ErrorBody>())!.Code);
        var status = await client.GetFromJsonAsync<Session>($"/api/assets/uploads/{session.UploadId}");
        Assert.Equal(6, status!.Received);
    }

    [Fact]
    public async Task CompletingBeforeTheLastByte_SaysHowMuchIsMissing()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var session = await OpenAsync(client, "clip.mp4", 10);
        await SendAsync(client, session.UploadId, 0, new byte[3]);

        var response = await client.PostAsync($"/api/assets/uploads/{session.UploadId}/complete", null);

        Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);
        Assert.Equal(3, (await response.Content.ReadFromJsonAsync<Session>())!.Received);
    }

    [Fact]
    public async Task TheSameFileTwice_IsADuplicate()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var bytes = await File.ReadAllBytesAsync(FixturePaths.WithExif);
        async Task<Uploaded> UploadAsync()
        {
            var session = await OpenAsync(client, "IMG_0002.jpg", bytes.Length);
            await SendAsync(client, session.UploadId, 0, bytes);
            var completed = await client.PostAsync($"/api/assets/uploads/{session.UploadId}/complete", null);
            return (await completed.Content.ReadFromJsonAsync<Uploaded>())!;
        }

        var first = await UploadAsync();
        var second = await UploadAsync();

        Assert.Equal("Asset already exists", second.Message);
        Assert.Equal(first.AssetId, second.AssetId);
    }

    [Fact]
    public async Task AnotherUsersUpload_IsNotFound()
    {
        var (_, alice) = await CreateAuthenticatedUserAsync();
        var (_, bob) = await CreateAuthenticatedUserAsync();
        var session = await OpenAsync(alice, "clip.mp4", 10);

        Assert.Equal(HttpStatusCode.NotFound, (await bob.GetAsync($"/api/assets/uploads/{session.UploadId}")).StatusCode);
        Assert.Equal(HttpStatusCode.NotFound, (await SendAsync(bob, session.UploadId, 0, new byte[2])).StatusCode);
        Assert.Equal(HttpStatusCode.NotFound,
            (await bob.PostAsync($"/api/assets/uploads/{session.UploadId}/complete", null)).StatusCode);
        Assert.Equal(HttpStatusCode.NotFound, (await bob.DeleteAsync($"/api/assets/uploads/{session.UploadId}")).StatusCode);
    }

    [Fact]
    public async Task Cancelling_DropsTheUpload()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var session = await OpenAsync(client, "clip.mp4", 10);
        await SendAsync(client, session.UploadId, 0, new byte[4]);

        Assert.Equal(HttpStatusCode.NoContent, (await client.DeleteAsync($"/api/assets/uploads/{session.UploadId}")).StatusCode);
        Assert.Equal(HttpStatusCode.NotFound, (await client.GetAsync($"/api/assets/uploads/{session.UploadId}")).StatusCode);
    }

    [Fact]
    public async Task AFileOverTheMaximumSize_IsRefusedBeforeAnyChunk()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        using (var scope = Factory.Services.CreateScope())
        {
            var settings = scope.ServiceProvider.GetRequiredService<SettingsService>();
            await settings.SetSettingAsync("ServerSettings.MaxUploadSizeMb", "1", Guid.Empty);
        }

        var response = await client.PostAsJsonAsync("/api/assets/uploads", new { fileName = "big.mp4", size = 1024 * 1024 + 1 });

        Assert.Equal(HttpStatusCode.RequestEntityTooLarge, response.StatusCode);
        Assert.Equal("upload_too_large", (await response.Content.ReadFromJsonAsync<ErrorBody>())!.Code);
    }

    [Theory]
    [InlineData("", 10, "file_name_required")]
    [InlineData("clip.mp4", 0, "no_file_uploaded")]
    public async Task ABadSession_IsRefused(string fileName, long size, string code)
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        var response = await client.PostAsJsonAsync("/api/assets/uploads", new { fileName, size });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
        Assert.Equal(code, (await response.Content.ReadFromJsonAsync<ErrorBody>())!.Code);
    }

    [Fact]
    public async Task AMalformedId_IsNotFound()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var response = await client.GetAsync("/api/assets/uploads/..%2F..%2Fetc");
        Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
    }
}
