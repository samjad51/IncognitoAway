using System;
using System.Linq;
using KeepItBlocked.Dtos.ActivityHistory;

namespace KeepItBlocked.UnitTests.Fixtures;

public static class ActivityHistoryFixtures
{
    public const string PartnerEmail = "sam@example.com";

    public static ConfigureActivityHistoryRequest SaveRequest(string partnerEmail = PartnerEmail)
    {
        return new ConfigureActivityHistoryRequest
        {
            Iterations = 600_000,
            PartnerEmail = partnerEmail
        };
    }

    public static ActivityEntryDto Entry(Guid? id = null)
    {
        return new ActivityEntryDto { Id = id ?? Guid.NewGuid(), Ciphertext = new string('c', 60) };
    }

    public static SyncActivityRequest Entries(int count)
    {
        return new SyncActivityRequest { Entries = Enumerable.Range(0, count).Select(_ => Entry()).ToList() };
    }
}
