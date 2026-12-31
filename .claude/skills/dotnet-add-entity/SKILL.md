---
name: dotnet-add-entity
description: Add a new persisted entity to the .NET API (model, EF config, repository, service, controller, DTOs, migration). Use when adding a new domain entity or CRUD resource to src/Api.
---

# Add a New Entity to the .NET API

This guide covers the conventions for adding a new persisted entity end-to-end. The
architecture is a strict vertical slice: **Controller → Service → Repository → DbContext**,
with shared request/response DTOs living in the separate `KeepItBlocked.Dtos` project.

This API has a `User` (ASP.NET Core Identity) but no sign-in yet, so there's no `AuthenticatedController`,
`IRequestContext` or admin policy. Leave those parts out, or add sign-in first if the entity belongs to a user.
`Device` (`DevicesRepository`, `PartnerAlertsService`, `PartnerAlertsController`) is the example to follow.
The `Report` and `EmergencyContact` examples below are from Awaami, where this skill was first written.

## Namespaces & project layout

The API assembly is `KeepItBlocked.Api`; the shared DTO assembly is `KeepItBlocked.Dtos`.

| Concern | Location | Namespace |
|---|---|---|
| Entity model | `src/Api/Models/{Entity}.cs` | `KeepItBlocked.Api.Models` |
| EF config | `src/Api/Repositories/Contexts/Configurations/{Entity}Configuration.cs` | `KeepItBlocked.Api.Repositories.Contexts.Configurations` |
| Repository | `src/Api/Repositories/{Entity}sRepository.cs` | `KeepItBlocked.Api.Repositories` |
| Mapper | `src/Api/Extensions/{Entity}Extensions.cs` | `KeepItBlocked.Api.Extensions` |
| Service | `src/Api/Services/{Entity}sService.cs` | `KeepItBlocked.Api.Services` |
| Controller | `src/Api/Controllers/{Entity}sController.cs` | `KeepItBlocked.Api.Controllers` |
| DTOs | `src/Dtos/{Entity}s/*.cs` | `KeepItBlocked.Dtos.{Entity}s` |

Repositories, services, and controllers use the **pluralised** entity name (`SupportTickets…`).
The model and EF configuration use the **singular** name.

## Steps

### 1. Model — `src/Api/Models/{Entity}.cs`

Inherit from the appropriate base in `Models/BaseRecord.cs`:

- `BaseRecord` — `Id`, `CreatedAt`, `UpdatedAt` (the default choice).

Conventions:
- `Id` is a `string?` (assigned by the DB — see EF config). Do **not** set it manually.
- Use `required` for non-nullable columns; nullable reference types are enabled, so `string?`
  means an optional column.
- Enums are stored as their own property and converted to `string` in the EF config.
- Foreign keys: expose both the scalar (`UserId`) and the navigation property (`User? User`).

```csharp
using KeepItBlocked.Dtos.Books;

namespace KeepItBlocked.Api.Models;

public class Book : BaseRecord
{
    public required BookGenre Genre { get; set; }
    public required string Title { get; set; }
    public string? Description { get; set; }

    public string UserId { get; set; }
    public User? User { get; set; }
}
```

### 2. DTOs — `src/Dtos/{Entity}s/`

DTOs live in the shared `KeepItBlocked.Dtos` project so the web/mobile clients can consume them.
Never expose the entity model directly from a controller.

- `Update{Entity}Request` — the **full editable field set**. Updates are a full **PUT**
  (replace), not a PATCH, so the editable fields are `[Required] required` here, exactly as on
  the create request. Genuinely optional columns stay nullable.
- `Create{Entity}Request : Update{Entity}Request` — inherits the editable set and adds any
  create-only fields. When create and update take the same fields, it's an empty subclass.
- `{Entity}Response` (or `{Entity}Summary` + `{Entity}Detail : {Entity}Summary` when you need a
  lighter list shape and a heavier single-item shape) — the response DTO(s). Detail-only fields
  are things like `PublicUser? CreatedBy` or child collections.
- Any enums the entity uses (e.g. `BookGenre`) — define them here, not in `Models`.
  The DTO enum is a separate type from the model enum; map between them with a cast (keep the
  members in the same order).

```csharp
// UpdateBookRequest.cs
using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.Books;

public class UpdateBookRequest
{
    [Required] public required BookGenre Genre { get; set; }
    [Required] public required string Title { get; set; }
    public string? Description { get; set; }   // genuinely optional column
}

public enum BookGenre { Fiction, NonFiction, Poetry }
```

