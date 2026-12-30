using Microsoft.EntityFrameworkCore;
using Photonne.Server.Api.Features.DatabaseBackup;
using Photonne.Server.Api.Features.Timeline;
using Photonne.Server.Api.Shared.Authorization;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Interfaces;
using Photonne.Server.Api.Shared.Services;
using Photonne.Server.Api.Shared.Services.FaceRecognition;
using Photonne.Server.Api.Shared.Services.Ml;
using Photonne.Server.Api.Shared.Services.ObjectDetection;
using Photonne.Server.Api.Shared.Services.Embeddings;
using Photonne.Server.Api.Shared.Services.SceneClassification;
using Photonne.Server.Api.Shared.Services.SmartAlbums;
using Photonne.Server.Api.Shared.Services.TextRecognition;
using Xabe.FFmpeg;
using Xabe.FFmpeg.Downloader;

namespace Photonne.Server.Api;

public static class DependencyInjection
{
    /// <summary>Where the Dockerfile's geodata stage bakes the GeoNames extract.
    /// Overridable via Geo:CitiesPath so an operator can mount a newer release
    /// (or a trimmed one) without rebuilding the image.</summary>
    private const string DefaultCitiesPath = "/opt/geo/cities.tsv.gz";

    public static void AddApplicationServices(this WebApplicationBuilder builder)
    {
        builder.Services.AddMemoryCache();
        // Singleton: caches the per-user allowed-folder-ids HashSet across
        // requests so the timeline / recent endpoints don't reload every
        // Folder + FolderPermission + ExternalLibraryPermission row every page.
        builder.Services.AddSingleton<AllowedFolderCache>();
        builder.Services.AddScoped<DatabaseBackupService>();
        builder.Services.AddScoped<DirectoryScanner>();
        builder.Services.AddScoped<FileHashService>();
        builder.Services.AddScoped<ExifExtractorService>();
        builder.Services.AddScoped<ExifWriterService>();
        builder.Services.AddScoped<CaptureDateInferenceService>();
        builder.Services.AddScoped<ThumbnailGeneratorService>();
        builder.Services.AddScoped<MediaRecognitionService>();
        builder.Services.AddSingleton<MotionFrameService>();
        builder.Services.AddScoped<Photonne.Server.Api.Features.Maintenance.MaintenanceService>();
        builder.Services.AddScoped<SettingsService>();
        builder.Services.AddScoped<UserStorageService>();
        builder.Services.AddSingleton<EnrichmentQueue>();
        builder.Services.AddScoped<IEnrichmentService, EnrichmentService>();
        // Answers "would this enrichment actually run?" for the producers, so a
        // backfill against a model the admin switched off is refused instead of
        // queueing work that completes without doing anything.
        builder.Services.AddScoped<Shared.Services.Ml.MlEnablement>();
        builder.Services.AddHostedService<EnrichmentWorker>();
        builder.Services.AddScoped<ExternalLibraryScanService>();
        builder.Services.AddHostedService<ExternalLibrarySchedulerService>();
        builder.Services.AddHostedService<NightlySchedulerService>();
        
        // HttpClient para llamadas externas (GitHub API, etc.)
        builder.Services.AddHttpClient("github", client =>
        {
            client.DefaultRequestHeaders.UserAgent.ParseAdd("Photonne/1.0");
            client.DefaultRequestHeaders.Accept.ParseAdd("application/vnd.github+json");
            client.Timeout = TimeSpan.FromSeconds(10);
        });

        // ML microservice (Python). Transport-level settings (URL, timeout,
        // retries) are shared; per-capability tunables live in nested sections.
        builder.Services.Configure<MlOptions>(
            builder.Configuration.GetSection(MlOptions.SectionName));
        builder.Services.Configure<FaceRecognitionOptions>(
            builder.Configuration.GetSection(FaceRecognitionOptions.SectionName));
        builder.Services.Configure<ObjectDetectionOptions>(
            builder.Configuration.GetSection(ObjectDetectionOptions.SectionName));
        builder.Services.Configure<SceneClassificationOptions>(
            builder.Configuration.GetSection(SceneClassificationOptions.SectionName));
        builder.Services.Configure<TextRecognitionOptions>(
            builder.Configuration.GetSection(TextRecognitionOptions.SectionName));
        builder.Services.Configure<EmbeddingOptions>(
            builder.Configuration.GetSection(EmbeddingOptions.SectionName));

        builder.Services.AddHttpClient<IFaceRecognitionClient, FaceRecognitionClient>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddScoped<FaceClusteringService>();
        builder.Services.AddScoped<FaceRecognitionService>();
        builder.Services.AddScoped<AssetVisibilityService>();
        builder.Services.AddScoped<SmartAlbumResolver>();
        builder.Services.AddScoped<SmartAlbumMaterializer>();
        builder.Services.AddHostedService<SmartAlbumMaterializationWorker>();
        builder.Services.Configure<Shared.Services.Auth.OidcOptions>(builder.Configuration.GetSection("Oidc"));
        builder.Services.AddSingleton<Shared.Services.Auth.IOidcProvider, Shared.Services.Auth.OidcProvider>();
        builder.Services.AddSingleton<Shared.Services.Auth.OidcFlowStore>();
        builder.Services.AddOptions<Shared.Services.Auth.TonneosOptions>()
            .Bind(builder.Configuration.GetSection(Shared.Services.Auth.TonneosOptions.SectionName))
            .Validate(o => !o.Enabled || o.Key!.Trim().Length >= Shared.Services.Auth.TonneosOptions.MinKeyLength,
                $"Tonneos:Key needs at least {Shared.Services.Auth.TonneosOptions.MinKeyLength} characters")
            .ValidateOnStart();
        builder.Services.AddScoped<Shared.Services.Auth.TonneosAccounts>();
        builder.Services.AddScoped<ThumbHashBackfill>();
        builder.Services.AddHostedService<ThumbHashBackfillWorker>();
        builder.Services.AddScoped<Shared.Services.Video.VideoPlaybackService>();
        builder.Services.AddHostedService<Shared.Services.Video.VideoPlaybackWorker>();
        builder.Services.AddSingleton<FaceClusteringQueue>();
        builder.Services.AddHostedService<FaceClusteringBackgroundService>();

        // Memories. Generator registration order is the order they run; it has no
        // bearing on the feed, which sorts by score.
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.OnThisDayGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.ThisMonthGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.FavoritesOfYearGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.PersonThroughYearsGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.PeopleTogetherGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.CuratedSceneGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.PetsAndFoodGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.IMemoryGenerator,
                                   Features.Memories.Generation.TripMemoryGenerator>();
        builder.Services.AddScoped<Features.Memories.Generation.MemoryGenerationService>();
        builder.Services.AddHostedService<Features.Memories.Generation.MemoryDailyRefreshService>();
        builder.Services.AddScoped<Features.VideoSummaries.VideoSummarySources>();
        builder.Services.AddScoped<Features.VideoSummaries.VideoSummaryGenerator>();
        builder.Services.AddScoped<Features.VideoSummaries.Highlights.VideoProfileCache>();
        builder.Services.AddScoped<Features.VideoSummaries.Highlights.VideoMlAnalyzer>();
        builder.Services.AddSingleton<Features.VideoSummaries.Music.SummaryMusicStore>();
        builder.Services.AddHttpClient<Features.VideoSummaries.Highlights.IVideoMlService,
                                       Features.VideoSummaries.Highlights.VideoMlService>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddSingleton<Features.VideoSummaries.Rendering.SummaryRenderer>();
        builder.Services.AddSingleton<Features.VideoSummaries.VideoSummaryQueue>();
        builder.Services.AddSingleton<Features.VideoSummaries.YearSummaryAutomation>();
        builder.Services.AddHostedService<Features.VideoSummaries.VideoSummaryWorker>();

        // Reverse geocoding. The geocoder is a singleton because it owns the
        // ~200k-city index — one parse per process, lazily on first lookup. The
        // resolver is scoped: it writes Place rows through the request's DbContext.
        builder.Services.AddSingleton(sp => new Shared.Services.Geo.ReverseGeocoder(
            sp.GetRequiredService<IConfiguration>()["Geo:CitiesPath"] ?? DefaultCitiesPath));
        builder.Services.AddScoped<Shared.Services.Geo.PlaceResolver>();
        builder.Services.AddScoped<Shared.Services.Geo.GeocodeBackfillRunner>();
        builder.Services.AddScoped<Shared.Services.Geo.LocationInterpolationRunner>();
        builder.Services.AddScoped<Shared.Services.Geo.TripDetectionService>();

        builder.Services.AddHttpClient<IObjectDetectionClient, ObjectDetectionClient>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddScoped<ObjectDetectionService>();

        builder.Services.AddHttpClient<ISceneClassificationClient, SceneClassificationClient>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddScoped<SceneClassificationService>();

        builder.Services.AddHttpClient<ITextRecognitionClient, TextRecognitionClient>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddScoped<TextRecognitionService>();

        builder.Services.AddHttpClient<IEmbeddingClient, EmbeddingClient>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddScoped<ImageEmbeddingService>();

        // Pushes the admin's per-task GPU/CPU choice to the ML service's
        // /v1/config endpoint (on settings save and once at startup).
        builder.Services.AddHttpClient<IMlConfigClient, MlConfigClient>((sp, client) =>
        {
            var ml = sp.GetRequiredService<Microsoft.Extensions.Options.IOptions<MlOptions>>().Value;
            client.BaseAddress = new Uri(ml.ServiceUrl);
            client.Timeout = TimeSpan.FromSeconds(ml.TimeoutSeconds);
        });
        builder.Services.AddHostedService<MlProviderReconcileService>();

        // Registrar AuthService
        builder.Services.AddScoped<IAuthService, AuthService>();
        
        // Registrar UserInitializationService
        builder.Services.AddScoped<UserInitializationService>();
        builder.Services.AddScoped<AssetIndexingService>();
        builder.Services.AddScoped<UnsupportedFileIndexingService>();
        builder.Services.AddScoped<INotificationService, NotificationService>();
        builder.Services.AddSingleton<BackgroundTaskManager>();

        // Demo mode — registered unconditionally; the services are inert when
        // DemoMode:Enabled = false (see DemoSeederService.StartAsync).
        builder.Services.AddSingleton<DemoSeederService>();
        builder.Services.AddHostedService(sp => sp.GetRequiredService<DemoSeederService>());
        builder.Services.AddSingleton<DemoResetService>();
        builder.Services.AddHostedService(sp => sp.GetRequiredService<DemoResetService>());

        // Configure FFmpeg
        ConfigureFFmpeg(builder.Configuration);
    }

