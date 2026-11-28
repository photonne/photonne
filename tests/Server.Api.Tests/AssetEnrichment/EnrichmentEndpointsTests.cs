using System.Net;
using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.AssetEnrichment;

/// <summary>
/// End-to-end checks of the four endpoints under /api/assets/.../enrichment.
/// Tests run with IHostedService disabled, so all task state is deterministic:
/// rows we seed as Pending stay Pending, rows we seed as Failed stay Failed.
/// </summary>
public sealed class EnrichmentEndpointsTests : IntegrationTestBase
{
    public EnrichmentEndpointsTests(PhotonneApiFactory factory) : base(factory) { }

    // ─── DTOs that mirror the endpoint responses ─────────────────────────────

    private sealed record EnrichmentTaskDto(
        string TaskType,
        string Status,
        string? ErrorMessage,
        int AttemptCount,
        DateTime CreatedAt,
        DateTime? StartedAt,
        DateTime? CompletedAt,
        DateTime? NextRetryAt);

    private sealed record AssetEnrichmentResponse(
        Guid AssetId,
        string FileName,
        IReadOnlyList<EnrichmentTaskDto> Tasks);

    private sealed record PendingAssetDto(
        Guid AssetId,
        string FileName,
        DateTime FileCreatedAt,
        int Pending,
        int Processing,
        int Failed,
        IReadOnlyList<string> FailedTaskTypes);

    private sealed record PendingResponse(
        IReadOnlyList<PendingAssetDto> Items,
        DateTime? NextCursor,
        int TotalAssets,
        int InFlightAssets,
        int FailedAssets);

    private sealed record RetryAllResponse(Guid AssetId, int Retried);

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private async Task<Asset> SeedAssetWithTasksAsync(
        Guid ownerId,
        string fileName,
        (AssetEnrichmentType type, EnrichmentStatus status, string? error)[] tasks,
        DateTime? fileCreatedAt = null,
        string? fullPath = null)
    {
        return await WithDbContextAsync(async db =>
        {
            var asset = new Asset
            {
                FileName = fileName,
                FullPath = fullPath ?? $"/assets/users/test/{Guid.NewGuid()}.jpg",
                FileSize = 1024,
                Checksum = Guid.NewGuid().ToString("N"),
                Type = AssetType.Image,
                Extension = ".jpg",
                OwnerId = ownerId,
                FileCreatedAt = fileCreatedAt ?? DateTime.UtcNow,
            };
            db.Assets.Add(asset);
            await db.SaveChangesAsync();

            foreach (var (type, status, error) in tasks)
            {
                db.AssetEnrichmentTasks.Add(new AssetEnrichmentTask
                {
                    AssetId = asset.Id,
                    TaskType = type,
                    Status = status,
                    ErrorMessage = error,
                    AttemptCount = status == EnrichmentStatus.Failed ? 3 : 0,
                });
            }
            await db.SaveChangesAsync();
            return asset;
        });
    }

    // The pending listing only covers the caller's MobileBackup subtree.
    private static string BackupPath(TestUser user) =>
        $"/assets/users/{user.Username}/MobileBackup/Pixel/{Guid.NewGuid()}.jpg";

    // ─── GET /api/assets/{id}/enrichment ─────────────────────────────────────

