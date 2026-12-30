import { m } from '#lib/paraglide/messages.js';
import { tonneosHref } from '#lib/tonneos.svelte.js';

// Material Symbols' home, folder and apps, as TonneOS's own menu has them.
const HOME = 'M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z';
const FILES =
	'M9.17 6l2 2H20v10H4V6h5.17M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z';
const APPS =
	'M4 8h4V4H4v4zm6 12h4v-4h-4v4zm-6 0h4v-4H4v4zm0-6h4v-4H4v4zm6 0h4v-4h-4v4zm6-10v4h4V4h-4zm-6 4h4V4h-4v4zm6 6h4v-4h-4v4zm0 6h4v-4h-4v4z';

/** The rest of TonneOS, one click away from its Fotos. */
export const tonneosLinks = () => [
	{ href: tonneosHref('/'), label: m.tonneos_nav_home(), iconPath: HOME },
	{ href: tonneosHref('/archivos'), label: m.tonneos_nav_files(), iconPath: FILES },
	{ href: tonneosHref('/apps'), label: m.tonneos_nav_apps(), iconPath: APPS }
];
