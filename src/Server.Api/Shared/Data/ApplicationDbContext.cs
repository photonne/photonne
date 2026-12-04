using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Storage.ValueConversion;
using Photonne.Server.Api.Shared.Models;

namespace Photonne.Server.Api.Shared.Data;

public class ApplicationDbContext : DbContext
{
    // Reusable converters for UTC <-> timestamp without time zone
    private static readonly ValueConverter<DateTime, DateTime> UtcConverter = new(
        v => v.Kind == DateTimeKind.Utc ? DateTime.SpecifyKind(v, DateTimeKind.Unspecified) : v,
        v => DateTime.SpecifyKind(v, DateTimeKind.Utc));

    private static readonly ValueConverter<DateTime?, DateTime?> NullableUtcConverter = new(
        v => v.HasValue && v.Value.Kind == DateTimeKind.Utc
            ? DateTime.SpecifyKind(v.Value, DateTimeKind.Unspecified)
            : v,
        v => v.HasValue ? DateTime.SpecifyKind(v.Value, DateTimeKind.Utc) : null);

    public ApplicationDbContext(DbContextOptions<ApplicationDbContext> options) : base(options)
    {
    }
    
    public DbSet<Asset> Assets { get; set; }
    public DbSet<AssetExif> AssetExifs { get; set; }
    public DbSet<AssetThumbnail> AssetThumbnails { get; set; }
    public DbSet<AssetPlayback> AssetPlaybacks { get; set; }
    public DbSet<AssetTag> AssetTags { get; set; }
    public DbSet<UserTag> UserTags { get; set; }
    public DbSet<AssetUserTag> AssetUserTags { get; set; }
    public DbSet<AssetEnrichmentTask> AssetEnrichmentTasks { get; set; }
    public DbSet<User> Users { get; set; }
    public DbSet<Folder> Folders { get; set; }
    public DbSet<FolderPermission> FolderPermissions { get; set; }
    public DbSet<Setting> Settings { get; set; }
    public DbSet<Album> Albums { get; set; }
    public DbSet<AlbumAsset> AlbumAssets { get; set; }
    public DbSet<AlbumAssetRemoval> AlbumAssetRemovals { get; set; }
    public DbSet<AlbumPermission> AlbumPermissions { get; set; }
    public DbSet<AlbumPin> AlbumPins { get; set; }
    public DbSet<FolderPin> FolderPins { get; set; }
    public DbSet<RefreshToken> RefreshTokens { get; set; }
    public DbSet<SharedLink> SharedLinks { get; set; }
    public DbSet<Notification> Notifications { get; set; }
    public DbSet<ExternalLibrary> ExternalLibraries { get; set; }
    public DbSet<ExternalLibraryPermission> ExternalLibraryPermissions { get; set; }
    public DbSet<UnsupportedFile> UnsupportedFiles { get; set; }
    // ML output entities. Two naming rules at play:
    //  1) Asset* prefix when the entity is exclusively asset-scoped (only an
    //     AssetId FK, no user-curated state) — same convention as AssetExif,
    //     AssetThumbnail, AssetTag, AssetEnrichmentTask. The DbSet/table use the prefix;
    //     the nav property on Asset drops it (e.g. Asset.DetectedObjects).
    //  2) Participle prefix (Detected*, Classified*, Recognized*) on the entity
    //     to mark "pure model output, replaced on every re-run".
    // Faces are the exception to rule 1: they FK Person, accept user decisions
    // (IsManuallyAssigned, IsRejected, SuggestedPersonId), and persist across
    // re-recognitions, so they earn an unprefixed name as a first-class entity.
    public DbSet<Face> Faces { get; set; }
    public DbSet<Person> People { get; set; }
    /// <summary>Per-user opinion about a Face. Detection is shared across every
    /// user who can see the asset; identity (Person + manual/rejected/suggestion)
    /// is private to each user via this row. See <see cref="UserFaceAssignment"/>.</summary>
    public DbSet<UserFaceAssignment> UserFaceAssignments { get; set; }
    public DbSet<AssetDetectedObject> AssetDetectedObjects { get; set; }
    public DbSet<AssetClassifiedScene> AssetClassifiedScenes { get; set; }
    public DbSet<AssetRecognizedTextLine> AssetRecognizedTextLines { get; set; }
    public DbSet<AssetEmbedding> AssetEmbeddings { get; set; }
    /// <summary>Generated stories, precomputed nightly per user. Unprefixed (not
    /// AssetMemory) because a Memory spans many assets and carries user state
    /// (IsDismissed) — same reasoning that makes Face a first-class entity.</summary>
    public DbSet<Memory> Memories { get; set; }
    public DbSet<MemoryAsset> MemoryAssets { get; set; }
    /// <summary>GeoNames places, materialized on demand as photos are geocoded.</summary>
    public DbSet<Place> Places { get; set; }
    /// <summary>Detected time+place clusters away from home. Persisted rather than
    /// re-derived so their names and boundaries don't flicker night to night.</summary>
    public DbSet<Trip> Trips { get; set; }
    public DbSet<TripPlace> TripPlaces { get; set; }
    /// <summary>On-demand summary videos and the asset each one produced.</summary>
    public DbSet<VideoSummary> VideoSummaries { get; set; }
    /// <summary>Cached per-second measurements of videos, for picking their best moments.</summary>
    public DbSet<AssetVideoAnalysis> AssetVideoAnalyses { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.HasPostgresExtension("vector");

        // Búsquedas que ignoran los acentos: toda comparación de texto escrito
        // contra texto guardado pasa la columna por photonne_unaccent(), la
        // función que crea la migración AddUnaccentSearch envolviendo la extensión
        // unaccent de Postgres (y que se degrada a "devuelve el texto tal cual" si
        // la instalación no puede crear extensiones). El equivalente en memoria,
        // para el término escrito, es SearchText.Fold().
        modelBuilder
            .HasDbFunction(typeof(Services.SearchText)
                .GetMethod(nameof(Services.SearchText.Unaccent), new[] { typeof(string) })!)
            .HasName("photonne_unaccent");

        // Configure User entity
        modelBuilder.Entity<User>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Username).IsRequired().HasMaxLength(100);
            entity.Property(e => e.Email).IsRequired().HasMaxLength(255);
            entity.Property(e => e.PasswordHash).IsRequired().HasMaxLength(255);
            entity.HasIndex(e => e.OidcSubject).IsUnique().HasFilter("\"OidcSubject\" IS NOT NULL");
            entity.Property(e => e.FirstName).HasMaxLength(100);
            entity.Property(e => e.LastName).HasMaxLength(100);
            entity.Property(e => e.Role).HasMaxLength(50).HasDefaultValue("User");
            entity.Property(e => e.IsPrimaryAdmin).HasDefaultValue(false);
            entity.HasIndex(e => e.Username).IsUnique();
            entity.HasIndex(e => e.Email).IsUnique();
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.LastLoginAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        // Configure Folder entity
        modelBuilder.Entity<Folder>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Path).IsRequired().HasMaxLength(1000);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(500);
            entity.HasIndex(e => e.Path).IsUnique();
            entity.HasIndex(e => e.ParentFolderId);

            entity.HasOne(e => e.ParentFolder)
                .WithMany(e => e.SubFolders)
                .HasForeignKey(e => e.ParentFolderId)
                .OnDelete(DeleteBehavior.Restrict);

            entity.HasOne(e => e.CoverAsset)
                .WithMany()
                .HasForeignKey(e => e.CoverAssetId)
                .OnDelete(DeleteBehavior.SetNull);
            entity.HasIndex(e => e.CoverAssetId);

            entity.HasOne(e => e.ExternalLibrary)
                .WithMany()
                .HasForeignKey(e => e.ExternalLibraryId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.ExternalLibraryId);
            
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure FolderPermission entity
        modelBuilder.Entity<FolderPermission>(entity =>
        {
            entity.HasKey(e => e.Id);

            entity.HasOne(e => e.User)
                .WithMany(e => e.FolderPermissions)
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Folder)
                .WithMany(e => e.Permissions)
                .HasForeignKey(e => e.FolderId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.GrantedByUser)
                .WithMany()
                .HasForeignKey(e => e.GrantedByUserId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => new { e.UserId, e.FolderId }).IsUnique();
            entity.Property(e => e.GrantedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });
        
        // Configure Asset entity
        modelBuilder.Entity<Asset>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.HasOne(e => e.UploadedViaShareLink)
                .WithMany()
                .HasForeignKey(e => e.UploadedViaShareLinkId)
                .OnDelete(DeleteBehavior.SetNull);
            entity.HasIndex(e => e.UploadedViaShareLinkId);
            entity.Property(e => e.FileName).IsRequired().HasMaxLength(500);
            entity.Property(e => e.FullPath).IsRequired().HasMaxLength(1000);
            entity.Property(e => e.Checksum).IsRequired().HasMaxLength(64);
            entity.Property(e => e.Extension).IsRequired().HasMaxLength(10);
            entity.Property(e => e.Caption).HasMaxLength(2000);
            entity.Property(e => e.AiDescription).HasMaxLength(2000);
            entity.HasIndex(e => e.FullPath).IsUnique();
            entity.HasIndex(e => e.Checksum);
            entity.HasIndex(e => e.FileName);
            entity.HasIndex(e => e.FolderId);
            entity.HasIndex(e => e.OwnerId);

            entity.HasOne(e => e.Owner)
                .WithMany(u => u.Assets)
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.Folder)
                .WithMany(f => f.Assets)
                .HasForeignKey(e => e.FolderId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.ExternalLibrary)
                .WithMany(l => l.Assets)
                .HasForeignKey(e => e.ExternalLibraryId)
                .OnDelete(DeleteBehavior.SetNull);

            // Deleter of a shared-folder asset. SetNull so removing the user
            // never orphans a trash record.
            entity.HasOne(e => e.DeletedBy)
                .WithMany()
                .HasForeignKey(e => e.DeletedByUserId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.ExternalLibraryId);
            entity.HasIndex(e => e.IsFileMissing);
            // Every trash query filters on DeletedAt; index it.
            entity.HasIndex(e => e.DeletedAt);

            entity.Property(e => e.FileCreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.FileModifiedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.ScannedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.CapturedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure UnsupportedFile entity — parallel catalogue of non-media
        // files found on disk. FKs use WithMany() (no inverse nav) so Folder /
        // ExternalLibrary / User don't need an UnsupportedFiles collection.
        modelBuilder.Entity<UnsupportedFile>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.FileName).IsRequired().HasMaxLength(500);
            entity.Property(e => e.FullPath).IsRequired().HasMaxLength(1000);
            entity.Property(e => e.Extension).HasMaxLength(40);
            entity.HasIndex(e => e.FullPath).IsUnique();
            entity.HasIndex(e => e.FolderId);
            entity.HasIndex(e => e.OwnerId);
            entity.HasIndex(e => e.ExternalLibraryId);

            entity.HasOne(e => e.Owner)
                .WithMany()
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.Folder)
                .WithMany()
                .HasForeignKey(e => e.FolderId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.ExternalLibrary)
                .WithMany()
                .HasForeignKey(e => e.ExternalLibraryId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.Property(e => e.FileCreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.FileModifiedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.DiscoveredAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AssetExif entity
        modelBuilder.Entity<AssetExif>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.CameraMake).HasMaxLength(200);
            entity.Property(e => e.CameraModel).HasMaxLength(200);
            entity.Property(e => e.Description).HasMaxLength(500);
            entity.Property(e => e.Keywords).HasMaxLength(1000);

            entity.HasOne(e => e.Asset)
                .WithOne(a => a.Exif)
                .HasForeignKey<AssetExif>(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId).IsUnique();

            // SetNull so re-importing a newer GeoNames release can retire a place
            // without deleting the EXIF row that pointed at it.
            entity.HasOne(e => e.Place)
                .WithMany()
                .HasForeignKey(e => e.PlaceId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.PlaceId);
            // The backfill's resume query: "geolocated but never geocoded".
            entity.HasIndex(e => e.GeocodedAt);

            entity.Property(e => e.DateTimeOriginal).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
            entity.Property(e => e.ExtractedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.GeocodedAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        // Configure Place entity (GeoNames populated place, created on demand).
        modelBuilder.Entity<Place>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(200);
            entity.Property(e => e.CountryCode).IsRequired().HasMaxLength(2);

            // The natural key. Unique so a concurrent geocode can't insert the
            // same city twice — the workers run in parallel over one library.
            entity.HasIndex(e => e.GeonameId).IsUnique();
        });

        // Configure Trip entity (detected time+place cluster away from home).
        modelBuilder.Entity<Trip>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Title).IsRequired().HasMaxLength(200);
            entity.Property(e => e.DedupeKey).IsRequired().HasMaxLength(200);

            entity.HasOne(e => e.Owner)
                .WithMany()
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Cascade);

            // The upsert contract, same shape as Memory's.
            entity.HasIndex(e => new { e.OwnerId, e.DedupeKey }).IsUnique();

            entity.Property(e => e.WindowStart).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.WindowEnd).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.DetectedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure TripPlace entity (per-place asset counts; rebuilt each run).
        modelBuilder.Entity<TripPlace>(entity =>
        {
            entity.HasKey(e => new { e.TripId, e.PlaceId });

            entity.HasOne(e => e.Trip)
                .WithMany(t => t.Places)
                .HasForeignKey(e => e.TripId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Place)
                .WithMany()
                .HasForeignKey(e => e.PlaceId)
                .OnDelete(DeleteBehavior.Cascade);
        });

        // Configure AssetThumbnail entity
        modelBuilder.Entity<AssetThumbnail>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.FilePath).IsRequired().HasMaxLength(1000);
            entity.Property(e => e.Format).IsRequired().HasMaxLength(20);

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.Thumbnails)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => new { e.AssetId, e.Size }).IsUnique();
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        modelBuilder.Entity<AssetPlayback>(entity =>
        {
            entity.HasKey(e => e.AssetId);
            entity.HasOne(e => e.Asset)
                .WithOne()
                .HasForeignKey<AssetPlayback>(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);
            entity.Property(e => e.UpdatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AssetTag entity
        modelBuilder.Entity<AssetTag>(entity =>
        {
            entity.HasKey(e => e.Id);

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.Tags)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => new { e.AssetId, e.TagType }).IsUnique();
            entity.Property(e => e.DetectedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure UserTag entity
        modelBuilder.Entity<UserTag>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(80);
            entity.Property(e => e.NormalizedName).IsRequired().HasMaxLength(80);

            entity.HasOne(e => e.Owner)
                .WithMany(u => u.Tags)
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.OwnerId);
            entity.HasIndex(e => new { e.OwnerId, e.NormalizedName }).IsUnique();
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AssetUserTag entity
        modelBuilder.Entity<AssetUserTag>(entity =>
        {
            entity.HasKey(e => new { e.AssetId, e.UserTagId });

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.UserTags)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.UserTag)
                .WithMany(t => t.AssetLinks)
                .HasForeignKey(e => e.UserTagId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => e.UserTagId);
        });

        // Configure AssetEnrichmentTask entity
        modelBuilder.Entity<AssetEnrichmentTask>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.ErrorMessage).HasMaxLength(2000);

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.EnrichmentTasks)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            // Used by the dedup-when-enqueuing query and the per-asset status view.
            entity.HasIndex(e => new { e.AssetId, e.TaskType, e.Status });
            // Used by the worker's "due now" scan: find Pending tasks past their NextRetryAt.
            entity.HasIndex(e => new { e.Status, e.NextRetryAt });
            // Used by the admin hub's per-type queue counters, polled every few
            // seconds while a backfill runs: "in queue", "processing right now",
            // "last completed at" and "completed in the last minute" all filter
            // on (TaskType, Status), and the last two read CompletedAt off the
            // same index entry instead of walking one row per attempt.
            entity.HasIndex(e => new { e.TaskType, e.Status, e.CompletedAt });

            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.StartedAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
            entity.Property(e => e.CompletedAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
            entity.Property(e => e.NextRetryAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        // Configure Setting entity
        modelBuilder.Entity<Setting>(entity =>
        {
            entity.HasKey(e => new { e.OwnerId, e.Key });
            entity.Property(e => e.Key).HasMaxLength(100);
            entity.Property(e => e.Value);  // text, no length limit
            entity.Property(e => e.UpdatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure Album entity
        modelBuilder.Entity<Album>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(200);
            entity.Property(e => e.Description).HasMaxLength(1000);

            entity.HasOne(e => e.CoverAsset)
                .WithMany()
                .HasForeignKey(e => e.CoverAssetId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.Owner)
                .WithMany(u => u.OwnedAlbums)
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Restrict);

            entity.HasIndex(e => e.CoverAssetId);
            entity.HasIndex(e => e.OwnerId);
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.UpdatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);

            // Smart albums (docs/development/features/smart-albums/). Rule tree stored as jsonb so we
            // can later index/query into it; enums persist as int.
            entity.Property(e => e.Kind).HasConversion<int>();
            entity.Property(e => e.ResolveMode).HasConversion<int>();
            entity.Property(e => e.SmartRule).HasColumnType("jsonb");
            entity.Property(e => e.LastMaterializedAt)
                .HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AlbumAsset entity — composite PK (AlbumId, AssetId)
        modelBuilder.Entity<AlbumAsset>(entity =>
        {
            entity.HasKey(e => new { e.AlbumId, e.AssetId });

            entity.HasOne(e => e.Album)
                .WithMany(a => a.AlbumAssets)
                .HasForeignKey(e => e.AlbumId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Asset)
                .WithMany()
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AlbumId);
            entity.HasIndex(e => e.AssetId);
            entity.Property(e => e.AddedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AlbumAssetRemoval entity — composite PK (AlbumId, AssetId)
        modelBuilder.Entity<AlbumAssetRemoval>(entity =>
        {
            entity.HasKey(e => new { e.AlbumId, e.AssetId });

            entity.HasOne(e => e.Album)
                .WithMany()
                .HasForeignKey(e => e.AlbumId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Asset)
                .WithMany()
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.RemovedByUser)
                .WithMany()
                .HasForeignKey(e => e.RemovedByUserId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => e.RemovedAt);
            entity.Property(e => e.AddedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.RemovedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AlbumPermission entity
        modelBuilder.Entity<AlbumPermission>(entity =>
        {
            entity.HasKey(e => e.Id);

            entity.HasOne(e => e.Album)
                .WithMany(a => a.Permissions)
                .HasForeignKey(e => e.AlbumId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.User)
                .WithMany(u => u.AlbumPermissions)
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.GrantedByUser)
                .WithMany()
                .HasForeignKey(e => e.GrantedByUserId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.AlbumId);
            entity.HasIndex(e => e.UserId);
            entity.HasIndex(e => new { e.AlbumId, e.UserId }).IsUnique();
            entity.Property(e => e.GrantedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AlbumPin entity — per-user pin, composite PK (UserId, AlbumId)
        modelBuilder.Entity<AlbumPin>(entity =>
        {
            entity.HasKey(e => new { e.UserId, e.AlbumId });

            entity.HasOne(e => e.User)
                .WithMany()
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Album)
                .WithMany()
                .HasForeignKey(e => e.AlbumId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AlbumId);
            entity.Property(e => e.PinnedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure FolderPin entity — per-user pin, composite PK (UserId, FolderId)
        modelBuilder.Entity<FolderPin>(entity =>
        {
            entity.HasKey(e => new { e.UserId, e.FolderId });

            entity.HasOne(e => e.User)
                .WithMany()
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Folder)
                .WithMany()
                .HasForeignKey(e => e.FolderId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.FolderId);
            entity.Property(e => e.PinnedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure SharedLink entity
        modelBuilder.Entity<SharedLink>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Token).IsRequired().HasMaxLength(64);
            entity.HasIndex(e => e.Token).IsUnique();

            entity.HasOne(e => e.Asset)
                .WithMany()
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Album)
                .WithMany()
                .HasForeignKey(e => e.AlbumId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.CreatedBy)
                .WithMany()
                .HasForeignKey(e => e.CreatedById)
                .OnDelete(DeleteBehavior.Cascade);

            entity.Property(e => e.PasswordHash).HasMaxLength(200);
            entity.Property(e => e.AllowDownload).HasDefaultValue(true);
            entity.Property(e => e.ViewCount).HasDefaultValue(0);
            entity.Property(e => e.AllowUpload).HasDefaultValue(false);
            entity.Property(e => e.UploadCount).HasDefaultValue(0);
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.ExpiresAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        // Configure Notification entity
        modelBuilder.Entity<Notification>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Title).IsRequired().HasMaxLength(200);
            entity.Property(e => e.Message).IsRequired().HasMaxLength(1000);
            entity.Property(e => e.ActionUrl).HasMaxLength(500);
            entity.Property(e => e.IsRead).HasDefaultValue(false);

            entity.HasOne(e => e.User)
                .WithMany()
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.UserId);
            entity.HasIndex(e => new { e.UserId, e.IsRead });
            entity.Property(e => e.GroupKey).HasMaxLength(100);
            entity.Property(e => e.GroupCount).HasDefaultValue(1);
            entity.HasIndex(e => new { e.UserId, e.GroupKey });
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure ExternalLibrary entity
        modelBuilder.Entity<ExternalLibrary>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(200);
            entity.Property(e => e.Path).IsRequired().HasMaxLength(1000);
            entity.Property(e => e.CronSchedule).HasMaxLength(100);

            entity.HasOne(e => e.Owner)
                .WithMany(u => u.ExternalLibraries)
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.OwnerId);
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.LastScannedAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        // Configure ExternalLibraryPermission entity
        modelBuilder.Entity<ExternalLibraryPermission>(entity =>
        {
            entity.HasKey(e => e.Id);

            entity.HasOne(e => e.ExternalLibrary)
                .WithMany(l => l.Permissions)
                .HasForeignKey(e => e.ExternalLibraryId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.User)
                .WithMany(u => u.ExternalLibraryPermissions)
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.GrantedByUser)
                .WithMany()
                .HasForeignKey(e => e.GrantedByUserId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => new { e.ExternalLibraryId, e.UserId }).IsUnique();
            entity.Property(e => e.GrantedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure Person entity (face cluster)
        modelBuilder.Entity<Person>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).HasMaxLength(200);
            entity.Property(e => e.RelationshipCategory).HasMaxLength(PersonRelationship.MaxCategoryLength);
            entity.Property(e => e.RelationshipLabel).HasMaxLength(PersonRelationship.MaxLabelLength);

            entity.HasOne(e => e.Owner)
                .WithMany()
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.CoverFace)
                .WithMany()
                .HasForeignKey(e => e.CoverFaceId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.BranchFrom)
                .WithMany()
                .HasForeignKey(e => e.BranchFromPersonId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.OwnerId);
            entity.HasIndex(e => new { e.OwnerId, e.IsHidden });
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.UpdatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure Face entity (detected face with embedding).
        //
        // The legacy identity fields (PersonId, IsManuallyAssigned, IsRejected,
        // SuggestedPersonId, SuggestedDistance) live in the schema for safety
        // during the rollout but are no longer read or written by code — see
        // UserFaceAssignment for the canonical per-user identity store. The
        // existing FKs / indexes on those columns remain configured here so EF
        // matches the on-disk schema; a future migration will drop them once
        // the rollout is complete.
        modelBuilder.Entity<Face>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Embedding).HasColumnType("vector(512)");

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.Faces)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Person)
                .WithMany(p => p.Faces)
                .HasForeignKey(e => e.PersonId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.SuggestedPerson)
                .WithMany()
                .HasForeignKey(e => e.SuggestedPersonId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => e.PersonId);
            entity.HasIndex(e => new { e.PersonId, e.IsRejected });
            entity.HasIndex(e => e.SuggestedPersonId);
            // Every nearest-neighbour lookup in FaceClusteringService orders
            // by cosine distance to one embedding. Without this index each of
            // them is a sequential scan of the whole table — four seconds on
            // 160k faces, run once per orphan face per clustering pass.
            entity.HasIndex(e => e.Embedding)
                .HasMethod("hnsw")
                .HasOperators("vector_cosine_ops");
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure UserFaceAssignment entity (per-user identity for a Face).
        //
        // One row per (FaceId, UserId) — enforced by the unique index. A user
        // sees a Face when the underlying asset is visible to them (own asset,
        // shared album/folder/external library); their assignment to a Person
        // they own lives here. Cascade on FaceId/UserId so detections cleaned
        // up server-side don't leak phantom assignments. Person FKs use
        // SetNull so deleting a Person clears confirmed/suggested assignments
        // automatically.
        modelBuilder.Entity<UserFaceAssignment>(entity =>
        {
            entity.HasKey(e => e.Id);

            entity.HasOne(e => e.Face)
                .WithMany()
                .HasForeignKey(e => e.FaceId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.User)
                .WithMany()
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Person)
                .WithMany()
                .HasForeignKey(e => e.PersonId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.SuggestedPerson)
                .WithMany()
                .HasForeignKey(e => e.SuggestedPersonId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => new { e.FaceId, e.UserId }).IsUnique();
            entity.HasIndex(e => new { e.UserId, e.PersonId });
            entity.HasIndex(e => new { e.UserId, e.PersonId, e.IsRejected });
            entity.HasIndex(e => new { e.UserId, e.SuggestedPersonId });
            entity.Property(e => e.UpdatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        modelBuilder.Entity<Asset>(entity =>
        {
            entity.Property(e => e.FaceRecognitionCompletedAt)
                .HasColumnType("timestamp without time zone")
                .HasConversion(NullableUtcConverter);
            entity.Property(e => e.ObjectDetectionCompletedAt)
                .HasColumnType("timestamp without time zone")
                .HasConversion(NullableUtcConverter);
            entity.Property(e => e.SceneClassificationCompletedAt)
                .HasColumnType("timestamp without time zone")
                .HasConversion(NullableUtcConverter);
            entity.Property(e => e.TextRecognitionCompletedAt)
                .HasColumnType("timestamp without time zone")
                .HasConversion(NullableUtcConverter);
            entity.Property(e => e.ImageEmbeddingCompletedAt)
                .HasColumnType("timestamp without time zone")
                .HasConversion(NullableUtcConverter);
        });

        // Configure AssetDetectedObject entity (detected object with bbox + class).
        // Stored in the "AssetDetectedObjects" table — pure ML output, no user state.
        modelBuilder.Entity<AssetDetectedObject>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Label).IsRequired().HasMaxLength(100);

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.DetectedObjects)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => e.Label);
            entity.HasIndex(e => new { e.AssetId, e.Label });
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AssetClassifiedScene entity (top-K scene labels per asset).
        // Top-K means the same asset has multiple rows (rank 1..N) so the index
        // shape mirrors AssetDetectedObjects — by AssetId for "give me everything
        // for this photo" and by Label for "give me every photo of a beach".
        modelBuilder.Entity<AssetClassifiedScene>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Label).IsRequired().HasMaxLength(100);

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.ClassifiedScenes)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => e.Label);
            entity.HasIndex(e => new { e.AssetId, e.Label });
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AssetEmbedding entity. One row per Asset; AssetId is both PK and FK.
        modelBuilder.Entity<AssetEmbedding>(entity =>
        {
            entity.HasKey(e => e.AssetId);
            entity.Property(e => e.Embedding).HasColumnType("vector(512)");
            entity.Property(e => e.ModelVersion).IsRequired().HasMaxLength(64);
            // Semantic search orders by cosine distance to the query vector;
            // same sequential-scan problem as Faces without this.
            entity.HasIndex(e => e.Embedding)
                .HasMethod("hnsw")
                .HasOperators("vector_cosine_ops");

            entity.HasOne(e => e.Asset)
                .WithOne(a => a.Embedding)
                .HasForeignKey<AssetEmbedding>(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure AssetRecognizedTextLine entity (one row per OCR'd line). The full-text
        // GIN index over to_tsvector('simple', "Text") is created in the
        // migration directly — EF Core can't model GIN expression indexes.
        modelBuilder.Entity<AssetRecognizedTextLine>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Text).IsRequired().HasColumnType("text");

            entity.HasOne(e => e.Asset)
                .WithMany(a => a.RecognizedTextLines)
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
            entity.HasIndex(e => new { e.AssetId, e.LineIndex });
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure RefreshToken entity
        modelBuilder.Entity<RefreshToken>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.TokenHash).IsRequired().HasMaxLength(256);
            entity.Property(e => e.DeviceId).IsRequired().HasMaxLength(200);

            entity.HasOne(e => e.User)
                .WithMany(u => u.RefreshTokens)
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.UserId);
            entity.HasIndex(e => new { e.UserId, e.DeviceId });
            entity.HasIndex(e => e.TokenHash).IsUnique();
            entity.Property(e => e.CreatedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.ExpiresAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.RevokedAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        // Configure Memory entity (generated story, one row per user).
        modelBuilder.Entity<Memory>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Title).IsRequired().HasMaxLength(200);
            entity.Property(e => e.Subtitle).HasMaxLength(200);
            entity.Property(e => e.DedupeKey).IsRequired().HasMaxLength(200);
            // Not indexed on purpose: the client groups the feed by this in
            // memory, so nothing queries it. An index here would only add write
            // amplification to a table the nightly run rewrites whole.
            entity.Property(e => e.ThemeKey).IsRequired().HasMaxLength(50);
            entity.Property(e => e.GroupTitle).IsRequired().HasMaxLength(200);
            entity.Property(e => e.CardLabel).HasMaxLength(100);

            entity.HasOne(e => e.Owner)
                .WithMany()
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Cascade);

            // SetNull, not Cascade: deleting the cover photo must not take the
            // whole memory with it — the generator picks a new cover next run.
            entity.HasOne(e => e.CoverAsset)
                .WithMany()
                .HasForeignKey(e => e.CoverAssetId)
                .OnDelete(DeleteBehavior.SetNull);

            // The upsert contract: one memory per (owner, natural key).
            entity.HasIndex(e => new { e.OwnerId, e.DedupeKey }).IsUnique();
            // The feed query, in its exact shape.
            entity.HasIndex(e => new { e.OwnerId, e.IsDismissed, e.Score })
                .IsDescending(false, false, true);

            entity.Property(e => e.WindowStart).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.WindowEnd).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.FirstGeneratedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.LastGeneratedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
        });

        // Configure MemoryAsset entity (ordered membership; replaced on every run).
        modelBuilder.Entity<MemoryAsset>(entity =>
        {
            entity.HasKey(e => new { e.MemoryId, e.AssetId });

            entity.HasOne(e => e.Memory)
                .WithMany(m => m.Assets)
                .HasForeignKey(e => e.MemoryId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Asset)
                .WithMany()
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.AssetId);
        });

        modelBuilder.Entity<VideoSummary>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.SourceKey).IsRequired().HasMaxLength(100);
            entity.Property(e => e.Title).IsRequired().HasMaxLength(200);
            entity.Property(e => e.Error).HasMaxLength(500);
            entity.Property(e => e.DurationSeconds).HasDefaultValue(VideoSummary.DefaultDurationSeconds);
            entity.Property(e => e.MusicName).HasMaxLength(200);
            entity.Property(e => e.Plan).HasColumnType("jsonb");

            entity.HasOne(e => e.Owner)
                .WithMany()
                .HasForeignKey(e => e.OwnerId)
                .OnDelete(DeleteBehavior.Cascade);

            // SetNull: purging the rendered video from the trash leaves the
            // request behind, so asking again re-renders instead of failing.
            entity.HasOne(e => e.Asset)
                .WithMany()
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.SetNull);

            // The request upserts on this: one summary per (owner, source).
            entity.HasIndex(e => new { e.OwnerId, e.SourceKey }).IsUnique();
            // "Is this asset a generated summary?" — asked by every source query.
            entity.HasIndex(e => e.AssetId);

            entity.Property(e => e.RequestedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);
            entity.Property(e => e.CompletedAt).HasColumnType("timestamp without time zone").HasConversion(NullableUtcConverter);
        });

        modelBuilder.Entity<AssetVideoAnalysis>(entity =>
        {
            entity.HasKey(e => e.AssetId);
            entity.Property(e => e.Checksum).IsRequired().HasMaxLength(128);
            entity.Property(e => e.Profile).IsRequired().HasColumnType("jsonb");
            entity.Property(e => e.MlProfile).HasColumnType("jsonb");
            entity.Property(e => e.AnalyzedAt).HasColumnType("timestamp without time zone").HasConversion(UtcConverter);

            // Model output about the file: goes with the asset.
            entity.HasOne(e => e.Asset)
                .WithMany()
                .HasForeignKey(e => e.AssetId)
                .OnDelete(DeleteBehavior.Cascade);
        });
    }
}
