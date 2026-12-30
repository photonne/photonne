using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;
using Photonne.Server.Api.Tests.Fixtures;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.UploadAssets;

/// <summary>
/// End-to-end upload flow: POST multipart → file lands in managed library →
/// Asset + AssetExif + AssetThumbnail rows created → asset visible in timeline.
/// This is the single highest-coverage test in the suite — most indexing
/// regressions surface here before reaching production.
/// </summary>
public sealed class UploadPipelineTests : IntegrationTestBase
{
    public UploadPipelineTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record UploadResp(string Message, Guid? AssetId);

    private static MultipartFormDataContent BuildMultipart(string fixturePath)
    {
        var bytes = File.ReadAllBytes(fixturePath);
        var fileContent = new ByteArrayContent(bytes);
        fileContent.Headers.ContentType = MediaTypeHeaderValue.Parse("image/jpeg");
        var form = new MultipartFormDataContent
        {
            { fileContent, "file", Path.GetFileName(fixturePath) }
        };
        return form;
    }

    [Fact]
    public async Task Upload_Jpeg_CreatesAssetAndEnqueuesEnrichmentTasks()
    {
        // Contract since Phase B: /upload returns 200 as soon as the backup minimum is
        // satisfied (file on disk + Asset row + checksum). EXIF, thumbnails, media tags
        // and the ML pipelines are enqueued as AssetEnrichmentTasks; the worker
        // processes them asynchronously. Tests run with IHostedService disabled, so the
        // tasks stay Pending — that's exactly what we want to assert here.
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.WithExif);
        var response = await client.PostAsync("/api/assets/upload", form);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body);
        Assert.NotNull(body!.AssetId);
        var assetId = body.AssetId!.Value;

        await WithDbContextAsync(async db =>
        {
            // Backup contract: Asset row exists with all the minimum-required fields.
            var asset = await db.Assets.AsNoTracking().FirstAsync(a => a.Id == assetId);
            Assert.Equal(user.Id, asset.OwnerId);
            Assert.False(string.IsNullOrWhiteSpace(asset.Checksum));
            Assert.StartsWith($"/assets/users/{user.Username}/Uploads/", asset.FullPath);
            Assert.Equal(".jpg", asset.Extension);
            Assert.Equal("Image", asset.Type.ToString());

            // Backup contract does NOT include enrichment outputs — Exif/Thumbnails/Tags
            // only exist after the worker runs (which is disabled in tests).
            var exif = await db.AssetExifs.AsNoTracking().FirstOrDefaultAsync(e => e.AssetId == assetId);
            Assert.Null(exif);
            var thumbs = await db.AssetThumbnails.AsNoTracking().Where(t => t.AssetId == assetId).CountAsync();
            Assert.Equal(0, thumbs);

            // Enrichment plan: at least Exif, Thumbnails and MediaRecognition are
            // always enqueued for image assets. ML tasks are added conditionally by
            // MediaRecognitionService.ShouldTriggerMlJob (needs EXIF data, which we
            // don't have yet at enqueue time, so they may or may not be there).
            var tasks = await db.AssetEnrichmentTasks
                .AsNoTracking()
                .Where(t => t.AssetId == assetId)
                .ToListAsync();

            Assert.Contains(tasks, t => t.TaskType == AssetEnrichmentType.Exif);
            Assert.Contains(tasks, t => t.TaskType == AssetEnrichmentType.Thumbnails);
            Assert.Contains(tasks, t => t.TaskType == AssetEnrichmentType.MediaRecognition);
            // All enqueued tasks start Pending with zero attempts and no schedule.
            Assert.All(tasks, t =>
            {
                Assert.Equal(EnrichmentStatus.Pending, t.Status);
                Assert.Equal(0, t.AttemptCount);
                Assert.Null(t.NextRetryAt);
            });
        });
    }

    [Fact]
    public async Task Upload_FirstPhoto_IsOnTheTimelineAtOnce()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        // Opening the empty timeline caches which folders the user may read.
        Assert.Equal("[]", await client.GetStringAsync("/api/assets/timeline/buckets"));

        using var form = BuildMultipart(FixturePaths.WithExif);
        (await client.PostAsync("/api/assets/upload", form)).EnsureSuccessStatusCode();

        Assert.NotEqual("[]", await client.GetStringAsync("/api/assets/timeline/buckets"));
    }

    [Fact]
    public async Task Upload_WritesFile_UnderUsersManagedUploadsFolder()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.NoMetadata);
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var expectedDir = Path.Combine(
            Factory.InternalAssetsPath, "users", user.Username, "Uploads");

        Assert.True(Directory.Exists(expectedDir),
            $"expected uploads directory to exist: {expectedDir}");
        Assert.NotEmpty(Directory.GetFiles(expectedDir));
    }

    [Fact]
    public async Task Upload_WithMobileBackupDestination_LandsUnderMobileBackupFolder()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.NoMetadata);
        form.Add(new StringContent("mobile-backup"), "destination");
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body?.AssetId);

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.AsNoTracking()
                .FirstAsync(a => a.Id == body!.AssetId!.Value);
            Assert.StartsWith($"/assets/users/{user.Username}/MobileBackup/", asset.FullPath);
        });

        var expectedDir = Path.Combine(
            Factory.InternalAssetsPath, "users", user.Username, "MobileBackup");
        Assert.True(Directory.Exists(expectedDir),
            $"expected MobileBackup directory to exist: {expectedDir}");
        Assert.NotEmpty(Directory.GetFiles(expectedDir));
    }

    [Fact]
    public async Task Upload_WithMobileBackupAndDeviceName_LandsInDeviceSubfolder()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.NoMetadata);
        form.Add(new StringContent("mobile-backup"), "destination");
        form.Add(new StringContent("Pixel 8 Pro"), "deviceName");
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body?.AssetId);

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.AsNoTracking()
                .FirstAsync(a => a.Id == body!.AssetId!.Value);
            // Space → underscore via the sanitizer.
            Assert.StartsWith(
                $"/assets/users/{user.Username}/MobileBackup/Pixel_8_Pro/",
                asset.FullPath);
        });

        var expectedDir = Path.Combine(
            Factory.InternalAssetsPath, "users", user.Username, "MobileBackup", "Pixel_8_Pro");
        Assert.True(Directory.Exists(expectedDir),
            $"expected device subfolder to exist: {expectedDir}");
        Assert.NotEmpty(Directory.GetFiles(expectedDir));
    }

    [Fact]
    public async Task Upload_WithInvalidDeviceName_FallsBackToFlatMobileBackup()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.NoMetadata);
        form.Add(new StringContent("mobile-backup"), "destination");
        // Only forbidden characters → sanitizer returns null → flat /MobileBackup/.
        form.Add(new StringContent("///\\..\\"), "deviceName");
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body?.AssetId);

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.AsNoTracking()
                .FirstAsync(a => a.Id == body!.AssetId!.Value);
            // No subfolder — path lands directly under MobileBackup/.
            Assert.StartsWith($"/assets/users/{user.Username}/MobileBackup/", asset.FullPath);
            var trailing = asset.FullPath.Substring(
                $"/assets/users/{user.Username}/MobileBackup/".Length);
            Assert.DoesNotContain('/', trailing);
        });
    }

    [Fact]
    public async Task Upload_WithDefaultDestinationAndDeviceName_IgnoresDeviceName()
    {
        // Manual /Uploads should stay flat even if the client accidentally sends a deviceName.
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.NoMetadata);
        form.Add(new StringContent("Pixel 8 Pro"), "deviceName");
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body?.AssetId);

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.AsNoTracking()
                .FirstAsync(a => a.Id == body!.AssetId!.Value);
            Assert.StartsWith($"/assets/users/{user.Username}/Uploads/", asset.FullPath);
            Assert.DoesNotContain("Pixel", asset.FullPath);
        });
    }

    [Fact]
    public async Task Upload_WithClientTimestamps_SeedsAssetDatesFromThem()
    {
        // The mobile client sends the device-side original timestamps so the
        // library keeps the real file dates instead of the upload time.
        var (_, client) = await CreateAuthenticatedUserAsync();

        var modified = new DateTime(2023, 7, 14, 10, 30, 0, DateTimeKind.Utc);
        var created = new DateTime(2023, 7, 14, 10, 0, 0, DateTimeKind.Utc);

        using var form = BuildMultipart(FixturePaths.NoMetadata);
        form.Add(new StringContent(new DateTimeOffset(modified).ToUnixTimeMilliseconds().ToString()), "fileModifiedAt");
        form.Add(new StringContent(new DateTimeOffset(created).ToUnixTimeMilliseconds().ToString()), "fileCreatedAt");
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body?.AssetId);

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.AsNoTracking()
                .FirstAsync(a => a.Id == body!.AssetId!.Value);
            Assert.Equal(modified, asset.FileModifiedAt);
            Assert.Equal(created, asset.FileCreatedAt);
            // CapturedAt seeds from the created timestamp; CapturedAtSource
            // stays FileSystem so EXIF enrichment can still overwrite it.
            Assert.Equal(created, asset.CapturedAt);
            Assert.Equal(CaptureDateSource.FileSystem, asset.CapturedAtSource);

            // The physical file's mtime is restored too (the temp-move had
            // stamped it with "now").
            var physicalPath = Path.Combine(
                Factory.InternalAssetsPath,
                asset.FullPath.Replace("/assets/", "").Replace('/', Path.DirectorySeparatorChar));
            Assert.True(File.Exists(physicalPath), $"expected file at {physicalPath}");
            Assert.Equal(modified, File.GetLastWriteTimeUtc(physicalPath));
        });
    }

    [Fact]
    public async Task Upload_WithFutureOrMalformedTimestamps_IgnoresThem()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        var future = DateTimeOffset.UtcNow.AddDays(2).ToUnixTimeMilliseconds();
        using var form = BuildMultipart(FixturePaths.NoMetadata);
        form.Add(new StringContent(future.ToString()), "fileModifiedAt");
        form.Add(new StringContent("not-a-number"), "fileCreatedAt");
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.NotNull(body?.AssetId);

        await WithDbContextAsync(async db =>
        {
            var asset = await db.Assets.AsNoTracking()
                .FirstAsync(a => a.Id == body!.AssetId!.Value);
            // Both values rejected → fell back to the filesystem timestamps,
            // which are "around now", definitely not two days ahead.
            Assert.True(asset.FileModifiedAt < DateTime.UtcNow.AddMinutes(10),
                $"expected fallback mtime, got {asset.FileModifiedAt:O}");
            Assert.True(asset.CapturedAt < DateTime.UtcNow.AddMinutes(10),
                $"expected fallback CapturedAt, got {asset.CapturedAt:O}");
        });
    }

    [Fact]
    public async Task Upload_SameFileTwice_IsDeduplicatedByChecksum()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        using (var first = BuildMultipart(FixturePaths.WithExif))
        {
            (await client.PostAsync("/api/assets/upload", first)).EnsureSuccessStatusCode();
        }

        using var second = BuildMultipart(FixturePaths.WithExif);
        var response = await client.PostAsync("/api/assets/upload", second);
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);

        var body = await response.Content.ReadAsStringAsync();
        Assert.Contains("already exists", body, StringComparison.OrdinalIgnoreCase);

        // Exactly one row in the DB — the second upload short-circuited.
        var assetCount = await WithDbContextAsync(db =>
            db.Assets.AsNoTracking().CountAsync());
        Assert.Equal(1, assetCount);
    }

    private async Task<Guid> SeedFixtureCopyAsync(TestUser owner, DateTime? deletedAt = null)
    {
        var checksum = await new FileHashService().CalculateFileHashAsync(FixturePaths.WithExif);
        return await WithDbContextAsync(async db =>
        {
            var asset = new Asset
            {
                FileName = "copy.jpg",
                FullPath = $"/assets/users/{owner.Username}/copy.jpg",
                FileSize = 1,
                Checksum = checksum,
                Type = AssetType.Image,
                Extension = ".jpg",
                FileCreatedAt = DateTime.UtcNow,
                FileModifiedAt = DateTime.UtcNow,
                OwnerId = owner.Id,
                DeletedAt = deletedAt
            };
            db.Assets.Add(asset);
            await db.SaveChangesAsync();
            return asset.Id;
        });
    }

    [Fact]
    public async Task Upload_SameFileAsAnotherUser_IsStoredInTheUploadersLibrary()
    {
        var other = await CreateUserAsync();
        var theirs = await SeedFixtureCopyAsync(other);
        var (user, client) = await CreateAuthenticatedUserAsync();

        using var form = BuildMultipart(FixturePaths.WithExif);
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        // Neither the other user's copy nor a hint that it exists: the answer
        // of a file nobody had.
        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.Equal("Asset uploaded successfully", body!.Message);
        Assert.NotNull(body.AssetId);
        Assert.NotEqual(theirs, body.AssetId);

        var stored = await WithDbContextAsync(db =>
            db.Assets.AsNoTracking().SingleAsync(a => a.Id == body.AssetId));
        Assert.Equal(user.Id, stored.OwnerId);
        Assert.StartsWith($"/assets/users/{user.Username}/Uploads/", stored.FullPath);
    }

    [Fact]
    public async Task Upload_SameFileAsOneInTheUsersTrash_IsNotStoredAgain()
    {
        // A backup of a phone that still has the photo mustn't bring back what
        // the user deleted on the server.
        var (user, client) = await CreateAuthenticatedUserAsync();
        var trashed = await SeedFixtureCopyAsync(user, deletedAt: DateTime.UtcNow);

        using var form = BuildMultipart(FixturePaths.WithExif);
        var response = await client.PostAsync("/api/assets/upload", form);
        response.EnsureSuccessStatusCode();

        var body = await response.Content.ReadFromJsonAsync<UploadResp>();
        Assert.Contains("already exists", body!.Message, StringComparison.OrdinalIgnoreCase);
        Assert.Equal(trashed, body.AssetId);
        Assert.Equal(1, await WithDbContextAsync(db => db.Assets.AsNoTracking().CountAsync()));
    }

    [Fact]
    public async Task Upload_Rejected_WhenQuotaExceeded()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();

        // Squeeze the quota tighter than the fixture size so the upload fails.
        var fixtureSize = new FileInfo(FixturePaths.WithExif).Length;
        await WithDbContextAsync(async db =>
        {
            var u = await db.Users.FirstAsync(x => x.Id == user.Id);
            u.StorageQuotaBytes = fixtureSize / 2;
            await db.SaveChangesAsync();
        });

        using var form = BuildMultipart(FixturePaths.WithExif);
        var response = await client.PostAsync("/api/assets/upload", form);

        Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);

        var uploaded = await WithDbContextAsync(db =>
            db.Assets.AsNoTracking().AnyAsync(a => a.OwnerId == user.Id));
        Assert.False(uploaded);
    }

    [Fact]
    public async Task Upload_Allowed_WhenOnlySharedAndLibraryBytesExceedQuota()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();

        // Shared folders and external libraries are measured but never count
        // towards the quota, so a huge share must not block a personal upload.
        var fixtureSize = new FileInfo(FixturePaths.WithExif).Length;
        await WithDbContextAsync(async db =>
        {
            var u = await db.Users.FirstAsync(x => x.Id == user.Id);
            u.StorageQuotaBytes = fixtureSize * 2;
            var library = new ExternalLibrary
            {
                Name = "NAS",
                Path = "/data/" + Guid.NewGuid().ToString("N"),
                OwnerId = user.Id
            };
            db.ExternalLibraries.Add(library);
            foreach (var (path, libraryId) in new[]
            {
                ($"/assets/shared/family/{Guid.NewGuid():N}.jpg", (Guid?)null),
                ($"/data/nas/{Guid.NewGuid():N}.jpg", (Guid?)library.Id)
            })
            {
                db.Assets.Add(new Asset
                {
                    FileName = Path.GetFileName(path),
                    FullPath = path,
                    FileSize = fixtureSize * 10,
                    Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                    Type = AssetType.Image,
                    Extension = "jpg",
                    FileCreatedAt = DateTime.UtcNow,
                    FileModifiedAt = DateTime.UtcNow,
                    OwnerId = user.Id,
                    ExternalLibraryId = libraryId
                });
            }
            await db.SaveChangesAsync();
        });

        using var form = BuildMultipart(FixturePaths.WithExif);
        var response = await client.PostAsync("/api/assets/upload", form);

        Assert.True(response.IsSuccessStatusCode, $"Expected success, got {(int)response.StatusCode}");
    }

    [Fact]
    public async Task Upload_EmptyBody_ReturnsBadRequest()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        using var form = new MultipartFormDataContent();
        var response = await client.PostAsync("/api/assets/upload", form);

        // Either a 400 from our handler or a 400 from form-binding: both are fine.
        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task UploadedAsset_AppearsInTimeline()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        using (var form = BuildMultipart(FixturePaths.WithExif))
        {
            (await client.PostAsync("/api/assets/upload", form)).EnsureSuccessStatusCode();
        }

        // pageSize is [FromQuery] int with no default in the endpoint signature,
        // so we have to pass one or the binding layer rejects the request with 400.
        var timeline = await client.GetAsync("/api/assets/timeline?pageSize=150");
        Assert.Equal(HttpStatusCode.OK, timeline.StatusCode);

        var body = await timeline.Content.ReadAsStringAsync();
        Assert.Contains("sample-with-exif.jpg", body, StringComparison.OrdinalIgnoreCase);
    }
}
