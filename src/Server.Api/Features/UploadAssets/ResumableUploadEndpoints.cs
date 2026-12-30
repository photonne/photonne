using System.Collections.Concurrent;
using System.Security.Claims;
using System.Text.Json;
using Microsoft.AspNetCore.Http.HttpResults;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Extensions.Options;
using Photonne.Server.Api.Features.Timeline;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Dtos;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Features.UploadAssets;

/// <summary>
/// A resumable upload into the user's library, for files too big to send in
/// one request (a long video from the browser): open a session with the
/// file's name and size, send it in chunks — each one appended at the offset
/// the server has, so a dropped connection only costs the chunk in flight —
/// and complete it, which files it exactly as <see cref="UploadAssetsEndpoint"/>
/// does (same folder, duplicate check, dates and enrichment).
///
/// Each chunk is its own small request, so a proxy's body limit
/// (<c>client_max_body_size</c>) no longer caps the file. The session lives on
/// disk under the temp folder, next to what the single-request upload uses,
/// and one older than <see cref="SessionLifetime"/> is swept when the same
/// user opens another.
/// </summary>
public class ResumableUploadEndpoints : IEndpoint
{
    /// <summary>Largest chunk one request takes; the client sends 8 MiB.</summary>
    internal const int MaxChunkBytes = 64 * 1024 * 1024;

    /// <summary>A session untouched for this long is dropped.</summary>
    internal static readonly TimeSpan SessionLifetime = TimeSpan.FromHours(24);

    private static readonly ConcurrentDictionary<string, SemaphoreSlim> Locks = new();

    public void MapEndpoint(IEndpointRouteBuilder app)
    {
        var group = app.MapGroup("/api/assets/uploads")
            .WithTags("Assets")
            .RequireAuthorization();

        group.MapPost("", Create)
            .WithName("CreateResumableUpload")
            .WithDescription("Opens a resumable upload for a file of a given size; its chunks then go to PUT /api/assets/uploads/{uploadId}")
            .RequireRateLimiting("demo-upload");

        group.MapGet("{uploadId}", Status)
            .WithName("GetResumableUpload")
            .WithDescription("How much of a resumable upload the server has: where the next chunk starts");

        group.MapPut("{uploadId}", AppendChunk)
            .WithName("AppendResumableUploadChunk")
            .WithDescription("Appends a chunk (the raw bytes as the body) at offset, which must be where the server's copy ends")
            .Accepts<Stream>("application/octet-stream");

        group.MapPost("{uploadId}/complete", Complete)
            .WithName("CompleteResumableUpload")
            .WithDescription("Files a fully sent upload into the library, as POST /api/assets/upload does");

        group.MapDelete("{uploadId}", Cancel)
            .WithName("CancelResumableUpload")
            .WithDescription("Drops a resumable upload and what was sent of it");
    }

    // ─── Endpoints ───────────────────────────────────────────────────────

