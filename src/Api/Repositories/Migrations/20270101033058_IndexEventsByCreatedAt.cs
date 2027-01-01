using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace KeepItBlocked.Api.Repositories.Migrations
{
    /// <inheritdoc />
    public partial class IndexEventsByCreatedAt : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "IX_DeviceEvents_OccurredAt",
                table: "DeviceEvents");

            migrationBuilder.CreateIndex(
                name: "IX_DeviceEvents_CreatedAt",
                table: "DeviceEvents",
                column: "CreatedAt");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "IX_DeviceEvents_CreatedAt",
                table: "DeviceEvents");

            migrationBuilder.CreateIndex(
                name: "IX_DeviceEvents_OccurredAt",
                table: "DeviceEvents",
                column: "OccurredAt");
        }
    }
}
