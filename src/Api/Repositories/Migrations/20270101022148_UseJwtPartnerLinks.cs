using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace KeepItBlocked.Api.Repositories.Migrations
{
    /// <inheritdoc />
    public partial class UseJwtPartnerLinks : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<DateTimeOffset>(
                name: "InvitationLastSentAt",
                table: "Partners",
                type: "timestamp with time zone",
                nullable: true);

            // When these were sent wasn't recorded, so this is the nearest time there is.
            migrationBuilder.Sql("""UPDATE "Partners" SET "InvitationLastSentAt" = "UpdatedAt" WHERE "InvitationSent";""");

            migrationBuilder.Sql(
                """
                UPDATE "DeviceEvents" SET "Type" = CASE "Type"
                    WHEN 'PROTECTION_STOPPED' THEN 'ProtectionStopped'
                    WHEN 'PROTECTION_REDUCED' THEN 'ProtectionReduced'
                    WHEN 'UNLOCK_METHOD_CHANGED' THEN 'UnlockMethodChanged'
                    WHEN 'UNLOCK_CODE_CREATED' THEN 'UnlockCodeCreated'
                    WHEN 'DEVICE_SILENT' THEN 'DeviceSilent'
                    ELSE "Type"
                END;
                """);

            migrationBuilder.DropIndex(
                name: "IX_Partners_LinkToken",
                table: "Partners");

            migrationBuilder.DropColumn(
                name: "InvitationSent",
                table: "Partners");

            migrationBuilder.DropColumn(
                name: "LinkToken",
                table: "Partners");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<bool>(
                name: "InvitationSent",
                table: "Partners",
                type: "boolean",
                nullable: false,
                defaultValue: false);

            migrationBuilder.AddColumn<string>(
                name: "LinkToken",
                table: "Partners",
                type: "character varying(43)",
                maxLength: 43,
                nullable: false,
                defaultValue: "");

            // The links that were sent can't be restored, so each partner gets a new one in their next email.
            migrationBuilder.Sql(
                """
                UPDATE "Partners"
                SET "InvitationSent" = "InvitationLastSentAt" IS NOT NULL,
                    "LinkToken" = left(replace(gen_random_uuid()::text || gen_random_uuid()::text, '-', ''), 43);
                """);

            migrationBuilder.Sql(
                """
                UPDATE "DeviceEvents" SET "Type" = CASE "Type"
                    WHEN 'ProtectionStopped' THEN 'PROTECTION_STOPPED'
                    WHEN 'ProtectionReduced' THEN 'PROTECTION_REDUCED'
                    WHEN 'UnlockMethodChanged' THEN 'UNLOCK_METHOD_CHANGED'
                    WHEN 'UnlockCodeCreated' THEN 'UNLOCK_CODE_CREATED'
                    WHEN 'DeviceSilent' THEN 'DEVICE_SILENT'
                    ELSE "Type"
                END;
                """);

            migrationBuilder.DropColumn(
                name: "InvitationLastSentAt",
                table: "Partners");

            migrationBuilder.CreateIndex(
                name: "IX_Partners_LinkToken",
                table: "Partners",
                column: "LinkToken",
                unique: true);
        }
    }
}