    private static void ConfigureFFmpeg(IConfiguration configuration)
    {
        // Configure FFmpeg path if provided in configuration
        var ffmpegPath = configuration["FfmpegPath"];
        if (!string.IsNullOrEmpty(ffmpegPath))
        {
            FFmpeg.SetExecutablesPath(ffmpegPath);
        }
        else if (OperatingSystem.IsWindows())
        {
            // Try common locations if not set on Windows
            var commonPaths = new[] { 
                @"C:\ffmpeg\bin", 
                @"C:\Program Files\ffmpeg\bin",
                Path.Combine(Directory.GetCurrentDirectory(), "ffmpeg")
            };
            
            bool found = false;
            foreach (var path in commonPaths)
            {
                if (Directory.Exists(path))
                {
                    FFmpeg.SetExecutablesPath(path);
                    Console.WriteLine($"[INFO] FFmpeg path set to: {path}");
                    found = true;
                    break;
                }
            }

            if (!found)
            {
                // If not found, we'll use a local 'ffmpeg' folder
                var localPath = Path.Combine(Directory.GetCurrentDirectory(), "ffmpeg");
                if (!Directory.Exists(localPath))
                {
                    Directory.CreateDirectory(localPath);
                }
                FFmpeg.SetExecutablesPath(localPath);
                Console.WriteLine($"[INFO] FFmpeg path set to local folder: {localPath}");
            }
        }
        // In Linux/Docker, if not set, Xabe.FFmpeg will look for 'ffmpeg' in the system PATH by default
    }

