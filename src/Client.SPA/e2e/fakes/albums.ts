import type { Page, Route } from '@playwright/test';
import type {
	AlbumPermissionDto,
	AlbumResponse,
	FolderResponse,
	PeoplePageResponse,
	ShareLinkResponse,
	ShareableUserDto,
	SmartRuleNode,
	TimelineResponse
} from '../../src/lib/api/generated/types.gen';
import type { FakeContext, FakeHandler } from '../fake-api';
import { library } from '../fake-api';

/*
 * Albums and folders, with state: every write changes what later reads
 * return, and the requests a test cares about are recorded in `log`.
 */

const ME = '00000000-0000-0000-0000-000000000001';

/** A library item as the API sends it (TimelineResponse). */
function asset(item: ReturnType<typeof library.items>[number]): TimelineResponse {
	return {
		...item,
		fullPath: `/assets/users/ana/${item.fileName}`,
		fileSize: 3_400_000,
		fileModifiedAt: item.fileCreatedAt,
		extension: '.jpg',
		scannedAt: item.fileCreatedAt,
		checksum: `sum-${item.id}`,
		hasExif: true,
		hasThumbnails: true,
		syncStatus: 'Synced',
		deletedAt: null,
		isArchived: false,
		isFileMissing: false,
		isReadOnly: false
	} as TimelineResponse;
}

function album(overrides: Partial<AlbumResponse> & Pick<AlbumResponse, 'id' | 'name'>) {
	return {
		description: null,
		createdAt: '2026-01-01T00:00:00Z',
		updatedAt: '2026-01-01T00:00:00Z',
		assetCount: 0,
		coverThumbnailUrl: null,
		previewThumbnailUrls: [],
		isOwner: true,
		isShared: false,
		sharedWithCount: 0,
		canRead: true,
		canWrite: true,
		canDelete: true,
		canManagePermissions: true,
		hasActiveShareLink: false,
		isPinned: false,
		pinnedAt: null,
		pinPosition: null,
		kind: 'Manual',
		...overrides
	} satisfies AlbumResponse;
}

function folder(
	overrides: Partial<FolderResponse> & Pick<FolderResponse, 'id' | 'name' | 'path'>
): FolderResponse {
	return {
		parentFolderId: null,
		createdAt: '2026-01-01T00:00:00Z',
		assetCount: 0,
		firstAssetId: null,
		previewAssetIds: [],
		hasCustomCover: false,
		isShared: false,
		isOwner: true,
		canWrite: true,
		canDelete: true,
		sharedWithCount: 0,
		externalLibraryId: null,
		excludedFromDiscovery: false,
		isPinned: false,
		pinnedAt: null,
		pinPosition: null,
		subFolders: [],
		...overrides
	};
}

export interface AlbumsState {
	albums: AlbumResponse[];
	/** Album id → asset ids in album order. */
	members: Record<string, string[]>;
	/** Album id → what was taken out of it, newest removal first, with its old place. */
	removed: Record<string, { assetId: string; index: number; removedAt: string }[]>;
	rules: Record<string, SmartRuleNode>;
	permissions: Record<string, AlbumPermissionDto[]>;
	links: ShareLinkResponse[];
	folders: FolderResponse[];
	/** Folder id → asset ids. */
	folderAssets: Record<string, string[]>;
	/** Requests worth asserting on, as "METHOD path" plus their body. */
	log: { call: string; body?: unknown }[];
}

const allAssets = () =>
	new Map(
		library.buckets.flatMap((bucket) => library.items(bucket.key)).map((item) => [item.id, item])
	);

