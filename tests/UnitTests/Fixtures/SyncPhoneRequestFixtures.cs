using System;
using KeepItBlocked.Dtos.PartnerAlerts;

namespace KeepItBlocked.UnitTests.Fixtures;

public static class SyncPhoneRequestFixtures
{
    public static readonly DateTimeOffset Now = new(2027, 1, 1, 9, 30, 0, TimeSpan.Zero);

    public static SyncPhoneRequest Default(
        string partnerEmail = "a@example.com",
        string name = "Alex",
        params SyncPhoneRequest.PhoneEvent[] events)
    {
        return new SyncPhoneRequest { PartnerEmail = partnerEmail, Name = name, Events = events };
    }

    public static SyncPhoneRequest.PhoneEvent Event(
        string id = "event-001",
        string type = "PROTECTION_REDUCED",
        string detail = "WEB_FILTER",
        DateTimeOffset? at = null)
    {
        return new SyncPhoneRequest.PhoneEvent { Id = id, Type = type, Detail = detail, At = (at ?? Now).ToUnixTimeMilliseconds() };
    }
}
