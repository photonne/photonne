using Microsoft.AspNetCore.Http.HttpResults;

namespace Photonne.Server.Api.Shared.Dtos;

/// <summary>One id of a batch that didn't go through, and why: the
/// <see cref="ApiError.Code"/> the single-item endpoint would have answered
/// (<c>album_not_found</c>, <c>owner_cannot_leave</c>…), or <c>forbidden</c>,
/// <c>not_found</c> or <c>failed</c> when it answers without one.</summary>
public sealed record BatchFailure(Guid Id, string Code);

/// <summary>What a batch did, id by id. A failure doesn't stop the rest, so a
/// client can say "4 of 5" and keep the failed ones selected.</summary>
public sealed record BatchResult(List<Guid> Succeeded, List<BatchFailure> Failed);

public static class BatchResults
{
    /// <summary>Most ids one batch takes; more is a 400.</summary>
    public const int MaxItems = 1000;

    /// <summary>Null when a single-item result is a success; otherwise the
    /// code to report for that id.</summary>
    public static string? FailureCode(IResult result) => result switch
    {
        IStatusCodeHttpResult { StatusCode: >= 200 and < 300 } => null,
        IValueHttpResult { Value: ApiError error } => error.Code,
        ForbidHttpResult => "forbidden",
        IStatusCodeHttpResult { StatusCode: 404 } => "not_found",
        IStatusCodeHttpResult { StatusCode: 403 } => "forbidden",
        _ => "failed",
    };

    /// <summary>Runs <paramref name="action"/> on each id, one after another,
    /// and records how each went. An exception fails that id, not the batch.</summary>
    public static async Task<BatchResult> RunAsync(
        IEnumerable<Guid> ids,
        Func<Guid, Task<IResult>> action,
        CancellationToken ct)
    {
        var result = new BatchResult(new List<Guid>(), new List<BatchFailure>());
        foreach (var id in ids.Distinct())
        {
            ct.ThrowIfCancellationRequested();
            string? code;
            try
            {
                code = FailureCode(await action(id));
            }
            catch (OperationCanceledException) when (ct.IsCancellationRequested)
            {
                throw;
            }
            catch (Exception)
            {
                code = "failed";
            }
            if (code == null) result.Succeeded.Add(id);
            else result.Failed.Add(new BatchFailure(id, code));
        }
        return result;
    }
}