function seed(): AlbumsState {
	const september = library.items('2026-09').map((item) => item.id);
	const june = library.items('2026-06').map((item) => item.id);
	return {
		albums: [
			album({
				id: 'album-1',
				name: 'Vacaciones',
				description: 'Verano en la costa',
				updatedAt: '2026-09-20T10:00:00Z',
				assetCount: 6,
				coverThumbnailUrl: '/api/assets/2026-09-0/thumbnail?size=Medium',
				isPinned: true,
				pinnedAt: '2026-09-01T00:00:00Z'
			}),
			album({
				id: 'album-2',
				name: 'Perros',
				kind: 'Smart',
				updatedAt: '2026-08-01T00:00:00Z',
				assetCount: 4,
				coverThumbnailUrl: '/api/assets/2026-08-1/thumbnail?size=Medium'
			}),
			album({
				id: 'album-3',
				name: 'Boda de Lucía',
				isOwner: false,
				isShared: true,
				canWrite: false,
				canDelete: false,
				canManagePermissions: false,
				createdAt: '2025-04-12T00:00:00Z',
				updatedAt: '2026-05-01T00:00:00Z',
				assetCount: 3
			})
		],
		removed: {},
		members: {
			'album-1': september.slice(0, 6),
			'album-2': library
				.items('2026-08')
				.slice(0, 4)
				.map((item) => item.id),
			'album-3': june.slice(0, 3)
		},
		rules: {
			'album-2': {
				op: 'AND',
				conditions: [
					{ type: 'object', labels: ['dog'], match: 'any' },
					{ type: 'not', condition: { type: 'mediaType', mediaType: 'Video' } }
				]
			}
		},
		permissions: {
			'album-1': [
				{
					id: 'perm-1',
					userId: 'user-luis',
					username: 'luis',
					email: 'luis@photonne.test',
					canRead: true,
					canWrite: false,
					canDelete: false,
					canManagePermissions: false,
					grantedAt: '2026-02-01T00:00:00Z',
					grantedByUserId: ME
				}
			]
		},
		links: [],
		folders: [
			folder({
				id: 'folder-1',
				name: 'Camera',
				path: '/assets/users/ana/Camera',
				assetCount: 20,
				previewAssetIds: june.slice(0, 1),
				hasCustomCover: false
			}),
			folder({
				id: 'folder-2',
				name: '2025',
				path: '/assets/users/ana/Camera/2025',
				parentFolderId: 'folder-1',
				assetCount: 5
			}),
			folder({
				id: 'folder-3',
				name: 'Documentos',
				path: '/assets/users/ana/Documentos'
			}),
			folder({
				id: 'folder-4',
				name: 'Familia',
				path: '/assets/shared/Familia',
				isShared: true,
				sharedWithCount: 2,
				canDelete: false
			}),
			// The server sends the home's trash as a top-level folder.
			folder({
				id: 'folder-trash',
				name: '_trash',
				path: '/assets/users/ana/_trash'
			})
		],
		folderAssets: {
			'folder-1': june.slice(0, 20),
			'folder-2': june.slice(20, 25),
			'folder-3': [],
			'folder-4': []
		},
		log: []
	};
}

const users: ShareableUserDto[] = [
	{ id: 'user-luis', username: 'luis', email: 'luis@photonne.test' },
	{ id: 'user-marta', username: 'marta', email: 'marta@photonne.test' }
];

const people: PeoplePageResponse = {
	total: 2,
	items: [
		{
			id: 'person-1',
			name: 'Lucía',
			coverFaceId: null,
			faceCount: 40,
			isHidden: false,
			createdAt: '2026-01-01T00:00:00Z',
			updatedAt: '2026-01-01T00:00:00Z',
			pendingSuggestionsCount: 0
		},
		{
			id: 'person-2',
			name: 'Pablo',
			coverFaceId: null,
			faceCount: 25,
			isHidden: false,
			createdAt: '2026-01-01T00:00:00Z',
			updatedAt: '2026-01-01T00:00:00Z',
			pendingSuggestionsCount: 0
		}
	]
};

const labels = [
	{ label: 'dog', assetCount: 12, coverAssetId: null },
	{ label: 'cat', assetCount: 3, coverAssetId: null }
];

function tree(folders: readonly FolderResponse[], counts: Record<string, string[]>) {
	const nodes = new Map(
		folders.map((f) => [f.id, { ...f, assetCount: counts[f.id]?.length ?? 0, subFolders: [] }])
	);
	const roots: FolderResponse[] = [];
	for (const node of nodes.values()) {
		const parent = node.parentFolderId ? nodes.get(node.parentFolderId) : undefined;
		if (parent) parent.subFolders.push(node);
		else roots.push(node);
	}
	return roots;
}

function stateOf(context: FakeContext): AlbumsState {
	return (context.state.albums ??= seed()) as AlbumsState;
}

