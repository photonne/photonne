import { appHref } from '#lib/navigation/href.js';

/** Where the app hangs from: '' on its own, '/fotos' inside TonneOS (vite.config.ts). */
export const base = appHref('/').replace(/\/$/, '');

/** An address of the API, which hangs from the same place as the app. */
export const apiPath = (path: `/api/${string}`) => base + path;

/** The same for an address the server answers with, which never carries the folder. */
export const fromServer = (url: string | null | undefined) =>
	url?.startsWith('/api/') ? base + url : url;
