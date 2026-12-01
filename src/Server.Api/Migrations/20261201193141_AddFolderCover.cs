using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace Photonne.Server.Api.Migrations
{
    /// <inheritdoc />
    public partial class AddFolderCover : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<Guid>(
                name: "CoverAssetId",
                table: "Folders",
                type: "uuid",
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_Folders_CoverAssetId",
                table: "Folders",
                column: "CoverAssetId");

            migrationBuilder.AddForeignKey(
                name: "FK_Folders_Assets_CoverAssetId",
                table: "Folders",
                column: "CoverAssetId",
                principalTable: "Assets",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Folders_Assets_CoverAssetId",
                table: "Folders");

            migrationBuilder.DropIndex(
                name: "IX_Folders_CoverAssetId",
                table: "Folders");

            migrationBuilder.DropColumn(
                name: "CoverAssetId",
                table: "Folders");
        }
    }
}