const handle: FakeHandler = async (context) => {
	const { method, path, request, json, route } = context;
	if (
		!/^\/api\/(albums|folders|pins|share|users\/shareable|people|objects|scenes)(\/|$)/.test(path)
	)
		return false;
	const s = stateOf(context);
	const body = () => (request.postData() ? request.postDataJSON() : undefined);
	const parts = path.split('/').slice(2);
	const noContent = () => route.fulfill({ status: 204 }).then(() => true);
	const ok = (value: unknown) => json(200, value).then(() => true);
	const log = (extra?: unknown) => s.log.push({ call: `${method} ${path}`, body: extra });
	const assets = allAssets();

	// --- Catalogs used by the smart-rule editor and the share dialog ---
	if (path === '/api/users/shareable') return ok(users);
	if (path === '/api/people') return ok(people);
	if (path === '/api/objects/labels' || path === '/api/scenes/labels') return ok(labels);

	// --- The sidebar's "Pinned": one order across albums and folders ---
	const pinnedItems = () => [...s.albums, ...s.folders].filter((item) => item.isPinned);
	/** A new pin goes on top, as on the server. */
	const topPosition = () => {
		const positions = pinnedItems().flatMap((item) => item.pinPosition ?? []);
		return positions.length ? Math.min(...positions) - 1 : 0;
	};
	if (path === '/api/pins/order' && method === 'PUT') {
		const { pins } = body() as { pins: { kind: string; id: string }[] };
		log({ pins });
		pins.forEach((pin, index) => {
			const found = (pin.kind === 'album' ? s.albums : s.folders).find((i) => i.id === pin.id);
			if (found?.isPinned) found.pinPosition = index;
		});
		return noContent();
	}

	// --- Albums ---
	if (parts[0] === 'albums') {
		const [, id, sub, extra] = parts;
		const found = s.albums.find((a) => a.id === id);
		if (!id) {
			if (method === 'GET') return ok(s.albums);
			const { name, description, smartRule } = body();
			log({ name, description, smartRule });
			const created = album({
				id: `album-new-${s.albums.length + 1}`,
				name,
				description: description ?? null,
				kind: smartRule ? 'Smart' : 'Manual',
				updatedAt: '2026-10-08T00:00:00Z'
			});
			s.albums.push(created);
			s.members[created.id] = smartRule ? ['2026-09-1', '2026-09-2'] : [];
			if (smartRule) s.rules[created.id] = smartRule;
			return json(201, created).then(() => true);
		}
		if (id === 'preview') {
			log(body());
			return ok({ count: 7, sampleAssetIds: ['2026-09-3', '2026-09-4', '2026-09-5'] });
		}
		if (id === 'batch' && method === 'POST' && (sub === 'delete' || sub === 'leave')) {
			// As on the server: each album as its single endpoint would go.
			const { albumIds } = body() as { albumIds: string[] };
			log({ albumIds });
			const succeeded: string[] = [];
			const failed: { id: string; code: string }[] = [];
			for (const albumId of albumIds) {
				const target = s.albums.find((a) => a.id === albumId);
				const code = !target
					? 'album_not_found'
					: sub === 'delete' && !target.isOwner && !target.canDelete
						? 'forbidden'
						: sub === 'leave' && target.isOwner
							? 'owner_cannot_leave'
							: null;
				if (code) failed.push({ id: albumId, code });
				else {
					s.albums = s.albums.filter((a) => a.id !== albumId);
					succeeded.push(albumId);
				}
			}
			return ok({ succeeded, failed });
		}
		if (!found)
			return json(404, { error: 'Album not found', code: 'album_not_found' }).then(() => true);
		if (!sub) {
			if (method === 'GET') return ok(found);
			if (method === 'PUT') {
				const { name, description, smartRule } = body();
				log({ name, description, smartRule });
				Object.assign(found, { name, description });
				if (smartRule) s.rules[id] = smartRule;
				return ok(found);
			}
			if (method === 'DELETE') {
				log();
				if (!found.isOwner && !found.canDelete)
					return json(403, { error: 'Forbidden', code: 'forbidden' }).then(() => true);
				s.albums = s.albums.filter((a) => a.id !== id);
				return noContent();
			}
		}
		if (sub === 'convert-to-manual' && method === 'POST') {
			log();
			found.kind = 'Manual';
			delete s.rules[id];
			return ok(found);
		}
		if (sub === 'assets' && !extra && method === 'GET') {
			return ok(
				(s.members[id] ?? []).flatMap((a) => (assets.has(a) ? [asset(assets.get(a)!)] : []))
			);
		}
		if (sub === 'assets' && extra === 'batch') {
			const { assetIds } = body();
			log({ assetIds });
			s.members[id] = [...new Set([...(s.members[id] ?? []), ...assetIds])];
			found.assetCount = s.members[id].length;
			return ok({ added: assetIds.length, skipped: 0 });
		}
		if (sub === 'assets' && extra === 'remove') {
			const { assetIds } = body() as { assetIds: string[] };
			log({ assetIds });
			const members = s.members[id] ?? [];
			const removedAt = '2026-10-25T10:00:00Z';
			const taken = members.flatMap((a, index) =>
				assetIds.includes(a) ? [{ assetId: a, index, removedAt }] : []
			);
			s.members[id] = members.filter((a) => !assetIds.includes(a));
			s.removed[id] = [...taken, ...(s.removed[id] ?? [])];
			found.assetCount = s.members[id].length;
			return ok({ removed: taken.map((t) => t.assetId), skipped: assetIds.length - taken.length });
		}
		if (sub === 'assets' && extra === 'removed') {
			return ok(
				(s.removed[id] ?? []).map((r) => ({
					asset: asset(assets.get(r.assetId)!),
					removedAt: r.removedAt,
					removedByUserId: 'user-ana',
					removedByUsername: 'ana'
				}))
			);
		}
		if (sub === 'assets' && extra === 'restore') {
			const { assetIds } = body() as { assetIds: string[] };
			log({ assetIds });
			const back = (s.removed[id] ?? []).filter((r) => assetIds.includes(r.assetId));
			const members = [...(s.members[id] ?? [])];
			for (const r of [...back].sort((a, b) => a.index - b.index))
				members.splice(r.index, 0, r.assetId);
			s.members[id] = members;
			s.removed[id] = (s.removed[id] ?? []).filter((r) => !assetIds.includes(r.assetId));
			found.assetCount = members.length;
			return ok({ restored: back.map((r) => r.assetId), skipped: assetIds.length - back.length });
		}
		if (sub === 'assets' && method === 'DELETE') {
			log();
			s.members[id] = (s.members[id] ?? []).filter((a) => a !== extra);
			found.assetCount = s.members[id].length;
			return noContent();
		}
		if (sub === 'rule') return ok({ rule: s.rules[id], people: [], folders: [] });
		if (sub === 'cover') {
			const { assetId } = body();
			log({ assetId });
			found.coverThumbnailUrl = `/api/assets/${assetId}/thumbnail?size=Medium`;
			return ok(found);
		}
		if (sub === 'pin') {
			log();
			found.pinPosition = method === 'PUT' ? topPosition() : null;
			found.isPinned = method === 'PUT';
			found.pinnedAt = found.isPinned ? '2026-10-08T00:00:00Z' : null;
			return ok({ albumId: id, isPinned: found.isPinned, pinnedAt: found.pinnedAt });
		}
		if (sub === 'leave') {
			log();
			s.albums = s.albums.filter((a) => a.id !== id);
			return noContent();
		}
		if (sub === 'permissions') {
			const list = (s.permissions[id] ??= []);
			if (method === 'GET') return ok(list);
			if (method === 'DELETE') {
				log();
				s.permissions[id] = list.filter((p) => p.userId !== extra);
				return noContent();
			}
			const grant = body();
			log(grant);
			const user = users.find((u) => u.id === grant.userId)!;
			const permission: AlbumPermissionDto = {
				id: `perm-${grant.userId}`,
				userId: user.id,
				username: user.username,
				email: user.email,
				canRead: grant.canRead,
				canWrite: grant.canWrite,
				canDelete: grant.canDelete,
				canManagePermissions: grant.canManagePermissions,
				grantedAt: '2026-10-08T00:00:00Z',
				grantedByUserId: ME
			};
			s.permissions[id] = [...list.filter((p) => p.userId !== user.id), permission];
			return ok(permission);
		}
	}

	// --- Photos guests sent through a request link: the first of its album, as
	// many as the link counts. ---
	if (parts[0] === 'share' && parts[1] === 'sent' && parts[3] === 'uploads' && method === 'GET') {
		const link = s.links.find((l) => l.token === parts[2]);
		if (!link)
			return json(404, { error: 'Not found', code: 'share_link_not_found' }).then(() => true);
		const assets = allAssets();
		const items = (s.members[link.albumId ?? ''] ?? [])
			.slice(0, link.uploadCount)
			.map((id) => assets.get(id)!);
		return ok({ uploadCount: link.uploadCount, notShown: 0, items });
	}

	// --- Public links ---
	// /api/share/assets and /api/share/sent are the links fake's, not a token.
	if (parts[0] === 'share' && parts[1] !== 'assets' && parts[1] !== 'sent') {
		const token = parts[1];
		if (!token && method === 'GET') {
			const albumId = new URL(request.url()).searchParams.get('albumId');
			return ok(s.links.filter((l) => l.albumId === albumId));
		}
		if (!token && method === 'POST') {
			const request = body();
			log(request);
			const link: ShareLinkResponse = {
				token: `tok${s.links.length + 1}`,
				albumId: request.albumId,
				createdAt: '2026-10-08T00:00:00Z',
				expiresAt: request.expiresAt,
				hasPassword: !!request.password,
				allowDownload: request.allowDownload,
				maxViews: request.maxViews,
				viewCount: 0,
				allowUpload: request.allowUpload,
				uploadCount: 0,
				shareUrl: `/share/tok${s.links.length + 1}`
			};
			s.links.push(link);
			return ok(link);
		}
		const link = s.links.find((l) => l.token === token);
		if (!link)
			return json(404, { error: 'Not found', code: 'share_link_not_found' }).then(() => true);
		if (method === 'PATCH') {
			const update = body();
			log(update);
			Object.assign(link, {
				expiresAt: update.expiresAt,
				maxViews: update.maxViews,
				allowDownload: update.allowDownload,
				allowUpload: update.allowUpload,
				hasPassword: update.password === null ? link.hasPassword : update.password !== ''
			});
			return ok(link);
		}
		if (method === 'DELETE') {
			log();
			s.links = s.links.filter((l) => l !== link);
			return noContent();
		}
	}

	// --- Folders ---
	if (parts[0] === 'folders') {
		const [, id, sub] = parts;
		if (!id) {
			if (method === 'GET') return ok(s.folders.map((f) => ({ ...f, subFolders: [] })));
			const { name, parentFolderId } = body();
			log({ name, parentFolderId });
			const parent = s.folders.find((f) => f.id === parentFolderId);
			const created = folder({
				id: `folder-new-${s.folders.length + 1}`,
				name,
				path: `${parent?.path ?? '/assets/users/ana'}/${name}`,
				parentFolderId: parentFolderId ?? null
			});
			s.folders.push(created);
			s.folderAssets[created.id] = [];
			return ok(created);
		}
		if (id === 'tree') return ok(tree(s.folders, s.folderAssets));
		if (id === 'batch' && method === 'POST' && (sub === 'delete' || sub === 'move')) {
			// As on the server: a folder inside another of the batch goes with it.
			const { folderIds, parentFolderId } = body() as {
				folderIds: string[];
				parentFolderId?: string | null;
			};
			log(sub === 'move' ? { folderIds, parentFolderId } : { folderIds });
			const selected = s.folders.filter((f) => folderIds.includes(f.id));
			const inside = (f: FolderResponse) =>
				selected.some((other) => other.id !== f.id && f.path.startsWith(`${other.path}/`));
			for (const target of selected.filter((f) => !inside(f))) {
				if (sub === 'delete') {
					const gone = new Set([target.id]);
					for (const f of s.folders)
						if (f.parentFolderId && gone.has(f.parentFolderId)) gone.add(f.id);
					s.folders = s.folders.filter((f) => !gone.has(f.id));
				} else {
					const parent = s.folders.find((f) => f.id === parentFolderId);
					const from = `${target.path}/`;
					const path = `${parent?.path ?? '/assets/users/ana'}/${target.name}`;
					for (const f of s.folders)
						if (f.path.startsWith(from)) f.path = `${path}/${f.path.slice(from.length)}`;
					Object.assign(target, { parentFolderId: parentFolderId ?? null, path });
				}
			}
			const missing = folderIds.filter((fid) => !selected.some((f) => f.id === fid));
			return ok({
				succeeded: selected.map((f) => f.id),
				failed: missing.map((fid) => ({ id: fid, code: 'folder_not_found' }))
			});
		}
		if (id === 'assets' && sub === 'move') {
			const { sourceFolderId, targetFolderId, assetIds } = body();
			log({ sourceFolderId, targetFolderId, assetIds });
			for (const [key, ids] of Object.entries(s.folderAssets))
				s.folderAssets[key] = ids.filter((a) => !assetIds.includes(a));
			s.folderAssets[targetFolderId] = [...(s.folderAssets[targetFolderId] ?? []), ...assetIds];
			return ok({ moved: assetIds.length, yearBreakdown: [] });
		}
		if (id === 'assets' && sub === 'remove') {
			const { folderId, assetIds } = body();
			log({ folderId, assetIds });
			s.folderAssets[folderId] = s.folderAssets[folderId].filter((a) => !assetIds.includes(a));
			return noContent();
		}
		const found = s.folders.find((f) => f.id === id);
		if (!found)
			return json(404, { error: 'Folder not found', code: 'folder_not_found' }).then(() => true);
		if (!sub) {
			if (method === 'GET') {
				const subFolders = tree(s.folders, s.folderAssets);
				const node = (function find(nodes: FolderResponse[]): FolderResponse | undefined {
					for (const n of nodes) {
						if (n.id === id) return n;
						const below = find(n.subFolders);
						if (below) return below;
					}
				})(subFolders)!;
				return ok({
					...node,
					assetCount: s.folderAssets[id]?.length ?? 0,
					subFolders: node.subFolders.map((child) => ({ ...child, subFolders: [] }))
				});
			}
			if (method === 'PUT') {
				const { name, parentFolderId } = body();
				log({ name, parentFolderId });
				// As on the server, the folder and its subtree move on disk too.
				const parent = s.folders.find((f) => f.id === parentFolderId);
				const from = `${found.path}/`;
				const path = `${parent?.path ?? '/assets/users/ana'}/${name}`;
				for (const f of s.folders)
					if (f.path.startsWith(from)) f.path = `${path}/${f.path.slice(from.length)}`;
				Object.assign(found, { name, parentFolderId, path });
				return ok(found);
			}
			if (method === 'DELETE') {
				log();
				const gone = new Set([id]);
				for (const f of s.folders)
					if (f.parentFolderId && gone.has(f.parentFolderId)) gone.add(f.id);
				s.folders = s.folders.filter((f) => !gone.has(f.id));
				return noContent();
			}
		}
		if (sub === 'assets') {
			return ok((s.folderAssets[id] ?? []).map((a) => asset(assets.get(a)!)));
		}
		if (sub === 'pin') {
			log();
			found.pinPosition = method === 'PUT' ? topPosition() : null;
			found.isPinned = method === 'PUT';
			found.pinnedAt = found.isPinned ? '2026-10-08T00:00:00Z' : null;
			return ok({ folderId: id, isPinned: found.isPinned, pinnedAt: found.pinnedAt });
		}
		if (sub === 'discovery-visibility') {
			const { included } = body();
			log({ included });
			found.excludedFromDiscovery = !included;
			return ok({ folderId: id, excludedFromDiscovery: !included });
		}
		if (sub === 'permissions') {
			if (method === 'GET') return ok([]);
			log(body());
			return ok({});
		}
	}
	return false;
};

export default handle;

/**
 * The core fake (fake-api.ts) answers a few album and folder reads itself
 * (the sidebar's lists, the pickers). This routes every album, folder and
 * link request to this file's stateful fake instead; Playwright tries the
 * most recently added route first.
 */
export async function albumsApi(page: Page, state: Record<string, unknown>) {
	await page.route(/\/api\/(albums|folders)(\/|\?|$)/, async (route: Route) => {
		const request = route.request();
		const path = new URL(request.url()).pathname;
		const context: FakeContext = {
			route,
			request,
			method: request.method(),
			path,
			authorized: request.headers()['authorization'] === 'Bearer token-1',
			json: (status, body) =>
				route.fulfill({
					status,
					contentType: 'application/json',
					body: JSON.stringify(body ?? {})
				}),
			state
		};
		if (!(await handle(context))) await route.fallback();
	});
	return stateOf({ state } as FakeContext);
}
