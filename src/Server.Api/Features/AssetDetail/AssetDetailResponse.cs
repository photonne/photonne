namespace Photonne.Server.Api.Features.AssetDetail;

public class AssetDetailResponse
{
    public Guid Id { get; set; }
    public string FileName { get; set; } = string.Empty;
    public string FullPath { get; set; } = string.Empty;
    public long FileSize { get; set; }
    public DateTime FileCreatedAt { get; set; }
    public DateTime FileModifiedAt { get; set; }
    // Capture date used by the timeline (EXIF DateTimeOriginal, else filesystem).
    // Editable per-asset via PATCH /api/assets/{id}/date.
    public DateTime CapturedAt { get; set; }
    /// <summary>Where <see cref="CapturedAt"/> came from: "FileSystem",
    /// "Inferred" (file name or folder), "Exif" or "Manual" — the same value as
    /// the capture-date suggestion's <c>currentSource</c>.</summary>
    public string CapturedAtSource { get; set; } = string.Empty;
    public string Extension { get; set; } = string.Empty;
    public DateTime ScannedAt { get; set; }
    public string Type { get; set; } = string.Empty;
    public string Checksum { get; set; } = string.Empty;
    public bool HasExif { get; set; }
    public bool HasThumbnails { get; set; }
    public Guid? FolderId { get; set; }
    public string? FolderPath { get; set; }
    public ExifDataResponse? Exif { get; set; }
    public List<ThumbnailInfoResponse> Thumbnails { get; set; } = new();
    // Merged auto + user tags, kept for backward compatibility.
    public List<string> Tags { get; set; } = new();
    // User-editable tags (removable via DELETE /api/assets/{id}/tags/{tag}).
    public List<string> UserTags { get; set; } = new();
    // ML/auto-derived tags (LivePhoto, Portrait, …) — read-only.
    public List<string> AutoTags { get; set; } = new();
    public Photonne.Server.Api.Shared.Dtos.AssetSyncStatus SyncStatus { get; set; } = Photonne.Server.Api.Shared.Dtos.AssetSyncStatus.Synced;
    public bool IsFavorite { get; set; }
    public bool IsArchived { get; set; }
    public bool IsFileMissing { get; set; }
    public string? Caption { get; set; }
    public string? AiDescription { get; set; }
    public bool IsReadOnly { get; set; }
    /// <summary>The caller owns the asset. Owner-only actions (per-photo AI
    /// analysis) are offered on this, not on read access.</summary>
    public bool IsOwner { get; set; }
    /// <summary>The caller may edit description, capture date and tags. Same
    /// rule as the edit endpoints (<see cref="Photonne.Server.Api.Shared.Services.AssetMetadataPermissions"/>).</summary>
    public bool CanEdit { get; set; }
    /// <summary>The asset is a motion photo and the caller may save one of its
    /// frames as a new photo in the same folder (see MotionFramesEndpoint).</summary>
    public bool CanSaveMotionFrame { get; set; }
    /// <summary>Editing the capture date with <c>writeToFile</c> would reach the
    /// file itself: the caller may edit it and it is not in a read-only external
    /// library. The EXIF is written where the format allows it; the file's
    /// modified time is set either way.</summary>
    public bool CanWriteDateToFile { get; set; }
}

public class ExifDataResponse
{
    public DateTime? DateTaken { get; set; }
    public string? CameraMake { get; set; }
    public string? CameraModel { get; set; }
    public int? Width { get; set; }
    public int? Height { get; set; }
    public int? Orientation { get; set; }
    public double? Latitude { get; set; }
    public double? Longitude { get; set; }
    public double? Altitude { get; set; }
    public int? Iso { get; set; }
    public double? Aperture { get; set; }
    public double? ShutterSpeed { get; set; }
    public double? FocalLength { get; set; }
    public string? Description { get; set; }
    public string? Keywords { get; set; }
    public string? Software { get; set; }
    /// <summary>Nearest GeoNames city, resolved at index time (AssetExif.PlaceId).
    /// Null without GPS, before the geocode backfill ran, or with no dataset.</summary>
    public string? PlaceName { get; set; }
    /// <summary>Id of that place, to search the photos taken there (search's placeId).</summary>
    public Guid? PlaceId { get; set; }
    /// <summary>ISO 3166-1 alpha-2 of <see cref="PlaceName"/>. The country NAME is
    /// left to the client: .NET can't localise it (see Place.CountryCode).</summary>
    public string? PlaceCountryCode { get; set; }
}

public class ThumbnailInfoResponse
{
    public Guid Id { get; set; }
    public string Size { get; set; } = string.Empty;
    public int Width { get; set; }
    public int Height { get; set; }
    public Guid AssetId { get; set; }
}
