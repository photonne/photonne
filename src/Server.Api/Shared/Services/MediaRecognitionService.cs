using System.Linq.Expressions;
using System.Text.RegularExpressions;
using Photonne.Server.Api.Shared.Models;

namespace Photonne.Server.Api.Shared.Services;

public class MediaRecognitionService
{
    /// <summary>
    /// Detects media type tags based on EXIF metadata and file characteristics
    /// </summary>
    // Sibling extensions used for Live Photo pairing. Matched case-insensitively
    // against the on-disk directory listing so a `.MOV` next to a `.HEIC` pairs
    // correctly even on a case-sensitive host filesystem (Linux).
    private static readonly string[] MotionSiblingExtensions = { ".mov", ".mp4", ".qt" };
    private static readonly string[] StillSiblingExtensions =
        { ".heic", ".heif", ".jpg", ".jpeg", ".png", ".dng", ".tiff", ".tif" };

    public Task<List<AssetTagType>> DetectMediaTypeAsync(
        string filePath,
        AssetExif? exif,
        CancellationToken cancellationToken = default)
    {
        var tags = new List<AssetTagType>();

        // Live Photo pairing is independent of EXIF — it only depends on whether
        // a sibling motion/still file exists on disk — so it must run BEFORE the
        // `exif == null` guard below. (A still whose EXIF failed to extract would
        // otherwise never be tagged, and the .mov never gets MotionPhotoPart.)
        var ext = Path.GetExtension(filePath).ToLowerInvariant();
        var isStill = StillSiblingExtensions.Contains(ext);
        var isMotion = MotionSiblingExtensions.Contains(ext);

        if (isStill && HasSibling(filePath, MotionSiblingExtensions))
        {
            // A still with a paired motion clip — the Live Photo the client
            // animates on press-and-hold.
            tags.Add(AssetTagType.LivePhoto);
        }
        else if (isMotion && HasSibling(filePath, StillSiblingExtensions))
        {
            // The motion half of a Live Photo. Tagged so the timeline can hide
            // it: it should never appear as a standalone video next to its still.
            tags.Add(AssetTagType.MotionPhotoPart);
        }
        else if (EmbeddedMotionPhotoExtractor.IsCandidateExtension(filePath)
                 && EmbeddedMotionPhotoExtractor.IsEmbeddedMotionPhoto(filePath))
        {
            // Samsung/Google "motion photo": a single JPEG with the clip embedded
            // inside it (no sibling). Tag it LivePhoto too so the client shows the
            // same "play motion" affordance; the /motion endpoint extracts the
            // embedded MP4 on demand.
            tags.Add(AssetTagType.LivePhoto);
        }

        // Detect Burst from the file name (and, for numbered shots, the
        // siblings next to it). Like Live Photo pairing, it doesn't need EXIF.
        if (IsBurstPhoto(filePath))
        {
            tags.Add(AssetTagType.Burst);
        }

        // A screenshot can be told by its name even when EXIF failed; the
        // resolution check further down needs EXIF.
        var isVideo = MediaFileTypes.IsVideo(ext);
        var namedLikeScreenshot = !isVideo && ScreenshotNamePattern.IsMatch(Path.GetFileName(filePath));
        if (namedLikeScreenshot)
        {
            tags.Add(AssetTagType.Screenshot);
        }

        // Everything below needs EXIF dimensions/metadata.
        if (exif == null)
            return Task.FromResult(tags);

        // Detect Panorama (very wide or very tall aspect ratio)
        if (exif.Width.HasValue && exif.Height.HasValue)
        {
            var aspectRatio = (double)exif.Width.Value / exif.Height.Value;
            if (aspectRatio > 2.5 || aspectRatio < 0.4) // Very wide or very tall
            {
                tags.Add(AssetTagType.Panorama);
            }
        }

        // Detect Screenshot (common screen resolutions, never a video or a
        // camera shot)
        if (!namedLikeScreenshot && !isVideo && HasScreenshotResolution(exif))
        {
            tags.Add(AssetTagType.Screenshot);
        }

        // Detect HDR (specific metadata)
        if (IsHDR(exif))
        {
            tags.Add(AssetTagType.HDR);
        }

        return Task.FromResult(tags);
    }

