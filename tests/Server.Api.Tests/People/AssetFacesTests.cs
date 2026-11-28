using System.Net.Http.Json;
using Pgvector;
using Photonne.Server.Api.Shared.Models;
using Photonne.Server.Api.Tests.Infrastructure;

namespace Photonne.Server.Api.Tests.People;

/// <summary>
/// Las caras de una foto llegan con el nombre de la persona y el de la
/// sugerencia, para que el visor no pida cada persona por separado.
/// </summary>
public sealed class AssetFacesTests : IntegrationTestBase
{
    public AssetFacesTests(PhotonneApiFactory factory) : base(factory) { }

    private sealed record FaceBody(
        Guid Id, Guid? PersonId, Guid? SuggestedPersonId, string? PersonName, string? SuggestedPersonName);

    [Fact]
    public async Task Faces_CarryTheNamesOfThePersonAndTheSuggestion()
    {
        var (alice, client) = await CreateAuthenticatedUserAsync();

        var (assetId, named, suggested, unnamed, orphan, ana, luis) = await WithDbContextAsync(async db =>
        {
            var ana = new Person { OwnerId = alice.Id, Name = "Ana" };
            var luis = new Person { OwnerId = alice.Id, Name = "Luis" };
            var noName = new Person { OwnerId = alice.Id };
            db.People.AddRange(ana, luis, noName);

            var name = $"{Guid.NewGuid():N}.jpg";
            var asset = new Asset
            {
                FileName = name,
                FullPath = $"/assets/users/{alice.Username}/{name}",
                FileSize = 1,
                Checksum = Guid.NewGuid().ToString("N") + Guid.NewGuid().ToString("N"),
                Type = AssetType.Image,
                Extension = "jpg",
                FileCreatedAt = DateTime.UtcNow,
                FileModifiedAt = DateTime.UtcNow,
                OwnerId = alice.Id
            };
            Face NewFace(float x)
            {
                var face = new Face
                {
                    Asset = asset,
                    BoundingBoxX = x, BoundingBoxY = 0.1f, BoundingBoxW = 0.2f, BoundingBoxH = 0.2f,
                    Confidence = 0.99f,
                    Embedding = new Vector(new float[512])
                };
                db.Faces.Add(face);
                return face;
            }

            var named = NewFace(0.0f);
            var suggested = NewFace(0.3f);
            var unnamed = NewFace(0.6f);
            var orphan = NewFace(0.9f); // sin asignación del usuario
            db.UserFaceAssignments.AddRange(
                new UserFaceAssignment { Face = named, UserId = alice.Id, PersonId = ana.Id },
                new UserFaceAssignment { Face = suggested, UserId = alice.Id, SuggestedPerson = luis, SuggestedDistance = 0.3f },
                new UserFaceAssignment { Face = unnamed, UserId = alice.Id, PersonId = noName.Id });
            await db.SaveChangesAsync();
            return (asset.Id, named.Id, suggested.Id, unnamed.Id, orphan.Id, ana.Id, luis.Id);
        });

        var faces = (await client.GetFromJsonAsync<List<FaceBody>>($"/api/assets/{assetId}/faces"))!
            .ToDictionary(f => f.Id);

        Assert.Equal(4, faces.Count);
        Assert.Equal(ana, faces[named].PersonId);
        Assert.Equal("Ana", faces[named].PersonName);
        Assert.Null(faces[named].SuggestedPersonName);

        Assert.Null(faces[suggested].PersonName);
        Assert.Equal(luis, faces[suggested].SuggestedPersonId);
        Assert.Equal("Luis", faces[suggested].SuggestedPersonName);

        Assert.NotNull(faces[unnamed].PersonId);
        Assert.Null(faces[unnamed].PersonName);

        Assert.Null(faces[orphan].PersonId);
        Assert.Null(faces[orphan].PersonName);
        Assert.Null(faces[orphan].SuggestedPersonName);
    }
}
