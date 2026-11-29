import type { ResumableUploadResponse, UploadAssetResponse } from '#lib/api/index.js';
import {
	failureOf,
	isDuplicateMessage,
	UploadError,
	type UploadOptions,
	type UploadResult,
	type XhrResponse
} from './transport.js';

/** Files from this size go in chunks; smaller ones in one request, as before. */
export const CHUNKED_FROM = 16 * 1024 * 1024;

/** What each chunk carries: small enough for any proxy's body limit. */
export const CHUNK_BYTES = 8 * 1024 * 1024;

/** Retries of one chunk after a dropped connection, a second, two, four… apart. */
export const CHUNK_RETRIES = 5;

/** The calls behind a resumable upload (/api/assets/uploads), injected so the flow can be tested. */
export interface ChunkedApi {
	open(file: File): Promise<XhrResponse>;
	status(uploadId: string): Promise<XhrResponse>;
	send(uploadId: string, offset: number, chunk: Blob, options: UploadOptions): Promise<XhrResponse>;
	complete(uploadId: string): Promise<XhrResponse>;
	cancel(uploadId: string): Promise<void>;
	wait(ms: number): Promise<void>;
}

/** The server's session for each file, so retrying a failed upload resumes it. */
const sessions = new WeakMap<File, string>();

const ok = (response: XhrResponse) => response.status >= 200 && response.status < 300;
/** As the single-request upload: a 401 left after the token refresh isn't a password problem. */
const failure = (response: XhrResponse) =>
	response.status === 401 ? 'server' : failureOf(response);
const receivedOf = (response: XhrResponse) => (response.body as ResumableUploadResponse).received;
/** No answer, or the server falling over: worth trying the chunk again. */
const transient = (response: XhrResponse) => response.status === 0 || response.status >= 500;

/**
 * Sends a big file in chunks, each at the offset the server says it has, so
 * a dropped connection only costs the chunk in flight: the chunk is retried
 * a few times, and a failed upload retried from the queue picks up where its
 * session stopped. Cancelling drops the session on the server.
 */
export async function uploadInChunks(
	api: ChunkedApi,
	file: File,
	options: UploadOptions
): Promise<UploadResult> {
	let uploadId = sessions.get(file) ?? null;
	let received = 0;

	if (uploadId) {
		const known = await api.status(uploadId);
		if (ok(known)) received = receivedOf(known);
		else uploadId = null; // gone (expired, or the server restarted): start over
	}
	if (!uploadId) {
		const opened = await api.open(file);
		if (!ok(opened)) throw new UploadError(failure(opened));
		uploadId = (opened.body as ResumableUploadResponse).uploadId;
		sessions.set(file, uploadId);
	}

	const id = uploadId;
	const cancel = () => {
		sessions.delete(file);
		api.cancel(id).catch(() => {});
	};
	options.signal.addEventListener('abort', cancel, { once: true });

	try {
		let failures = 0;
		for (;;) {
			const response =
				received >= file.size
					? await api.complete(id)
					: await api.send(id, received, file.slice(received, received + CHUNK_BYTES), {
							signal: options.signal,
							onprogress: (loaded) => options.onprogress(received + loaded)
						});

			if (received >= file.size && ok(response)) {
				sessions.delete(file);
				const body = response.body as UploadAssetResponse;
				return { assetId: body.assetId, duplicate: isDuplicateMessage(body) };
			}
			if (ok(response) || response.status === 409) {
				// Appended, or not where the server's copy ends: go on from its offset.
				received = receivedOf(response);
				options.onprogress(received);
				failures = 0;
				continue;
			}
			if (response.status === 404) {
				// The session went away under us: a retry opens a new one.
				sessions.delete(file);
				throw new UploadError('network');
			}
			if (!transient(response) || ++failures > CHUNK_RETRIES) {
				throw new UploadError(failure(response));
			}
			await api.wait(1000 * 2 ** (failures - 1));
			const known = await api.status(id);
			if (ok(known)) received = receivedOf(known);
		}
	} finally {
		options.signal.removeEventListener('abort', cancel);
	}
}
