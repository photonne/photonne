import { describe, expect, it } from 'vitest';
import { formFromLink } from '#lib/albums/share-link.js';
import { SHARE_NAME_MAX, shareAssetsRequest, validateShareName } from './share-assets.js';

describe('shareAssetsRequest', () => {
	it('sends the photos, the trimmed name and the link options in one request', () => {
		const form = { ...formFromLink(), maxViews: '5', allowDownload: false };

		expect(shareAssetsRequest(['a', 'b'], '  Playa  ', form)).toEqual({
			name: 'Playa',
			assetIds: ['a', 'b'],
			expiresAt: null,
			password: null,
			maxViews: 5,
			allowDownload: false,
			allowUpload: false
		});
	});

	it('carries no album id: the server makes the album', () => {
		expect(shareAssetsRequest(['a'], 'Playa', formFromLink())).not.toHaveProperty('albumId');
	});
});

describe('validateShareName', () => {
	it('needs a name', () => {
		expect(validateShareName('')).toBe('empty');
		expect(validateShareName('   ')).toBe('empty');
		expect(validateShareName('Playa')).toBeNull();
	});

	it('fits the album name limit', () => {
		expect(validateShareName('a'.repeat(SHARE_NAME_MAX))).toBeNull();
		expect(validateShareName('a'.repeat(SHARE_NAME_MAX + 1))).toBe('too_long');
	});
});
