using KeepItBlocked.Api.Configuration;
using NSubstitute;

namespace KeepItBlocked.UnitTests.Fakes;

public static class RequestContextFakes
{
    public static IRequestContext Default
    {
        get
        {
            var context = Substitute.For<IRequestContext>();
            context.IpAddress.Returns("203.0.113.1");
            return context;
        }
    }

    public static IRequestContext ConfigureDevice(this IRequestContext context, string deviceId)
    {
        context.DeviceId.Returns(deviceId);
        return context;
    }

    public static IRequestContext ConfigureActivityLink(this IRequestContext context, string deviceId, string linkId)
    {
        context.ActivityLink.Returns(new ActivityLink(deviceId, linkId));
        return context;
    }
}
