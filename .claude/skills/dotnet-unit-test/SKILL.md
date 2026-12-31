---
name: dotnet-unit-test
description: Write or modify .NET unit tests. Use when adding or editing tests under tests/UnitTests
model: sonnet
---

# Unit Testing Guide

## Testing Philosophy

We test using **controllers as entry points**. This means our unit tests instantiate the actual controller with real service classes, but mock the infrastructure dependencies (repositories, external proxies). This approach tests the full request flow from controller → service → mocked repository.

`PartnerAlertsControllerTests` is the example to follow in this repo. It uses hand-written fakes
(`InMemoryDevicesRepository`, `FakeMailProxy`) where a test depends on what earlier calls saved, and
NSubstitute otherwise. The `Report` and `EmergencyContact` examples below are from Awaami. Queries and
locking are tested against Postgres in `tests/IntegrationTests`.

## Framework Stack

- **xUnit** - Test runner
- **NSubstitute** - Mocking library
- **FluentAssertions** - Assertion library

## Architecture

```
Controller (entry point)
    └── Service (real implementation)
            └── Repository (mocked)
            └── External Proxies (mocked)
```

## Base Test Class Pattern

Each controller has a base test class that constructs the full dependency graph:

```csharp
public abstract class ReportsControllerTestsBase
{
    protected readonly ReportsController _controller;
    protected readonly IReportsRepository _repository = ReportRepositoryFakes.Default;
    protected readonly IObjectStorageProxy _objectStorageProxy = ObjectStorageProxyFakes.Default;

    protected ReportsControllerTestsBase()
    {
        // Real service with mocked dependencies
        var reportService = new ReportsService(_objectStorageProxy, _notificationService, _repository);

        // Controller is the entry point
        _controller = new ReportsController(_requestContext, reportService, reportAnalysisService);
    }
}
```

Test classes inherit from the base and focus on specific scenarios.

**One file per endpoint** - Each controller endpoint gets its own test file (e.g., `CreateCommentTests.cs`, `GetCommentsTests.cs`).

```csharp
public class CreateTests : ReportsControllerTestsBase
{
    [Fact]
    public async Task Create_WhenValidRequest_ReturnsSuccess()
    {
        var result = await _controller.CreateReport(CreateReportRequestFixtures.Default());

        result.ActionName.Should().Be("GetReport");
    }
}
```

## Fakes Pattern

Fakes are NSubstitute mocks with fluent configuration extensions in `/Fakes/`:

```csharp
public static class ReportRepositoryFakes
{
    public static IReportsRepository Default => Substitute.For<IReportsRepository>();

    public static IReportsRepository ConfigureCreateForSuccess(this IReportsRepository instance)
    {
        instance.Create(Arg.Any<Report>()).Returns(ReportFixtures.Default());
        return instance;
    }
}
```

Usage in tests:
```csharp
_repository.ConfigureCreateForSuccess();
```

## Fixtures Pattern

Test data factories live in `/Fixtures/`:

```csharp
public static class CreateReportRequestFixtures
{
    public static CreateReportRequest Default(
        string title = "Test Report",
        ReportCategory category = ReportCategory.Crime)
    {
        return new CreateReportRequest
        {
            Title = title,
            Category = category,
            // ... other required fields
        };
    }
}
```

## Assertion Patterns

### Full Object Comparison

**Always use `BeEquivalentTo` for response assertions** instead of asserting on individual fields. This ensures all properties are validated and catches unexpected changes.

```csharp
// Good - asserts on entire object
result.Value.Should().BeOfType<CommentDetail>()
    .Which.Should().BeEquivalentTo(new CommentDetail
    {
        Id = CommentFixtures.Id,
        ReportId = ReportFixtures.Id,
        Body = request.Body,
        CreatedBy = new PublicUser { Id = UserFixtures.UserId, UserName = UserFixtures.UserName },
        CreatedAt = DateTimeFixtures.Today,
        UpdatedAt = DateTimeFixtures.Today,
        Votes = new CommentDetail.VoteData()
    }, CompareDateTimesWithCloseness);

// Bad - asserting fields one by one
var comment = result.Value as CommentDetail;
comment.Body.Should().Be(request.Body);
comment.ReportId.Should().Be(ReportFixtures.Id);
comment.CreatedBy.Should().NotBeNull();
```

### DateTime Comparison

Use `CompareDateTimesWithCloseness` (defined in base test class) when comparing objects with DateTime/DateTimeOffset fields:

```csharp
result.Should().BeEquivalentTo(expected, CompareDateTimesWithCloseness);
```

### Consolidate Pass-Through Tests

