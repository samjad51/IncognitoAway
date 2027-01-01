using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace KeepItBlocked.Api.Repositories.Migrations
{
    /// <inheritdoc />
    public partial class UseEventEnums : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.RenameColumn(
                name: "Type",
                table: "DeviceEvents",
                newName: "Category");

            // WEB_FILTER to WebFilter
            migrationBuilder.Sql(
                """UPDATE "DeviceEvents" SET "Detail" = replace(initcap(replace("Detail", '_', ' ')), ' ', '');""");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.RenameColumn(
                name: "Category",
                table: "DeviceEvents",
                newName: "Type");

            // WebFilter to WEB_FILTER
            migrationBuilder.Sql(
                """UPDATE "DeviceEvents" SET "Detail" = upper(regexp_replace("Detail", '(?<!^)([A-Z])', '_\1', 'g'));""");
        }
    }
}
