using KeepItBlocked.Dtos.Devices;

namespace KeepItBlocked.UnitTests.Fixtures;

public static class SetPartnerRequestFixtures
{
    public static SetPartnerRequest Default(string partnerEmail = "a@example.com", string name = "Alex")
    {
        return new SetPartnerRequest { PartnerEmail = partnerEmail, Name = name };
    }
}
