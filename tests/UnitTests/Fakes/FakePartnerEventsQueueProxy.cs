using System;
using System.Collections.Generic;
using System.Threading.Tasks;
using KeepItBlocked.Api.Proxies;

namespace KeepItBlocked.UnitTests.Fakes;

public class FakePartnerEventsQueueProxy(TimeProvider timeProvider) : IPartnerEventsQueueProxy
{
    public List<Message> Messages { get; } = [];

    public Task Queue(string deviceId, TimeSpan delay)
    {
        Messages.Add(new Message(deviceId, timeProvider.GetUtcNow() + delay));
        return Task.CompletedTask;
    }

    public record Message(string DeviceId, DateTimeOffset DueAt);
}
