using System.Net;
using Microsoft.AspNetCore.HttpOverrides;

namespace Photonne.Server.Api.Shared.Extensions;

/// <summary>
/// Which proxies may tell the server the client's real address and scheme
/// through <c>X-Forwarded-For</c> / <c>X-Forwarded-Proto</c>.
/// <para>
/// ASP.NET Core trusts only loopback by default, but a self-hosted reverse
/// proxy almost never sits on loopback: it is another container on the Docker
/// network (172.16.0.0/12) or another machine on the LAN. With the default,
/// the headers were ignored, so the OIDC redirect URI and shared links came
/// out as <c>http://</c>, the session cookies lost <c>Secure</c>,
/// <c>HTTPS_REDIRECT</c> looped, and every visitor shared the proxy's IP in
/// the per-IP rate limits.
/// </para>
/// <para>
/// By default the private ranges are trusted: a client that reaches the
/// server directly from the internet has a public address, so it still can't
/// forge its IP or scheme. <c>TrustedProxies</c> (<c>TRUSTED_PROXIES</c> in
/// the compose) replaces that list with explicit addresses and CIDR ranges.
/// </para>
/// </summary>
public static class ForwardedHeadersSetup
{
    public const string ConfigKey = "TrustedProxies";

    /// <summary>
    /// Loopback, RFC 1918, CGNAT (Tailscale and similar), IPv6 unique-local
    /// and IPv6 loopback.
    /// </summary>
    public static readonly string[] DefaultTrustedNetworks =
    [
        "127.0.0.0/8",
        "10.0.0.0/8",
        "172.16.0.0/12",
        "192.168.0.0/16",
        "100.64.0.0/10",
        "::1/128",
        "fc00::/7",
    ];

    public static ForwardedHeadersOptions Build(string? trustedProxies)
    {
        var options = new ForwardedHeadersOptions
        {
            ForwardedHeaders = ForwardedHeaders.XForwardedFor | ForwardedHeaders.XForwardedProto,
        };
        options.KnownIPNetworks.Clear();
        options.KnownProxies.Clear();

        var entries = string.IsNullOrWhiteSpace(trustedProxies)
            ? DefaultTrustedNetworks
            : trustedProxies.Split([',', ';', ' '], StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);

        foreach (var entry in entries)
        {
            if (entry.Contains('/'))
            {
                if (!System.Net.IPNetwork.TryParse(entry, out var network))
                    throw new InvalidOperationException(
                        $"{ConfigKey}: '{entry}' is not a valid CIDR range (e.g. 172.16.0.0/12).");
                options.KnownIPNetworks.Add(network);
            }
            else
            {
                if (!IPAddress.TryParse(entry, out var address))
                    throw new InvalidOperationException(
                        $"{ConfigKey}: '{entry}' is not a valid IP address or CIDR range.");
                options.KnownProxies.Add(address);
            }
        }

        return options;
    }
}
