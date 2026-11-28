using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace Photonne.Server.Api.Migrations
{
    /// <inheritdoc />
    public partial class RequeueMediaRecognitionTags : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            // Burst used to be any name ending in "_" and three or more digits,
            // which is every Android camera name (IMG_20230815_183012.jpg), and
            // Screenshot any file at a screen resolution, which is every 1080p
            // or 4K video. Recognition is recomputed from disk, so the assets
            // carrying either tag go back to the queue, together with the ones
            // named like a screenshot (detected by name from now on). The worker
            // picks Pending rows up on startup. Same exclusions as the admin
            // backfill: deleted or missing files, and assets with a
            // MediaRecognition job already waiting or suppressed by an admin.
            // TagType 1 = Burst, 3 = Screenshot; TaskType 2 = MediaRecognition;
            // Status 0 = Pending, 1 = Processing, 4 = Suppressed.
            migrationBuilder.Sql("""
                INSERT INTO "AssetEnrichmentTasks"
                    ("Id", "AssetId", "TaskType", "Status", "AttemptCount", "FailureKind", "CreatedAt")
                SELECT gen_random_uuid(), a."Id", 2, 0, 0, 0, now() AT TIME ZONE 'utc'
                FROM "Assets" AS a
                WHERE a."DeletedAt" IS NULL
                  AND NOT a."IsFileMissing"
                  AND (
                      EXISTS (
                          SELECT 1 FROM "AssetTags" AS t
                          WHERE t."AssetId" = a."Id" AND t."TagType" IN (1, 3))
                      OR (a."Type" = 0 AND a."FileName" ~* 'screen[ _-]?shot|captura[ _-]de[ _-]pantalla|bildschirmfoto|schermata|capture[ _-]d.[eé]cran')
                  )
                  AND NOT EXISTS (
                      SELECT 1 FROM "AssetEnrichmentTasks" AS j
                      WHERE j."AssetId" = a."Id" AND j."TaskType" = 2 AND j."Status" IN (0, 1, 4));
                """);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            // Nothing to undo: the queued jobs only recompute tags.
        }
    }
}
