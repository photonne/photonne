import { redirect } from '@sveltejs/kit';
import { tonneos } from '#lib/tonneos.svelte.js';
import { appHref } from '#lib/navigation/href.js';

// /settings opens on the first section; each section has its own URL.
export async function load() {
	await tonneos.load();
	redirect(307, appHref(tonneos.enabled ? '/settings/appearance' : '/settings/profile'));
}
