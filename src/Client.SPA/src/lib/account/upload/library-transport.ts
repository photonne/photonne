import { apiPath } from '#lib/base.js';
import { checkChecksums, type UploadAssetResponse } from '#lib/api/index.js';
import { session } from '#lib/auth/session.svelte.js';
import { CHUNKED_FROM, uploadInChunks, type ChunkedApi } from './chunked.js';
import {
	appendDates,
	failureOf,
	isDuplicateMessage,
	postForm,
	sendWithProgress,
	UploadError,
	type UploadTransport,
	type XhrResponse
} from './transport.js';

/** Signed in; an expired access token gets one refresh and a retry. */
async function authorized(send: (headers: Record<string, string>) => Promise<XhrResponse>) {
	const headers = (token: string | null): Record<string, string> =>
		token ? { Authorization: `Bearer ${token}` } : {};
	let response = await send(headers(session.accessToken));
	if (response.status === 401) {
		const token = await session.refresh();
		if (token) response = await send(headers(token));
	}
	return response;
}

const NO_PROGRESS = { onprogress: () => {}, signal: new AbortController().signal };

/** JSON calls of the resumable upload, with their status and body as postForm gives them. */
function json(method: string, url: string, body?: unknown) {
	return authorized((headers) =>
		sendWithProgress(method, url, body === undefined ? '' : JSON.stringify(body), {
			...NO_PROGRESS,
			headers: body === undefined ? headers : { ...headers, 'Content-Type': 'application/json' }
		})
	);
}

/** /api/assets/uploads: open, send chunks, complete. */
const chunkedApi: ChunkedApi = {
	open: (file) =>
		json('POST', apiPath('/api/assets/uploads'), {
			fileName: file.name,
			size: file.size,
			// As appendDates does for the single request.
			...(file.lastModified > 0
				? { fileCreatedAt: String(file.lastModified), fileModifiedAt: String(file.lastModified) }
				: {})
		}),
	status: (uploadId) => json('GET', apiPath(`/api/assets/uploads/${uploadId}`)),
	send: (uploadId, offset, chunk, options) =>
		authorized((headers) =>
			sendWithProgress('PUT', apiPath(`/api/assets/uploads/${uploadId}?offset=${offset}`), chunk, {
				...options,
				headers: { ...headers, 'Content-Type': 'application/octet-stream' }
			})
		),
	complete: (uploadId) => json('POST', apiPath(`/api/assets/uploads/${uploadId}/complete`)),
	cancel: async (uploadId) => {
		await json('DELETE', apiPath(`/api/assets/uploads/${uploadId}`));
	},
	wait: (ms) => new Promise((resolve) => setTimeout(resolve, ms))
};

/**
 * Uploads into the signed-in user's library, filed under their Uploads
 * folder. Big files go in chunks (/api/assets/uploads), so a dropped
 * connection or a proxy's body limit doesn't lose a long video; the rest in
 * one request (/api/assets/upload), as always.
 */
export const libraryTransport: UploadTransport = {
	async precheck(checksums) {
		const { data } = await checkChecksums({ body: { checksums } });
		return data?.existing ?? {};
	},

	async upload(file, options) {
		if (file.size >= CHUNKED_FROM) return uploadInChunks(chunkedApi, file, options);

		const response = await authorized((headers) => {
			const form = new FormData();
			form.append('file', file, file.name);
			appendDates(form, file);
			return postForm(apiPath('/api/assets/upload'), form, { ...options, headers });
		});
		if (response.status >= 200 && response.status < 300) {
			const body = response.body as UploadAssetResponse;
			return { assetId: body.assetId, duplicate: isDuplicateMessage(body) };
		}
		throw new UploadError(response.status === 401 ? 'server' : failureOf(response));
	}
};
