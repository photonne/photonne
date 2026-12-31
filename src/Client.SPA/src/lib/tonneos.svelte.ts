import { getTonneosConfig } from '#lib/api/index.js';
import { setTheme } from '#lib/theme.js';
import { isLocale, setLocale } from '#lib/paraglide/runtime.js';

/*
 * Photonne as the Fotos of a TonneOS (docs/install/tonneos.md): the
 * accounts, the language and the theme are TonneOS's, there is no sign-in here,
 * and the menu goes back to it.
 */

const KEY = 'photonne.tonneos';
const HOME_KEY = 'photonne.tonneos.home';

function savedHome() {
	try {
		return webOrigin(localStorage.getItem(HOME_KEY));
	} catch {
		return null;
	}
}

/** The address if it is an http(s) origin: nothing else is linked to. */
export function webOrigin(address: string | null): string | null {
	return address && /^https?:\/\/[\w.:[\]-]+$/.test(address) ? address : null;
}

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
	/** Where the person came from: TonneOS may be on another port, or have a name of its own. */
	home = $state(savedHome());

	#loading: Promise<void> | null = null;

	/** Asks the server, once per page. */
	load() {
		return (this.#loading ??= this.#ask());
	}

	/** Only after its ticket was good: anyone can write the address of a link. */
	cameFrom(address: string | null) {
		const home = webOrigin(address);
		if (!home) return;
		this.home = home;
		try {
			localStorage.setItem(HOME_KEY, home);
		} catch {
			// Known for this page only.
		}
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
 * A page of the TonneOS this Photonne lives in: where the person came from. One
 * that doesn't say it is taken to be on the same name, on the usual port.
 */
export function tonneosHref(path = '/', here: Location = location): string {
	return `${tonneos.home ?? `${here.protocol}//${here.hostname}`}${path}`;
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
