using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace Photonne.Server.Api.Migrations
{
    /// <inheritdoc />
    public partial class RecordShareLinkUploads : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<Guid>(
                name: "UploadedViaShareLinkId",
                table: "Assets",
                type: "uuid",
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_Assets_UploadedViaShareLinkId",
                table: "Assets",
                column: "UploadedViaShareLinkId");

            migrationBuilder.AddForeignKey(
                name: "FK_Assets_SharedLinks_UploadedViaShareLinkId",
                table: "Assets",
                column: "UploadedViaShareLinkId",
                principalTable: "SharedLinks",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Assets_SharedLinks_UploadedViaShareLinkId",
                table: "Assets");

            migrationBuilder.DropIndex(
                name: "IX_Assets_UploadedViaShareLinkId",
                table: "Assets");

            migrationBuilder.DropColumn(
                name: "UploadedViaShareLinkId",
                table: "Assets");
        }
    }
}
