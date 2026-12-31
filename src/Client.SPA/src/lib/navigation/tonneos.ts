import { m } from '#lib/paraglide/messages.js';
import { tonneosHref } from '#lib/tonneos.svelte.js';

/** Material Symbols' arrow_back. */
export const BACK = 'M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z';

/** The way out: inside Fotos the menu is only its own. */
export const tonneosBack = () => ({
	href: tonneosHref('/'),
	label: m.tonneos_back(),
	iconPath: BACK
});