    [Fact]
    public async Task Get_ReturnsTasks_ForOwner()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(user.Id, "photo.jpg", new[]
        {
            (AssetEnrichmentType.Exif, EnrichmentStatus.Completed, (string?)null),
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"ffmpeg crashed"),
        });

        var response = await client.GetAsync($"/api/assets/{asset.Id}/enrichment");
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);

        var body = await response.Content.ReadFromJsonAsync<AssetEnrichmentResponse>();
        Assert.NotNull(body);
        Assert.Equal(asset.Id, body!.AssetId);
        Assert.Equal(2, body.Tasks.Count);
        Assert.Contains(body.Tasks, t => t.TaskType == "Exif" && t.Status == "Completed");
        Assert.Contains(body.Tasks, t =>
            t.TaskType == "Thumbnails"
            && t.Status == "Failed"
            && t.ErrorMessage == "ffmpeg crashed");
    }

    [Fact]
    public async Task Get_ReturnsForbidden_ForOtherUser()
    {
        var (owner, _) = await CreateAuthenticatedUserAsync();
        var (_, intruderClient) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(owner.Id, "photo.jpg", new[]
        {
            (AssetEnrichmentType.Exif, EnrichmentStatus.Completed, (string?)null),
        });

        var response = await intruderClient.GetAsync($"/api/assets/{asset.Id}/enrichment");
        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    [Fact]
    public async Task Get_ReturnsNotFound_ForUnknownAsset()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();
        var response = await client.GetAsync($"/api/assets/{Guid.NewGuid()}/enrichment");
        Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
    }

    // ─── POST /api/assets/{id}/enrichment/retry ──────────────────────────────

    [Fact]
    public async Task Retry_ExistingFailedTask_ResetsToPending()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(user.Id, "photo.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        });

        var response = await client.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry?taskType=Thumbnails",
            content: null);
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);

        await WithDbContextAsync(async db =>
        {
            var task = await db.AssetEnrichmentTasks.AsNoTracking()
                .FirstAsync(t => t.AssetId == asset.Id && t.TaskType == AssetEnrichmentType.Thumbnails);
            Assert.Equal(EnrichmentStatus.Pending, task.Status);
            Assert.Equal(0, task.AttemptCount);
            Assert.Null(task.ErrorMessage);
        });
    }

    [Fact]
    public async Task Retry_NoExistingTask_CreatesPendingRow()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(user.Id, "photo.jpg", tasks: Array.Empty<(AssetEnrichmentType, EnrichmentStatus, string?)>());

        var response = await client.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry?taskType=Exif",
            content: null);
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);

        await WithDbContextAsync(async db =>
        {
            var task = await db.AssetEnrichmentTasks.AsNoTracking()
                .FirstAsync(t => t.AssetId == asset.Id && t.TaskType == AssetEnrichmentType.Exif);
            Assert.Equal(EnrichmentStatus.Pending, task.Status);
        });
    }

    [Fact]
    public async Task Retry_MlTaskWithTheModelSwitchedOff_IsRefused()
    {
        // The worker would "complete" the job without analysing anything, and
        // the detail sheet would show "en cola" and then "nunca" again.
        var (user, client) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(user.Id, "off.jpg", []);
        using (var scope = Factory.Services.CreateScope())
        {
            var settings = scope.ServiceProvider.GetRequiredService<SettingsService>();
            await settings.SetSettingAsync("SceneClassification.Enabled", "false", Guid.Empty);
        }

        var response = await client.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry?taskType=SceneClassification", null);

        Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<Dictionary<string, string>>();
        Assert.Contains("Ajustes", body!["error"]);
        await WithDbContextAsync(async db =>
            Assert.Equal(0, await db.AssetEnrichmentTasks.CountAsync(t => t.AssetId == asset.Id)));
    }

    [Fact]
    public async Task Retry_UnknownTaskType_ReturnsBadRequest()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(user.Id, "photo.jpg", tasks: Array.Empty<(AssetEnrichmentType, EnrichmentStatus, string?)>());

        var response = await client.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry?taskType=Bogus",
            content: null);
        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task Retry_OtherUser_ReturnsForbidden()
    {
        var (owner, _) = await CreateAuthenticatedUserAsync();
        var (_, intruderClient) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(owner.Id, "photo.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        });

        var response = await intruderClient.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry?taskType=Thumbnails",
            content: null);
        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    // ─── POST /api/assets/{id}/enrichment/retry-all ──────────────────────────

    [Fact]
    public async Task RetryAll_OnlyTouchesFailedTasks()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(user.Id, "photo.jpg", new[]
        {
            (AssetEnrichmentType.Exif, EnrichmentStatus.Completed, (string?)null),
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
            (AssetEnrichmentType.MediaRecognition, EnrichmentStatus.Failed, (string?)"kaboom"),
            (AssetEnrichmentType.FaceRecognition, EnrichmentStatus.Pending, (string?)null),
        });

        var response = await client.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry-all",
            content: null);
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<RetryAllResponse>();
        Assert.NotNull(body);
        Assert.Equal(2, body!.Retried);

        await WithDbContextAsync(async db =>
        {
            var rows = await db.AssetEnrichmentTasks
                .AsNoTracking()
                .Where(t => t.AssetId == asset.Id)
                .OrderBy(t => t.TaskType)
                .ToListAsync();

            var byType = rows.ToDictionary(t => t.TaskType);
            // Completed left alone.
            Assert.Equal(EnrichmentStatus.Completed, byType[AssetEnrichmentType.Exif].Status);
            // Failed → reset to Pending with cleared bookkeeping.
            Assert.Equal(EnrichmentStatus.Pending, byType[AssetEnrichmentType.Thumbnails].Status);
            Assert.Null(byType[AssetEnrichmentType.Thumbnails].ErrorMessage);
            Assert.Equal(EnrichmentStatus.Pending, byType[AssetEnrichmentType.MediaRecognition].Status);
            // Already-Pending row left alone.
            Assert.Equal(EnrichmentStatus.Pending, byType[AssetEnrichmentType.FaceRecognition].Status);
        });
    }

    [Fact]
    public async Task RetryAll_OtherUser_ReturnsForbidden()
    {
        var (owner, _) = await CreateAuthenticatedUserAsync();
        var (_, intruderClient) = await CreateAuthenticatedUserAsync();
        var asset = await SeedAssetWithTasksAsync(owner.Id, "photo.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        });

        var response = await intruderClient.PostAsync(
            $"/api/assets/{asset.Id}/enrichment/retry-all",
            content: null);
        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    // ─── GET /api/assets/enrichment/pending ──────────────────────────────────

    [Fact]
    public async Task ListPending_ReturnsAssetsWithPendingOrFailed_OmitsFullyCompleted()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var pendingAsset = await SeedAssetWithTasksAsync(user.Id, "pending.jpg", new[]
        {
            (AssetEnrichmentType.Exif, EnrichmentStatus.Completed, (string?)null),
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Pending, (string?)null),
        }, fullPath: BackupPath(user));
        var failedAsset = await SeedAssetWithTasksAsync(user.Id, "failed.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"ffmpeg crashed"),
            (AssetEnrichmentType.FaceRecognition, EnrichmentStatus.Failed, (string?)"no model"),
        }, fullPath: BackupPath(user));
        // Fully completed asset — must NOT appear in the listing.
        await SeedAssetWithTasksAsync(user.Id, "done.jpg", new[]
        {
            (AssetEnrichmentType.Exif, EnrichmentStatus.Completed, (string?)null),
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Completed, (string?)null),
        }, fullPath: BackupPath(user));

        var response = await client.GetAsync("/api/assets/enrichment/pending?pageSize=50");
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<PendingResponse>();

        Assert.NotNull(body);
        Assert.Equal(2, body!.TotalAssets);
        Assert.Equal(1, body.InFlightAssets);
        Assert.Equal(1, body.FailedAssets);
        Assert.Equal(2, body.Items.Count);

        var pendingItem = body.Items.First(i => i.AssetId == pendingAsset.Id);
        Assert.Equal(1, pendingItem.Pending);
        Assert.Equal(0, pendingItem.Failed);
        Assert.Empty(pendingItem.FailedTaskTypes);

        var failedItem = body.Items.First(i => i.AssetId == failedAsset.Id);
        Assert.Equal(0, failedItem.Pending);
        Assert.Equal(2, failedItem.Failed);
        Assert.Equal(2, failedItem.FailedTaskTypes.Count);
        Assert.Contains("Thumbnails", failedItem.FailedTaskTypes);
        Assert.Contains("FaceRecognition", failedItem.FailedTaskTypes);
    }

    [Fact]
    public async Task ListPending_DoesNotLeakOtherUsersAssets()
    {
        var (owner, _) = await CreateAuthenticatedUserAsync();
        var ownerPath = BackupPath(owner);
        var (_, intruderClient) = await CreateAuthenticatedUserAsync();
        await SeedAssetWithTasksAsync(owner.Id, "secret.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        }, fullPath: ownerPath);

        var response = await intruderClient.GetAsync("/api/assets/enrichment/pending?pageSize=50");
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<PendingResponse>();
        Assert.NotNull(body);
        Assert.Equal(0, body!.TotalAssets);
        Assert.Empty(body.Items);
    }

    [Fact]
    public async Task ListPending_Paginates_ByFileCreatedAtCursor()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var baseDate = DateTime.UtcNow.AddDays(-10);
        var assetIds = new List<Guid>();
        for (var i = 0; i < 4; i++)
        {
            var a = await SeedAssetWithTasksAsync(
                user.Id, $"asset-{i}.jpg",
                new[] { (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"err") },
                fileCreatedAt: baseDate.AddDays(i),
                fullPath: BackupPath(user));
            assetIds.Add(a.Id);
        }

        // First page (newest first).
        var firstResponse = await client.GetAsync("/api/assets/enrichment/pending?pageSize=2");
        var firstPage = await firstResponse.Content.ReadFromJsonAsync<PendingResponse>();
        Assert.NotNull(firstPage);
        Assert.Equal(4, firstPage!.TotalAssets);
        Assert.Equal(2, firstPage.Items.Count);
        Assert.NotNull(firstPage.NextCursor);
        // Sorted desc by FileCreatedAt: newest two are indexes 3 and 2.
        Assert.Equal(assetIds[3], firstPage.Items[0].AssetId);
        Assert.Equal(assetIds[2], firstPage.Items[1].AssetId);

        // Second page using the cursor.
        var cursor = firstPage.NextCursor!.Value.ToString("o");
        var secondResponse = await client.GetAsync(
            $"/api/assets/enrichment/pending?pageSize=2&cursor={Uri.EscapeDataString(cursor)}");
        var secondPage = await secondResponse.Content.ReadFromJsonAsync<PendingResponse>();
        Assert.NotNull(secondPage);
        Assert.Equal(2, secondPage!.Items.Count);
        Assert.Equal(assetIds[1], secondPage.Items[0].AssetId);
        Assert.Equal(assetIds[0], secondPage.Items[1].AssetId);
        Assert.Null(secondPage.NextCursor); // no more pages.
    }

    [Fact]
    public async Task ListPending_IgnoresAssetsOutsideMobileBackup()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        await SeedAssetWithTasksAsync(user.Id, "library.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Pending, (string?)null),
        }, fullPath: $"/assets/users/{user.Username}/Viajes/{Guid.NewGuid()}.jpg");
        var backup = await SeedAssetWithTasksAsync(user.Id, "backup.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Pending, (string?)null),
        }, fullPath: BackupPath(user));

        var body = await client.GetFromJsonAsync<PendingResponse>("/api/assets/enrichment/pending?pageSize=50");

        Assert.NotNull(body);
        Assert.Equal(1, body!.TotalAssets);
        Assert.Equal(1, body.InFlightAssets);
        Assert.Equal(backup.Id, Assert.Single(body.Items).AssetId);
    }

    [Fact]
    public async Task ListPending_SupersededFailureAndScheduledRetry_AreNotErrors()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var now = DateTime.UtcNow;

        // Failed once, then a fresh row completed: the old Failed row stays
        // behind and used to keep the asset listed forever.
        var recovered = await SeedAssetWithTasksAsync(user.Id, "recovered.jpg",
            Array.Empty<(AssetEnrichmentType, EnrichmentStatus, string?)>(), fullPath: BackupPath(user));
        // Failed with a retry on the calendar: still the queue's business.
        var retrying = await SeedAssetWithTasksAsync(user.Id, "retrying.jpg",
            Array.Empty<(AssetEnrichmentType, EnrichmentStatus, string?)>(), fullPath: BackupPath(user));

        await WithDbContextAsync(async db =>
        {
            db.AssetEnrichmentTasks.AddRange(
                new AssetEnrichmentTask
                {
                    AssetId = recovered.Id, TaskType = AssetEnrichmentType.Thumbnails,
                    Status = EnrichmentStatus.Failed, AttemptCount = 3, CreatedAt = now.AddDays(-2),
                },
                new AssetEnrichmentTask
                {
                    AssetId = recovered.Id, TaskType = AssetEnrichmentType.Thumbnails,
                    Status = EnrichmentStatus.Completed, CreatedAt = now.AddDays(-1),
                },
                new AssetEnrichmentTask
                {
                    AssetId = retrying.Id, TaskType = AssetEnrichmentType.FaceRecognition,
                    Status = EnrichmentStatus.Failed, AttemptCount = 1, CreatedAt = now,
                    NextRetryAt = now.AddMinutes(10),
                });
            await db.SaveChangesAsync();
        });

        var body = await client.GetFromJsonAsync<PendingResponse>("/api/assets/enrichment/pending?pageSize=50");

        Assert.NotNull(body);
        Assert.Equal(1, body!.TotalAssets);
        Assert.Equal(1, body.InFlightAssets);
        Assert.Equal(0, body.FailedAssets);
        var item = Assert.Single(body.Items);
        Assert.Equal(retrying.Id, item.AssetId);
        Assert.Equal(1, item.Pending);
        Assert.Equal(0, item.Failed);
        Assert.Empty(item.FailedTaskTypes);
    }

    // ─── POST /api/assets/enrichment/retry-failed ────────────────────────────

    private sealed record RetryMyFailedResponse(int Retried, int Assets);

    [Fact]
    public async Task RetryMyFailed_ResetsExactlyTheFailuresThePendingListCounts()
    {
        var (user, client) = await CreateAuthenticatedUserAsync();
        var (other, _) = await CreateAuthenticatedUserAsync();
        var now = DateTime.UtcNow;
        var none = Array.Empty<(AssetEnrichmentType, EnrichmentStatus, string?)>();

        var twoFailed = await SeedAssetWithTasksAsync(user.Id, "two.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
            (AssetEnrichmentType.FaceRecognition, EnrichmentStatus.Failed, (string?)"boom"),
            (AssetEnrichmentType.Exif, EnrichmentStatus.Completed, (string?)null),
        }, fullPath: BackupPath(user));
        var oneFailed = await SeedAssetWithTasksAsync(user.Id, "one.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        }, fullPath: BackupPath(user));
        var suppressed = await SeedAssetWithTasksAsync(user.Id, "suppressed.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Suppressed, (string?)"corrupt"),
        }, fullPath: BackupPath(user));
        var outsideBackup = await SeedAssetWithTasksAsync(user.Id, "outside.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        }, fullPath: $"/assets/users/{user.Username}/Viajes/{Guid.NewGuid()}.jpg");
        var othersFailed = await SeedAssetWithTasksAsync(other.Id, "other.jpg", new[]
        {
            (AssetEnrichmentType.Thumbnails, EnrichmentStatus.Failed, (string?)"boom"),
        }, fullPath: BackupPath(other));
        var retrying = await SeedAssetWithTasksAsync(user.Id, "retrying.jpg", none, fullPath: BackupPath(user));
        var recovered = await SeedAssetWithTasksAsync(user.Id, "recovered.jpg", none, fullPath: BackupPath(user));
        await WithDbContextAsync(async db =>
        {
            db.AssetEnrichmentTasks.AddRange(
                new AssetEnrichmentTask
                {
                    AssetId = retrying.Id, TaskType = AssetEnrichmentType.Thumbnails,
                    Status = EnrichmentStatus.Failed, AttemptCount = 1, NextRetryAt = now.AddMinutes(10),
                },
                new AssetEnrichmentTask
                {
                    AssetId = recovered.Id, TaskType = AssetEnrichmentType.Thumbnails,
                    Status = EnrichmentStatus.Failed, AttemptCount = 3, CreatedAt = now.AddDays(-2),
                },
                new AssetEnrichmentTask
                {
                    AssetId = recovered.Id, TaskType = AssetEnrichmentType.Thumbnails,
                    Status = EnrichmentStatus.Completed, CreatedAt = now.AddDays(-1),
                });
            await db.SaveChangesAsync();
        });

        var before = await client.GetFromJsonAsync<PendingResponse>("/api/assets/enrichment/pending?pageSize=50");
        Assert.Equal(2, before!.FailedAssets);

        var response = await client.PostAsync("/api/assets/enrichment/retry-failed", content: null);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<RetryMyFailedResponse>();
        Assert.Equal(new RetryMyFailedResponse(Retried: 3, Assets: 2), body);

        var statuses = await WithDbContextAsync(db => db.AssetEnrichmentTasks.AsNoTracking()
            .Select(t => new { t.AssetId, t.Status, t.NextRetryAt })
            .ToListAsync());
        EnrichmentStatus[] Of(Asset asset) =>
            statuses.Where(t => t.AssetId == asset.Id).Select(t => t.Status).Order().ToArray();

        // The worker may already be on them: anything but Failed is fine.
        Assert.DoesNotContain(EnrichmentStatus.Failed, Of(twoFailed));
        Assert.DoesNotContain(EnrichmentStatus.Failed, Of(oneFailed));
        Assert.Equal(new[] { EnrichmentStatus.Suppressed }, Of(suppressed));
        Assert.Equal(new[] { EnrichmentStatus.Failed }, Of(outsideBackup));
        Assert.Equal(new[] { EnrichmentStatus.Failed }, Of(othersFailed));
        Assert.Equal(new[] { EnrichmentStatus.Failed }, Of(retrying));
        Assert.NotNull(statuses.Single(t => t.AssetId == retrying.Id).NextRetryAt);
        Assert.Equal(new[] { EnrichmentStatus.Completed, EnrichmentStatus.Failed }, Of(recovered));
    }

    [Fact]
    public async Task RetryMyFailed_WithNothingFailed_RetriesNothing()
    {
        var (_, client) = await CreateAuthenticatedUserAsync();

        var response = await client.PostAsync("/api/assets/enrichment/retry-failed", content: null);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal(new RetryMyFailedResponse(0, 0), await response.Content.ReadFromJsonAsync<RetryMyFailedResponse>());
    }

    [Fact]
    public async Task RetryMyFailed_RequiresAuthentication()
    {
        var response = await CreateClient().PostAsync("/api/assets/enrichment/retry-failed", content: null);
        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }
}
