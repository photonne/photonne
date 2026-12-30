using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Options;
using Photonne.Server.Api.Shared.Data;
using Photonne.Server.Api.Shared.Models;

namespace Photonne.Server.Api.Shared.Services.Auth;

/// <summary>
/// Photonne as TonneOS's "Fotos", from the <c>Tonneos</c> section
/// (env <c>Tonneos__Key</c>). TonneOS then owns the accounts: it says who
/// there is and who administers, and signs each person in with a one-use
/// ticket. Nobody has a password here.
/// </summary>
public sealed class TonneosOptions
{
    public const string SectionName = "Tonneos";

    /// <summary>A guessable key would let anyone in as anyone: shorter ones are refused at startup.</summary>
    public const int MinKeyLength = 32;

    /// <summary>The secret TonneOS shares with this server, which it sends with each request.</summary>
    public string? Key { get; set; }

    public bool Enabled => !string.IsNullOrWhiteSpace(Key);

    public bool Accepts(string? presented) =>
        Enabled && presented is not null && CryptographicOperations.FixedTimeEquals(
            SHA256.HashData(Encoding.UTF8.GetBytes(presented)),
            SHA256.HashData(Encoding.UTF8.GetBytes(Key!.Trim())));
}

/// <summary>A TonneOS account. Its <paramref name="Id"/> never changes and names its photos folder here.</summary>
public sealed record TonneosPerson(string Id, string? Name, bool Admin);

/// <summary>Keeps the accounts here as TonneOS says they are.</summary>
public sealed class TonneosAccounts(ApplicationDbContext db, IAuthService auth)
{
    // A TonneOS account's OidcSubject, apart from an OpenID provider's.
    private const string SubjectPrefix = "tonneos:";

    // One process serves the API; two syncs at once would create the same account twice.
    private static readonly SemaphoreSlim Gate = new(1, 1);

    private static string SubjectOf(string id) => SubjectPrefix + id;

    /// <summary>
    /// The people who can come in, all of them: creates who is missing, updates
    /// the rest, and closes the accounts and the sessions of who is no longer
    /// listed. Their photos and albums stay, for when they are back.
    /// </summary>
    public async Task SyncAsync(IReadOnlyCollection<TonneosPerson> people, CancellationToken ct)
    {
        await Gate.WaitAsync(ct);
        try
        {
            var subjects = people.Select(p => SubjectOf(p.Id)).ToHashSet(StringComparer.Ordinal);
            var gone = await db.Users
                .Where(u => u.IsActive && (u.OidcSubject == null || !subjects.Contains(u.OidcSubject)))
                .ToListAsync(ct);
            foreach (var user in gone)
            {
                user.IsActive = false;
                user.IsPrimaryAdmin = false;
            }

            foreach (var person in people) await UpsertAsync(person, ct);
            await KeepOnePrimaryAsync(ct);
            await db.SaveChangesAsync(ct);

            var goneIds = gone.Select(u => u.Id).ToList();
            await db.RefreshTokens.Where(t => goneIds.Contains(t.UserId)).ExecuteDeleteAsync(ct);
        }
        finally
        {
            Gate.Release();
        }
    }

    /// <summary>The account of someone TonneOS has just let in.</summary>
    public async Task<User> SignInAsync(TonneosPerson person, CancellationToken ct)
    {
        await Gate.WaitAsync(ct);
        try
        {
            var user = await UpsertAsync(person, ct);
            await KeepOnePrimaryAsync(ct);
            await db.SaveChangesAsync(ct);
            return user;
        }
        finally
        {
            Gate.Release();
        }
    }

    /// <summary>Closes every session a person has here, on any device.</summary>
    public Task SignOutAsync(string id, CancellationToken ct)
    {
        var subject = SubjectOf(id);
        return db.RefreshTokens.Where(t => t.User.OidcSubject == subject).ExecuteDeleteAsync(ct);
    }

    private async Task<User> UpsertAsync(TonneosPerson person, CancellationToken ct)
    {
        var subject = SubjectOf(person.Id);
        var user = await db.Users.FirstOrDefaultAsync(u => u.OidcSubject == subject, ct);
        if (user is null)
        {
            user = new User
            {
                Username = person.Id,
                Email = $"{person.Id}@tonneos.local",
                // Never told to anyone: the way in is TonneOS.
                PasswordHash = auth.HashPassword(OidcFlowStore.NewToken()),
                OidcSubject = subject,
                CreatedAt = DateTime.UtcNow
            };
            db.Users.Add(user);
        }
        user.FirstName = string.IsNullOrWhiteSpace(person.Name) ? person.Id : Shorten(person.Name.Trim());
        user.LastName = null;
        user.Role = person.Admin ? "Admin" : "User";
        user.IsActive = true;
        if (!person.Admin) user.IsPrimaryAdmin = false;
        return user;
    }

    private static string Shorten(string name) => name.Length <= 100 ? name : name[..100];

    /// <summary>Exactly one primary admin, whoever TonneOS says administers.</summary>
    private async Task KeepOnePrimaryAsync(CancellationToken ct)
    {
        // Saved first: the query below has to see who has just come or gone.
        await db.SaveChangesAsync(ct);
        var admins = await db.Users
            .Where(u => u.IsActive && u.Role == "Admin")
            .OrderByDescending(u => u.IsPrimaryAdmin).ThenBy(u => u.CreatedAt).ThenBy(u => u.Username)
            .ToListAsync(ct);
        for (var i = 0; i < admins.Count; i++) admins[i].IsPrimaryAdmin = i == 0;
    }
}

/// <summary>
/// Refuses what TonneOS decides for Photonne: accounts, passwords and two-step
/// verification. What needs the request body (a rename, a role) is refused in
/// <c>UsersEndpoint</c> instead. No-op outside TonneOS.
/// </summary>
public sealed partial class TonneosGuardMiddleware(RequestDelegate next, IOptions<TonneosOptions> options)
{
    [GeneratedRegex(@"^(POST /api/users|DELETE /api/users/[^/]+|POST /api/users/[^/]+/(reset-password|promote-to-primary|change-password|delete-account)|POST /api/auth/login|POST /api/auth/totp/.+)/?$", RegexOptions.IgnoreCase)]
    private static partial Regex Blocked();

    public Task InvokeAsync(HttpContext context)
    {
        if (!options.Value.Enabled || !Blocked().IsMatch($"{context.Request.Method} {context.Request.Path}"))
            return next(context);
        context.Response.StatusCode = StatusCodes.Status403Forbidden;
        return context.Response.WriteAsJsonAsync(
            CreateBlockedProblem(), options: null, contentType: "application/problem+json", context.RequestAborted);
    }

    /// <summary>The 403 body; the <c>tonneos</c> extension tells it apart from a permission error.</summary>
    public static ProblemDetails CreateBlockedProblem()
    {
        var problem = new ProblemDetails
        {
            Status = StatusCodes.Status403Forbidden,
            Title = "Esto se cambia en TonneOS",
            Detail = "Las cuentas de Fotos son las de TonneOS: se crean, se cambian y se quitan allí."
        };
        problem.Extensions["tonneos"] = true;
        return problem;
    }
}
