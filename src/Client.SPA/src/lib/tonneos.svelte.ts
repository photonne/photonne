import { base } from '#lib/base.js';
import { getTonneosConfig } from '#lib/api/index.js';
import { setTheme } from '#lib/theme.js';
import { isLocale, setLocale } from '#lib/paraglide/runtime.js';

/*
 * Photonne as the Fotos of a TonneOS (docs/install/tonneos.md): the
 * accounts, the language and the theme are TonneOS's, there is no sign-in here,
 * and the menu goes back to it.
 */

const KEY = 'photonne.tonneos';

function saved() {
	try {
		return localStorage.getItem(KEY) === '1';
	} catch {
		return false;
	}
}

class Tonneos {
	/** Last known answer until the server gives the new one, so the look never flashes. */
	enabled = $state(saved());
	/** The server has answered (or can't): only then is it known whether to offer a sign-in. */
	known = $state(false);

	#loading: Promise<void> | null = null;

	/** Asks the server, once per page. */
	load() {
		return (this.#loading ??= this.#ask());
	}

	async #ask() {
		const { data } = await getTonneosConfig().catch(() => ({ data: undefined }));
		if (data) this.#set(data.enabled);
		this.known = true;
	}

	#set(enabled: boolean) {
		this.enabled = enabled;
		// app.html reads it before the first paint; app.css takes its colours from it.
		if (enabled) document.documentElement.dataset.tonneos = '';
		else delete document.documentElement.dataset.tonneos;
		try {
			if (enabled) localStorage.setItem(KEY, '1');
			else localStorage.removeItem(KEY);
		} catch {
			// Known for this page only.
		}
	}
}

export const tonneos = new Tonneos();

/**
 * A page of the TonneOS this Photonne lives in. TonneOS serves it under its own
 * address, `/fotos`; through the port of its own, TonneOS is on the usual one.
 */
export function tonneosHref(path = '/', here: Location = location): string {
	return `${base ? here.origin : `${here.protocol}//${here.hostname}`}${path}`;
}

/** The theme and the language TonneOS shows, which come with its ticket. */
export function applyTonneosLook(params: Pick<URLSearchParams, 'get'>) {
	const theme = params.get('theme');
	if (theme === 'light' || theme === 'dark' || theme === 'system') setTheme(theme);
	const lang = params.get('lang');
	if (isLocale(lang)) {
		setLocale(lang, { reload: false });
		document.documentElement.lang = lang;
	}
}