Combine multiple assertions that test simple pass-through properties into a single test. Don't create separate tests for each field.

```csharp
// Good - one test for the response object
[Fact]
public async Task GetComments_WhenReportExists_ReturnsCommentDetails()
{
    var result = await _controller.GetComments(ReportFixtures.Id);

    result.Should().ContainSingle()
        .Which.Should().BeEquivalentTo(expectedComment, CompareDateTimesWithCloseness);
}

// Bad - separate tests for each field
[Fact] public async Task GetComments_ReturnsCorrectId() { ... }
[Fact] public async Task GetComments_ReturnsCorrectBody() { ... }
[Fact] public async Task GetComments_ReturnsCreatedBy() { ... }
```

### Asserting Exceptions

Use xUnit's `Assert.ThrowsAsync<T>` for exception assertions — **not** FluentAssertions' `act.Should().ThrowAsync<T>()`. Pass the invocation directly as the lambda rather than assigning it to an `act` variable first.

```csharp
// Good
await Assert.ThrowsAsync<NotFoundException>(() => _controller.GetById(EmergencyContactFixtures.Id));

// Bad - FluentAssertions act/ThrowAsync form
var act = () => _controller.GetById(EmergencyContactFixtures.Id);
await act.Should().ThrowAsync<NotFoundException>();
```

When also verifying that a failed call did not mutate state, assert the throw and then check the mock:

```csharp
await Assert.ThrowsAsync<NotFoundException>(() => _controller.Update(id, request));

await _repository.DidNotReceive().Update(Arg.Any<EmergencyContact>());
```

## Verifying Mock Interactions

Use `.Received()` to verify mocks were called:

```csharp
[Fact]
public async Task Create_WhenValidRequest_SavesReport()
{
    await _controller.CreateReport(request);

    await _repository.Received(1).Create(Arg.Any<Report>());
}
```

### Asserting Captured Arguments

To assert the entity passed into a mocked repository, **capture the argument and compare the whole object with `BeEquivalentTo`** — don't inline an `Arg.Is<T>(x => ...)` predicate that hand-picks a subset of fields. Capturing validates every property (including the ones you didn't think to check), so an unexpected field change fails the test.

Add a small helper that pulls the argument off `ReceivedCalls()`:

```csharp
private EmergencyContact GetContactArgFromCreate()
{
    return _repository.ReceivedCalls()
        .Single(x => x.GetMethodInfo().Name == nameof(_repository.Create))
        .GetArguments().OfType<EmergencyContact>().Single();
}
```

Then assert the full expected entity, using `CompareDateTimesWithCloseness` for timestamps set at runtime:

```csharp
// Good - full object comparison
var newContactParam = GetContactArgFromCreate();

newContactParam.Should().BeEquivalentTo(new EmergencyContact
{
    Id = null,
    Name = request.Name,
    ContactNumber = request.ContactNumber,
    Relationship = (EmergencyContact.RelationshipType)request.Relationship,
    UserId = _requestContext.UserId,
    User = null,
    ContactUser = null,
    CreatedAt = DateTimeOffset.UtcNow,
    UpdatedAt = DateTimeOffset.UtcNow
}, CompareDateTimesWithCloseness);

// Bad - Arg.Is predicate only checks the fields you list
await _repository.Received(1).Create(Arg.Is<EmergencyContact>(c =>
    c.UserId == UserFixtures.UserId && c.Name == request.Name));
```

`Arg.Is<T>(x => ...)` is still fine when you only need to confirm *which* record was acted on (e.g. `Delete(Arg.Is<EmergencyContact>(c => c.Id == id))`), not that it was mapped correctly.

For complex argument validation on proxies, capture the same way:

```csharp
var actualMessages = _notificationsProxy.ReceivedCalls()
    .Single(x => x.GetMethodInfo().Name == nameof(_notificationsProxy.DeliverNotifications))
    .GetArguments()
    .OfType<Message[]>()
    .Single();

actualMessages.Should().BeEquivalentTo(...)
```

## Directory Structure

```
tests/UnitTests/
├── Controllers/
│   ├── ReportsControllerTests/
│   │   ├── ReportsControllerTestsBase.cs
│   │   ├── CreateTests.cs
│   │   ├── GetByIdTests.cs
│   │   └── ...
│   └── AccountsControllerTests/
│       └── ...
├── Fakes/                    # Mock configurations
├── Fixtures/                 # Test data factories
├── Extensions/               # Test utilities (ArgAssert)
└── Middlewares/              # Middleware tests
```

## Running Tests

```bash
cd tests/UnitTests
dotnet test
```