```csharp
// CreateBookRequest.cs
using System;

namespace KeepItBlocked.Dtos.Books;

// Same editable fields as update → empty subclass. Add create-only fields here if any.
public class CreateBookRequest : UpdateBookRequest
{
}

public class BookResponse
{
    public required string Id { get; set; }
    public required BookGenre Genre { get; set; }
    public required string Title { get; set; }
    public string? Description { get; set; }
    public PublicUser? CreatedBy { get; set; }
    public DateTimeOffset CreatedAt { get; set; }
    public DateTimeOffset UpdatedAt { get; set; }
}
```

### 3. EF configuration — `Repositories/Contexts/Configurations/{Entity}Configuration.cs`

Implement `IEntityTypeConfiguration<{Entity}>`. Conventions:
- `.ToTable("Books")` — pluralised, PascalCase table name.
- `.Property(e => e.Id).ValueGeneratedOnAdd()` — the DB generates the string Id.
- Enums: `.HasConversion<string>()` so they persist as readable text.
- Relationships: configure `HasOne(...).WithMany().HasForeignKey(...)` with an explicit
  `OnDelete` behaviour, chosen by the FK's semantics:
  - `DeleteBehavior.Restrict` — required FK you don't want cascading (e.g. `User`).
  - `DeleteBehavior.SetNull` — **optional** FK; null it out when the parent is removed
    (e.g. `Report.Resolver`).
  - `DeleteBehavior.Cascade` — owned child collections (see step 5).
- Add `.HasIndex(...)` on every foreign key plus commonly filtered/sorted columns
  (enums like `Category`, and `CreatedAt` when you paginate by it — see `ReportConfiguration`).
- PostgreSQL-specific column types go through `.HasColumnType(...)`:
  `string[]` → `"text[]"`, and NetTopologySuite geometry (`Polygon`/`LineString`/`Point`)
  → `"geography (polygon)"` etc.
- `[MaxLength(n)]` on the model property (or `.HasMaxLength(n)` here) bounds string columns.

```csharp
public class BookConfiguration : IEntityTypeConfiguration<Book>
{
    public void Configure(EntityTypeBuilder<Book> builder)
    {
        builder
            .ToTable("Books")
            .Property(e => e.Id)
            .ValueGeneratedOnAdd();

        builder.Property(r => r.Genre)
            .IsRequired()
            .HasConversion<string>();

        builder.HasOne(r => r.User)
            .WithMany()
            .HasForeignKey(r => r.UserId)
            .OnDelete(DeleteBehavior.Restrict);

        builder.HasIndex(e => e.UserId);
    }
}
```

### 4. Register with the DbContext — `Repositories/Contexts/ApplicationDbContext.cs`

Two edits:
1. Add a `DbSet`: `public DbSet<Book> Books { get; set; }`
2. Register the configuration inside `OnModelCreating`:
   `modelBuilder.ApplyConfiguration(new BookConfiguration());`

### 4b. Child entities & collections (only if your entity owns children)

For entities that own child records (see `Report`, which owns `Event`, `Attachment`, `Vote`,
`Comment`), the conventions are:

- **Declare children as nested classes** inside the parent (`Report.Event`, `Report.Comment`).
  Each child is itself a `BaseRecord` / `DeleteableRecord` / `ModerateableRecord` and holds a
  scalar FK back to the parent (`ReportId`). Enums specific to a child are nested too
  (`Report.Event.Type`).
- **Expose collections** on the parent, initialised to empty: `public IList<Event> Events { get; set; } = [];`
- **Each child gets its own EF configuration file** (`ReportEventConfiguration.cs`, …) **and its
  own `DbSet`** in the context (`public DbSet<Report.Event> ReportEvents { get; set; }`),
  registered with its own `ApplyConfiguration(...)` call.
- Wire the collection from the **parent's** configuration:

```csharp
builder.HasMany(r => r.Events)
    .WithOne()
    .HasForeignKey(e => e.ReportId)
    .OnDelete(DeleteBehavior.Cascade);   // children die with the parent
```

- In the repository, `.Include(...)` (and `.ThenInclude(...)` for grandchildren) the collections
  needed by the detail view; project them into nested DTOs in the mapping extensions. Large
  entities keep their mapping in a dedicated `Extensions/{Entity}Extensions.cs` file rather than
  inline in the service (see `ReportExtensions.cs`).

### 5. Repository — `src/Api/Repositories/{Entity}sRepository.cs`

Define the interface **and** implementation in the same file. Inject `ApplicationDbContext`
and `TimeProvider`. The repository owns timestamp management and raw data access only — no
business logic, no DTO mapping.

Conventions:
- `Create` sets `CreatedAt`/`UpdatedAt` from `_timeProvider.GetUtcNow()`.
- `Update` sets `UpdatedAt` and calls `SaveChangesAsync()` (the tracked entity is already
  mutated by the service).
- **Push ownership/authorisation filtering into the query.** For per-user entities, `GetById`
  takes the `userId` and filters `x.Id == id && x.UserId == userId` — don't fetch by id and
  compare ownership in the service. The service just null-checks the result.