    /// <summary>Renames the old hidden folders in the thumbnails volume (<see cref="ThumbnailFolders"/>).</summary>
    public static async Task MoveLegacyThumbnailFoldersAsync(this WebApplication app)
    {
        using var scope = app.Services.CreateScope();
        var db = scope.ServiceProvider.GetRequiredService<ApplicationDbContext>();
        var logger = scope.ServiceProvider.GetRequiredService<ILoggerFactory>().CreateLogger(nameof(ThumbnailFolders));
        await ThumbnailFolders.MoveLegacyAsync(app.Configuration["ThumbnailsPath"] ?? ThumbnailGeneratorService.DefaultThumbnailsPath, db, logger);
    }

    public static async Task EnsureFFmpegAsync(this WebApplication app)
    {
        var ffmpegPath = FFmpeg.ExecutablesPath;

        // En Linux/Docker el path puede ser null; FFmpeg se resuelve desde el PATH del sistema
        if (string.IsNullOrEmpty(ffmpegPath))
        {
            Console.WriteLine("[INFO] FFmpeg executables path not set — relying on system PATH.");
            return;
        }

        var ffmpegExe = OperatingSystem.IsWindows() ? "ffmpeg.exe" : "ffmpeg";
        var ffprobeExe = OperatingSystem.IsWindows() ? "ffprobe.exe" : "ffprobe";

        if (!File.Exists(Path.Combine(ffmpegPath, ffmpegExe)) || !File.Exists(Path.Combine(ffmpegPath, ffprobeExe)))
        {
            Console.WriteLine("[INFO] FFmpeg or FFprobe not found. Downloading...");
            try
            {
                await FFmpegDownloader.GetLatestVersion(FFmpegVersion.Official, ffmpegPath);
                Console.WriteLine("[INFO] FFmpeg downloaded successfully.");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[ERROR] Failed to download FFmpeg: {ex.Message}");
            }
        }
        else
        {
            Console.WriteLine("[INFO] FFmpeg and FFprobe found.");
        }
    }