    private static async Task<Results<Ok<ResumableUploadResponse>, BadRequest<ApiError>, UnauthorizedHttpResult, JsonHttpResult<ApiError>>> Create(
        [FromBody] CreateResumableUploadRequest request,
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] SettingsService settingsService,
        [FromServices] IOptions<DemoModeOptions> demo,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!TryGetUser(user, out var userId)) return TypedResults.Unauthorized();

        var fileName = Path.GetFileName(request.FileName?.Trim() ?? string.Empty);
        if (string.IsNullOrEmpty(fileName))
            return TypedResults.BadRequest(new ApiError("A file name is required", "file_name_required"));
        if (request.Size <= 0)
            return TypedResults.BadRequest(new ApiError("The file is empty", "no_file_uploaded"));

        // A public demo caps every request body; a file sent in chunks would
        // slip under it, so the cap applies to the whole file here.
        if (demo.Value.Enabled && request.Size > DemoModeOptions.MaxRequestBodyBytes)
            return TypedResults.Json(
                new ApiError("El archivo supera el tamaño máximo permitido en la demo.", "upload_too_large"),
                statusCode: StatusCodes.Status413PayloadTooLarge);

        var limitError = await UploadAssetsEndpoint.CheckUploadLimitsAsync(
            dbContext, settingsService, userId, request.Size, ct);
        if (limitError != null) return limitError;

        var directory = UserDirectory(userId);
        Directory.CreateDirectory(directory);
        SweepStale(directory);

        var session = new UploadSession
        {
            UploadId = Guid.NewGuid().ToString("N"),
            FileName = fileName,
            Size = request.Size,
            Destination = request.Destination,
            DeviceName = request.DeviceName,
            FileModifiedAt = request.FileModifiedAt,
            FileCreatedAt = request.FileCreatedAt,
        };
        await File.WriteAllBytesAsync(DataPath(userId, session.UploadId), [], ct);
        await SaveAsync(userId, session, ct);

        return TypedResults.Ok(ToResponse(session, 0));
    }

    private static async Task<Results<Ok<ResumableUploadResponse>, NotFound<ApiError>, UnauthorizedHttpResult>> Status(
        [FromRoute] string uploadId,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!TryGetUser(user, out var userId)) return TypedResults.Unauthorized();
        var session = await LoadAsync(userId, uploadId, ct);
        if (session == null) return NotFoundUpload();
        return TypedResults.Ok(ToResponse(session, Received(userId, uploadId)));
    }

    private static async Task<Results<Ok<ResumableUploadResponse>, NotFound<ApiError>, Conflict<ResumableUploadResponse>, BadRequest<ApiError>, UnauthorizedHttpResult, JsonHttpResult<ApiError>>> AppendChunk(
        [FromRoute] string uploadId,
        [FromQuery] long offset,
        HttpRequest httpRequest,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!TryGetUser(user, out var userId)) return TypedResults.Unauthorized();
        var session = await LoadAsync(userId, uploadId, ct);
        if (session == null) return NotFoundUpload();

        var gate = Locks.GetOrAdd($"{userId:N}/{uploadId}", _ => new SemaphoreSlim(1, 1));
        await gate.WaitAsync(ct);
        try
        {
            var path = DataPath(userId, uploadId);
            var received = Received(userId, uploadId);
            // Not where the server's copy ends (a retried chunk that did
            // arrive, or a lost one): the answer says where to go on from.
            if (offset != received) return TypedResults.Conflict(ToResponse(session, received));

            var room = session.Size - received;
            await using (var file = new FileStream(path, FileMode.Append, FileAccess.Write, FileShare.None))
            {
                var buffer = new byte[81920];
                long written = 0;
                int read;
                while ((read = await httpRequest.Body.ReadAsync(buffer, ct)) > 0)
                {
                    if (written + read > MaxChunkBytes)
                    {
                        file.SetLength(received);
                        return TypedResults.Json(
                            new ApiError($"A chunk takes at most {MaxChunkBytes / (1024 * 1024)} MiB", "chunk_too_large"),
                            statusCode: StatusCodes.Status413PayloadTooLarge);
                    }
                    if (written + read > room)
                    {
                        file.SetLength(received);
                        return TypedResults.BadRequest(new ApiError(
                            "The chunk goes past the size the upload was opened with", "chunk_past_end"));
                    }
                    await file.WriteAsync(buffer.AsMemory(0, read), ct);
                    written += read;
                }
            }

            session.TouchedAt = DateTime.UtcNow;
            await SaveAsync(userId, session, ct);
            return TypedResults.Ok(ToResponse(session, Received(userId, uploadId)));
        }
        finally
        {
            gate.Release();
        }
    }

    private static async Task<Results<Ok<UploadAssetResponse>, NotFound<ApiError>, Conflict<ResumableUploadResponse>, UnauthorizedHttpResult>> Complete(
        [FromRoute] string uploadId,
        [FromServices] ApplicationDbContext dbContext,
        [FromServices] FileHashService hashService,
        [FromServices] IEnrichmentService enrichmentService,
        [FromServices] SettingsService settingsService,
        [FromServices] AllowedFolderCache allowedFolders,
        [FromServices] ILogger<ResumableUploadEndpoints> logger,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!TryGetUser(user, out var userId)) return TypedResults.Unauthorized();
        var username = user.GetUsername();
        if (string.IsNullOrEmpty(username)) return TypedResults.Unauthorized();
        var session = await LoadAsync(userId, uploadId, ct);
        if (session == null) return NotFoundUpload();

        var gate = Locks.GetOrAdd($"{userId:N}/{uploadId}", _ => new SemaphoreSlim(1, 1));
        await gate.WaitAsync(ct);
        try
        {
            var received = Received(userId, uploadId);
            if (received != session.Size) return TypedResults.Conflict(ToResponse(session, received));

            // The data file has the upload's extension when it is filed, as
            // the single-request upload's temp file does.
            var dataPath = DataPath(userId, uploadId);
            var tempPath = Path.Combine(Path.GetTempPath(), Guid.NewGuid() + Path.GetExtension(session.FileName));
            File.Move(dataPath, tempPath);
            try
            {
                var response = await UploadAssetsEndpoint.IngestAsync(
                    dbContext, hashService, enrichmentService, settingsService, allowedFolders,
                    userId, username, tempPath, session.FileName, session.Destination, session.DeviceName,
                    UploadAssetsEndpoint.ParseClientTimestamp(session.FileModifiedAt),
                    UploadAssetsEndpoint.ParseClientTimestamp(session.FileCreatedAt),
                    ct);
                File.Delete(MetaPath(userId, uploadId));
                return TypedResults.Ok(response);
            }
            catch (Exception ex)
            {
                logger.LogError(ex, "Resumable upload {UploadId} failed for user {Username}, file {FileName}",
                    uploadId, username, session.FileName);
                // Back where it was, so completing again can work.
                if (File.Exists(tempPath)) File.Move(tempPath, dataPath);
                throw;
            }
        }
        finally
        {
            gate.Release();
            Locks.TryRemove($"{userId:N}/{uploadId}", out _);
        }
    }

    private static async Task<Results<NoContent, NotFound<ApiError>, UnauthorizedHttpResult>> Cancel(
        [FromRoute] string uploadId,
        ClaimsPrincipal user,
        CancellationToken ct)
    {
        if (!TryGetUser(user, out var userId)) return TypedResults.Unauthorized();
        if (await LoadAsync(userId, uploadId, ct) == null) return NotFoundUpload();
        Delete(userId, uploadId);
        Locks.TryRemove($"{userId:N}/{uploadId}", out _);
        return TypedResults.NoContent();
    }

    // ─── Session storage ─────────────────────────────────────────────────

    private sealed class UploadSession
    {
        public string UploadId { get; set; } = string.Empty;
        public string FileName { get; set; } = string.Empty;
        public long Size { get; set; }
        public string? Destination { get; set; }
        public string? DeviceName { get; set; }
        public string? FileModifiedAt { get; set; }
        public string? FileCreatedAt { get; set; }
        public DateTime TouchedAt { get; set; } = DateTime.UtcNow;
    }

    /// <summary>Uploads live per user, so one user's id never opens another's.</summary>
    internal static string UserDirectory(Guid userId) =>
        Path.Combine(Path.GetTempPath(), "photonne-uploads", userId.ToString("N"));

    private static string DataPath(Guid userId, string uploadId) => Path.Combine(UserDirectory(userId), $"{uploadId}.part");
    private static string MetaPath(Guid userId, string uploadId) => Path.Combine(UserDirectory(userId), $"{uploadId}.json");

    private static bool IsUploadId(string uploadId) =>
        uploadId.Length == 32 && uploadId.All(Uri.IsHexDigit);

    private static async Task<UploadSession?> LoadAsync(Guid userId, string uploadId, CancellationToken ct)
    {
        if (!IsUploadId(uploadId)) return null;
        var meta = MetaPath(userId, uploadId);
        if (!File.Exists(meta) || !File.Exists(DataPath(userId, uploadId))) return null;
        await using var stream = File.OpenRead(meta);
        return await JsonSerializer.DeserializeAsync<UploadSession>(stream, cancellationToken: ct);
    }

    private static async Task SaveAsync(Guid userId, UploadSession session, CancellationToken ct)
    {
        var meta = MetaPath(userId, session.UploadId);
        var temp = meta + ".tmp";
        await File.WriteAllTextAsync(temp, JsonSerializer.Serialize(session), ct);
        File.Move(temp, meta, overwrite: true);
    }

    private static long Received(Guid userId, string uploadId) => new FileInfo(DataPath(userId, uploadId)).Length;

    private static void Delete(Guid userId, string uploadId)
    {
        File.Delete(DataPath(userId, uploadId));
        File.Delete(MetaPath(userId, uploadId));
    }

    /// <summary>Drops the user's sessions nobody touched for <see cref="SessionLifetime"/>.</summary>
    internal static void SweepStale(string directory)
    {
        var cutoff = DateTime.UtcNow - SessionLifetime;
        foreach (var file in Directory.EnumerateFiles(directory))
        {
            try
            {
                if (File.GetLastWriteTimeUtc(file) < cutoff) File.Delete(file);
            }
            catch (IOException)
            {
                // In use by a chunk right now: not stale after all.
            }
        }
    }

    private static ResumableUploadResponse ToResponse(UploadSession session, long received) =>
        new(session.UploadId, session.FileName, session.Size, received, MaxChunkBytes);

    private static NotFound<ApiError> NotFoundUpload() =>
        TypedResults.NotFound(new ApiError("Upload not found", "upload_not_found"));

    private static bool TryGetUser(ClaimsPrincipal user, out Guid userId)
    {
        userId = Guid.Empty;
        return Guid.TryParse(user.FindFirst(ClaimTypes.NameIdentifier)?.Value, out userId);
    }
}

/// <summary>
/// The file about to be sent, as <c>POST /api/assets/upload</c> takes it:
/// its name, its size in bytes, where it goes (<c>uploads</c> or
/// <c>mobile-backup</c>, with the device's name) and the device's dates as
/// epoch milliseconds.
/// </summary>
public sealed class CreateResumableUploadRequest
{
    public string FileName { get; set; } = string.Empty;
    public long Size { get; set; }
    public string? Destination { get; set; }
    public string? DeviceName { get; set; }
    public string? FileModifiedAt { get; set; }
    public string? FileCreatedAt { get; set; }
}

/// <param name="UploadId">The session's id, for its chunks and its completion.</param>
/// <param name="Received">Bytes the server has: where the next chunk starts.</param>
/// <param name="MaxChunkBytes">Largest chunk the server takes in one request.</param>
public sealed record ResumableUploadResponse(string UploadId, string FileName, long Size, long Received, int MaxChunkBytes);