- `GetById` `.Include(...)`s navigation properties needed for the response; list queries
  include only what the list shape needs.
- Paginated list methods return a `(IEnumerable<T> Items, int TotalCount)` tuple.

> **Gotcha:** add `using System.Linq;` — LINQ operators (`Where`, `OrderByDescending`) chained
> off an `IIncludableQueryable` (i.e. after `.Include(...)`) won't resolve without it.

```csharp
public interface IBooksRepository
{
    Task<Book> Create(Book record);
    Task<IEnumerable<Book>> GetByUserId(string userId);
    Task<Book?> GetById(string id, string userId);   // ownership filtered in-query
    Task<Book> Update(Book record);
    Task Delete(Book record);
}

public class BooksRepository : IBooksRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public BooksRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<Book> Create(Book record)
    {
        var now = _timeProvider.GetUtcNow();
        record.CreatedAt = now;
        record.UpdatedAt = now;
        _applicationDbContext.Books.Add(record);
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task<IEnumerable<Book>> GetByUserId(string userId) =>
        await _applicationDbContext.Books
            .Include(w => w.User)
            .Where(w => w.UserId == userId)
            .OrderByDescending(w => w.CreatedAt)
            .ToListAsync();

    public async Task<Book?> GetById(string id, string userId) =>
        await _applicationDbContext.Books
            .Include(w => w.User)
            .FirstOrDefaultAsync(w => w.Id == id && w.UserId == userId);

    public async Task<Book> Update(Book record)
    {
        record.UpdatedAt = _timeProvider.GetUtcNow();
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task Delete(Book record)
    {
        _applicationDbContext.Books.Remove(record);
        await _applicationDbContext.SaveChangesAsync();
    }
}
```

### 6. Mapper — `src/Api/Extensions/{Entity}Extensions.cs`

