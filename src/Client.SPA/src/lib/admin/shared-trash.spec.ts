import { describe, expect, it } from 'vitest';
import type { SharedTrashItemResponse } from '#lib/api/index.js';
import { deleters, sharedTrashAsset } from './shared-trash.js';

function item(overrides: Partial<SharedTrashItemResponse>): SharedTrashItemResponse {
	return {
		id: 'a',
		fileName: 'IMG.jpg',
		fullPath: '/assets/shared/IMG.jpg',
		fileSize: 1000,
		type: 'Image',
		extension: '.jpg',
		hasThumbnails: true,
		width: 4000,
		height: 3000,
		deletedAt: '2026-10-01T10:00:00Z',
		deletedByUsername: 'luis',
		deletedFromPath: '/assets/shared',
		deletedFromFolderName: 'shared',
		capturedAt: '2019-07-09T05:36:00Z',
		aspectRatio: 3000 / 4000,
		dominantColor: '#336699',
		thumbHash: null,
		thumbnailsGeneratedAt: '2026-08-01T09:30:00Z',
		...overrides
	};
}

describe('shared trash', () => {
	it('turns an item into a grid cell dated by its deletion', () => {
		expect(sharedTrashAsset(item({ type: 'Video' }))).toMatchObject({
			id: 'a',
			// The shape as shown (the thumbnail's), not the file's unrotated 4000×3000.
			aspect: 3000 / 4000,
			capturedAt: '2026-10-01T10:00:00Z',
			isVideo: true,
			dominantColor: '#336699',
			thumbnailVersion: '2026-08-01T09:30:00Z'
		});
		expect(
			sharedTrashAsset(item({ aspectRatio: null, thumbnailsGeneratedAt: null, deletedAt: null }))
		).toMatchObject({
			aspect: null,
			thumbnailVersion: null,
			capturedAt: '1970-01-01T00:00:00Z'
		});
	});

	it('counts who deleted what, most first', () => {
		const items = [
			item({ deletedByUsername: 'marta' }),
			item({ deletedByUsername: 'luis' }),
			item({ deletedByUsername: 'marta' }),
			item({ deletedByUsername: null })
		];

		expect(deleters(items)).toEqual([
			{ name: 'marta', count: 2 },
			{ name: '', count: 1 },
			{ name: 'luis', count: 1 }
		]);
	});
});
