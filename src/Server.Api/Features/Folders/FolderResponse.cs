namespace Photonne.Server.Api.Features.Folders;

public class FolderResponse
{
    public Guid Id { get; set; }
    public string Path { get; set; } = string.Empty;
    public string Name { get; set; } = string.Empty;
    public Guid? ParentFolderId { get; set; }
    public DateTime CreatedAt { get; set; }
    public int AssetCount { get; set; }
    // La portada: la foto elegida a mano (HasCustomCover) o, si no hay, la más
    // reciente de la carpeta. Los clientes pintan la portada con este id.
    public Guid? FirstAssetId { get; set; }
    // True cuando FirstAssetId es una portada elegida a mano y no la automática.
    public bool HasCustomCover { get; set; }
    public List<Guid> PreviewAssetIds { get; set; } = new();
    public bool IsShared { get; set; }
    public bool IsOwner { get; set; }
    // True when the requesting user may move/upload assets into this folder
    // (own personal space, admin over a shared folder, or a Write grant on the
    // folder or any ancestor). Mirrors CanWriteFolderAsync. Used to offer only
    // writable folders as move destinations in the client picker.
    public bool CanWrite { get; set; }
    // True when the requesting user may delete this folder (and trash the
    // assets inside it). Mirrors CanDeleteFolderAsync. Clients gate "Delete"
    // on it instead of guessing from IsOwner.
    public bool CanDelete { get; set; }
    public int SharedWithCount { get; set; }
    public Guid? ExternalLibraryId { get; set; }

    // Per-user opt-out: true when the requesting user has excluded this shared
    // folder from their own discovery surfaces (timeline, memories, search, smart
    // albums…) while keeping it browsable/administrable here. See
    // AllowedFolderCache.ExcludedFoldersSettingKey.
    //
    // Not "ExcludedFromTimeline" any more: it never was only the timeline, and
    // the name is a large part of why memories and search spent a while ignoring
    // it.
    public bool ExcludedFromDiscovery { get; set; }

    // The requesting user's own pin (FolderPins); null when not pinned. Pins are
    // personal, like album pins: Colecciones mixes both in "Fijados", ordered by
    // PinPosition on the client (the user's own order, shared with album pins).
    public bool IsPinned { get; set; }
    public DateTime? PinnedAt { get; set; }
    public int? PinPosition { get; set; }

    public List<FolderResponse> SubFolders { get; set; } = new();
}

public class SetFolderCoverRequest
{
    public Guid AssetId { get; set; }
}

public class FolderCoverResponse
{
    public Guid FolderId { get; set; }
    // La portada que se ve ahora: la elegida o, tras quitarla, la automática.
    public Guid? FirstAssetId { get; set; }
    public bool HasCustomCover { get; set; }
}

public class FolderPinResponse
{
    public Guid FolderId { get; set; }
    public bool IsPinned { get; set; }
    public DateTime? PinnedAt { get; set; }
}

public class DiscoveryVisibilityRequest
{
    // true  => include this folder in my timeline/memories/search (default)
    // false => I only administer it; keep it out of my own surfaces.
    public bool Included { get; set; }
}
