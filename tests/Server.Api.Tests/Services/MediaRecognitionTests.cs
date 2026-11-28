using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Shared.Services;

namespace Photonne.Server.Api.Tests.Services;

/// <summary>
/// The structural tags that come from the file name and EXIF. Burst used to
/// match every Android camera name and Screenshot every 1080p or 4K video, so
/// these pin what each one must and must not catch. Each test works in its
/// own temporary folder, since burst detection looks at the siblings.
/// </summary>
public sealed class MediaRecognitionTests : IDisposable
{
    private readonly string _dir = Path.Combine(Path.GetTempPath(), "photonne-recognition-" + Guid.NewGuid().ToString("N"));
    private readonly MediaRecognitionService _service = new();

    public MediaRecognitionTests() => Directory.CreateDirectory(_dir);

    public void Dispose()
    {
        try { Directory.Delete(_dir, recursive: true); } catch { /* best effort */ }
    }

    private string Touch(string fileName)
    {
        var path = Path.Combine(_dir, fileName);
        File.WriteAllBytes(path, [0x00, 0x01, 0x02, 0x03]);
        return path;
    }

    private Task<List<AssetTagType>> DetectAsync(string path, AssetExif? exif = null) =>
        _service.DetectMediaTypeAsync(path, exif ?? new AssetExif());

    private static AssetExif Exif(int width, int height, string? make = null, string? model = null) =>
        new() { Width = width, Height = height, CameraMake = make, CameraModel = model };

    // ─── Burst ───────────────────────────────────────────────────────────

    [Theory]
    [InlineData("IMG_20230815_183012.jpg")]     // Android
    [InlineData("PXL_20230815_183012345.jpg")]  // Pixel
    [InlineData("20230815_183012.jpg")]         // Samsung
    [InlineData("VID_20230815_183012.mp4")]
    [InlineData("IMG_1234.JPG")]
    public async Task CameraNames_AreNotBursts(string fileName)
    {
        Touch("IMG_20230815_183013.jpg"); // a neighbour shot a second later
        var tags = await DetectAsync(Touch(fileName));
        Assert.DoesNotContain(AssetTagType.Burst, tags);
    }

    [Theory]
    [InlineData("IMG_20230815_183012_BURST001.jpg")]                  // Huawei
    [InlineData("IMG_20230815_183012_BURST001_COVER.jpg")]
    [InlineData("00000IMG_00000_BURST20230815183012345_COVER.jpg")]   // Pixel
    public async Task BurstMarker_IsABurst(string fileName)
    {
        var tags = await DetectAsync(Touch(fileName));
        Assert.Contains(AssetTagType.Burst, tags);
    }

    [Fact]
    public async Task NumberedSequence_WithAnotherShot_IsABurst()
    {
        var first = Touch("20230815_183012_001.jpg"); // Samsung
        Touch("20230815_183012_002.jpg");

        Assert.Contains(AssetTagType.Burst, await DetectAsync(first));
    }

    [Fact]
    public async Task NumberedFile_Alone_IsNotABurst()
    {
        var tags = await DetectAsync(Touch("20230815_183012_001.jpg"));
        Assert.DoesNotContain(AssetTagType.Burst, tags);
    }

    [Fact]
    public async Task NumberedFile_NextToItsRaw_IsNotABurst()
    {
        var jpeg = Touch("20230815_183012_001.jpg");
        Touch("20230815_183012_001.dng");

        Assert.DoesNotContain(AssetTagType.Burst, await DetectAsync(jpeg));
    }

    // ─── Screenshot ──────────────────────────────────────────────────────

    [Theory]
    [InlineData(1920, 1080)]
    [InlineData(1080, 1920)]
    [InlineData(2560, 1440)]
    public async Task ScreenSizedImage_WithoutCamera_IsAScreenshot(int width, int height)
    {
        var tags = await DetectAsync(Touch("image.png"), Exif(width, height));
        Assert.Contains(AssetTagType.Screenshot, tags);
    }

    [Theory]
    [InlineData("VID_20230815_183012.mp4", 1920, 1080)]
    [InlineData("IMG_1234.MOV", 3840, 2160)]
    [InlineData("Resumen 2023.mp4", 1920, 1080)] // a horizontal video summary
    public async Task Video_IsNeverAScreenshot(string fileName, int width, int height)
    {
        var tags = await DetectAsync(Touch(fileName), Exif(width, height));
        Assert.DoesNotContain(AssetTagType.Screenshot, tags);
    }

    [Fact]
    public async Task ScreenSizedPhoto_FromACamera_IsNotAScreenshot()
    {
        var tags = await DetectAsync(Touch("DSC_0001.jpg"), Exif(1920, 1080, "SONY", "ILCE-7M3"));
        Assert.DoesNotContain(AssetTagType.Screenshot, tags);
    }

    [Theory]
    [InlineData("Screenshot_20230815-183012.png")]
    [InlineData("Screen Shot 2023-08-15 at 18.30.12.png")]
    [InlineData("Captura de pantalla 2023-08-15 183012.png")]
    [InlineData("Bildschirmfoto 2023-08-15 um 18.30.12.png")]
    public async Task ScreenshotName_IsAScreenshot_AtAnySize(string fileName)
    {
        var tags = await DetectAsync(Touch(fileName), Exif(1170, 2532));
        Assert.Single(tags, t => t == AssetTagType.Screenshot);
    }

    [Fact]
    public async Task ScreenshotName_IsDetected_WithoutExif()
    {
        var tags = await _service.DetectMediaTypeAsync(Touch("Screenshot_20230815-183012.png"), exif: null);
        Assert.Contains(AssetTagType.Screenshot, tags);
    }

    [Fact]
    public async Task ScreenRecording_IsNotAScreenshot()
    {
        var tags = await DetectAsync(Touch("Screenshot_20230815-183012.mp4"), Exif(1080, 1920));
        Assert.DoesNotContain(AssetTagType.Screenshot, tags);
    }
}
