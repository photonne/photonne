using System.Security.Claims;
using System.Text.Json;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Photonne.Server.Api.Features.Assets;
using Photonne.Server.Api.Shared.Authorization;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Extensions;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Features.Pins;
using Photonne.Server.Api.Features.Timeline;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;
using Scalar.AspNetCore;

namespace Photonne.Server.Api.Features.Folders;

public class FoldersEndpoint : IEndpoint
{
    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        var group = app.MapGroup("/api/folders")
            .WithTags("Folders")
            .RequireAuthorization();

        group.MapGet("", GetAllFolders)
            .CodeSample(
                codeSample: "curl -X GET \"http://localhost:5000/api/folders\" -H \"Accept: application/json\"",
                label: "cURL Example")
            .WithName("GetAllFolders")
            .WithDescription("Gets all folders")
            .AddOpenApiOperationTransformer((operation, context, ct) =>
            {
                operation.Summary = "Get all folders";
                operation.Description = "Returns a list of all folders registered in the database, including the count of assets in each folder.";
                return Task.CompletedTask;
            });

        group.MapGet("{folderId}", GetFolderById)
            .CodeSample(
                codeSample: "curl -X GET \"http://localhost:5000/api/folders/1\" -H \"Accept: application/json\"",
                label: "cURL Example")
            .WithName("GetFolderById")
            .WithDescription("Gets a folder by ID")
            .AddOpenApiOperationTransformer((operation, context, ct) =>
            {
                operation.Summary = "Get folder by ID";
                operation.Description = "Returns details of a specific folder, including its subfolders.";
                return Task.CompletedTask;
            });

        group.MapGet("{folderId}/assets", GetFolderAssets)
            .CodeSample(
                codeSample: "curl -X GET \"http://localhost:5000/api/folders/1/assets\" -H \"Accept: application/json\"",
                label: "cURL Example")
            .WithName("GetFolderAssets")
            .WithDescription("Gets all assets in a folder")
            .AddOpenApiOperationTransformer((operation, context, ct) =>
            {
                operation.Summary = "Get folder assets";
                operation.Description = "Returns a list of all media assets contained in a specific folder.";
                return Task.CompletedTask;
            });

        group.MapGet("tree", GetFolderTree)
            .CodeSample(
                codeSample: "curl -X GET \"http://localhost:5000/api/folders/tree\" -H \"Accept: application/json\"",
                label: "cURL Example")
            .WithName("GetFolderTree")
            .WithDescription("Gets the complete folder tree structure")
            .AddOpenApiOperationTransformer((operation, context, ct) =>
            {
                operation.Summary = "Get folder tree";
                operation.Description = "Returns the hierarchical structure of all folders, useful for tree-view navigation.";
                return Task.CompletedTask;
            });

        group.MapPost("", CreateFolder)
            .WithName("CreateFolder")
            .WithDescription("Creates a folder under the current user");

        group.MapPut("{folderId}", UpdateFolder)
            .WithName("UpdateFolder")
            .WithDescription("Updates a folder name or parent");

        group.MapDelete("{folderId}", DeleteFolder)
            .WithName("DeleteFolder")
            .WithDescription("Deletes a folder and moves its contents to the trash");

        group.MapPost("batch/delete", DeleteFoldersBatch)
            .WithName("DeleteFoldersBatch")
            .WithDescription("Deletes several folders in one request, each as DELETE /api/folders/{folderId} would; a folder inside another of the batch goes with it");

        group.MapPost("batch/move", MoveFoldersBatch)
            .WithName("MoveFoldersBatch")
            .WithDescription("Moves several folders under one parent (or to the root) in one request, each keeping its name; a folder inside another of the batch travels with it");

        group.MapPut("{folderId}/cover", SetFolderCover)
            .WithName("SetFolderCover")
            .WithDescription("Chooses one of the folder's photos as its cover, instead of the newest one");

        group.MapDelete("{folderId}/cover", ClearFolderCover)
            .WithName("ClearFolderCover")
            .WithDescription("Goes back to the automatic cover (the folder's newest photo)");

        group.MapPut("{folderId}/pin", PinFolder)
            .WithName("PinFolder")
            .WithDescription("Pins a folder for the current user only (idempotent)");

        group.MapDelete("{folderId}/pin", UnpinFolder)
            .WithName("UnpinFolder")
            .WithDescription("Unpins a folder for the current user only (idempotent)");

        group.MapPut("{folderId}/discovery-visibility", SetFolderDiscoveryVisibility)
            .WithName("SetFolderDiscoveryVisibility")
            .WithDescription("Per-user opt-out: include/exclude a shared folder from my timeline, memories, people and search (still administrable in Folders)");

        group.MapPost("assets/move", MoveFolderAssets)
            .WithName("MoveFolderAssets")
            .WithDescription("Moves assets between folders");

        group.MapPost("assets/remove", RemoveFolderAssets)
            .WithName("RemoveFolderAssets")
            .WithDescription("Removes assets from a folder");

