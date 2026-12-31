using System;
using KeepItBlocked.Dtos.PartnerAlerts;

namespace KeepItBlocked.UnitTests.Fixtures;

public static class SyncDeviceRequestFixtures
{
    public static readonly DateTimeOffset Now = new(2027, 1, 1, 9, 30, 0, TimeSpan.Zero);

    public static SyncDeviceRequest Default(
        string partnerEmail = "a@example.com",
        string name = "Alex",
        params SyncDeviceRequest.Event[] events)
    {
        return new SyncDeviceRequest { PartnerEmail = partnerEmail, Name = name, Events = events };
    }

    public static SyncDeviceRequest.Event Event(
        string id = "event-001",
        string type = "PROTECTION_REDUCED",
        string detail = "WEB_FILTER",
        DateTimeOffset? at = null)
    {
        return new SyncDeviceRequest.Event { Id = id, Type = type, Detail = detail, At = (at ?? Now).ToUnixTimeMilliseconds() };
    }
}
