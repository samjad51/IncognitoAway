using System.Text.Json;
using System.Text.Json.Serialization;

namespace KeepItBlocked.Api.Configuration;

public static class JsonSerializerSettings
{
    public static readonly JsonSerializerOptions Default = new(JsonSerializerDefaults.Web)
    {
        DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull,
        Converters = { new JsonStringEnumConverter(JsonNamingPolicy.CamelCase) }
    };
}
