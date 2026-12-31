using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Photonne.Server.Api.Features.Share;
using Photonne.Server.Api.Shared.Services;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.Auth;

/// <summary>Photonne as the Fotos of a TonneOS: its accounts, its tickets, and what is no longer changed here.</summary>
[Collection(IntegrationCollection.Name)]
public class TonneosTests : IntegrationTestBase
{
    private const string Key = "tonneos-test-key-0123456789abcdefghij";

    public TonneosTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record Config(bool Enabled);
    private sealed record TicketBody(string Ticket);
    private sealed record Session(string Token, string RefreshToken, UserBody User);
    private sealed record UserBody(Guid Id, string Username, string? FirstName, string Role, bool IsPrimaryAdmin);
    private sealed record Row(string Username, string Role, bool IsActive, bool IsPrimaryAdmin);

    private WebApplicationFactory<Program> Host() =>
        Factory.WithWebHostBuilder(b => b.UseSetting("Tonneos:Key", Key));

    private static HttpClient Tonneos(WebApplicationFactory<Program> host, string? key = Key)
    {
        var client = host.CreateClient();
        if (key is not null) client.DefaultRequestHeaders.Add("X-Tonneos-Key", key);
        return client;
    }

    private static Task<HttpResponseMessage> Sync(HttpClient client, params object[] people) =>
        client.PutAsJsonAsync("/api/tonneos/people", new { people });

    private static async Task<Session> EnterAsync(HttpClient tonneos, HttpClient browser, string id, string name, bool admin)
    {
        var ticket = await (await tonneos.PostAsJsonAsync("/api/tonneos/ticket", new { id, name, admin })).Content.ReadFromJsonAsync<TicketBody>();
        var body = new { ticket = ticket!.Ticket, deviceId = $"dev-{id}", refreshTokenInCookie = false };
        var response = await browser.PostAsJsonAsync("/api/auth/oidc/exchange", body);
        response.EnsureSuccessStatusCode();
        // One use.
        Assert.Equal(HttpStatusCode.Unauthorized, (await browser.PostAsJsonAsync("/api/auth/oidc/exchange", body)).StatusCode);
        return (await response.Content.ReadFromJsonAsync<Session>())!;
    }

    private Task<List<Row>> AccountsAsync() => WithDbContextAsync(db => db.Users
        .Where(u => u.OidcSubject != null).OrderBy(u => u.Username)
        .Select(u => new Row(u.Username, u.Role, u.IsActive, u.IsPrimaryAdmin)).ToListAsync());

    [Fact]
    public async Task Off_without_a_key()
    {
        var client = Tonneos(Factory);
        Assert.False((await client.GetFromJsonAsync<Config>("/api/tonneos"))!.Enabled);
        Assert.Equal(HttpStatusCode.NotFound, (await Sync(client, new { id = "ana", name = "Ana", admin = true })).StatusCode);
        Assert.Equal(HttpStatusCode.NotFound,
            (await client.PostAsJsonAsync("/api/tonneos/ticket", new { id = "ana", name = "Ana", admin = true })).StatusCode);
    }

    [Theory]
    [InlineData(null)]
    [InlineData("tonneos-test-key-0123456789abcdefghiJ")]
    public async Task Only_whoever_has_the_key_is_heard(string? key)
    {
        await using var host = Host();
        var client = Tonneos(host, key);
        Assert.True((await client.GetFromJsonAsync<Config>("/api/tonneos"))!.Enabled);
        var ana = new { id = "ana", name = "Ana", admin = true };
        Assert.Equal(HttpStatusCode.Unauthorized, (await Sync(client, ana)).StatusCode);
        Assert.Equal(HttpStatusCode.Unauthorized, (await client.PostAsJsonAsync("/api/tonneos/ticket", ana)).StatusCode);
        Assert.Equal(HttpStatusCode.Unauthorized, (await client.PostAsync("/api/tonneos/people/ana/sign-out", null)).StatusCode);
        Assert.Empty(await AccountsAsync());
    }

    [Fact]
    public async Task Under_the_address_of_TonneOS_everything_hangs_from_its_folder()
    {
        await using var host = Host();
        var tonneos = Tonneos(host);
        Assert.True((await tonneos.GetFromJsonAsync<Config>("/fotos/api/tonneos"))!.Enabled);
        var ticket = await (await tonneos.PostAsJsonAsync("/api/tonneos/ticket", new { id = "ana", name = "Ana", admin = true })).Content.ReadFromJsonAsync<TicketBody>();
        var response = await host.CreateClient().PostAsJsonAsync("/fotos/api/auth/oidc/exchange",
            new { ticket = ticket!.Ticket, deviceId = "dev", refreshTokenInCookie = true });
        response.EnsureSuccessStatusCode();
        var cookies = response.Headers.GetValues("Set-Cookie").ToList();
        Assert.Contains(cookies, c => c.StartsWith("photonne_refresh=") && c.Contains("path=/fotos/api/auth;"));
        Assert.Contains(cookies, c => c.StartsWith("photonne_media=") && c.Contains("path=/fotos/api;"));

        var context = new DefaultHttpContext { Request = { Scheme = "https", Host = new HostString("nas.example.com"), PathBase = "/fotos" } };
        using var scope = host.Services.CreateScope();
        Assert.Equal("https://nas.example.com/fotos", await CreateShareEndpoint.ResolvePublicBaseUrlAsync(scope.ServiceProvider.GetRequiredService<SettingsService>(), context));
    }

