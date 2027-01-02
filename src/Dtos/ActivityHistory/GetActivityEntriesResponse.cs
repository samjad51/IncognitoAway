using System;
using System.Collections.Generic;

namespace KeepItBlocked.Dtos.ActivityHistory;

public class GetActivityEntriesResponse
{
    /// <summary>In order of ID, because the API can't see when each one happened.</summary>
    public required IReadOnlyList<ActivityEntryDto> Entries { get; set; }

    /// <summary>Gets the next page. Null on the last page.</summary>
    public Guid? NextAfter { get; set; }
}
