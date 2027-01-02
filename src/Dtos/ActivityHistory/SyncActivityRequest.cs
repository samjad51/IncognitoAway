using System;
using System.Collections.Generic;
using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.ActivityHistory;

public class SyncActivityRequest
{
    public const int MaxItems = 100;

    [MaxLength(MaxItems)]
    public IReadOnlyList<ActivityEntryDto> Entries { get; set; } = [];

    /// <summary>IDs of entries that were deleted on the device.</summary>
    [MaxLength(MaxItems)]
    public IReadOnlyList<Guid> DeletedIds { get; set; } = [];
}

public class ActivityEntryDto
{
    /// <summary>Made by the device, so that an entry sent twice is only saved once.</summary>
    public required Guid Id { get; set; }

    [Required]
    [MaxLength(ActivityHistoryFormat.MaxCiphertextLength)]
    [RegularExpression(ActivityHistoryFormat.CiphertextPattern)]
    public required string Ciphertext { get; set; }
}