    [Theory]
    [InlineData("..")]
    [InlineData("../ana")]
    [InlineData("")]
    public async Task An_id_that_is_not_a_folder_name_is_refused(string id)
    {
        await using var host = Host();
        Assert.Equal(HttpStatusCode.BadRequest, (await Sync(Tonneos(host), new { id, name = "Ana", admin = true })).StatusCode);
    }

    [Fact]
    public async Task The_accounts_are_the_ones_TonneOS_says()
    {
        await using var host = Host();
        var tonneos = Tonneos(host);
        object ana = new { id = "ana", name = "Ana Puig", admin = true }, leo = new { id = "leo", name = "Leo", admin = false };

        // Twice: it is sent again whenever TonneOS starts.
        Assert.Equal(HttpStatusCode.NoContent, (await Sync(tonneos, ana, leo)).StatusCode);
        Assert.Equal(HttpStatusCode.NoContent, (await Sync(tonneos, ana, leo)).StatusCode);
        Assert.Equal([new("ana", "Admin", true, true), new("leo", "User", true, false)], await AccountsAsync());

        var browser = host.CreateClient();
        var session = await EnterAsync(tonneos, browser, "ana", "Ana Puig", admin: true);
        Assert.Equal(("ana", "Ana Puig", "Admin", true),
            (session.User.Username, session.User.FirstName, session.User.Role, session.User.IsPrimaryAdmin));

        // Ana leaves and Leo administers: her account closes with its session, and keeps its identity.
        await Sync(tonneos, new { id = "leo", name = "Leo", admin = true });
        Assert.Equal([new("ana", "Admin", false, false), new("leo", "Admin", true, true)], await AccountsAsync());
        Assert.Equal(HttpStatusCode.Unauthorized, (await browser.PostAsJsonAsync("/api/auth/refresh",
            new { refreshToken = session.RefreshToken, deviceId = "dev-ana" })).StatusCode);

        await Sync(tonneos, ana, leo);
        Assert.Equal(session.User.Id, (await EnterAsync(tonneos, browser, "ana", "Ana Puig", admin: true)).User.Id);
        Assert.Single(await AccountsAsync(), a => a.IsPrimaryAdmin);
    }

    [Fact]
    public async Task Signing_out_closes_only_that_persons_sessions()
    {
        await using var host = Host();
        var tonneos = Tonneos(host);
        var browser = host.CreateClient();
        var ana = await EnterAsync(tonneos, browser, "ana", "Ana", admin: true);
        var leo = await EnterAsync(tonneos, browser, "leo", "Leo", admin: false);

        Assert.Equal(HttpStatusCode.NoContent, (await tonneos.PostAsync("/api/tonneos/people/ana/sign-out", null)).StatusCode);

        async Task<HttpStatusCode> Refresh(string token, string device) => (await browser.PostAsJsonAsync("/api/auth/refresh",
            new { refreshToken = token, deviceId = device })).StatusCode;
        Assert.Equal(HttpStatusCode.Unauthorized, await Refresh(ana.RefreshToken, "dev-ana"));
        Assert.Equal(HttpStatusCode.OK, await Refresh(leo.RefreshToken, "dev-leo"));
    }

    [Fact]
    public async Task What_TonneOS_decides_is_not_changed_here()
    {
        await using var host = Host();
        var tonneos = Tonneos(host);
        await Sync(tonneos, new { id = "ana", name = "Ana", admin = true }, new { id = "leo", name = "Leo", admin = false });
        var admin = host.CreateClient();
        var ana = await EnterAsync(tonneos, host.CreateClient(), "ana", "Ana", admin: true);
        admin.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", ana.Token);
        var leo = await WithDbContextAsync(db => db.Users.Where(u => u.Username == "leo").Select(u => u.Id).FirstAsync());

        HttpResponseMessage[] refused =
        [
            await admin.PostAsJsonAsync("/api/users", new { username = "eva", email = "eva@x.test", password = "Secreta-1234!" }),
            await admin.DeleteAsync($"/api/users/{leo}"),
            await admin.PutAsJsonAsync($"/api/users/{leo}", new { role = "Admin" }),
            await admin.PutAsJsonAsync($"/api/users/{leo}", new { username = "leon" }),
            await admin.PutAsJsonAsync("/api/users/me", new { username = "anna", email = "ana@tonneos.local" }),
            await admin.PostAsJsonAsync($"/api/users/{leo}/reset-password", new { newPassword = "Secreta-1234!" }),
            await admin.PostAsJsonAsync("/api/users/me/change-password", new { currentPassword = "a", newPassword = "Secreta-1234!" }),
            await admin.PostAsJsonAsync("/api/users/me/delete-account", new { password = "a" }),
            await admin.PostAsync("/api/auth/totp/setup", null),
            await admin.PostAsJsonAsync("/api/auth/login",
                new { username = PhotonneApiFactory.AdminUsername, password = PhotonneApiFactory.AdminPassword, deviceId = "d" }),
        ];
        Assert.All(refused, r => Assert.Equal(HttpStatusCode.Forbidden, r.StatusCode));

        // The quota is Photonne's: the form sends the rest of the account unchanged.
        var quota = await admin.PutAsJsonAsync($"/api/users/{leo}",
            new { username = "leo", email = "leo@tonneos.local", firstName = "Leo", lastName = "", role = "User", isActive = true, storageQuotaBytes = 1000 });
        Assert.Equal(HttpStatusCode.OK, quota.StatusCode);
    }
}
