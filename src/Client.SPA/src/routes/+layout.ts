import { redirect } from '@sveltejs/kit';
import { base } from '#lib/base.js';
import { legacyTarget } from '#lib/navigation/legacy.js';
import { appHref } from '#lib/navigation/href.js';

// Everything renders in the browser: the app lives behind a login, and the
// server only hands out the static build (see vite.config.ts).
export const ssr = false;
export const prerender = false;

// Addresses of the previous web client (bookmarks, links in old
// notifications) land on their page here. Inside TonneOS there were none, and
// /fotos is the app itself.
export function load({ url }) {
	const target = base ? null : legacyTarget(url);
	if (target) redirect(308, appHref(target));
}