        group.MapGet("library/{libraryId}/root", GetLibraryRootFolder)
            .WithName("GetLibraryRootFolder")
            .WithDescription("Gets the root folder of an external library");
    }

    /// <summary>The viewer's own folder pins, by folder id. Pins are per user.</summary>
    private static Task<Dictionary<Guid, FolderPin>> GetPinsAsync(
        ApplicationDbContext dbContext, Guid userId, CancellationToken cancellationToken) =>
        dbContext.FolderPins.AsNoTracking()
            .Where(p => p.UserId == userId)
            .ToDictionaryAsync(p => p.FolderId, cancellationToken);

    private static DateTime? PinnedAtOrNull(Dictionary<Guid, FolderPin> pins, Guid folderId) =>
        pins.GetValueOrDefault(folderId)?.PinnedAt;

    private static int? PinPositionOrNull(Dictionary<Guid, FolderPin> pins, Guid folderId) =>
        pins.GetValueOrDefault(folderId)?.Position;

    private async Task<Results<Ok<FolderResponse>, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult>> GetLibraryRootFolder(
        [FromServices] ApplicationDbContext dbContext,
        [FromRoute] Guid libraryId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
            return TypedResults.Unauthorized();

        var library = await dbContext.ExternalLibraries
            .FirstOrDefaultAsync(l => l.Id == libraryId, cancellationToken);

        if (library == null)
            return TypedResults.NotFound(new ApiError($"Library {libraryId} not found", "library_not_found"));

        var hasAccess = await dbContext.ExternalLibraryPermissions
            .AnyAsync(p => p.UserId == userId && p.ExternalLibraryId == libraryId && p.CanRead, cancellationToken);
        if (!hasAccess)
            return TypedResults.Forbid();

        // Find root folder: ExternalLibraryId matches and parent does NOT belong to this library
        var rootFolder = await dbContext.Folders
            .Include(f => f.SubFolders)
            .Where(f => f.ExternalLibraryId == libraryId &&
                        (f.ParentFolderId == null ||
                         !dbContext.Folders.Any(p => p.Id == f.ParentFolderId && p.ExternalLibraryId == libraryId)))
            .FirstOrDefaultAsync(cancellationToken);

        if (rootFolder == null)
            return TypedResults.NotFound(new ApiError("Library has not been scanned yet or has no indexed folders.", "library_not_scanned"));

        // A library mirrors files as they are: no trash folders to count the other way.
        var librarySummaries = await GetFolderAssetSummariesAsync(
            dbContext, rootFolder.SubFolders.Prepend(rootFolder), binAware: false, cancellationToken);

        // Compute recursive asset counts for subfolders (single batch query)
        var libRecursiveCounts = new Dictionary<Guid, int>();
        if (rootFolder.SubFolders.Count > 0)
        {
            var rootNormPath = NormalizeVirtualPath(rootFolder.Path);
            var allDescendants = await dbContext.Folders
                .Where(f => EF.Functions.Like(f.Path, rootNormPath + "/%"))
                .Select(f => new { f.Id, f.Path, AssetCount = f.Assets.Count(a => a.DeletedAt == null) })
                .ToListAsync(cancellationToken);

            foreach (var sf in rootFolder.SubFolders)
            {
                var sfNormPath = NormalizeVirtualPath(sf.Path);
                var sfPrefix = sfNormPath + "/";
                var directCount = SummaryOf(librarySummaries, sf.Id).Count;
                var descendantCount = allDescendants
                    .Where(d => d.Id != sf.Id && d.Path.StartsWith(sfPrefix, StringComparison.OrdinalIgnoreCase))
                    .Sum(d => d.AssetCount);
                libRecursiveCounts[sf.Id] = directCount + descendantCount;
            }
        }

        // Same flags as every other folder response. A library is a
        // read-only mirror, so these are normally false; clients also gate
        // on ExternalLibraryId.
        var isAdmin = user.IsInRole("Admin");
        var libAccess = new Dictionary<Guid, (bool CanWrite, bool CanDelete)>();
        foreach (var f in rootFolder.SubFolders.Prepend(rootFolder))
        {
            libAccess[f.Id] = (
                await CanWriteFolderAsync(dbContext, userId, f.Id, isAdmin, cancellationToken),
                await CanDeleteFolderAsync(dbContext, userId, f.Id, isAdmin, cancellationToken));
        }

        var libPins = await GetPinsAsync(dbContext, userId, cancellationToken);

        var response = new FolderResponse
        {
            Id = rootFolder.Id,
            Path = rootFolder.Path,
            Name = rootFolder.Name,
            ParentFolderId = rootFolder.ParentFolderId,
            CreatedAt = rootFolder.CreatedAt,
            AssetCount = SummaryOf(librarySummaries, rootFolder.Id).Count,
            FirstAssetId = SummaryOf(librarySummaries, rootFolder.Id).FirstId,
            HasCustomCover = SummaryOf(librarySummaries, rootFolder.Id).HasCustomCover,
            PreviewAssetIds = SummaryOf(librarySummaries, rootFolder.Id).PreviewIds,
            IsOwner = false,
            CanWrite = libAccess[rootFolder.Id].CanWrite,
            CanDelete = libAccess[rootFolder.Id].CanDelete,
            IsShared = false,
            ExternalLibraryId = rootFolder.ExternalLibraryId,
            IsPinned = libPins.ContainsKey(rootFolder.Id),
            PinnedAt = PinnedAtOrNull(libPins, rootFolder.Id),
            PinPosition = PinPositionOrNull(libPins, rootFolder.Id),
            SubFolders = rootFolder.SubFolders.Select(sf => new FolderResponse
            {
                Id = sf.Id,
                Path = sf.Path,
                Name = sf.Name,
                ParentFolderId = sf.ParentFolderId,
                CreatedAt = sf.CreatedAt,
                AssetCount = libRecursiveCounts.GetValueOrDefault(sf.Id, SummaryOf(librarySummaries, sf.Id).Count),
                FirstAssetId = SummaryOf(librarySummaries, sf.Id).FirstId,
                HasCustomCover = SummaryOf(librarySummaries, sf.Id).HasCustomCover,
                PreviewAssetIds = SummaryOf(librarySummaries, sf.Id).PreviewIds,
                IsOwner = false,
                CanWrite = libAccess.GetValueOrDefault(sf.Id).CanWrite,
                CanDelete = libAccess.GetValueOrDefault(sf.Id).CanDelete,
                IsShared = false,
                ExternalLibraryId = sf.ExternalLibraryId,
                IsPinned = libPins.ContainsKey(sf.Id),
                PinnedAt = PinnedAtOrNull(libPins, sf.Id),
                PinPosition = PinPositionOrNull(libPins, sf.Id)
            }).ToList()
        };

        return TypedResults.Ok(response);
    }

    private async Task<Results<Ok<List<FolderResponse>>, UnauthorizedHttpResult>> GetAllFolders(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        var isAdmin = user.IsInRole("Admin");
        var cacheKey = $"folders:list:{userId}";
        if (cache.TryGetValue(cacheKey, out List<FolderResponse>? cachedFolders) && cachedFolders != null)
            return TypedResults.Ok(cachedFolders);

        var folders = await GetFoldersForUserAsync(dbContext, userId, isAdmin, cancellationToken);
        var summaries = await GetFolderAssetSummariesAsync(dbContext, folders, binAware: true, cancellationToken);

        var folderIds = folders.Select(f => f.Id).ToList();
        var sharedCounts = await dbContext.FolderPermissions
            .Include(p => p.Folder)
            .Where(p => folderIds.Contains(p.FolderId) && p.CanRead)
            .ToListAsync(cancellationToken);

        var usernameToIdMap = await GetUsernameToIdMapAsync(dbContext, cancellationToken);

        var folderSharedCounts = sharedCounts
            .GroupBy(p => p.FolderId)
            .Select(g =>
            {
                var samplePath = g.First().Folder.Path;
                var hasOwner = TryGetUserIdFromPath(samplePath, usernameToIdMap, out var ownerId);
                // Carpetas personales: excluir al dueño por ruta.
                // Carpetas compartidas: excluir al creador (permiso auto-concedido).
                var count = hasOwner
                    ? g.Count(p => p.UserId != ownerId)
                    : g.Count(p => p.GrantedByUserId != p.UserId);
                return new { FolderId = g.Key, Count = count };
            })
            .ToDictionary(x => x.FolderId, x => x.Count);

        var permissions = await dbContext.FolderPermissions
            .Where(p => p.UserId == userId)
            .ToListAsync(cancellationToken);

        var excludedFolderIds = await AllowedFolderCache.GetExcludedFolderIdsAsync(dbContext, userId, cancellationToken);
        var pins = await GetPinsAsync(dbContext, userId, cancellationToken);

        // Write/Delete access is inherited down a shared subtree (a grant
        // lives on the share root). Walk each folder's parent chain in-memory
        // against the user's grants — mirrors CanWriteFolderAsync /
        // CanDeleteFolderAsync without a per-folder round-trip.
        var writableGrantIds = permissions.Where(p => p.CanWrite).Select(p => p.FolderId).ToHashSet();
        var deletableGrantIds = permissions.Where(p => p.CanDelete).Select(p => p.FolderId).ToHashSet();
        var folderById = folders.ToDictionary(f => f.Id);

        var response = folders.Select(f =>
        {
            var userPerm = permissions.FirstOrDefault(p => p.FolderId == f.Id);
            return new FolderResponse
            {
                Id = f.Id,
                Path = f.Path,
                Name = f.Name,
                ParentFolderId = f.ParentFolderId,
                CreatedAt = f.CreatedAt,
                AssetCount = SummaryOf(summaries, f.Id).Count,
                FirstAssetId = SummaryOf(summaries, f.Id).FirstId,
                HasCustomCover = SummaryOf(summaries, f.Id).HasCustomCover,
                PreviewAssetIds = SummaryOf(summaries, f.Id).PreviewIds,
                IsOwner = OwnsByPath(f.Path, usernameToIdMap, userId)
                    || (isAdmin && IsInSharedSpace(f.Path))
                    || (userPerm?.CanManagePermissions ?? false),
                CanWrite = HasFolderAccessInMemory(f, usernameToIdMap, userId, isAdmin, writableGrantIds, folderById),
                CanDelete = HasFolderAccessInMemory(f, usernameToIdMap, userId, isAdmin, deletableGrantIds, folderById),
                IsShared = f.Path.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase),
                SharedWithCount = folderSharedCounts.TryGetValue(f.Id, out var count) ? count : 0,
                ExternalLibraryId = f.ExternalLibraryId,
                ExcludedFromDiscovery = excludedFolderIds.Contains(f.Id),
                IsPinned = pins.ContainsKey(f.Id),
                PinnedAt = PinnedAtOrNull(pins, f.Id),
                PinPosition = PinPositionOrNull(pins, f.Id)
            };
        }).ToList();

        ApplyRecursiveCounts(response);

        cache.Set(cacheKey, response, TimeSpan.FromMinutes(5));
        return TypedResults.Ok(response);
    }

    private async Task<Results<Ok<FolderResponse>, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult>> GetFolderById(
        [FromServices] ApplicationDbContext dbContext,
        [FromRoute] Guid folderId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        var folder = await dbContext.Folders
            .Include(f => f.SubFolders)
            .FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);

        if (folder == null)
        {
            return TypedResults.NotFound(new ApiError($"Folder with ID {folderId} not found", "folder_not_found"));
        }

        var isAdmin = user.IsInRole("Admin");
        if (!await CanReadFolderAsync(dbContext, userId, folderId, isAdmin, cancellationToken))
        {
            return TypedResults.Forbid();
        }

        var usernameToIdMap = await GetUsernameToIdMapAsync(dbContext, cancellationToken);
        var ownerIdFromPath = TryGetUserIdFromPath(folder.Path, usernameToIdMap, out var parsedOwnerId)
            ? parsedOwnerId
            : (Guid?)null;

        var sharedCount = await dbContext.FolderPermissions
            .CountAsync(p => p.FolderId == folderId && p.CanRead &&
                             // Carpetas personales: excluir dueño por ruta
                             (!ownerIdFromPath.HasValue || p.UserId != ownerIdFromPath.Value) &&
                             // Carpetas compartidas: excluir al creador (permiso auto-concedido)
                             (ownerIdFromPath.HasValue || p.GrantedByUserId != p.UserId),
                cancellationToken);

        var userPermission = await dbContext.FolderPermissions
            .FirstOrDefaultAsync(p => p.FolderId == folderId && p.UserId == userId, cancellationToken);

        var excludedFolderIds = await AllowedFolderCache.GetExcludedFolderIdsAsync(dbContext, userId, cancellationToken);
        var pins = await GetPinsAsync(dbContext, userId, cancellationToken);

        var summaries = await GetFolderAssetSummariesAsync(
            dbContext, folder.SubFolders.Prepend(folder), binAware: true, cancellationToken);

        var subfolderIds = folder.SubFolders.Select(sf => sf.Id).ToList();
        var subfolderUserPerms = subfolderIds.Count > 0
            ? await dbContext.FolderPermissions
                .Where(p => p.UserId == userId && subfolderIds.Contains(p.FolderId))
                .ToDictionaryAsync(p => p.FolderId, p => p, cancellationToken)
            : new Dictionary<Guid, FolderPermission>();

        // Compute recursive asset counts for each subfolder.
        // Batch approach: fetch all descendant folders of this folder, group by
        // which immediate subfolder they belong to, and sum asset counts.
        var recursiveCounts = new Dictionary<Guid, int>();
        if (folder.SubFolders.Count > 0)
        {
            var isBin = IsBinPath(folder.Path);
            var parentNormPath = NormalizeVirtualPath(folder.Path);

            // Get all descendant folders (any depth) under this folder
            var allDescendantFolders = await dbContext.Folders
                .Where(f => EF.Functions.Like(f.Path, parentNormPath + "/%"))
                .Select(f => new { f.Id, f.Path, AssetCount = f.Assets.Count(a => isBin ? a.DeletedAt != null : a.DeletedAt == null) })
                .ToListAsync(cancellationToken);

            // Map each descendant to its immediate subfolder
            foreach (var sf in folder.SubFolders)
            {
                var sfNormPath = NormalizeVirtualPath(sf.Path);
                var sfPrefix = sfNormPath + "/";
                var directCount = SummaryOf(summaries, sf.Id).Count;
                var descendantCount = allDescendantFolders
                    .Where(d => d.Id != sf.Id && d.Path.StartsWith(sfPrefix, StringComparison.OrdinalIgnoreCase))
                    .Sum(d => d.AssetCount);
                recursiveCounts[sf.Id] = directCount + descendantCount;
            }
        }

        // Write/Delete flags for the folder and each subfolder, from the same
        // helpers that gate the mutating endpoints — the detail screen used
        // to receive them unset and guess from IsOwner.
        var canWrite = await CanWriteFolderAsync(dbContext, userId, folder.Id, isAdmin, cancellationToken);
        var canDelete = await CanDeleteFolderAsync(dbContext, userId, folder.Id, isAdmin, cancellationToken);
        var subfolderAccess = new Dictionary<Guid, (bool CanWrite, bool CanDelete)>();
        foreach (var sf in folder.SubFolders)
        {
            subfolderAccess[sf.Id] = (
                await CanWriteFolderAsync(dbContext, userId, sf.Id, isAdmin, cancellationToken),
                await CanDeleteFolderAsync(dbContext, userId, sf.Id, isAdmin, cancellationToken));
        }

        var response = new FolderResponse
        {
            Id = folder.Id,
            Path = folder.Path,
            Name = folder.Name,
            ParentFolderId = folder.ParentFolderId,
            CreatedAt = folder.CreatedAt,
            AssetCount = SummaryOf(summaries, folder.Id).Count,
            FirstAssetId = SummaryOf(summaries, folder.Id).FirstId,
            HasCustomCover = SummaryOf(summaries, folder.Id).HasCustomCover,
            PreviewAssetIds = SummaryOf(summaries, folder.Id).PreviewIds,
            IsOwner = ownerIdFromPath == userId
                || (isAdmin && IsInSharedSpace(folder.Path))
                || (userPermission?.CanManagePermissions ?? false),
            CanWrite = canWrite,
            CanDelete = canDelete,
            IsShared = folder.Path.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase),
            SharedWithCount = sharedCount,
            ExternalLibraryId = folder.ExternalLibraryId,
            ExcludedFromDiscovery = excludedFolderIds.Contains(folder.Id),
            IsPinned = pins.ContainsKey(folder.Id),
            PinnedAt = PinnedAtOrNull(pins, folder.Id),
            PinPosition = PinPositionOrNull(pins, folder.Id),
            SubFolders = folder.SubFolders.Select(sf => new FolderResponse
            {
                Id = sf.Id,
                Path = sf.Path,
                Name = sf.Name,
                ParentFolderId = sf.ParentFolderId,
                CreatedAt = sf.CreatedAt,
                AssetCount = recursiveCounts.GetValueOrDefault(sf.Id, SummaryOf(summaries, sf.Id).Count),
                FirstAssetId = SummaryOf(summaries, sf.Id).FirstId,
                HasCustomCover = SummaryOf(summaries, sf.Id).HasCustomCover,
                PreviewAssetIds = SummaryOf(summaries, sf.Id).PreviewIds,
                IsOwner = OwnsByPath(sf.Path, usernameToIdMap, userId)
                    || (isAdmin && IsInSharedSpace(sf.Path))
                    || (subfolderUserPerms.GetValueOrDefault(sf.Id)?.CanManagePermissions ?? false),
                CanWrite = subfolderAccess.GetValueOrDefault(sf.Id).CanWrite,
                CanDelete = subfolderAccess.GetValueOrDefault(sf.Id).CanDelete,
                IsShared = sf.Path.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase),
                ExternalLibraryId = sf.ExternalLibraryId,
                ExcludedFromDiscovery = excludedFolderIds.Contains(sf.Id),
                IsPinned = pins.ContainsKey(sf.Id),
                PinnedAt = PinnedAtOrNull(pins, sf.Id),
                PinPosition = PinPositionOrNull(pins, sf.Id)
            }).ToList()
        };

        return TypedResults.Ok(response);
    }

    private async Task<Results<Ok<List<TimelineResponse>>, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult>> GetFolderAssets(
        [FromServices] ApplicationDbContext dbContext,
        [FromRoute] Guid folderId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        var folder = await dbContext.Folders
            .FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);

        if (folder == null)
        {
            return TypedResults.NotFound(new ApiError($"Folder with ID {folderId} not found", "folder_not_found"));
        }

        if (!await CanReadFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
        {
            return TypedResults.Forbid();
        }

        var normalizedFolderPath = NormalizeVirtualPath(folder.Path);
        var unassignedAssets = await dbContext.Assets
            .Where(a => a.FolderId == null)
            .Where(a => EF.Functions.Like(a.FullPath, normalizedFolderPath + "/%"))
            .Where(a => IsBinPath(folder.Path) ? a.DeletedAt != null : a.DeletedAt == null)
            .ToListAsync(cancellationToken);

        if (unassignedAssets.Any())
        {
            var assetsToAssign = unassignedAssets
                .Where(a => string.Equals(GetVirtualDirectory(a.FullPath), normalizedFolderPath, StringComparison.OrdinalIgnoreCase))
                .ToList();

            if (assetsToAssign.Any())
            {
                foreach (var asset in assetsToAssign)
                {
                    asset.FolderId = folderId;
                }

                await dbContext.SaveChangesAsync(cancellationToken);
            }
        }

        var assets = await dbContext.Assets
            .Include(a => a.Exif)
            .Include(a => a.Thumbnails)
            .Where(a => a.FolderId == folderId)
            .Where(a => IsBinPath(folder.Path) ? a.DeletedAt != null : a.DeletedAt == null)
            // Hide the motion (.mov) half of a Live Photo, mirroring
            // TimelineQuery.VisibleAssets: the clip is served through the
            // still's /motion endpoint, never as its own folder entry.
            .Where(a => !a.Tags.Any(t => t.TagType == AssetTagType.MotionPhotoPart))
            .OrderByDescending(a => a.ScannedAt)
            .ThenByDescending(a => a.FileModifiedAt)
            .ToListAsync(cancellationToken);

        var response = assets.Select(asset => new TimelineResponse
        {
            Id = asset.Id,
            FileName = asset.FileName,
            FullPath = asset.FullPath,
            FileSize = asset.FileSize,
            FileCreatedAt = asset.CapturedAt,
            FileModifiedAt = asset.FileModifiedAt,
            Extension = asset.Extension,
            ScannedAt = asset.ScannedAt,
            Type = asset.Type.ToString(),
            Checksum = asset.Checksum,
            HasExif = asset.Exif != null,
            HasThumbnails = asset.Thumbnails.Any(),
            IsFavorite = asset.IsFavorite,
            DeletedAt = asset.DeletedAt,
            IsReadOnly = asset.ExternalLibraryId.HasValue
        }.WithThumbnailShape(asset)).ToList();

        // Stitch detected/user tags (e.g. "LivePhoto") onto the page so the
        // viewer opened from a folder shows the Live Photo affordance too.
        await TimelineQuery.HydrateTagsAsync(dbContext, response, cancellationToken);

        return TypedResults.Ok(response);
    }

    private async Task<Results<Ok<List<FolderResponse>>, UnauthorizedHttpResult>> GetFolderTree(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        var isAdmin = user.IsInRole("Admin");
        var treeCacheKey = $"folders:tree:{userId}";
        if (cache.TryGetValue(treeCacheKey, out List<FolderResponse>? cachedTree) && cachedTree != null)
            return TypedResults.Ok(cachedTree);

        var allFolders = await GetFoldersForUserAsync(dbContext, userId, isAdmin, cancellationToken);
        var summaries = await GetFolderAssetSummariesAsync(dbContext, allFolders, binAware: true, cancellationToken);

        var folderIds = allFolders.Select(f => f.Id).ToList();
        var sharedCounts = await dbContext.FolderPermissions
            .Include(p => p.Folder)
            .Where(p => folderIds.Contains(p.FolderId) && p.CanRead)
            .ToListAsync(cancellationToken);

        var usernameToIdMap = await GetUsernameToIdMapAsync(dbContext, cancellationToken);

        var folderSharedCounts = sharedCounts
            .GroupBy(p => p.FolderId)
            .Select(g =>
            {
                var samplePath = g.First().Folder.Path;
                var hasOwner = TryGetUserIdFromPath(samplePath, usernameToIdMap, out var ownerId);
                // Carpetas personales: excluir al dueño por ruta.
                // Carpetas compartidas: excluir al creador (permiso auto-concedido).
                var count = hasOwner
                    ? g.Count(p => p.UserId != ownerId)
                    : g.Count(p => p.GrantedByUserId != p.UserId);
                return new { FolderId = g.Key, Count = count };
            })
            .ToDictionary(x => x.FolderId, x => x.Count);

        var permissions = await dbContext.FolderPermissions
            .Where(p => p.UserId == userId)
            .ToListAsync(cancellationToken);

        // Write/Delete access is inherited down a shared subtree (grant on
        // the share root). Walk the parent chain in-memory — see the flat
        // list handler above.
        var writableGrantIds = permissions.Where(p => p.CanWrite).Select(p => p.FolderId).ToHashSet();
        var deletableGrantIds = permissions.Where(p => p.CanDelete).Select(p => p.FolderId).ToHashSet();
        var folderByIdForWrite = allFolders.ToDictionary(f => f.Id);
        var treePins = await GetPinsAsync(dbContext, userId, cancellationToken);

        // Build tree structure
        var folderDict = allFolders.ToDictionary(f => f.Id, f =>
        {
            var userPerm = permissions.FirstOrDefault(p => p.FolderId == f.Id);
            return new FolderResponse
            {
                Id = f.Id,
                Path = f.Path,
                Name = f.Name,
                ParentFolderId = f.ParentFolderId,
                CreatedAt = f.CreatedAt,
                AssetCount = SummaryOf(summaries, f.Id).Count,
                FirstAssetId = SummaryOf(summaries, f.Id).FirstId,
                HasCustomCover = SummaryOf(summaries, f.Id).HasCustomCover,
                PreviewAssetIds = SummaryOf(summaries, f.Id).PreviewIds,
                IsOwner = OwnsByPath(f.Path, usernameToIdMap, userId)
                    || (isAdmin && IsInSharedSpace(f.Path))
                    || (userPerm?.CanManagePermissions ?? false),
                CanWrite = HasFolderAccessInMemory(f, usernameToIdMap, userId, isAdmin, writableGrantIds, folderByIdForWrite),
                CanDelete = HasFolderAccessInMemory(f, usernameToIdMap, userId, isAdmin, deletableGrantIds, folderByIdForWrite),
                IsShared = f.Path.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase),
                SharedWithCount = folderSharedCounts.TryGetValue(f.Id, out var count) ? count : 0,
                IsPinned = treePins.ContainsKey(f.Id),
                PinnedAt = PinnedAtOrNull(treePins, f.Id),
                PinPosition = PinPositionOrNull(treePins, f.Id),
                SubFolders = new List<FolderResponse>()
            };
        });

        var rootFolders = new List<FolderResponse>();

        foreach (var folder in folderDict.Values)
        {
            if (folder.ParentFolderId.HasValue && folderDict.ContainsKey(folder.ParentFolderId.Value))
            {
                folderDict[folder.ParentFolderId.Value].SubFolders.Add(folder);
            }
            else
            {
                rootFolders.Add(folder);
            }
        }

        foreach (var root in rootFolders)
        {
            UpdateTotalAssetCount(root);
        }

        cache.Set(treeCacheKey, rootFolders, TimeSpan.FromMinutes(5));
        return TypedResults.Ok(rootFolders);
    }

    private async Task<Results<Ok<FolderResponse>, UnauthorizedHttpResult, BadRequest<ApiError>, NotFound<ApiError>, ForbidHttpResult>> CreateFolder(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] IMemoryCache cache,
        [FromBody] CreateFolderRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();

        if (string.IsNullOrWhiteSpace(request.Name))
        {
            return TypedResults.BadRequest(new ApiError("El nombre de la carpeta es obligatorio.", "folder_name_required"));
        }

        Folder? parentFolder = null;
        if (request.ParentFolderId.HasValue)
        {
            parentFolder = await dbContext.Folders
                .FirstOrDefaultAsync(f => f.Id == request.ParentFolderId.Value, cancellationToken);

            if (parentFolder == null)
            {
                return TypedResults.NotFound(new ApiError("Carpeta padre no encontrada.", "parent_folder_not_found"));
            }

            if (!await CanWriteFolderAsync(dbContext, userId, parentFolder.Id, user.IsInRole("Admin"), cancellationToken))
            {
                return TypedResults.Forbid();
            }
        }

        var name = request.Name.Trim();
        string normalizedPath;
        
        if (parentFolder != null)
        {
            normalizedPath = NormalizePath($"{parentFolder.Path.TrimEnd('/')}/{name}");
        }
        else if (request.IsSharedSpace)
        {
            normalizedPath = NormalizePath($"{GetSharedRootPath()}/{name}");
        }
        else
        {
            normalizedPath = NormalizePath($"{GetUserRootPath(username)}/{name}");
        }

        var physicalPath = await settingsService.ResolvePhysicalPathAsync(normalizedPath);
        if (Directory.Exists(physicalPath))
        {
            return TypedResults.BadRequest(new ApiError("Ya existe una carpeta con ese nombre en la ruta destino.", "folder_already_exists"));
        }

        Directory.CreateDirectory(physicalPath);

        var folder = new Folder
        {
            Name = name,
            Path = normalizedPath,
            ParentFolderId = parentFolder?.Id
        };

        dbContext.Folders.Add(folder);
        await dbContext.SaveChangesAsync(cancellationToken);
        cache.Remove($"folders:list:{userId}");
        cache.Remove($"folders:tree:{userId}");

        if (normalizedPath.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase))
        {
            await EnsureFolderPermissionAsync(dbContext, userId, folder.Id, cancellationToken);
        }

        var response = new FolderResponse
        {
            Id = folder.Id,
            Path = folder.Path,
            Name = folder.Name,
            ParentFolderId = folder.ParentFolderId,
            CreatedAt = folder.CreatedAt,
            AssetCount = 0,
            IsOwner = true,
            // The creator either owns the path or just got a full grant on it
            // (EnsureFolderPermissionAsync).
            CanWrite = true,
            CanDelete = true,
            IsShared = normalizedPath.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase)
        };

        return TypedResults.Ok(response);
    }

    /// <summary>
    /// Resolve-or-create a direct child folder of <paramref name="parent"/> named
    /// <paramref name="childName"/>. Idempotent: an existing child (by parent + name)
    /// is returned as-is, so repeated moves into the same date bucket reuse the same
    /// folder instead of duplicating it. Unlike <see cref="CreateFolder"/> this is
    /// tolerant of a pre-existing physical directory (adopts it rather than failing).
    /// Reused by <see cref="FolderAssetMover"/> to build the Year buckets.
    /// </summary>
    internal static async Task<Folder> EnsureChildFolderAsync(
        ApplicationDbContext dbContext,
        SettingsService settingsService,
        IMemoryCache cache,
        Guid userId,
        Folder parent,
        string childName,
        CancellationToken cancellationToken)
    {
        var name = childName.Trim();
        var existing = await dbContext.Folders
            .FirstOrDefaultAsync(f => f.ParentFolderId == parent.Id && f.Name == name, cancellationToken);
        if (existing != null)
        {
            return existing;
        }

        var normalizedPath = NormalizePath($"{parent.Path.TrimEnd('/')}/{name}");
        var physicalPath = await settingsService.ResolvePhysicalPathAsync(normalizedPath);
        Directory.CreateDirectory(physicalPath);

        var folder = new Folder
        {
            Name = name,
            Path = normalizedPath,
            ParentFolderId = parent.Id
        };
        dbContext.Folders.Add(folder);
        await dbContext.SaveChangesAsync(cancellationToken);
        cache.Remove($"folders:list:{userId}");
        cache.Remove($"folders:tree:{userId}");

        if (normalizedPath.StartsWith("/assets/shared", StringComparison.OrdinalIgnoreCase))
        {
            await EnsureFolderPermissionAsync(dbContext, userId, folder.Id, cancellationToken);
        }

        return folder;
    }

    private async Task<Results<Ok<FolderResponse>, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult, BadRequest<ApiError>>> UpdateFolder(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        [FromBody] UpdateFolderRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();

        var folder = await dbContext.Folders
            .Include(f => f.SubFolders)
            .FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);

        if (folder == null)
        {
            return TypedResults.NotFound(new ApiError("Carpeta no encontrada.", "folder_not_found"));
        }

        if (!await CanWriteFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
        {
            return TypedResults.Forbid();
        }

        var newName = string.IsNullOrWhiteSpace(request.Name) ? folder.Name : request.Name.Trim();
        Folder? newParent = null;

        if (request.ParentFolderId.HasValue)
        {
            if (request.ParentFolderId.Value == folderId)
            {
                return TypedResults.BadRequest(new ApiError("La carpeta no puede ser su propio padre.", "invalid_parent_folder"));
            }

            newParent = await dbContext.Folders
                .FirstOrDefaultAsync(f => f.Id == request.ParentFolderId.Value, cancellationToken);

            if (newParent == null)
            {
                return TypedResults.NotFound(new ApiError("Carpeta padre no encontrada.", "parent_folder_not_found"));
            }

            if (IsDescendantFolder(newParent, folderId, dbContext))
            {
                return TypedResults.BadRequest(new ApiError("No puedes mover una carpeta dentro de su propia subcarpeta.", "invalid_parent_folder"));
            }

            if (!await CanWriteFolderAsync(dbContext, userId, newParent.Id, user.IsInRole("Admin"), cancellationToken))
            {
                return TypedResults.Forbid();
            }
        }

        var oldPath = folder.Path;
        var userRootPath = GetUserRootPath(username);
        // Sin padre nuevo: una carpeta que ya es de primer nivel se renombra donde
        // está. Antes acababa en la raíz personal de quien la renombraba, así que
        // renombrar una carpeta compartida raíz la sacaba del espacio compartido
        // (Directory.Move incluido) y desaparecía para el resto de miembros.
        var trimmedOldPath = oldPath.TrimEnd('/');
        var currentDirectory = trimmedOldPath.Contains('/')
            ? trimmedOldPath[..trimmedOldPath.LastIndexOf('/')]
            : userRootPath;
        var newNormalizedPath = NormalizePath(newParent != null
            ? $"{newParent.Path.TrimEnd('/')}/{newName}"
            : folder.ParentFolderId == null
                ? $"{currentDirectory}/{newName}"
                : $"{userRootPath}/{newName}");

        var oldPhysicalPath = await settingsService.ResolvePhysicalPathAsync(oldPath);
        var newPhysicalPath = await settingsService.ResolvePhysicalPathAsync(newNormalizedPath);

        if (!string.Equals(oldPhysicalPath, newPhysicalPath, StringComparison.OrdinalIgnoreCase))
        {
            var existingFolder = await dbContext.Folders
                .AsNoTracking()
                .FirstOrDefaultAsync(f => f.Path == newNormalizedPath && f.Id != folderId, cancellationToken);
            if (existingFolder != null)
            {
                return TypedResults.BadRequest(new ApiError("Ya existe una carpeta con ese nombre en la ruta destino.", "folder_already_exists"));
            }

            if (Directory.Exists(newPhysicalPath))
            {
                return TypedResults.BadRequest(new ApiError("La carpeta destino ya existe.", "folder_already_exists"));
            }

            if (Directory.Exists(oldPhysicalPath))
            {
                Directory.CreateDirectory(Path.GetDirectoryName(newPhysicalPath)!);
                Directory.Move(oldPhysicalPath, newPhysicalPath);
            }
        }

        folder.Name = newName;
        folder.ParentFolderId = newParent?.Id;
        folder.Path = newNormalizedPath;

        await UpdateSubfolderPathsAsync(dbContext, folderId, oldPath, folder.Path, cancellationToken);
        await UpdateAssetPathsAsync(dbContext, oldPath, folder.Path, cancellationToken);
        await dbContext.SaveChangesAsync(cancellationToken);
        cache.Remove($"folders:list:{userId}");
        cache.Remove($"folders:tree:{userId}");

        var response = new FolderResponse
        {
            Id = folder.Id,
            Path = folder.Path,
            Name = folder.Name,
            ParentFolderId = folder.ParentFolderId,
            CreatedAt = folder.CreatedAt,
            AssetCount = await dbContext.Assets.CountAsync(a => a.FolderId == folder.Id && a.DeletedAt == null, cancellationToken),
            CanWrite = await CanWriteFolderAsync(dbContext, userId, folder.Id, user.IsInRole("Admin"), cancellationToken),
            CanDelete = await CanDeleteFolderAsync(dbContext, userId, folder.Id, user.IsInRole("Admin"), cancellationToken),
        };
        var pin = await dbContext.FolderPins.AsNoTracking()
            .FirstOrDefaultAsync(p => p.UserId == userId && p.FolderId == folder.Id, cancellationToken);
        response.IsPinned = pin != null;
        response.PinnedAt = pin?.PinnedAt;
        response.PinPosition = pin?.Position;

        return TypedResults.Ok(response);
    }

    private async Task<Results<Ok<BatchResult>, UnauthorizedHttpResult, BadRequest<ApiError>>> DeleteFoldersBatch(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] INotificationService notifications,
        [FromServices] IMemoryCache cache,
        [FromBody] FolderIdsRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out _)) return TypedResults.Unauthorized();
        if (FolderBatchTooBig(request.FolderIds) is { } tooBig) return tooBig;

        var (roots, nested) = await SplitNestedFoldersAsync(dbContext, request.FolderIds, cancellationToken);
        var result = await BatchResults.RunAsync(roots,
            async folderId => (await DeleteFolder(dbContext, settingsService, notifications, cache, folderId, user, cancellationToken)).Result,
            cancellationToken);
        return TypedResults.Ok(WithNested(result, nested));
    }

    private async Task<Results<Ok<BatchResult>, UnauthorizedHttpResult, BadRequest<ApiError>>> MoveFoldersBatch(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] IMemoryCache cache,
        [FromBody] MoveFoldersRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out _)) return TypedResults.Unauthorized();
        if (FolderBatchTooBig(request.FolderIds) is { } tooBig) return tooBig;

        var (roots, nested) = await SplitNestedFoldersAsync(dbContext, request.FolderIds, cancellationToken);
        // An empty name keeps each folder's own (see UpdateFolder).
        var result = await BatchResults.RunAsync(roots,
            async folderId => (await UpdateFolder(dbContext, settingsService, cache, folderId,
                new UpdateFolderRequest { Name = string.Empty, ParentFolderId = request.ParentFolderId },
                user, cancellationToken)).Result,
            cancellationToken);
        return TypedResults.Ok(WithNested(result, nested));
    }

    private static BadRequest<ApiError>? FolderBatchTooBig(List<Guid>? ids) =>
        ids is { Count: > BatchResults.MaxItems }
            ? TypedResults.BadRequest(new ApiError(
                $"A batch takes at most {BatchResults.MaxItems} folders", "batch_too_large"))
            : null;

    /// <summary>
    /// Splits a batch into the folders to act on and those inside another one
    /// of the batch, each with the outermost selected folder it sits in: those
    /// go (or move) with it, instead of failing once it's gone or being pulled
    /// out of it. Ids that don't exist stay in the first list, so the action
    /// reports them as not found.
    /// </summary>
    internal static async Task<(List<Guid> Roots, List<(Guid Folder, Guid Ancestor)> Nested)> SplitNestedFoldersAsync(
        ApplicationDbContext dbContext, IEnumerable<Guid> folderIds, CancellationToken cancellationToken)
    {
        var ids = folderIds.Distinct().ToList();
        var paths = await dbContext.Folders.AsNoTracking()
            .Where(f => ids.Contains(f.Id))
            .Select(f => new { f.Id, Path = f.Path.TrimEnd('/') })
            .ToListAsync(cancellationToken);

        var roots = new List<Guid>();
        var nested = new List<(Guid, Guid)>();
        foreach (var id in ids)
        {
            var folder = paths.FirstOrDefault(p => p.Id == id);
            var ancestor = folder == null
                ? null
                : paths
                    .Where(p => p.Id != id && folder.Path.StartsWith(p.Path + "/", StringComparison.Ordinal))
                    .OrderBy(p => p.Path.Length)
                    .FirstOrDefault();
            if (ancestor == null) roots.Add(id);
            else nested.Add((id, ancestor.Id));
        }
        return (roots, nested);
    }

    /// <summary>A nested folder did what its ancestor did.</summary>
    private static BatchResult WithNested(BatchResult result, List<(Guid Folder, Guid Ancestor)> nested)
    {
        foreach (var (folder, ancestor) in nested)
        {
            var failure = result.Failed.FirstOrDefault(f => f.Id == ancestor);
            if (failure == null) result.Succeeded.Add(folder);
            else result.Failed.Add(new BatchFailure(folder, failure.Code));
        }
        return result;
    }

    private async Task<Results<NoContent, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult>> DeleteFolder(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] INotificationService notifications,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();

        var folder = await dbContext.Folders
            .FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);

        if (folder == null)
        {
            return TypedResults.NotFound(new ApiError("Carpeta no encontrada.", "folder_not_found"));
        }

        if (!await CanDeleteFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
        {
            return TypedResults.Forbid();
        }

        var folderIdsToDelete = await GetFolderSubtreeIdsAsync(dbContext, folderId, cancellationToken);

        // Move the folder's contents (all subtree assets) to the trash before
        // removing the folder records. External-library folders are skipped: their
        // files aren't owned by Photonne, so we only drop the index records (same
        // reason we don't touch their physical directory below).
        if (!folder.ExternalLibraryId.HasValue)
        {
            var normPath = NormalizeVirtualPath(folder.Path);
            var assets = await dbContext.Assets
                .Where(a => a.DeletedAt == null)
                .Where(a => (a.FolderId.HasValue && folderIdsToDelete.Contains(a.FolderId.Value))
                            || EF.Functions.Like(a.FullPath, normPath + "/%"))
                .ToListAsync(cancellationToken);

            if (assets.Count > 0)
            {
                var authorized = await AssetsEndpoint.TrashOrDeleteAssetsAsync(
                    dbContext, settingsService, notifications, assets, userId, username,
                    user.IsInRole("Admin"), cancellationToken);
                if (!authorized)
                {
                    return TypedResults.Forbid();
                }

                // The subtree folders are about to be removed, so a restore that
                // repoints FolderId to the (now gone) original folder would dangle.
                // Drop the reference; restore falls back to the asset's original
                // path (DeletedFromPath) and re-attaches on the next folder view.
                foreach (var asset in assets)
                {
                    if (asset.DeletedAt != null)
                    {
                        asset.DeletedFromFolderId = null;
                    }
                }
            }
        }

        var foldersToDelete = await dbContext.Folders
            .Where(f => folderIdsToDelete.Contains(f.Id))
            .ToListAsync(cancellationToken);

        dbContext.Folders.RemoveRange(foldersToDelete);
        var permissions = dbContext.FolderPermissions.Where(p => folderIdsToDelete.Contains(p.FolderId));
        dbContext.FolderPermissions.RemoveRange(permissions);
        await dbContext.SaveChangesAsync(cancellationToken);
        cache.Remove($"folders:list:{userId}");
        cache.Remove($"folders:tree:{userId}");

        // No borrar directorios físicos de bibliotecas externas — no son propiedad de Photonne
        if (!folder.ExternalLibraryId.HasValue)
        {
            try
            {
                var physicalPath = await settingsService.ResolvePhysicalPathAsync(folder.Path);
                if (Directory.Exists(physicalPath))
                {
                    Directory.Delete(physicalPath, recursive: true);
                }
            }
            catch (Exception)
            {
                // We continue because DB records are already removed, so the folder is "deleted" from app perspective.
            }
        }

        return TypedResults.NoContent();
    }

    /// <summary>
    /// The cover is folder metadata, so it takes the same right as renaming:
    /// writing in the folder. The photo has to be one of the folder's own live
    /// photos (not one of a subfolder's).
    /// </summary>
    private async Task<Results<Ok<FolderCoverResponse>, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult, BadRequest<ApiError>>> SetFolderCover(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        [FromBody] SetFolderCoverRequest? request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
            return TypedResults.Unauthorized();
        if (request == null || request.AssetId == Guid.Empty)
            return TypedResults.BadRequest(new ApiError("Falta la foto de la portada.", "request_body_required"));

        var folder = await dbContext.Folders.FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);
        if (folder == null || !await CanReadFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
            return TypedResults.NotFound(new ApiError("Carpeta no encontrada.", "folder_not_found"));
        if (!await CanWriteFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
            return TypedResults.Forbid();

        var trashed = IsBinPath(folder.Path);
        var inFolder = await dbContext.Assets.AnyAsync(
            a => a.Id == request.AssetId && a.FolderId == folderId &&
                 (trashed ? a.DeletedAt != null : a.DeletedAt == null),
            cancellationToken);
        if (!inFolder)
            return TypedResults.BadRequest(new ApiError("La foto tiene que estar en esta carpeta.", "cover_not_in_folder"));

        folder.CoverAssetId = request.AssetId;
        await dbContext.SaveChangesAsync(cancellationToken);
        cache.Remove($"folders:list:{userId}");
        cache.Remove($"folders:tree:{userId}");

        return TypedResults.Ok(new FolderCoverResponse
        {
            FolderId = folderId,
            FirstAssetId = request.AssetId,
            HasCustomCover = true
        });
    }

    private async Task<Results<Ok<FolderCoverResponse>, UnauthorizedHttpResult, NotFound<ApiError>, ForbidHttpResult>> ClearFolderCover(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
            return TypedResults.Unauthorized();

        var folder = await dbContext.Folders.FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);
        if (folder == null || !await CanReadFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
            return TypedResults.NotFound(new ApiError("Carpeta no encontrada.", "folder_not_found"));
        if (!await CanWriteFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
            return TypedResults.Forbid();

        if (folder.CoverAssetId != null)
        {
            folder.CoverAssetId = null;
            await dbContext.SaveChangesAsync(cancellationToken);
            cache.Remove($"folders:list:{userId}");
            cache.Remove($"folders:tree:{userId}");
        }

        // The automatic cover it goes back to, so the client updates in place.
        var summary = SummaryOf(
            await GetFolderAssetSummariesAsync(dbContext, [folder], binAware: true, cancellationToken), folderId);
        return TypedResults.Ok(new FolderCoverResponse
        {
            FolderId = folderId,
            FirstAssetId = summary.FirstId,
            HasCustomCover = false
        });
    }

    private async Task<Results<Ok<FolderPinResponse>, UnauthorizedHttpResult, NotFound<ApiError>>> PinFolder(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
            return TypedResults.Unauthorized();

        // Anyone who can read the folder may pin it; one they can't read is a
        // 404, not a 403, so pinning doesn't leak which ids exist.
        if (!await CanReadFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
            return TypedResults.NotFound(new ApiError($"Folder with ID {folderId} not found", "folder_not_found"));

        var existing = await dbContext.FolderPins
            .FirstOrDefaultAsync(p => p.UserId == userId && p.FolderId == folderId, cancellationToken);
        if (existing == null)
        {
            existing = new FolderPin
            {
                UserId = userId,
                FolderId = folderId,
                PinnedAt = DateTime.UtcNow.ToDatabasePrecision(),
                Position = await PinOrder.TopPositionAsync(dbContext, userId, cancellationToken)
            };
            dbContext.FolderPins.Add(existing);
            try
            {
                await dbContext.SaveChangesAsync(cancellationToken);
            }
            catch (DbUpdateException)
            {
                // A concurrent PUT won the insert: same end state, still idempotent.
                dbContext.ChangeTracker.Clear();
                existing = await dbContext.FolderPins.AsNoTracking()
                    .FirstAsync(p => p.UserId == userId && p.FolderId == folderId, cancellationToken);
            }
            cache.Remove($"folders:list:{userId}");
            cache.Remove($"folders:tree:{userId}");
        }

        return TypedResults.Ok(new FolderPinResponse { FolderId = folderId, IsPinned = true, PinnedAt = existing.PinnedAt });
    }

    private async Task<Results<Ok<FolderPinResponse>, UnauthorizedHttpResult, NotFound<ApiError>>> UnpinFolder(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
            return TypedResults.Unauthorized();

        if (!await CanReadFolderAsync(dbContext, userId, folderId, user.IsInRole("Admin"), cancellationToken))
            return TypedResults.NotFound(new ApiError($"Folder with ID {folderId} not found", "folder_not_found"));

        var removed = await dbContext.FolderPins
            .Where(p => p.UserId == userId && p.FolderId == folderId)
            .ExecuteDeleteAsync(cancellationToken);
        if (removed > 0)
        {
            cache.Remove($"folders:list:{userId}");
            cache.Remove($"folders:tree:{userId}");
        }

        return TypedResults.Ok(new FolderPinResponse { FolderId = folderId, IsPinned = false, PinnedAt = null });
    }

    private async Task<Results<Ok<FolderDiscoveryVisibilityResponse>, UnauthorizedHttpResult, NotFound<ApiError>, BadRequest<ApiError>>> SetFolderDiscoveryVisibility(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] AllowedFolderCache allowedFolders,
        [FromServices] IMemoryCache cache,
        [FromRoute] Guid folderId,
        [FromBody] DiscoveryVisibilityRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        var folder = await dbContext.Folders
            .AsNoTracking()
            .FirstOrDefaultAsync(f => f.Id == folderId, cancellationToken);

        if (folder == null)
        {
            return TypedResults.NotFound(new ApiError("Carpeta no encontrada.", "folder_not_found"));
        }

        // Only shared folders can be opted out — personal space is always the
        // user's own content and libraries have their own visibility model.
        if (!IsInSharedSpace(folder.Path))
        {
            return TypedResults.BadRequest(new ApiError("Solo las carpetas compartidas pueden excluirse de tus fotos.", "not_shared_folder"));
        }

        var excluded = await AllowedFolderCache.GetExcludedFolderIdsAsync(dbContext, userId, cancellationToken);
        var changed = request.Included ? excluded.Remove(folderId) : excluded.Add(folderId);

        if (changed)
        {
            var value = JsonSerializer.Serialize(excluded.ToList());
            await settingsService.SetSettingAsync(AllowedFolderCache.ExcludedFoldersSettingKey, value, userId);

            // Drop the derived caches so the change is visible immediately
            // rather than after the 30s / 5min TTLs.
            allowedFolders.Invalidate(userId);
            cache.Remove($"folders:list:{userId}");
            cache.Remove($"folders:tree:{userId}");
        }

        return TypedResults.Ok(new FolderDiscoveryVisibilityResponse(folderId, !request.Included));
    }

    private async Task<Results<Ok<MoveFolderAssetsResponse>, UnauthorizedHttpResult, BadRequest<ApiError>, ForbidHttpResult, NotFound<ApiError>>> MoveFolderAssets(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] IMemoryCache cache,
        [FromBody] MoveFolderAssetsRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        if (request.AssetIds == null || request.AssetIds.Count == 0)
        {
            return TypedResults.BadRequest(new ApiError("Debes seleccionar al menos un asset.", "asset_ids_required"));
        }

        if ((request.SourceFolderId.HasValue && !await CanWriteFolderAsync(dbContext, userId, request.SourceFolderId.Value, user.IsInRole("Admin"), cancellationToken)) ||
            !await CanWriteFolderAsync(dbContext, userId, request.TargetFolderId, user.IsInRole("Admin"), cancellationToken))
        {
            return TypedResults.Forbid();
        }

        var assetsQuery = dbContext.Assets
            .Where(a => request.AssetIds.Contains(a.Id) && a.DeletedAt == null);

        if (request.SourceFolderId.HasValue)
        {
            assetsQuery = assetsQuery.Where(a => a.FolderId == request.SourceFolderId.Value);
        }

        var assets = await assetsQuery.ToListAsync(cancellationToken);

        // Si no se proporcionó SourceFolderId, debemos verificar permiso de escritura para cada asset
        if (!request.SourceFolderId.HasValue)
        {
            foreach (var asset in assets)
            {
                if (asset.FolderId.HasValue && !await CanWriteFolderAsync(dbContext, userId, asset.FolderId.Value, user.IsInRole("Admin"), cancellationToken))
                {
                    return TypedResults.Forbid();
                }
            }
        }

        var targetFolder = await dbContext.Folders
            .FirstOrDefaultAsync(f => f.Id == request.TargetFolderId, cancellationToken);

        if (targetFolder == null)
        {
            return TypedResults.NotFound(new ApiError("Carpeta destino no encontrada.", "target_folder_not_found"));
        }

        var result = await FolderAssetMover.MoveAsync(dbContext, settingsService, cache, userId, assets, targetFolder, cancellationToken, request.OrganizeByCaptureYear);

        return TypedResults.Ok(new MoveFolderAssetsResponse { Moved = result.Moved, YearBreakdown = result.YearBreakdown });
    }

    private async Task<Results<NoContent, UnauthorizedHttpResult, BadRequest<ApiError>, ForbidHttpResult>> RemoveFolderAssets(
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] IMemoryCache cache,
        [FromBody] RemoveFolderAssetsRequest request,
        ClaimsPrincipal user,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var userId))
        {
            return TypedResults.Unauthorized();
        }

        if (request.AssetIds == null || request.AssetIds.Count == 0)
        {
            return TypedResults.BadRequest(new ApiError("Debes seleccionar al menos un asset.", "asset_ids_required"));
        }

        if (!await CanWriteFolderAsync(dbContext, userId, request.FolderId, user.IsInRole("Admin"), cancellationToken))
        {
            return TypedResults.Forbid();
        }

        var assets = await dbContext.Assets
            .Where(a => request.AssetIds.Contains(a.Id) && a.FolderId == request.FolderId && a.DeletedAt == null)
            .ToListAsync(cancellationToken);

        foreach (var asset in assets)
        {
            asset.FolderId = null;
        }

        await dbContext.SaveChangesAsync(cancellationToken);
        cache.Remove($"folders:list:{userId}");
        cache.Remove($"folders:tree:{userId}");

        return TypedResults.NoContent();
    }

    internal static bool TryGetUserId(ClaimsPrincipal user, out Guid userId)
    {
        userId = Guid.Empty;
        var userIdClaim = user.FindFirst(ClaimTypes.NameIdentifier);
        return userIdClaim != null && Guid.TryParse(userIdClaim.Value, out userId);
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

    /// <summary>
    /// In-memory twin of <see cref="CanWriteFolderAsync"/> / <see cref="CanDeleteFolderAsync"/>
    /// for the list/tree handlers, which already hold every folder and the
    /// user's grants: structural containers never, own personal space and (for
    /// admins) the shared space always, otherwise a matching grant on the folder
    /// or any ancestor (<paramref name="grantIds"/> = folders with that grant).
    /// </summary>
    internal static bool HasFolderAccessInMemory(
        Folder folder,
        IReadOnlyDictionary<string, Guid> usernameToIdMap,
        Guid userId,
        bool isAdmin,
        HashSet<Guid> grantIds,
        IReadOnlyDictionary<Guid, Folder> folderById)
    {
        if (VirtualPath.IsStructuralContainer(folder.Path)) return false;
        if (OwnsByPath(folder.Path, usernameToIdMap, userId)) return true;
        if (isAdmin && IsInSharedSpace(folder.Path)) return true;

        var current = folder;
        var guard = 0;
        while (current != null && guard++ < 64)
        {
            if (grantIds.Contains(current.Id)) return true;
            current = current.ParentFolderId.HasValue
                && folderById.TryGetValue(current.ParentFolderId.Value, out var parent)
                ? parent : null;
        }
        return false;
    }

    private enum FolderPermissionKind { Read, Write, Delete, ManagePermissions }

    private static async Task<bool> CanReadFolderAsync(ApplicationDbContext dbContext, Guid userId, Guid folderId, bool isAdmin, CancellationToken ct)
    {
        var folder = await dbContext.Folders
            .AsNoTracking()
            .FirstOrDefaultAsync(f => f.Id == folderId, ct);

        if (folder == null) return false;

        // Structural containers (/assets, /assets/users) never grant access —
        // they hold every user's personal space.
        if (VirtualPath.IsStructuralContainer(folder.Path)) return false;

        // Carpetas de biblioteca externa: verificar permiso de la biblioteca
        if (folder.ExternalLibraryId.HasValue)
        {
            return await dbContext.ExternalLibraryPermissions
                .AnyAsync(p => p.UserId == userId && p.ExternalLibraryId == folder.ExternalLibraryId && p.CanRead, ct);
        }

        // Espacio personal: el dueño accede a todo su subárbol por ruta, sin
        // depender de filas de permiso (que pueden existir si comparte una subcarpeta).
        if (await IsInUserPersonalSpaceAsync(dbContext, folder.Path, userId, ct)) return true;

        // Admin: acceso total al espacio compartido (no a los personales ajenos),
        // incluidas las carpetas creadas a mano en el servidor sin filas de permiso.
        if (isAdmin && IsInSharedSpace(folder.Path)) return true;

        // Permiso explícito o heredado: CanRead sobre la carpeta o cualquier ancestro.
        return await HasInheritedFolderPermissionAsync(dbContext, userId, folder, FolderPermissionKind.Read, ct);
    }

    // internal: the Organize rule-move endpoint reuses this to gate the chosen
    // destination folder by the same write rules as a manual folder move.
    internal static async Task<bool> CanWriteFolderAsync(ApplicationDbContext dbContext, Guid userId, Guid folderId, bool isAdmin, CancellationToken ct)
    {
        var folder = await dbContext.Folders
            .AsNoTracking()
            .FirstOrDefaultAsync(f => f.Id == folderId, ct);

        if (folder == null) return false;
        if (VirtualPath.IsStructuralContainer(folder.Path)) return false;

        if (await IsInUserPersonalSpaceAsync(dbContext, folder.Path, userId, ct)) return true;

        if (isAdmin && IsInSharedSpace(folder.Path)) return true;

        return await HasInheritedFolderPermissionAsync(dbContext, userId, folder, FolderPermissionKind.Write, ct);
    }

    // internal: the asset trash flow (AssetsEndpoint / SharedTrashEndpoint) reuses
    // this to gate deletion of assets inside a shared folder by the same rules as
    // deleting the folder itself.
    internal static async Task<bool> CanDeleteFolderAsync(ApplicationDbContext dbContext, Guid userId, Guid folderId, bool isAdmin, CancellationToken ct)
    {
        var folder = await dbContext.Folders
            .AsNoTracking()
            .FirstOrDefaultAsync(f => f.Id == folderId, ct);

        if (folder == null) return false;
        if (VirtualPath.IsStructuralContainer(folder.Path)) return false;

        if (await IsInUserPersonalSpaceAsync(dbContext, folder.Path, userId, ct)) return true;

        if (isAdmin && IsInSharedSpace(folder.Path)) return true;

        return await HasInheritedFolderPermissionAsync(dbContext, userId, folder, FolderPermissionKind.Delete, ct);
    }

    // internal: SharedTrashEndpoint uses this to let a folder's manager restore or
    // purge items deleted from it. Mirrors CanDeleteFolderAsync's structure.
    internal static async Task<bool> CanManagePermissionsFolderAsync(ApplicationDbContext dbContext, Guid userId, Guid folderId, bool isAdmin, CancellationToken ct)
    {
        var folder = await dbContext.Folders
            .AsNoTracking()
            .FirstOrDefaultAsync(f => f.Id == folderId, ct);

        if (folder == null) return false;
        if (VirtualPath.IsStructuralContainer(folder.Path)) return false;

        if (await IsInUserPersonalSpaceAsync(dbContext, folder.Path, userId, ct)) return true;

        if (isAdmin && IsInSharedSpace(folder.Path)) return true;

        return await HasInheritedFolderPermissionAsync(dbContext, userId, folder, FolderPermissionKind.ManagePermissions, ct);
    }

    /// <summary>
    /// True when the user holds the requested permission on the folder itself or
    /// on any ancestor folder. Sharing a folder thus grants access to its whole
    /// subtree. Walks the ParentFolderId chain (folder depth is shallow) and
    /// defensively skips structural containers, which must never carry per-user
    /// permissions.
    /// </summary>
    private static async Task<bool> HasInheritedFolderPermissionAsync(
        ApplicationDbContext dbContext, Guid userId, Folder folder, FolderPermissionKind kind, CancellationToken ct)
    {
        var chainIds = await GetFolderChainIdsAsync(dbContext, folder.Id, ct);

        var query = dbContext.FolderPermissions
            .Where(p => p.UserId == userId && chainIds.Contains(p.FolderId));
        query = kind switch
        {
            FolderPermissionKind.Read => query.Where(p => p.CanRead),
            FolderPermissionKind.Write => query.Where(p => p.CanWrite),
            FolderPermissionKind.Delete => query.Where(p => p.CanDelete),
            FolderPermissionKind.ManagePermissions => query.Where(p => p.CanManagePermissions),
            _ => query
        };
        return await query.AnyAsync(ct);
    }

    /// <summary>
    /// The folder id plus every non-structural ancestor id (walking ParentFolderId).
    /// This is the set of folders whose FolderPermission rows apply to
    /// <paramref name="folderId"/> under the inheritance model.
    /// </summary>
    internal static async Task<List<Guid>> GetFolderChainIdsAsync(
        ApplicationDbContext dbContext, Guid folderId, CancellationToken ct)
    {
        var start = await dbContext.Folders
            .AsNoTracking()
            .Where(f => f.Id == folderId)
            .Select(f => new { f.Id, f.ParentFolderId })
            .FirstOrDefaultAsync(ct);
        if (start == null) return new List<Guid>();

        var chainIds = new List<Guid> { start.Id };
        var parentId = start.ParentFolderId;
        while (parentId.HasValue)
        {
            var currentId = parentId.Value;
            var parent = await dbContext.Folders
                .AsNoTracking()
                .Where(f => f.Id == currentId)
                .Select(f => new { f.ParentFolderId, f.Path })
                .FirstOrDefaultAsync(ct);
            if (parent == null) break;
            if (!VirtualPath.IsStructuralContainer(parent.Path)) chainIds.Add(currentId);
            parentId = parent.ParentFolderId;
        }
        return chainIds;
    }

    /// <summary>
    /// All distinct user ids that manage <paramref name="folderId"/> — i.e. hold
    /// CanManagePermissions on the folder or any non-structural ancestor. Used to
    /// notify a shared folder's managers/owners when its assets are deleted.
    /// </summary>
    internal static async Task<List<Guid>> GetFolderManagerUserIdsAsync(
        ApplicationDbContext dbContext, Guid folderId, CancellationToken ct)
    {
        var chainIds = await GetFolderChainIdsAsync(dbContext, folderId, ct);
        if (chainIds.Count == 0) return new List<Guid>();

        return await dbContext.FolderPermissions
            .Where(p => chainIds.Contains(p.FolderId) && p.CanManagePermissions)
            .Select(p => p.UserId)
            .Distinct()
            .ToListAsync(ct);
    }

    /// <summary>
    /// True when the folder path lives under <c>/assets/users/{username}</c> for
    /// the given user — i.e. their personal space. Resolves the username from
    /// the user id (one cheap indexed lookup).
    /// </summary>
    private static async Task<bool> IsInUserPersonalSpaceAsync(
        ApplicationDbContext dbContext, string folderPath, Guid userId, CancellationToken ct)
    {
        var username = await dbContext.Users
            .AsNoTracking()
            .Where(u => u.Id == userId)
            .Select(u => u.Username)
            .FirstOrDefaultAsync(ct);
        if (string.IsNullOrEmpty(username)) return false;

        var userRootPath = GetUserRootPath(username);
        return VirtualPath.IsUnder(folderPath, userRootPath);
    }

    internal static async Task<List<Folder>> GetFoldersForUserAsync(
        ApplicationDbContext dbContext,
        Guid userId,
        bool isAdmin,
        CancellationToken ct)
    {
        var allFolders = await dbContext.Folders.ToListAsync(ct);
        var permissions = await dbContext.FolderPermissions.ToListAsync(ct);

        // Structural containers (/assets, /assets/users) never grant access —
        // they hold every user's personal space, so a stale FolderPermission
        // on them would leak everything to the grantee.
        var structuralIds = allFolders
            .Where(f => VirtualPath.IsStructuralContainer(f.Path))
            .Select(f => f.Id)
            .ToHashSet();

        var readableIds = permissions
            .Where(p => p.UserId == userId && p.CanRead && !structuralIds.Contains(p.FolderId))
            .Select(p => p.FolderId)
            .ToHashSet();

        var allowedIds = new HashSet<Guid>(readableIds);

        // Subcarpetas heredadas: compartir una carpeta da acceso a todo su subárbol,
        // así que las subcarpetas de cualquier carpeta legible también son accesibles.
        AddDescendantFolders(allFolders, readableIds, allowedIds);

        // Carpetas de espacio personal — incondicional: una fila de permisos
        // espuria sobre una carpeta personal no debe ocultársela a su dueño
        // (misma prioridad que CanReadFolderAsync y AllowedFolderCache).
        var username = await dbContext.Users
            .AsNoTracking()
            .Where(u => u.Id == userId)
            .Select(u => u.Username)
            .FirstOrDefaultAsync(ct);
        if (!string.IsNullOrEmpty(username))
        {
            var userRootPath = GetUserRootPath(username);
            foreach (var folder in allFolders)
            {
                if (!folder.ExternalLibraryId.HasValue
                    && !structuralIds.Contains(folder.Id)
                    && VirtualPath.IsUnder(folder.Path, userRootPath))
                {
                    allowedIds.Add(folder.Id);
                }
            }
        }

        // Admin: todo el espacio compartido es visible/gestionable, incluidas las
        // carpetas creadas a mano en el servidor sin filas de permiso. No se tocan
        // los espacios personales ajenos.
        if (isAdmin)
        {
            foreach (var folder in allFolders)
            {
                if (!folder.ExternalLibraryId.HasValue
                    && !structuralIds.Contains(folder.Id)
                    && IsInSharedSpace(folder.Path)
                    // The shared trash (/assets/shared/_trash) is reached only via
                    // the dedicated shared-trash endpoints, never browsed as a folder.
                    && !IsBinPath(folder.Path))
                {
                    allowedIds.Add(folder.Id);
                }
            }
        }

        // Carpetas de bibliotecas externas accesibles
        var accessibleLibraryIds = await dbContext.ExternalLibraryPermissions
            .Where(p => p.UserId == userId && p.CanRead)
            .Select(p => p.ExternalLibraryId)
            .ToHashSetAsync(ct);

        foreach (var folder in allFolders)
        {
            if (folder.ExternalLibraryId.HasValue && accessibleLibraryIds.Contains(folder.ExternalLibraryId.Value))
                allowedIds.Add(folder.Id);
        }

        AddAncestorFolders(allFolders, allowedIds);

        return allFolders.Where(f => allowedIds.Contains(f.Id)).ToList();
    }

    /// <summary>
    /// What a folder card shows of its own photos: how many, the newest few
    /// and, when one was chosen and is still in the folder, its cover.
    /// </summary>
    internal sealed record FolderAssetSummary(int Count, List<Guid> PreviewIds, Guid? CoverId = null)
    {
        /// <summary>The cover: the chosen one, else the newest photo.</summary>
        public Guid? FirstId => CoverId ?? (PreviewIds.Count > 0 ? PreviewIds[0] : null);
        public bool HasCustomCover => CoverId != null;
    }

    private const int FolderPreviewCount = 4;

    internal static FolderAssetSummary SummaryOf(Dictionary<Guid, FolderAssetSummary> summaries, Guid folderId) =>
        summaries.TryGetValue(folderId, out var summary) ? summary : new FolderAssetSummary(0, []);

    /// <summary>
    /// Direct asset count and newest <see cref="FolderPreviewCount"/> asset ids
    /// of each folder, computed in the database. A trash folder
    /// (<see cref="IsBinPath"/>, when <paramref name="binAware"/>) counts its
    /// trashed assets, any other folder its live ones. Loading
    /// <c>Folder.Assets</c> instead materialised every asset of every folder,
    /// which on a large library took longer than the clients wait.
    /// </summary>
    internal static async Task<Dictionary<Guid, FolderAssetSummary>> GetFolderAssetSummariesAsync(
        ApplicationDbContext dbContext,
        IEnumerable<Folder> folders,
        bool binAware,
        CancellationToken ct)
    {
        var byTrash = folders
            .GroupBy(f => binAware && IsBinPath(f.Path))
            .Select(g => (Trashed: g.Key, Ids: g.Select(f => f.Id).Distinct().ToList()));

        var summaries = new Dictionary<Guid, FolderAssetSummary>();
        foreach (var (trashed, ids) in byTrash)
        {
            var rows = await dbContext.Folders
                .AsNoTracking()
                .Where(f => ids.Contains(f.Id))
                .Select(f => new
                {
                    f.Id,
                    Count = f.Assets.Count(a => trashed ? a.DeletedAt != null : a.DeletedAt == null),
                    PreviewIds = f.Assets
                        .Where(a => trashed ? a.DeletedAt != null : a.DeletedAt == null)
                        .OrderByDescending(a => a.ScannedAt).ThenByDescending(a => a.FileModifiedAt)
                        .Select(a => a.Id)
                        .Take(FolderPreviewCount)
                        .ToList(),
                    // The chosen cover only while it is still one of the
                    // folder's live photos; otherwise the automatic one.
                    CoverId = f.Assets
                        .Where(a => a.Id == f.CoverAssetId && (trashed ? a.DeletedAt != null : a.DeletedAt == null))
                        .Select(a => (Guid?)a.Id)
                        .FirstOrDefault()
                })
                .ToListAsync(ct);
            foreach (var row in rows)
                summaries[row.Id] = new FolderAssetSummary(row.Count, row.PreviewIds, row.CoverId);
        }
        return summaries;
    }

    internal static void AddAncestorFolders(List<Folder> allFolders, HashSet<Guid> allowedIds)
    {
        var lookup = allFolders.ToDictionary(f => f.Id, f => f);

        foreach (var folderId in allowedIds.ToList())
        {
            if (!lookup.TryGetValue(folderId, out var current))
            {
                continue;
            }

            while (current.ParentFolderId.HasValue)
            {
                var parentId = current.ParentFolderId.Value;
                if (!allowedIds.Contains(parentId))
                {
                    allowedIds.Add(parentId);
                }

                if (!lookup.TryGetValue(parentId, out var parent))
                {
                    break;
                }

                current = parent;
            }
        }
    }

    /// <summary>
    /// Adds every descendant of each seed folder to <paramref name="allowedIds"/>.
    /// Used so that read access granted on a shared folder propagates to all of
    /// its subfolders. External library folders are skipped — their access is
    /// governed by ExternalLibraryPermissions, not folder permissions.
    /// </summary>
    internal static void AddDescendantFolders(List<Folder> allFolders, IEnumerable<Guid> seedIds, HashSet<Guid> allowedIds)
    {
        var childrenLookup = allFolders
            .Where(f => f.ParentFolderId.HasValue)
            .GroupBy(f => f.ParentFolderId!.Value)
            .ToDictionary(g => g.Key, g => g.ToList());

        var stack = new Stack<Guid>(seedIds);
        while (stack.Count > 0)
        {
            var current = stack.Pop();
            if (!childrenLookup.TryGetValue(current, out var children)) continue;

            foreach (var child in children)
            {
                if (child.ExternalLibraryId.HasValue) continue;
                if (allowedIds.Add(child.Id))
                {
                    stack.Push(child.Id);
                }
            }
        }
    }

    private static bool IsDescendantFolder(Folder potentialParent, Guid folderId, ApplicationDbContext dbContext)
    {
        var currentParentId = potentialParent.Id;
        while (true)
        {
            if (currentParentId == folderId)
            {
                return true;
            }

            var parent = dbContext.Folders.FirstOrDefault(f => f.Id == currentParentId);
            if (parent?.ParentFolderId == null)
            {
                return false;
            }

            currentParentId = parent.ParentFolderId.Value;
        }
    }

    private static string NormalizeVirtualPath(string path)
    {
        return path.Replace('\\', '/').TrimEnd('/');
    }

    private static string GetVirtualDirectory(string path)
    {
        var normalized = NormalizeVirtualPath(path);
        var lastSlash = normalized.LastIndexOf('/');
        if (lastSlash <= 0)
        {
            return string.Empty;
        }

        return normalized.Substring(0, lastSlash);
    }

    private static async Task UpdateSubfolderPathsAsync(
        ApplicationDbContext dbContext,
        Guid folderId,
        string oldPath,
        string newPath,
        CancellationToken ct)
    {
        var subfolders = await dbContext.Folders
            .Where(f => f.ParentFolderId == folderId)
            .ToListAsync(ct);

        foreach (var subfolder in subfolders)
        {
            var childOldPath = subfolder.Path;
            subfolder.Path = $"{newPath.TrimEnd('/')}/{subfolder.Name}";
            await UpdateSubfolderPathsAsync(dbContext, subfolder.Id, childOldPath, subfolder.Path, ct);
        }
    }

    private static async Task UpdateAssetPathsAsync(
        ApplicationDbContext dbContext,
        string oldVirtualPath,
        string newVirtualPath,
        CancellationToken ct)
    {
        var normalizedOldPath = NormalizePath(oldVirtualPath);
        var normalizedNewPath = NormalizePath(newVirtualPath);
        var likePattern = $"{normalizedOldPath}%";

        var assets = await dbContext.Assets
            .Where(a => EF.Functions.ILike(a.FullPath, likePattern))
            .ToListAsync(ct);

        foreach (var asset in assets)
        {
            asset.FullPath = normalizedNewPath + asset.FullPath.Substring(normalizedOldPath.Length);
        }
    }

    private static async Task<HashSet<Guid>> GetFolderSubtreeIdsAsync(
        ApplicationDbContext dbContext,
        Guid folderId,
        CancellationToken ct)
    {
        var allFolders = await dbContext.Folders
            .AsNoTracking()
            .Select(f => new { f.Id, f.ParentFolderId })
            .ToListAsync(ct);

        var childrenLookup = allFolders
            .Where(f => f.ParentFolderId != null)
            .GroupBy(f => f.ParentFolderId!.Value)
            .ToDictionary(g => g.Key, g => g.Select(x => x.Id).ToList());

        var result = new HashSet<Guid>();
        var stack = new Stack<Guid>();
        stack.Push(folderId);

        while (stack.Count > 0)
        {
            var current = stack.Pop();
            if (!result.Add(current))
            {
                continue;
            }

            if (childrenLookup.TryGetValue(current, out var children))
            {
                foreach (var childId in children)
                {
                    stack.Push(childId);
                }
            }
        }

        return result;
    }

    internal static string NormalizePath(string path)
    {
        return path.Replace('\\', '/').TrimEnd('/');
    }

    /// <summary>
    /// Extracts the username segment from a user-storage path (e.g. <c>/assets/users/alice/foo</c>
    /// returns <c>alice</c>). Returns false for shared/external paths.
    /// </summary>
    internal static bool TryGetUsernameFromPath(string path, out string username)
    {
        username = string.Empty;
        if (string.IsNullOrWhiteSpace(path))
        {
            return false;
        }

        var normalized = path.Replace('\\', '/');
        var parts = normalized.Split('/', StringSplitOptions.RemoveEmptyEntries);
        var usersIndex = Array.FindIndex(parts, part => part.Equals("users", StringComparison.OrdinalIgnoreCase));
        if (usersIndex < 0 || usersIndex + 1 >= parts.Length)
        {
            return false;
        }

        username = parts[usersIndex + 1];
        return !string.IsNullOrEmpty(username);
    }

    /// <summary>
    /// Returns the embedded user's id when <paramref name="path"/> is under the
    /// user-storage prefix and <paramref name="usernameToIdMap"/> resolves the
    /// username. Used by callers that need to compare against <c>FolderPermission.UserId</c>.
    /// </summary>
    internal static bool TryGetUserIdFromPath(
        string path,
        IReadOnlyDictionary<string, Guid> usernameToIdMap,
        out Guid userId)
    {
        userId = Guid.Empty;
        return TryGetUsernameFromPath(path, out var username)
            && usernameToIdMap.TryGetValue(username, out userId);
    }

    internal static string GetUserRootPath(string username)
    {
        return $"/assets/users/{username}";
    }

    // A user owns a folder when it lives in their personal space — the path's
    // /assets/users/{username} segment resolves to their id. Personal folders
    // carry no FolderPermission row (access is path-based), so ownership must be
    // derived from the path, not just from CanManagePermissions.
    internal static bool OwnsByPath(
        string path,
        IReadOnlyDictionary<string, Guid> usernameToIdMap,
        Guid userId)
        => TryGetUserIdFromPath(path, usernameToIdMap, out var owner) && owner == userId;

    private static async Task<Dictionary<string, Guid>> GetUsernameToIdMapAsync(
        ApplicationDbContext dbContext, CancellationToken ct)
    {
        // Used to resolve owner ids embedded as username segments in folder
        // paths. Small (one row per user); always fully loaded.
        return await dbContext.Users
            .AsNoTracking()
            .Select(u => new { u.Username, u.Id })
            .ToDictionaryAsync(u => u.Username, u => u.Id, StringComparer.OrdinalIgnoreCase, ct);
    }

    private static string GetSharedRootPath()
    {
        return "/assets/shared";
    }

    // True when the folder lives in the shared space (/assets/shared/{share}/...).
    // The /assets/shared root itself is a structural container and is excluded by
    // IsUnder's callers, which check IsStructuralContainer first.
    internal static bool IsInSharedSpace(string path)
        => VirtualPath.IsUnder(path, GetSharedRootPath());

    internal static bool IsBinPath(string path)
    {
        var normalized = NormalizePath(path);
        return normalized.Contains("/_trash", StringComparison.OrdinalIgnoreCase);
    }

    private static void ApplyRecursiveCounts(List<FolderResponse> flatFolders)
    {
        var dict = flatFolders.ToDictionary(f => f.Id, f => f);
        foreach (var folder in flatFolders)
        {
            folder.SubFolders = new List<FolderResponse>();
        }

        var roots = new List<FolderResponse>();
        foreach (var folder in dict.Values)
        {
            if (folder.ParentFolderId.HasValue && dict.TryGetValue(folder.ParentFolderId.Value, out var parent))
            {
                parent.SubFolders.Add(folder);
            }
            else
            {
                roots.Add(folder);
            }
        }

        foreach (var root in roots)
        {
            UpdateTotalAssetCount(root);
        }
    }

    internal static int UpdateTotalAssetCount(FolderResponse folder)
    {
        var total = folder.AssetCount;
        foreach (var child in folder.SubFolders)
        {
            total += UpdateTotalAssetCount(child);
        }
        folder.AssetCount = total;
        return total;
    }
}

