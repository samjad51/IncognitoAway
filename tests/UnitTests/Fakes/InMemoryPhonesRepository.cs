using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;

namespace KeepItBlocked.UnitTests.Fakes;

/// <summary>
/// Keeps phones between calls, because partner alerts depend on what earlier calls saved. Changes only count once they're
/// saved, as with the database.
/// </summary>
public class InMemoryPhonesRepository : IPhonesRepository
{
    private readonly Dictionary<string, Phone> _phones = [];

    public Task<T> WithLock<T>(string tokenHash, Func<Task<T>> action) => action();

    public Task<Phone?> GetByTokenHash(string tokenHash) =>
        Task.FromResult(_phones.TryGetValue(tokenHash, out var phone) ? Copy(phone) : null);

    public Task<Phone?> GetByLinkToken(string linkToken) =>
        Task.FromResult(_phones.Values.Where(x => x.LinkToken == linkToken).Select(Copy).SingleOrDefault());

    public Task<IReadOnlyList<string>> GetSilentTokenHashes(DateTimeOffset silentSince, DateTimeOffset forgetSince) =>
        Task.FromResult<IReadOnlyList<string>>(_phones.Values
            .Where(x => x.LastSeenAt <= forgetSince ||
                        (x.LastSeenAt <= silentSince && x.Status == Phone.PartnerStatus.Confirmed && !x.SilenceReported))
            .Select(x => x.TokenHash)
            .ToList());

    public Task<Phone> Create(Phone record) => Update(record);

    public Task<Phone> Update(Phone record)
    {
        _phones[record.TokenHash] = Copy(record);
        return Task.FromResult(record);
    }

    public Task Delete(Phone record)
    {
        _phones.Remove(record.TokenHash);
        return Task.CompletedTask;
    }

    private static Phone Copy(Phone phone) => new()
    {
        Id = phone.Id,
        TokenHash = phone.TokenHash,
        LinkToken = phone.LinkToken,
        PartnerEmail = phone.PartnerEmail,
        Name = phone.Name,
        Status = phone.Status,
        ConfirmationSent = phone.ConfirmationSent,
        LastSeenAt = phone.LastSeenAt,
        SilenceReported = phone.SilenceReported,
        SentEventIds = [.. phone.SentEventIds]
    };
}
