using System;
using KeepItBlocked.Dtos.Devices;

namespace KeepItBlocked.UnitTests.Fixtures;

public static class SyncDeviceRequestFixtures
{
    public static readonly DateTimeOffset Now = new(2027, 1, 1, 9, 30, 0, TimeSpan.Zero);

    public static readonly Guid EventId = Guid.Parse("0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d");

    public static SyncDeviceRequest Default(params SyncDeviceRequest.Event[] events)
    {
        return new SyncDeviceRequest { Events = events };
    }

    public static SyncDeviceRequest.Event Event(
        SyncDeviceRequest.EventCategory category = SyncDeviceRequest.EventCategory.ProtectionReduced,
        SyncDeviceRequest.EventDetail detail = SyncDeviceRequest.EventDetail.WebFilter,
        DateTimeOffset? at = null,
        Guid? id = null)
    {
        return new SyncDeviceRequest.Event { Id = id ?? EventId, Category = category, Detail = detail, At = at ?? Now };
    }
}