    /// <summary>
    /// True when a file sharing <paramref name="filePath"/>'s base name but with
    /// one of <paramref name="extensions"/> exists in the same directory. Matches
    /// case-insensitively on both base name and extension by listing the
    /// directory once, so pairing survives a case-sensitive filesystem (a `.MOV`
    /// recorded by iOS next to an `IMG_1234.HEIC`).
    /// </summary>
    private static bool HasSibling(string filePath, string[] extensions)
    {
        var directory = Path.GetDirectoryName(filePath);
        if (string.IsNullOrEmpty(directory) || !Directory.Exists(directory))
            return false;

        var baseName = Path.GetFileNameWithoutExtension(filePath);

        foreach (var sibling in Directory.EnumerateFiles(directory))
        {
            if (string.Equals(sibling, filePath, StringComparison.OrdinalIgnoreCase))
                continue;

            if (!string.Equals(Path.GetFileNameWithoutExtension(sibling), baseName,
                    StringComparison.OrdinalIgnoreCase))
                continue;

            var siblingExt = Path.GetExtension(sibling).ToLowerInvariant();
            if (extensions.Contains(siblingExt))
                return true;
        }

        return false;
    }
    
    // Common screen resolutions, both orientations.
    private static readonly HashSet<(int Width, int Height)> ScreenshotResolutions =
    [
        (1920, 1080), (2560, 1440), (3840, 2160), // 16:9
        (1080, 1920), (1440, 2560), (2160, 3840), // 9:16 (vertical)
        (2048, 1536), (1024, 768) // 4:3
    ];

    // File names screenshot tools give: Android "Screenshot_20230815-183012.png",
    // macOS "Screen Shot 2023-08-15 at 18.30.12.png", Windows in Spanish
    // "Captura de pantalla 2023-08-15 183012.png", and the German, Italian and
    // French equivalents.
    private static readonly Regex ScreenshotNamePattern = new(
        @"screen[ _-]?shot|captura[ _-]de[ _-]pantalla|bildschirmfoto|schermata|capture[ _-]d.[eé]cran",
        RegexOptions.IgnoreCase | RegexOptions.CultureInvariant | RegexOptions.Compiled);

    // A burst marker in the name: Huawei "IMG_20230815_183012_BURST001.jpg",
    // Pixel "00000IMG_00000_BURST20230815183012345_COVER.jpg".
    private static readonly Regex BurstMarkerPattern = new(
        @"BURST\d+",
        RegexOptions.IgnoreCase | RegexOptions.CultureInvariant | RegexOptions.Compiled);

    // A numbered shot of a sequence: Samsung "20230815_183012_001.jpg". Exactly
    // three digits, so the time in "IMG_20230815_183012.jpg" (Android's usual
    // name) and "PXL_20230815_183012345.jpg" (Pixel) is not taken for one.
    private static readonly Regex BurstSequencePattern = new(
        @"^(?<base>.+)_\d{3}$",
        RegexOptions.CultureInvariant | RegexOptions.Compiled);

    /// <summary>
    /// True for a screen-sized image with no camera behind it. A photo or a
    /// video that happens to be 1920×1080 (every phone records at that size,
    /// and so do the video summaries) is not a screenshot: screenshots carry
    /// no camera make or model.
    /// </summary>
    private static bool HasScreenshotResolution(AssetExif exif)
    {
        if (!string.IsNullOrWhiteSpace(exif.CameraMake) || !string.IsNullOrWhiteSpace(exif.CameraModel))
            return false;

        return exif.Width.HasValue && exif.Height.HasValue
            && ScreenshotResolutions.Contains((exif.Width.Value, exif.Height.Value));
    }

    /// <summary>
    /// True when the name says it was shot in a burst: a burst marker, or a
    /// three-digit sequence number with at least one other shot of the same
    /// sequence in the folder. A lone "_001" is just a numbered file.
    /// </summary>
    private static bool IsBurstPhoto(string filePath)
    {
        var name = Path.GetFileNameWithoutExtension(filePath);
        if (BurstMarkerPattern.IsMatch(name))
            return true;

        var match = BurstSequencePattern.Match(name);
        if (!match.Success)
            return false;

        var directory = Path.GetDirectoryName(filePath);
        if (string.IsNullOrEmpty(directory) || !Directory.Exists(directory))
            return false;

        var baseName = match.Groups["base"].Value;
        foreach (var sibling in Directory.EnumerateFiles(directory))
        {
            if (string.Equals(sibling, filePath, StringComparison.OrdinalIgnoreCase))
                continue;

            // The same shot in another format (the RAW next to its JPEG) is
            // not a second shot of the sequence.
            var siblingName = Path.GetFileNameWithoutExtension(sibling);
            if (string.Equals(siblingName, name, StringComparison.OrdinalIgnoreCase))
                continue;

            var siblingMatch = BurstSequencePattern.Match(siblingName);
            if (siblingMatch.Success
                && string.Equals(siblingMatch.Groups["base"].Value, baseName, StringComparison.OrdinalIgnoreCase))
                return true;
        }

        return false;
    }

