using System;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.ActivityHistory;

namespace KeepItBlocked.Api.Extensions;

public static class ActivityHistoryExtensions
{
    public static ActivityHistory ToActivityHistory(this ConfigureActivityHistoryRequest request, string deviceId)
    {
        return new ActivityHistory
        {
            DeviceId = deviceId,
            Iterations = request.Iterations,
            PartnerEmail = request.PartnerEmail.NormaliseEmail(),
            LinkId = Guid.NewGuid().ToString()
        };
    }

    public static void ApplyUpdate(this ActivityHistory history, ConfigureActivityHistoryRequest request)
    {
        history.Iterations = request.Iterations;

        var partnerEmail = request.PartnerEmail.NormaliseEmail();

        if (history.PartnerEmail != partnerEmail)
        {
            history.PartnerEmail = partnerEmail;
            history.LinkId = Guid.NewGuid().ToString();
        }
    }

    public static ActivityEntry ToActivityEntry(this ActivityEntryDto entry, string deviceId)
    {
        return new ActivityEntry
        {
            DeviceId = deviceId,
            Id = entry.Id.ToString(),
            Ciphertext = entry.Ciphertext
        };
    }

    public static ActivityEntryDto ToDto(this ActivityEntry entry)
    {
        return new ActivityEntryDto
        {
            Id = Guid.Parse(entry.Id),
            Ciphertext = entry.Ciphertext
        };
    }
}
