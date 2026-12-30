using System.Security.Claims;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Shared.Authorization;
using Photonne.Server.Api.Features.Timeline;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.UploadAssets;

public class UploadAssetsEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        app.MapPost("/api/assets/upload", Handle)
            .DisableAntiforgery()
            .WithName("UploadAsset")
            .WithTags("Assets")
            .WithDescription("Uploads an asset to the internal storage and indexes it")
            .Produces<ApiError>(StatusCodes.Status409Conflict)
            .Produces<ApiError>(StatusCodes.Status413PayloadTooLarge)
            .RequireAuthorization()
            .RequireRateLimiting("demo-upload");
    }

    private const string DefaultDestinationFolder = "Uploads";
    private const string MobileBackupDestinationFolder = "MobileBackup";

    private async Task<Results<Ok<UploadAssetResponse>, BadRequest<ApiError>, UnauthorizedHttpResult, JsonHttpResult<ApiError>>> Handle(
        [FromForm] IFormFile file,
        [FromForm] string? destination,
        [FromForm] string? deviceName,
        [FromForm] string? fileModifiedAt,
        [FromForm] string? fileCreatedAt,
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] FileHashService hashService,
        [FromServices] IEnrichmentService enrichmentService,
        [FromServices] SettingsService settingsService,
        [FromServices] AllowedFolderCache allowedFolders,
        [FromServices] ILogger<UploadAssetsEndpoint> logger,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (file == null || file.Length == 0)
            return TypedResults.BadRequest(new ApiError("No file uploaded", "no_file_uploaded"));

        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        if (userIdClaim == null || !Guid.TryParse(userIdClaim.Value, out var userId))
        {
            return TypedResults.Unauthorized();
        }
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();

        var limitError = await CheckUploadLimitsAsync(
            dbContext, settingsService, userId, file.Length, cancellationToken);
        if (limitError != null) return limitError;

        // 1. Save file to temporary location to calculate hash
        var tempPath = Path.Combine(Path.GetTempPath(), Guid.NewGuid().ToString() + Path.GetExtension(file.FileName));
        try
        {
            using (var stream = new FileStream(tempPath, FileMode.Create))
            {
                await file.CopyToAsync(stream, cancellationToken);
            }

            var response = await IngestAsync(
                dbContext, hashService, enrichmentService, settingsService, allowedFolders,
                userId, username, tempPath, file.FileName, destination, deviceName,
                ParseClientTimestamp(fileModifiedAt), ParseClientTimestamp(fileCreatedAt),
                cancellationToken);
            return TypedResults.Ok(response);
        }
        catch (Exception ex)
        {
            // Log with the user and file name (the global handler doesn't know
            // them), drop the temp file, and let the global handler answer 500.
            logger.LogError(ex, "Upload failed for user {Username}, file {FileName}", username, file.FileName);
            if (File.Exists(tempPath)) File.Delete(tempPath);
            throw;
        }
    }

    /// <summary>
    /// Files a finished upload (a complete file at <paramref name="tempPath"/>)
    /// into the user's library: the destination folder, its hash and the
    /// duplicate check, the move into place with the device's dates, the Asset
    /// row and the enrichment queue. Shared by the single-request upload and
    /// the resumable one, so both file the same way. The temp file is moved
    /// or, for a duplicate, deleted.
    /// </summary>
    internal static async Task<UploadAssetResponse> IngestAsync(
        ApplicationDbContext dbContext,
        FileHashService hashService,
        IEnrichmentService enrichmentService,
        SettingsService settingsService,
        AllowedFolderCache allowedFolders,
        Guid userId,
        string username,
        string tempPath,
        string originalFileName,
        string? destination,
        string? deviceName,
        DateTime? modifiedUtc,
        DateTime? createdUtc,
        CancellationToken cancellationToken)
    {
        // Resolve the destination folder. Manual uploads always go to /Uploads.
        // Mobile backups go to /MobileBackup, optionally with a per-device subfolder
        // (/MobileBackup/{deviceName}/) so the same user backing up multiple phones
        // keeps them visually separated.
        var uploadsVirtualPath = ResolveDestinationVirtualPath(username, destination, deviceName);
        var uploadsRootPath = await settingsService.ResolvePhysicalPathAsync(uploadsVirtualPath);

        var uploadsFolder = await EnsureFolderRecordAsync(dbContext, userId, uploadsVirtualPath, cancellationToken);

        // The folder is born with the first upload: without this, a new library
        // looks empty until the cached set of readable folders expires.
        if (uploadsFolder != null && !(await allowedFolders.GetAllowedFolderIdsAsync(
                dbContext, userId, $"/assets/users/{username}", cancellationToken)).Contains(uploadsFolder.Id))
            allowedFolders.Invalidate(userId);

        if (!Directory.Exists(uploadsRootPath))
            Directory.CreateDirectory(uploadsRootPath);

        // 2. Calculate hash
        var checksum = await hashService.CalculateFileHashAsync(tempPath, cancellationToken);

        // 3. Check if it already exists in the user's own library. Another
        // user's copy doesn't count: answering with it would tell the
        // uploader that someone else has the file (and its id), and the
        // upload would be dropped without ever reaching their library.
        // A copy in their own trash does count, so a backup doesn't bring
        // back what they deleted.
        var existingAsset = await dbContext.Assets
            .FirstOrDefaultAsync(a => a.Checksum == checksum && a.OwnerId == userId, cancellationToken);
        if (existingAsset != null)
        {
            File.Delete(tempPath);
            return new UploadAssetResponse("Asset already exists", existingAsset.Id);
        }

        // 4. Move to final destination (Managed Library)
        var finalFileName = originalFileName;
        var targetPath = Path.Combine(uploadsRootPath, finalFileName);

        // Handle filename collisions
        if (File.Exists(targetPath))
        {
            finalFileName = $"{Guid.NewGuid()}_{originalFileName}";
            targetPath = Path.Combine(uploadsRootPath, finalFileName);
        }

        File.Move(tempPath, targetPath);

        // Restore the original device timestamps the client sent along —
        // otherwise the moved temp file carries the upload time and the
        // library loses the real mtime forever. Same pattern as
        // SyncAssetEndpoint, creation time first: on Linux, which has no
        // way to set the birth time, SetCreationTimeUtc writes the mtime
        // instead, so it has to go before the mtime it would overwrite.
        // The Asset row below uses the parsed values directly so the
        // database stays correct anyway.
        if (createdUtc.HasValue) File.SetCreationTimeUtc(targetPath, createdUtc.Value);
        if (modifiedUtc.HasValue) File.SetLastWriteTimeUtc(targetPath, modifiedUtc.Value);

        // 5. Create Asset record with the minimum the backup contract requires:
        // file on disk + Asset row + checksum + owner/folder. Enrichment
        // (EXIF, thumbnails, media tags, ML) is enqueued and runs in the
        // background — failure there does NOT fail the upload.
        var fileInfo = new FileInfo(targetPath);
        var extension = Path.GetExtension(targetPath).ToLowerInvariant();
        var assetType = MediaFileTypes.Classify(extension);
        var dbPath = await settingsService.VirtualizePathAsync(targetPath);
        var seedTz = await MetadataTimeZone.ResolveAsync(settingsService, cancellationToken);

        var asset = new Asset
        {
            FileName = finalFileName,
            FullPath = dbPath,
            FileSize = fileInfo.Length,
            Checksum = checksum,
            Type = assetType,
            Extension = extension,
            FileCreatedAt = createdUtc ?? fileInfo.CreationTimeUtc,
            FileModifiedAt = modifiedUtc ?? fileInfo.LastWriteTimeUtc,
            // Seed CapturedAt from the client-supplied timestamps (the
            // device's original dates) falling back to the filesystem, as
            // local wall-clock (same frame as EXIF dates); CapturedAtSource
            // stays FileSystem so the EXIF enrichment worker overwrites it
            // with DateTimeOriginal as soon as it runs.
            CapturedAt = MetadataTimeZone.ToLocalWallClock(
                createdUtc ?? modifiedUtc ?? fileInfo.CreationTimeUtc, seedTz),
            ScannedAt = DateTime.UtcNow,
            FolderId = uploadsFolder?.Id,
            OwnerId = userId
        };

        dbContext.Assets.Add(asset);
        await dbContext.SaveChangesAsync(cancellationToken);

        // 6. Enqueue the full enrichment pipeline.
        if (assetType == AssetType.Image || assetType == AssetType.Video)
        {
            await enrichmentService.EnqueueAsync(asset.Id, AssetEnrichmentType.Exif, cancellationToken);
            await enrichmentService.EnqueueAsync(asset.Id, AssetEnrichmentType.MediaRecognition, cancellationToken);
        }
        await enrichmentService.EnqueueAsync(asset.Id, AssetEnrichmentType.Thumbnails, cancellationToken);
        // ML tasks gate themselves at execution time (image type + size), so it's
        // fine to enqueue them eagerly here — the worker dispatch will short-circuit
        // for video or tiny assets.

        return new UploadAssetResponse("Asset uploaded successfully", asset.Id);
    }

    /// <summary>
    /// The global maximum upload size (ServerSettings.MaxUploadSizeMb, 0 = no
    /// limit) and the user's storage quota. Null when <paramref name="length"/>
    /// more bytes fit; otherwise the 413/409 response to return.
    /// </summary>
    internal static async Task<JsonHttpResult<ApiError>?> CheckUploadLimitsAsync(
        ApplicationDbContext dbContext,
        SettingsService settingsService,
        Guid userId,
        long length,
        CancellationToken cancellationToken)
    {
        var maxUploadRaw = await settingsService.GetSettingAsync(
            "ServerSettings.MaxUploadSizeMb", Guid.Empty, "0");
        if (int.TryParse(maxUploadRaw, out var maxUploadMb) && maxUploadMb > 0)
        {
            var maxBytes = (long)maxUploadMb * 1024L * 1024L;
            if (length > maxBytes)
            {
                return TypedResults.Json(
                    new ApiError($"El archivo supera el tamaño máximo permitido ({maxUploadMb} MB).", "upload_too_large"),
                    statusCode: StatusCodes.Status413PayloadTooLarge);
            }
        }

        var dbUser = await dbContext.Users.FindAsync(new object[] { userId }, cancellationToken);
        if (dbUser?.StorageQuotaBytes.HasValue == true)
        {
            var usedBytes = await dbContext.Assets
                .Where(a => a.OwnerId == userId && a.DeletedAt == null)
                .Where(StorageSpaces.CountsTowardsQuota)
                .SumAsync(a => (long?)a.FileSize, cancellationToken) ?? 0L;

            if (usedBytes + length > dbUser.StorageQuotaBytes.Value)
                return TypedResults.Json(
                    new ApiError("Has alcanzado el límite de almacenamiento asignado.", "storage_quota_exceeded"),
                    statusCode: StatusCodes.Status409Conflict);
        }

        return null;
    }

    /// <summary>
    /// Parses a client-supplied epoch-milliseconds timestamp form field.
    /// Returns null for missing, malformed, or implausible values (before
    /// the Unix epoch or more than 5 minutes in the future — clock skew
    /// tolerance) so a buggy or malicious client can't poison file dates.
    /// </summary>
    internal static DateTime? ParseClientTimestamp(string? epochMillis)
    {
        if (string.IsNullOrWhiteSpace(epochMillis)) return null;
        if (!long.TryParse(epochMillis, out var millis) || millis <= 0) return null;

        DateTime parsed;
        try
        {
            parsed = DateTimeOffset.FromUnixTimeMilliseconds(millis).UtcDateTime;
        }
        catch (ArgumentOutOfRangeException)
        {
            return null;
        }

        return parsed > DateTime.UtcNow.AddMinutes(5) ? null : parsed;
    }

    private static string ResolveDestinationFolder(string? destination)
    {
        if (string.IsNullOrWhiteSpace(destination)) return DefaultDestinationFolder;
        return destination.Trim().ToLowerInvariant() switch
        {
            "mobile-backup" => MobileBackupDestinationFolder,
            "uploads" => DefaultDestinationFolder,
            _ => DefaultDestinationFolder
        };
    }

    /// <summary>
    /// Builds the per-user virtual destination path. The optional
    /// <paramref name="deviceName"/> only takes effect for the MobileBackup
    /// destination — manual /Uploads is always flat. Sanitizes the device name
    /// before using it as a path segment so a malicious or messy client can't
    /// inject path traversal or create absurd directory names.
    /// </summary>
    internal static string ResolveDestinationVirtualPath(string username, string? destination, string? deviceName)
    {
        var folder = ResolveDestinationFolder(destination);
        var basePath = $"/assets/users/{username}/{folder}";

        if (folder != MobileBackupDestinationFolder) return basePath;

        var sanitized = DeviceFolderSanitizer.Sanitize(deviceName);
        return sanitized == null ? basePath : $"{basePath}/{sanitized}";
    }

    internal static async Task<Folder?> EnsureFolderRecordAsync(
        ApplicationDbContext dbContext,
        Guid userId,
        string folderPath,
        CancellationToken cancellationToken)
    {
        var normalizedPath = folderPath.Replace('\\', '/').TrimEnd('/');
        if (string.IsNullOrEmpty(normalizedPath))
        {
            return null;
        }

        var existing = await dbContext.Folders
            .FirstOrDefaultAsync(f => f.Path == normalizedPath, cancellationToken);
        if (existing != null)
        {
            await EnsureFolderPermissionAsync(dbContext, userId, existing.Id, cancellationToken);
            return existing;
        }

        var parentPath = Path.GetDirectoryName(normalizedPath)?.Replace('\\', '/').TrimEnd('/');
        Folder? parentFolder = null;
        if (!string.IsNullOrEmpty(parentPath))
        {
            parentFolder = await dbContext.Folders
                .FirstOrDefaultAsync(f => f.Path == parentPath, cancellationToken);

            if (parentFolder == null)
            {
                parentFolder = new Folder
                {
                    Path = parentPath,
                    Name = Path.GetFileName(parentPath),
                    ParentFolderId = null
                };
                dbContext.Folders.Add(parentFolder);
                await dbContext.SaveChangesAsync(cancellationToken);

                await EnsureFolderPermissionAsync(dbContext, userId, parentFolder.Id, cancellationToken);
            }
        }

        var folder = new Folder
        {
            Path = normalizedPath,
            Name = Path.GetFileName(normalizedPath),
            ParentFolderId = parentFolder?.Id
        };

        dbContext.Folders.Add(folder);
        await dbContext.SaveChangesAsync(cancellationToken);

        await EnsureFolderPermissionAsync(dbContext, userId, folder.Id, cancellationToken);
        return folder;
    }

    private static async Task EnsureFolderPermissionAsync(
        ApplicationDbContext dbContext,
        Guid userId,
        Guid folderId,
        CancellationToken cancellationToken)
    {
        var exists = await dbContext.FolderPermissions
            .AnyAsync(p => p.UserId == userId && p.FolderId == folderId, cancellationToken);
        if (exists)
        {
            return;
        }

        // Inherited semantics: personal-space folders and folders already
        // covered by an ancestor grant don't need their own row.
        if (await FolderPermissionGuard.IsRedundantFullGrantAsync(dbContext, userId, folderId, cancellationToken))
        {
            return;
        }

        dbContext.FolderPermissions.Add(new FolderPermission
        {
            UserId = userId,
            FolderId = folderId,
            CanRead = true,
            CanWrite = true,
            CanDelete = true,
            CanManagePermissions = true,
            GrantedByUserId = userId
        });
        await dbContext.SaveChangesAsync(cancellationToken);
    }
}

public sealed record UploadAssetResponse(string Message, Guid AssetId);
