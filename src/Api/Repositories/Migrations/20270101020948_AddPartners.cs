using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace KeepItBlocked.Api.Repositories.Migrations
{
    /// <inheritdoc />
    public partial class AddPartners : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.CreateTable(
                name: "Partners",
                columns: table => new
                {
                    Id = table.Column<string>(type: "text", nullable: false),
                    DeviceId = table.Column<string>(type: "text", nullable: false),
                    Email = table.Column<string>(type: "character varying(254)", maxLength: 254, nullable: false),
                    UserId = table.Column<string>(type: "text", nullable: true),
                    LinkToken = table.Column<string>(type: "character varying(43)", maxLength: 43, nullable: false),
                    Status = table.Column<string>(type: "text", nullable: false),
                    InvitationSent = table.Column<bool>(type: "boolean", nullable: false),
                    CreatedAt = table.Column<DateTimeOffset>(type: "timestamp with time zone", nullable: false),
                    UpdatedAt = table.Column<DateTimeOffset>(type: "timestamp with time zone", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_Partners", x => x.Id);
                    table.ForeignKey(
                        name: "FK_Partners_AspNetUsers_UserId",
                        column: x => x.UserId,
                        principalTable: "AspNetUsers",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.SetNull);
                    table.ForeignKey(
                        name: "FK_Partners_Devices_DeviceId",
                        column: x => x.DeviceId,
                        principalTable: "Devices",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateIndex(
                name: "IX_Partners_DeviceId",
                table: "Partners",
                column: "DeviceId",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_Partners_LinkToken",
                table: "Partners",
                column: "LinkToken",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_Partners_UserId",
                table: "Partners",
                column: "UserId");

            migrationBuilder.Sql(
                """
                INSERT INTO "Partners" ("Id", "DeviceId", "Email", "UserId", "LinkToken", "Status", "InvitationSent", "CreatedAt", "UpdatedAt")
                SELECT gen_random_uuid()::text, "Id", "PartnerEmail", "PartnerUserId", "LinkToken", "Status", "ConfirmationSent", "CreatedAt", "UpdatedAt"
                FROM "Devices"
                WHERE "Status" <> 'None';
                """);

            migrationBuilder.DropForeignKey(
                name: "FK_Devices_AspNetUsers_PartnerUserId",
                table: "Devices");

            migrationBuilder.DropIndex(
                name: "IX_Devices_LinkToken",
                table: "Devices");

            migrationBuilder.DropIndex(
                name: "IX_Devices_PartnerUserId",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "ConfirmationSent",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "LinkToken",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "PartnerEmail",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "PartnerUserId",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "SilenceReported",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "Status",
                table: "Devices");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<bool>(
                name: "ConfirmationSent",
                table: "Devices",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<string>(
                name: "LinkToken",
                table: "Devices",
                type: "character varying(43)",
                maxLength: 43,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "PartnerEmail",
                table: "Devices",
                type: "character varying(254)",
                maxLength: 254,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "PartnerUserId",
                table: "Devices",
                type: "text",
                nullable: true);

            migrationBuilder.AddColumn<bool>(
                name: "SilenceReported",
                table: "Devices",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<string>(
                name: "Status",
                table: "Devices",
                type: "text",
                nullable: false,
                defaultValue: "None");

            migrationBuilder.Sql(
                """
                UPDATE "Devices" d
                SET "PartnerEmail" = p."Email", "PartnerUserId" = p."UserId", "LinkToken" = p."LinkToken", "Status" = p."Status",
                    "ConfirmationSent" = p."InvitationSent",
                    "SilenceReported" = EXISTS (
                        SELECT 1 FROM "DeviceEvents" e
                        WHERE e."DeviceId" = d."Id" AND e."Type" = 'DEVICE_SILENT' AND e."OccurredAt" > d."LastSeenAt")
                FROM "Partners" p
                WHERE p."DeviceId" = d."Id";
                """);

            migrationBuilder.DropTable(
                name: "Partners");

            migrationBuilder.CreateIndex(
                name: "IX_Devices_LinkToken",
                table: "Devices",
                column: "LinkToken",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_Devices_PartnerUserId",
                table: "Devices",
                column: "PartnerUserId");

            migrationBuilder.AddForeignKey(
                name: "FK_Devices_AspNetUsers_PartnerUserId",
                table: "Devices",
                column: "PartnerUserId",
                principalTable: "AspNetUsers",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }
    }
}
