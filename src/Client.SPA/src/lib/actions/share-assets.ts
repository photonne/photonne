import type { ShareAssetsRequest } from '#lib/api/index.js';
import { createLinkRequest, type LinkForm } from '#lib/albums/share-link.js';

/** Longest album name the share dialog accepts (the server's album name column). */
export const SHARE_NAME_MAX = 200;

export type ShareNameError = 'empty' | 'too_long';

export function validateShareName(name: string): ShareNameError | null {
	const trimmed = name.trim();
	if (!trimmed) return 'empty';
	if (trimmed.length > SHARE_NAME_MAX) return 'too_long';
	return null;
}

/**
 * What "share these photos as a link" sends: a public link points at an
 * album, so the server puts the photos in a new one and links it, in one
 * request that either does it all or leaves nothing behind.
 */
export function shareAssetsRequest(
	assetIds: readonly string[],
	name: string,
	form: LinkForm
): ShareAssetsRequest {
	// The link's options are those of any album link; this album doesn't exist yet.
	// eslint-disable-next-line @typescript-eslint/no-unused-vars
	const { albumId, ...options } = createLinkRequest('', form);
	return { name: name.trim(), assetIds: [...assetIds], ...options };
}