public class CreateFolderRequest
{
    public string Name { get; set; } = string.Empty;
    public Guid? ParentFolderId { get; set; }
    public bool IsSharedSpace { get; set; }
}

/// <summary>The folders a batch acts on.</summary>
public sealed record FolderIdsRequest(List<Guid> FolderIds);

/// <summary>The folders to move, and where: a folder, or the root when null.</summary>
public sealed record MoveFoldersRequest(List<Guid> FolderIds, Guid? ParentFolderId);

public class UpdateFolderRequest
{
    public string Name { get; set; } = string.Empty;
    public Guid? ParentFolderId { get; set; }
}

public class MoveFolderAssetsRequest
{
    public Guid? SourceFolderId { get; set; }
    public Guid TargetFolderId { get; set; }
    public List<Guid> AssetIds { get; set; } = new();

    /// <summary>When true, file each asset into a Year subfolder (e.g. <c>2026</c>)
    /// under the target folder, derived from its capture date.</summary>
    public bool OrganizeByCaptureYear { get; set; }
}

public class MoveFolderAssetsResponse
{
    public int Moved { get; set; }

    /// <summary>Real per-year distribution of the moved assets (newest first).
    /// Only meaningful when the move used <see cref="MoveFolderAssetsRequest.OrganizeByCaptureYear"/>.</summary>
    public IReadOnlyList<YearCount> YearBreakdown { get; set; } = [];
}

public class RemoveFolderAssetsRequest
{
    public Guid FolderId { get; set; }
    public List<Guid> AssetIds { get; set; } = new();
}

public sealed record FolderDiscoveryVisibilityResponse(Guid FolderId, bool ExcludedFromDiscovery);