    public static void AddPostgres(this WebApplicationBuilder builder)
    {
        // Configurar Entity Framework Core con PostgreSQL + pgvector
        var connectionString = builder.Configuration.GetConnectionString("Postgres")
            ?? throw new InvalidOperationException("Connection string 'Postgres' not found.");

        builder.Services.AddSingleton<Shared.Services.Realtime.UserEventBus>();
        builder.Services.AddSingleton<Shared.Services.Realtime.RealtimeChangesInterceptor>();
        builder.Services.AddDbContext<ApplicationDbContext>((services, options) =>
            options.UseNpgsql(connectionString, o => o.UseVector())
                .AddInterceptors(services.GetRequiredService<Shared.Services.Realtime.RealtimeChangesInterceptor>()));
    }

    public static void RegisterEndpoints(this IEndpointRouteBuilder app)
    {
        var endpointTypes = typeof(Program).Assembly
            .GetTypes()
            .Where(t => typeof(IEndpoint).IsAssignableFrom(t) && t is { IsInterface: false, IsAbstract: false });

        foreach (var type in endpointTypes)
        {
            // Los endpoints ya no tienen dependencias scoped en el constructor,
            // así que podemos crearlos directamente sin scope
            var endpoint = (IEndpoint)Activator.CreateInstance(type)!;
            endpoint.MapEndpoint(app);
        }
    }

    public static void ExecuteMigrations(this WebApplication app)
    {
        using (var scope = app.Services.CreateScope())
        {
            var dbContext = scope.ServiceProvider.GetRequiredService<ApplicationDbContext>();
            try
            {
                // Npgsql's default 30 s command timeout is sized for queries, not
                // for DDL over a full table: building the HNSW indexes of
                // AddVectorIndexes takes minutes on a real library, so the
                // migration was cancelled, rolled back and — with the catch
                // below — silently skipped on every startup. Only this scope's
                // context gets the long timeout.
                dbContext.Database.SetCommandTimeout(TimeSpan.FromHours(1));
                dbContext.Database.Migrate();
                Console.WriteLine("Database migrations applied successfully.");
            }
            catch (Exception ex)
            {
                // The whole chain: "Exception while reading from stream" alone
                // doesn't say it was a timeout, nor which migration it hit.
                Console.WriteLine($"[ERROR] Error applying migrations — the schema is BEHIND the code, refusing to start: {ex}");
                // Letting the app continue used to hide this for days: the
                // process ran, the health check passed, and every query that
                // needed the missing index was a full scan. A failed migration
                // now stops the process; under `restart: unless-stopped` the
                // container retries, and the migration reruns whole because
                // it rolled back.
                throw;
            }
        }
    }

    public static async Task InitializeAdminUserAsync(this WebApplication app)
    {
        using (var scope = app.Services.CreateScope())
        {
            try
            {
                var initializationService = scope.ServiceProvider.GetRequiredService<UserInitializationService>();
                await initializationService.InitializeAdminUserAsync();
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[ERROR] Error initializing admin user: {ex.Message}");
                // No lanzar excepción para permitir que la app continúe
            }
        }
    }
}