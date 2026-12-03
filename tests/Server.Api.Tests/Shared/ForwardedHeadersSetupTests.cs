using System.Net;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.TestHost;
using Microsoft.Extensions.Hosting;
using Photonne.Server.Api.Shared.Extensions;

namespace Photonne.Server.Api.Tests.Shared;

/// <summary>
/// The server believes <c>X-Forwarded-For</c>/<c>X-Forwarded-Proto</c> only
/// from trusted proxies: by default any private address (a reverse proxy in
/// another container or on the LAN), never a public one.
/// </summary>
public sealed class ForwardedHeadersSetupTests
{
    [Theory]
    [InlineData("172.18.0.5")]       // another container on the compose network
    [InlineData("192.168.1.20")]     // a proxy elsewhere on the LAN
    [InlineData("10.0.0.2")]
    [InlineData("100.100.1.1")]      // Tailscale
    [InlineData("127.0.0.1")]
    [InlineData("::ffff:172.18.0.5")] // the same container seen by a dual-stack socket
    [InlineData("fd7a:115c:a1e0::1")]
    public async Task ByDefault_APrivateProxy_IsBelieved(string proxy)
    {
        var (scheme, ip) = await SendAsync(trustedProxies: null, remote: proxy);

        Assert.Equal("https", scheme);
        Assert.Equal("203.0.113.7", ip);
    }

    [Theory]
    [InlineData("203.0.113.50")]
    [InlineData("8.8.8.8")]
    [InlineData("2001:db8::1")]
    public async Task ByDefault_APublicClient_CannotForgeItsAddressOrScheme(string remote)
    {
        var (scheme, ip) = await SendAsync(trustedProxies: null, remote: remote);

        Assert.Equal("http", scheme);
        Assert.Equal(IPAddress.Parse(remote).ToString(), ip);
    }

    [Fact]
    public async Task AnExplicitList_ReplacesTheDefaults()
    {
        const string list = "10.1.2.3, 192.168.50.0/24";

        Assert.Equal("https", (await SendAsync(list, "10.1.2.3")).Scheme);
        Assert.Equal("https", (await SendAsync(list, "192.168.50.9")).Scheme);
        Assert.Equal("http", (await SendAsync(list, "172.18.0.5")).Scheme);
    }

    [Theory]
    [InlineData("not-an-ip")]
    [InlineData("10.0.0.0/99")]
    public void AnInvalidEntry_FailsAtStartup(string list)
    {
        var error = Assert.Throws<InvalidOperationException>(() => ForwardedHeadersSetup.Build(list));
        Assert.Contains(ForwardedHeadersSetup.ConfigKey, error.Message);
    }

    private static async Task<(string Scheme, string Ip)> SendAsync(string? trustedProxies, string remote)
    {
        using var host = await new HostBuilder()
            .ConfigureWebHost(web => web
                .UseTestServer()
                .Configure(app =>
                {
                    app.Use((context, next) =>
                    {
                        context.Connection.RemoteIpAddress = IPAddress.Parse(remote);
                        return next(context);
                    });
                    app.UseForwardedHeaders(ForwardedHeadersSetup.Build(trustedProxies));
                    app.Run(context => context.Response.WriteAsync(
                        $"{context.Request.Scheme} {context.Connection.RemoteIpAddress}"));
                }))
            .StartAsync();

        var request = new HttpRequestMessage(HttpMethod.Get, "/");
        request.Headers.Add("X-Forwarded-For", "203.0.113.7");
        request.Headers.Add("X-Forwarded-Proto", "https");
        var response = await host.GetTestClient().SendAsync(request);
        var parts = (await response.Content.ReadAsStringAsync()).Split(' ');
        return (parts[0], parts[1]);
    }
}
