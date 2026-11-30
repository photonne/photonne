namespace Photonne.Server.Api.Features.Map;

public class MapPointResponse
{
    public Guid Id { get; set; }
    public double Latitude { get; set; }
    public double Longitude { get; set; }
    public bool HasThumbnail { get; set; }
    public DateTime Date { get; set; }
    /// <summary>The asset is a video, so a client can badge it before opening it.</summary>
    public bool IsVideo { get; set; }
    /// <summary>Width / height of the asset as shown (its Small thumbnail, so
    /// EXIF rotation is already applied), the same value as the timeline's
    /// <c>aspectRatio</c>. Null until the thumbnails exist.</summary>
    public double? AspectRatio { get; set; }
    /// <summary>Marked as a favorite, so a client can badge it in the map's grid.</summary>
    public bool IsFavorite { get; set; }
    /// <summary>An iOS Live Photo (a still with its motion clip), for the same badge
    /// the timeline shows.</summary>
    public bool IsLivePhoto { get; set; }
}
