import { describe, expect, it, vi } from 'vitest';
import { CHUNK_BYTES, CHUNK_RETRIES, uploadInChunks, type ChunkedApi } from './chunked.js';
import { UploadError, type XhrResponse } from './transport.js';

const MB = 1024 * 1024;

/** A file of `size` bytes, without allocating them. */
function fileOf(size: number, name = 'clip.mp4') {
	const file = new File([], name);
	Object.defineProperty(file, 'size', { value: size });
	file.slice = (start = 0, end = size) =>
		({ size: Math.min(end, size) - start }) as unknown as Blob;
	return file;
}

const session = (received: number, size: number): XhrResponse => ({
	status: 200,
	body: { uploadId: 'up', fileName: 'clip.mp4', size, received, maxChunkBytes: 64 * MB }
});

/**
 * A server holding `received` bytes: chunks append, a wrong offset is a 409,
 * and `failNext` drops the next N chunk requests (no answer, as offline).
 */
function fakeServer(size: number, failNext = 0) {
	let received = 0;
	const sent: number[] = [];
	const api: ChunkedApi = {
		open: vi.fn(async () => session(0, size)),
		status: vi.fn(async () => session(received, size)),
		send: vi.fn(async (_id, offset, chunk) => {
			if (failNext > 0) {
				failNext--;
				return { status: 0, body: null };
			}
			if (offset !== received) return { ...session(received, size), status: 409 };
			sent.push(offset);
			received += chunk.size;
			return session(received, size);
		}),
		complete: vi.fn(async () =>
			received === size
				? { status: 200, body: { message: 'Asset uploaded successfully', assetId: 'asset-1' } }
				: { ...session(received, size), status: 409 }
		),
		cancel: vi.fn(async () => {}),
		wait: vi.fn(async () => {})
	};
	return { api, sent, received: () => received };
}

const options = () => ({ onprogress: vi.fn(), signal: new AbortController().signal });

describe('uploadInChunks', () => {
	it('sends the file chunk by chunk and completes it', async () => {
		const size = 2 * CHUNK_BYTES + 5;
		const server = fakeServer(size);
		const opts = options();

		const result = await uploadInChunks(server.api, fileOf(size), opts);

		expect(result).toEqual({ assetId: 'asset-1', duplicate: false });
		expect(server.sent).toEqual([0, CHUNK_BYTES, 2 * CHUNK_BYTES]);
		expect(server.api.complete).toHaveBeenCalledTimes(1);
		expect(opts.onprogress).toHaveBeenLastCalledWith(size);
	});

	it('retries a chunk whose connection dropped, from what the server has', async () => {
		const size = 2 * CHUNK_BYTES;
		const server = fakeServer(size, 2);

		const result = await uploadInChunks(server.api, fileOf(size), options());

		expect(result.assetId).toBe('asset-1');
		expect(server.api.wait).toHaveBeenCalledTimes(2);
		expect(server.api.wait).toHaveBeenNthCalledWith(1, 1000);
		expect(server.api.wait).toHaveBeenNthCalledWith(2, 2000);
		expect(server.sent).toEqual([0, CHUNK_BYTES]);
	});

	it('gives up after its retries, and a retry of the file resumes the session', async () => {
		const size = 3 * CHUNK_BYTES;
		const file = fileOf(size);
		const server = fakeServer(size);
		// The first chunk goes; every attempt at the second one drops.
		let calls = 0;
		const send = server.api.send;
		server.api.send = vi.fn(async (...args: Parameters<ChunkedApi['send']>) =>
			++calls === 1 || calls > 2 + CHUNK_RETRIES ? send(...args) : { status: 0, body: null }
		);

		await expect(uploadInChunks(server.api, file, options())).rejects.toEqual(
			new UploadError('network')
		);
		expect(server.received()).toBe(CHUNK_BYTES);

		const result = await uploadInChunks(server.api, file, options());

		expect(result.assetId).toBe('asset-1');
		expect(server.api.open).toHaveBeenCalledTimes(1); // the same session, not a new one
		expect(server.sent).toEqual([0, CHUNK_BYTES, 2 * CHUNK_BYTES]);
	});

	it('goes on from the server offset when a chunk was already there', async () => {
		const size = 2 * CHUNK_BYTES;
		const server = fakeServer(size);
		// The first answer is lost after the server kept the chunk: it is sent again.
		const send = server.api.send;
		let first = true;
		server.api.send = vi.fn(async (...args: Parameters<ChunkedApi['send']>) => {
			const answer = await send(...args);
			if (first) {
				first = false;
				return { status: 0, body: null };
			}
			return answer;
		});

		const result = await uploadInChunks(server.api, fileOf(size), options());

		expect(result.assetId).toBe('asset-1');
		expect(server.sent).toEqual([0, CHUNK_BYTES]); // nothing appended twice
	});

	it('reports what the server refused, without retrying it', async () => {
		const server = fakeServer(CHUNK_BYTES);
		server.api.open = vi.fn(async () => ({
			status: 409,
			body: { error: 'x', code: 'storage_quota_exceeded' }
		}));

		await expect(uploadInChunks(server.api, fileOf(CHUNK_BYTES), options())).rejects.toEqual(
			new UploadError('quota')
		);
		expect(server.api.send).not.toHaveBeenCalled();
	});

	it('drops the session on the server when cancelled', async () => {
		const size = 2 * CHUNK_BYTES;
		const server = fakeServer(size);
		const controller = new AbortController();
		server.api.send = vi.fn(async () => {
			controller.abort();
			throw new DOMException('Aborted', 'AbortError');
		});

		await expect(
			uploadInChunks(server.api, fileOf(size), { onprogress: () => {}, signal: controller.signal })
		).rejects.toThrow('Aborted');
		expect(server.api.cancel).toHaveBeenCalledWith('up');
	});

	it('says it is a duplicate when the server had the file', async () => {
		const server = fakeServer(CHUNK_BYTES);
		server.api.complete = vi.fn(async () => ({
			status: 200,
			body: { message: 'Asset already exists', assetId: 'old' }
		}));

		expect(await uploadInChunks(server.api, fileOf(CHUNK_BYTES), options())).toEqual({
			assetId: 'old',
			duplicate: true
		});
	});
});
