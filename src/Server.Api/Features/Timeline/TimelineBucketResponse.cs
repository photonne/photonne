namespace Photonne.Server.Api.Features.Timeline;

/// <summary>
/// One calendar month of the timeline skeleton: how many visible assets the
/// requesting user has in that month. The full bucket list is small (a few
/// bytes per month of library history), so the client fetches it in one
/// request and reserves scroll height for every month before any asset data
/// arrives — see docs/development/features/timeline-buckets.md.
/// </summary>
public class TimelineBucketResponse
{
    /// <summary>Calendar month key, "yyyy-MM" (e.g. "2026-06").</summary>
    public string Key { get; set; } = "";

    /// <summary>
    /// Number of visible assets whose CapturedAt falls in that month. Must
    /// always equal the item count returned by /api/assets/timeline/buckets/{key}
    /// — clients reserve skeleton heights from it.
    /// </summary>
    public int Count { get; set; }

    /// <summary>
    /// With <c>?includeDays=true</c>, the days of the month that have assets,
    /// newest first, each with its count (they add up to <see cref="Count"/>).
    /// A client grouping by day sizes a month not loaded yet from them: each
    /// day starts its own row under its own heading. Null when not asked.
    /// </summary>
    public List<TimelineDayCount>? Days { get; set; }
}

/// <summary>One day of a month: its day of the month (1–31) and how many
/// visible assets were captured on it.</summary>
public sealed record TimelineDayCount(int Day, int Count);