Keep DTO ↔ model mapping in a dedicated `static class {Entity}Extensions` under `Extensions/`
(not inline in the service — that's the `ReportExtensions` convention). Three methods, mirroring
Reports:

- `To{Entity}(this Create{Entity}Request request, string userId)` — build a new entity from the
  create request.
- `ApplyUpdate(this {Entity} entity, Update{Entity}Request request)` — full-PUT replace: assign
  **every** editable field unconditionally (no `if (request.X != null)` — it's a PUT, not a PATCH).
- `ToResponse(this {Entity} entity)` — map to the response DTO. Cast enums across the model↔DTO
  boundary; project navigation props with their own mapper (`entity.User?.ToPublicUser()`).

```csharp
using KeepItBlocked.Dtos.Books;
using KeepItBlocked.Api.Models;

namespace KeepItBlocked.Api.Extensions;

public static class BookExtensions
{
    public static Book ToBook(this CreateBookRequest request, string userId) => new()
    {
        Genre = request.Genre,
        Title = request.Title,
        Description = request.Description,
        UserId = userId
    };

    public static void ApplyUpdate(this Book book, UpdateBookRequest request)
    {
        book.Genre = request.Genre;
        book.Title = request.Title;
        book.Description = request.Description;
    }

    public static BookResponse ToResponse(this Book book) => new()
    {
        Id = book.Id!,
        Genre = book.Genre,
        Title = book.Title,
        Description = book.Description,
        CreatedBy = book.User?.ToPublicUser(),
        CreatedAt = book.CreatedAt,
        UpdatedAt = book.UpdatedAt
    };
}
```

### 7. Service — `src/Api/Services/{Entity}sService.cs`

Owns orchestration, business logic, and authorisation. Injects the repository interface and
delegates all mapping to the extension methods above — the service stays thin.

Conventions:
- `Create` → `request.To{Entity}(userId)`, persist, return `.ToResponse()`.
- `Update` → load the owned entity, `entity.ApplyUpdate(request)`, persist, return `.ToResponse()`.
- Factor the "load this user's record or 404" into one private helper (e.g. `EnsureGetContact`)
  reused by `GetById` / `Update` / `Delete`. Because ownership is filtered in the repository
  query (step 5), the helper only null-checks and throws `NotFoundException`.
- Return DTOs, never the model.

```csharp
public class BooksService
{
    private readonly IBooksRepository _repository;
    public BooksService(IBooksRepository repository) => _repository = repository;

    public async Task<BookResponse> Create(string userId, CreateBookRequest request)
    {
        var book = await _repository.Create(request.ToBook(userId));
        return book.ToResponse();
    }

    public async Task<IEnumerable<BookResponse>> GetByUserId(string userId)
    {
        var books = await _repository.GetByUserId(userId);
        return books.Select(b => b.ToResponse());
    }

    public async Task<BookResponse> GetById(string id, string userId) =>
        (await EnsureGetBook(id, userId)).ToResponse();

    public async Task<BookResponse> Update(string id, string userId, UpdateBookRequest request)
    {
        var book = await EnsureGetBook(id, userId);
        book.ApplyUpdate(request);
        book = await _repository.Update(book);
        return book.ToResponse();
    }

    public async Task Delete(string id, string userId)
    {
        var book = await EnsureGetBook(id, userId);
        await _repository.Delete(book);
    }

    private async Task<Book> EnsureGetBook(string id, string userId)
    {
        var book = await _repository.GetById(id, userId);
        if (book == null)
            throw new NotFoundException();
        return book;
    }
}
```

### 8. Controller — `src/Api/Controllers/{Entity}sController.cs`

Controllers are **thin**: extract user context from `IRequestContext`, delegate to the
service, return the result. No business logic.

Conventions:
- Inherit `AuthenticatedController`, annotate with `[ApiController]` and `[Route("[controller]")]`.
- Inject `IRequestContext` (for `UserId` / `IsAdmin`) and the concrete service; pass
  `_requestContext.UserId` through so the service can scope by owner.
- Use `[Required]` on action parameters.
- `POST` returns `CreatedAtAction(nameof(GetById), new { id = ... }, ...)`; `DELETE` returns
  `NoContent()`; `PUT` returns the updated response DTO.
- For admin-wide endpoints (e.g. a paginated `GET /all`), guard with
  `[Authorize(Policy = AuthorisationPolicies.AdminUser)]` and return `PaginatedResponse<T>`.

```csharp
[ApiController]
[Route("[controller]")]
public class BooksController : AuthenticatedController
{
    private readonly IRequestContext _requestContext;
    private readonly BooksService _service;

    public BooksController(IRequestContext requestContext, BooksService service)
    {
        _requestContext = requestContext;
        _service = service;
    }

    [HttpPost]
    public async Task<CreatedAtActionResult> Create([Required] CreateBookRequest request)
    {
        var book = await _service.Create(_requestContext.UserId, request);
        return CreatedAtAction(nameof(GetById), new { id = book.Id }, book);
    }

    [HttpGet]
    public async Task<IEnumerable<BookResponse>> Get() =>
        await _service.GetByUserId(_requestContext.UserId);

    [HttpGet("{id}")]
    public async Task<BookResponse> GetById([Required] string id) =>
        await _service.GetById(id, _requestContext.UserId);

    [HttpPut("{id}")]
    public async Task<BookResponse> Update([Required] string id, [Required] UpdateBookRequest request) =>
        await _service.Update(id, _requestContext.UserId, request);

    [HttpDelete("{id}")]
    public async Task<NoContentResult> Delete([Required] string id)
    {
        await _service.Delete(id, _requestContext.UserId);
        return NoContent();
    }
}
```

### 9. Register in DI — `src/Api/Configuration/DependencyConfiguration.cs`

By default, register as **transient**, unless it's required to be scoped or singleton. Two edits:
- In `RegisterApplicationServices`: `.AddTransient<BooksService>()`
- In `RegisterRepositories`: `.AddTransient<IBooksRepository, BooksRepository>()`

(The controller is discovered automatically; no registration needed.)

### 10. Create the migration

Migrations **aren't** applied on API startup. Generate them, then apply them with `dotnet ef database update`. Run from
`src/Api` and give the migration a descriptive name (the entity, not "AddTable"):

```bash
cd src/Api
dotnet ef migrations add AddBooks --output-dir Repositories/Migrations
```

**Review the scaffolded migration** before committing — a "possible data loss" warning is
expected when you change an existing entity (e.g. dropping columns or moving an entity out of a
TPH-shared table into its own), but confirm the `Up`/`Down` match your intent. Then verify the
build:

```bash
cd src/Api && dotnet build
```

## Checklist

- [ ] Model in `Models/`, inherits the right base record
- [ ] DTOs in `Dtos/{Entity}s/` — `Update` request holds the full editable set (`Create : Update`),
      response DTO, enums; explicit `using System;` / `DataAnnotations` (no ImplicitUsings)
- [ ] EF configuration + registered in `ApplicationDbContext` (`DbSet` + `ApplyConfiguration`)
- [ ] Repository interface + impl — ownership filtered in-query (`GetById(id, userId)`),
      timestamps via `TimeProvider`, `using System.Linq;` present
- [ ] Mapper in `Extensions/{Entity}Extensions.cs` — `To{Entity}` / `ApplyUpdate` / `ToResponse`
- [ ] Service delegates to the mapper; `EnsureGet…` helper null-checks → `NotFoundException`
- [ ] Thin controller inheriting `AuthenticatedController`, scoped by `_requestContext.UserId`
- [ ] Both DI registrations added (service + repository)
- [ ] `dotnet ef migrations add …` generated and reviewed
- [ ] `dotnet build` passes; add tests per the `dotnet-unit-test` skill
