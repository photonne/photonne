import { expect, test, type Page } from '@playwright/test';
import { fakeApi } from './fake-api';

test.use({ locale: 'es-ES' });

/** Photonne as the Fotos of a TonneOS, which answers on the same name without a port. */
async function inTonneos(page: Page, options: Parameters<typeof fakeApi>[1] & { ticket?: string }) {
	await fakeApi(page, options);
	const json = (body: unknown) => ({ contentType: 'application/json', body: JSON.stringify(body) });
	await page.route('**/api/tonneos', (route) => route.fulfill(json({ enabled: true })));
	await page.route('**/api/auth/oidc/exchange', (route) =>
		route.request().postDataJSON().ticket === options.ticket
			? route.fulfill(
					json({
						token: 'token-1',
						refreshToken: '',
						user: { id: 'leo-id', username: 'leo', firstName: 'Leo', role: 'User' }
					})
				)
			: route.fulfill({ status: 401 })
	);
	await page.route(/^http:\/\/localhost\/(?!api)/, (route) =>
		route.fulfill({ contentType: 'text/html', body: '<h1>TonneOS</h1>' })
	);
}

test('without a session, TonneOS lets in', async ({ page }) => {
	await inTonneos(page, {});
	await page.goto('/albums');
	await expect(page).toHaveURL('http://localhost/fotos');
});

test('the ticket decides who enters, with the theme and language of TonneOS', async ({ page }) => {
	// Ana's session is still in this browser: Leo's ticket wins.
	await inTonneos(page, { signedIn: true, ticket: 'good' });
	await page.goto('/login?oidc_ticket=good&theme=dark&lang=en');

	await expect(page.getByRole('heading', { name: 'Photos', level: 1 })).toBeVisible();
	await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
	const menu = page.getByRole('navigation', { name: 'Main' });
	await expect(menu.getByRole('link', { name: 'Files' })).toHaveAttribute(
		'href',
		'http://localhost/archivos'
	);

	await page.getByRole('button', { name: /account menu/i }).click();
	await expect(page.getByText('Leo', { exact: true })).toBeVisible();
	await expect(page.getByRole('menuitem', { name: 'My TonneOS account' })).toBeVisible();
	await expect(page.getByRole('menuitem', { name: 'Sign out' })).toHaveCount(0);
});

test('a ticket that no longer works says so instead of going round', async ({ page }) => {
	await inTonneos(page, { ticket: 'good' });
	await page.goto('/login?oidc_ticket=used');
	await expect(page.getByRole('alert')).toHaveText('No se ha podido entrar en Fotos.');
	await expect(page.getByRole('link', { name: 'Probar otra vez' })).toHaveAttribute(
		'href',
		'http://localhost/fotos'
	);
	await expect(page.getByLabel('Contraseña')).toHaveCount(0);
});

test('the menu goes back to the TonneOS the person came from', async ({ page }) => {
	await inTonneos(page, { ticket: 'good' });
	const files = page.getByRole('link', { name: 'Archivos' }).first();
	await page.goto('/login?oidc_ticket=good&tonneos=' + encodeURIComponent('http://nas.test:8190'));
	await expect(files).toHaveAttribute('href', 'http://nas.test:8190/archivos');

	// Without a good ticket nobody changes it, and it is kept for the next time.
	await page.goto('/login?oidc_ticket=bad&tonneos=' + encodeURIComponent('https://otra.test'));
	await expect(page.getByRole('link', { name: 'Probar otra vez' })).toHaveAttribute(
		'href',
		'http://nas.test:8190/fotos'
	);
	await page.goto('/login?oidc_ticket=good&tonneos=' + encodeURIComponent('javascript:alert(1)'));
	await expect(files).toHaveAttribute('href', 'http://nas.test:8190/archivos');
});

test('the account is not changed here', async ({ page }) => {
	await inTonneos(page, { signedIn: true });
	await page.goto('/settings');
	await expect(page.getByRole('heading', { name: 'Apariencia', level: 1 })).toBeVisible();
	await expect(page.getByRole('link', { name: 'Seguridad' })).toHaveCount(0);
	await expect(page.getByRole('radio', { name: 'Español' })).toHaveCount(0);
});
