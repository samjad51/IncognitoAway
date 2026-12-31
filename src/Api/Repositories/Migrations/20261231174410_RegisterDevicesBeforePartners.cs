using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace KeepItBlocked.Api.Repositories.Migrations
{
    /// <inheritdoc />
    public partial class RegisterDevicesBeforePartners : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            // These devices can't check in without a new token, so they would be reported to their partners as silent.
            migrationBuilder.Sql("""DELETE FROM "Devices";""");

            migrationBuilder.DropIndex(
                name: "IX_Devices_TokenHash",
                table: "Devices");

            migrationBuilder.DropColumn(
                name: "TokenHash",
                table: "Devices");

            migrationBuilder.AlterColumn<string>(
                name: "PartnerEmail",
                table: "Devices",
                type: "character varying(254)",
                maxLength: 254,
                nullable: true,
                oldClrType: typeof(string),
                oldType: "character varying(254)",
                oldMaxLength: 254);

            migrationBuilder.AlterColumn<string>(
                name: "Name",
                table: "Devices",
                type: "character varying(40)",
                maxLength: 40,
                nullable: true,
                oldClrType: typeof(string),
                oldType: "character varying(40)",
                oldMaxLength: 40);

            migrationBuilder.AlterColumn<string>(
                name: "LinkToken",
                table: "Devices",
                type: "character varying(43)",
                maxLength: 43,
                nullable: true,
                oldClrType: typeof(string),
                oldType: "character varying(43)",
                oldMaxLength: 43);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            // The columns below are required and unique, which existing rows can't satisfy.
            migrationBuilder.Sql("""DELETE FROM "Devices";""");

            migrationBuilder.AlterColumn<string>(
                name: "PartnerEmail",
                table: "Devices",
                type: "character varying(254)",
                maxLength: 254,
                nullable: false,
                defaultValue: "",
                oldClrType: typeof(string),
                oldType: "character varying(254)",
                oldMaxLength: 254,
                oldNullable: true);

            migrationBuilder.AlterColumn<string>(
                name: "Name",
                table: "Devices",
                type: "character varying(40)",
                maxLength: 40,
                nullable: false,
                defaultValue: "",
                oldClrType: typeof(string),
                oldType: "character varying(40)",
                oldMaxLength: 40,
                oldNullable: true);

            migrationBuilder.AlterColumn<string>(
                name: "LinkToken",
                table: "Devices",
                type: "character varying(43)",
                maxLength: 43,
                nullable: false,
                defaultValue: "",
                oldClrType: typeof(string),
                oldType: "character varying(43)",
                oldMaxLength: 43,
                oldNullable: true);

            migrationBuilder.AddColumn<string>(
                name: "TokenHash",
                table: "Devices",
                type: "character varying(64)",
                maxLength: 64,
                nullable: false,
                defaultValue: "");

            migrationBuilder.CreateIndex(
                name: "IX_Devices_TokenHash",
                table: "Devices",
                column: "TokenHash",
                unique: true);
        }
    }
}