    private bool IsHDR(AssetExif exif)
    {
        // Look for HDR in keywords or description
        var hdrKeywords = new[] { "HDR", "High Dynamic Range" };
        return exif.Keywords != null && 
               hdrKeywords.Any(k => exif.Keywords.Contains(k, StringComparison.OrdinalIgnoreCase));
    }
    
    /// <summary>
    /// Determines if ML jobs should be triggered for this asset
    /// </summary>
    public bool ShouldTriggerMlJob(Asset asset, AssetExif? exif)
    {
        // Decide based on:
        // - Asset type (only images)
        // - Size (large images)
        // - Should not have pending jobs already
        return asset.Type == AssetType.Image &&
               exif != null &&
               exif.Width.HasValue &&
               exif.Height.HasValue &&
               (exif.Width.Value * exif.Height.Value) > 500000; // > 500K pixels
    }

    public static readonly IReadOnlyList<AssetEnrichmentType> AllMlTaskTypes = new[]
    {
        AssetEnrichmentType.FaceRecognition,
        AssetEnrichmentType.ObjectDetection,
        AssetEnrichmentType.SceneClassification,
        AssetEnrichmentType.TextRecognition,
        AssetEnrichmentType.ImageEmbedding,
    };

    /// <summary>
    /// Returns the ML enrichment task types that should be enqueued for an
    /// asset: gated by <see cref="ShouldTriggerMlJob"/> and excluding types
    /// whose corresponding *CompletedAt timestamp is already set (previously
    /// processed successfully). Pending/Processing duplicates are filtered
    /// later by <see cref="IEnrichmentService.EnqueueAsync"/>.
    /// </summary>
    public IReadOnlyList<AssetEnrichmentType> GetMissingMlTaskTypes(Asset asset, AssetExif? exif)
    {
        if (!ShouldTriggerMlJob(asset, exif))
            return Array.Empty<AssetEnrichmentType>();

        var missing = new List<AssetEnrichmentType>(AllMlTaskTypes.Count);
        if (asset.FaceRecognitionCompletedAt == null) missing.Add(AssetEnrichmentType.FaceRecognition);
        if (asset.ObjectDetectionCompletedAt == null) missing.Add(AssetEnrichmentType.ObjectDetection);
        if (asset.SceneClassificationCompletedAt == null) missing.Add(AssetEnrichmentType.SceneClassification);
        if (asset.TextRecognitionCompletedAt == null) missing.Add(AssetEnrichmentType.TextRecognition);
        if (asset.ImageEmbeddingCompletedAt == null) missing.Add(AssetEnrichmentType.ImageEmbedding);
        return missing;
    }

    /// <summary>
    /// EF-translatable predicate matching assets that have not yet completed
    /// the given ML task type. Shared by the admin backfill endpoints.
    /// </summary>
    public static Expression<Func<Asset, bool>> MissingCompletionFilter(AssetEnrichmentType taskType) => taskType switch
    {
        AssetEnrichmentType.FaceRecognition     => a => a.FaceRecognitionCompletedAt == null,
        AssetEnrichmentType.ObjectDetection     => a => a.ObjectDetectionCompletedAt == null,
        AssetEnrichmentType.SceneClassification => a => a.SceneClassificationCompletedAt == null,
        AssetEnrichmentType.TextRecognition     => a => a.TextRecognitionCompletedAt == null,
        AssetEnrichmentType.ImageEmbedding      => a => a.ImageEmbeddingCompletedAt == null,
        _ => throw new ArgumentOutOfRangeException(nameof(taskType), taskType, "Not an ML task type"),
    };

    /// <summary>
    /// EF-translatable predicate matching assets that have already completed
    /// the given ML task type. Used by the admin pending-count endpoint to
    /// surface a global "done" counter alongside `unprocessed` / `inQueue`,
    /// so the Run Tasks hub can render an honest progress bar instead of an
    /// indeterminate one for AI rows.
    /// </summary>
    public static Expression<Func<Asset, bool>> CompletedFilter(AssetEnrichmentType taskType) => taskType switch
    {
        AssetEnrichmentType.FaceRecognition     => a => a.FaceRecognitionCompletedAt != null,
        AssetEnrichmentType.ObjectDetection     => a => a.ObjectDetectionCompletedAt != null,
        AssetEnrichmentType.SceneClassification => a => a.SceneClassificationCompletedAt != null,
        AssetEnrichmentType.TextRecognition     => a => a.TextRecognitionCompletedAt != null,
        AssetEnrichmentType.ImageEmbedding      => a => a.ImageEmbeddingCompletedAt != null,
        _ => throw new ArgumentOutOfRangeException(nameof(taskType), taskType, "Not an ML task type"),
    };
}
