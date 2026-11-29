namespace Photonne.Server.Api.Shared.Services;

/// <summary>
/// What a download of a RAW or HEIC/HEIF hands over. <see cref="Default"/> is
/// a request that does not say: apps installed before the choice existed.
/// </summary>
public enum AssetDownloadFormat
{
    Default,
    Original,
    Jpeg,
}

/// <summary>
/// The rules behind "original or JPG?". Only RAW and HEIC/HEIF have the
/// choice: every other format is always downloaded as it is.
/// </summary>
public static class AssetDownloadFormats
{
    /// <summary>The values the contract documents for <c>format</c>. "jpg" is
    /// still accepted as an alias of "jpeg", left out so clients send one name.</summary>
    public static readonly string[] Values = ["original", "jpeg"];

    /// <summary>Documents <c>format</c> as an enum of <see cref="Values"/> in
    /// an OpenAPI schema, keeping its type (and null, where it allows null).</summary>
    public static void DescribeAsEnum(Microsoft.OpenApi.IOpenApiSchema? schema)
    {
        if (schema is not Microsoft.OpenApi.OpenApiSchema concrete) return;
        concrete.Enum = Values.Select(v => (System.Text.Json.Nodes.JsonNode)v).ToList();
        if (concrete.Type is { } type && type.HasFlag(Microsoft.OpenApi.JsonSchemaType.Null))
            concrete.Enum.Add(null!);
    }

    /// <summary>False when the value is not one the API knows.</summary>
    public static bool TryParse(string? value, out AssetDownloadFormat format)
    {
        format = AssetDownloadFormat.Default;
        if (string.IsNullOrWhiteSpace(value)) return true;

        if (value.Equals("original", StringComparison.OrdinalIgnoreCase))
        {
            format = AssetDownloadFormat.Original;
            return true;
        }
        if (value.Equals("jpeg", StringComparison.OrdinalIgnoreCase)
            || value.Equals("jpg", StringComparison.OrdinalIgnoreCase))
        {
            format = AssetDownloadFormat.Jpeg;
            return true;
        }
        return false;
    }

    /// <summary>True for the formats that can leave as a JPEG: RAW and HEIC/HEIF.</summary>
    public static bool IsConvertible(string extension) =>
        MediaFileTypes.IsHeic(extension) || MediaFileTypes.IsRaw(extension);

    /// <summary>
    /// Whether a single download converts the file. Without a format the
    /// answer is what the endpoint always did, so older apps see no change:
    /// a HEIC left as JPEG and a RAW left untouched.
    /// </summary>
    public static bool ConvertsOnDownload(string extension, AssetDownloadFormat format) => format switch
    {
        AssetDownloadFormat.Jpeg => IsConvertible(extension),
        AssetDownloadFormat.Original => false,
        _ => MediaFileTypes.IsHeic(extension),
    };

    /// <summary>
    /// Whether an entry of a ZIP is converted. A ZIP always carried originals,
    /// HEIC included, so that is what a request without a format still gets.
    /// </summary>
    public static bool ConvertsInZip(string extension, AssetDownloadFormat format) =>
        format == AssetDownloadFormat.Jpeg && IsConvertible(extension);

    public static string JpegFileName(string fileName) =>
        Path.GetFileNameWithoutExtension(fileName) + ".jpg";
}
