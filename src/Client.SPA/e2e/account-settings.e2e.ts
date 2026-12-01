import { expect, test } from '@playwright/test';
import { fakeApi } from './fake-api';
import { accountState } from './fakes/account';

test.use({ locale: 'es-ES', viewport: { width: 1280, height: 800 } });

test('settings open on the profile and move between sections', async ({ page }) => {
	await fakeApi(page, { signedIn: true });

	await page.goto('/settings');
	await expect(page).toHaveURL(/\/settings\/profile$/);
	const nav = page.getByRole('navigation', { name: 'Ajustes' });
	await expect(nav.getByRole('link', { name: 'Perfil' })).toHaveAttribute('aria-current', 'page');

	await nav.getByRole('link', { name: 'Almacenamiento' }).click();
	await expect(page.getByRole('heading', { name: 'Almacenamiento', level: 1 })).toBeVisible();
	await expect(page.getByRole('meter', { name: 'Espacio usado' })).toHaveAttribute(
		'aria-valuenow',
		'95'
	);
	await expect(page.getByText(/casi lleno/)).toBeVisible();
	await expect(page.getByRole('row', { name: /NAS familiar/ })).toBeVisible();
	await expect(page.getByRole('row', { name: /Carpetas compartidas/ })).toBeVisible();
	await expect(page.getByText(/No cuentan para tu cuota/)).toBeVisible();

	// Shared folders leave the total but stay listed.
	const total = page.getByRole('row', { name: /Total/ });
	await expect(total).toContainText('64,3 GB');
	await page.getByRole('button', { name: /Carpetas compartidas/ }).click();
	await expect(page.getByRole('button', { name: /Carpetas compartidas/ })).toHaveAttribute(
		'aria-pressed',
		'false'
	);
	await expect(total).toContainText('57,7 GB');
});

test('edits the profile and confirms a username change', async ({ page }) => {
	const { state } = await fakeApi(page, { signedIn: true });

	await page.goto('/settings/profile');
	const save = page.getByRole('button', { name: 'Guardar cambios' });
	await expect(page.getByLabel('Nombre de usuario')).toHaveValue('ana');
	await expect(save).toBeDisabled();

	await page.getByLabel('Correo electrónico').fill('taken@photonne.test');
	await save.click();
	await expect(page.getByRole('alert')).toHaveText('Ese correo ya está en uso.');

	await page.getByLabel('Correo electrónico').fill('ana@photonne.test');
	await page.getByLabel('Nombre', { exact: true }).fill('Ana');
	await page.getByLabel('Nombre de usuario').fill('ana garcia');
	await expect(page.getByText(/solo puede tener letras/)).toBeVisible();
	await expect(save).toBeDisabled();

	await page.getByLabel('Nombre de usuario').fill('ana.garcia');
	await save.click();
	const dialog = page.getByRole('dialog', { name: '¿Cambiar el nombre de usuario?' });
	await expect(dialog).toContainText('1234 archivos se actualizarán');
	await dialog.getByRole('button', { name: 'Cambiar nombre' }).click();

	await expect(page.getByText('Cambios guardados')).toBeVisible();
	expect(accountState(state).profile).toMatchObject({
		username: 'ana.garcia',
		firstName: 'Ana',
		email: 'ana@photonne.test'
	});
	// The account menu follows the new name.
	await expect(page.getByRole('banner').getByRole('button', { name: /ana\.garcia/ })).toBeVisible();
});

test('changes the password, checking the rules as it is typed', async ({ page }) => {
	const { state } = await fakeApi(page, { signedIn: true });

	await page.goto('/settings/security');
	const submit = page.getByRole('button', { name: 'Cambiar contraseña' });
	const rules = page.getByRole('list', { name: 'Requisitos de la contraseña' });

	await page.getByLabel('Contraseña actual').fill('mala');
	await page.getByLabel('Nueva contraseña', { exact: true }).fill('corta');
	await expect(rules.getByRole('listitem').filter({ hasText: '8 caracteres' })).toContainText(
		'(pendiente)'
	);
	await expect(submit).toBeDisabled();

	await page.getByLabel('Nueva contraseña', { exact: true }).fill('Nueva-Clave-2026');
	await page.getByLabel('Repite la nueva contraseña').fill('Nueva-Clave-2025');
	await page.getByLabel('Repite la nueva contraseña').blur();
	await expect(page.getByText('Las contraseñas no coinciden.')).toBeVisible();

	await page.getByLabel('Repite la nueva contraseña').fill('Nueva-Clave-2026');
	await submit.click();
	await expect(page.getByRole('alert')).toHaveText('La contraseña actual no es correcta.');

	await page.getByLabel('Contraseña actual').fill('secreto');
	await page.getByRole('button', { name: 'Mostrar contraseña' }).first().click();
	await expect(page.getByLabel('Contraseña actual')).toHaveAttribute('type', 'text');
	await submit.click();
	await expect(page.getByText('Contraseña cambiada')).toBeVisible();
	await expect(page.getByLabel('Contraseña actual')).toHaveValue('');
	expect(accountState(state).passwordChanges).toEqual([
		{ currentPassword: 'secreto', newPassword: 'Nueva-Clave-2026' }
	]);
});

test('deletes the account after confirming the password', async ({ page }) => {
	const { state } = await fakeApi(page, { signedIn: true });

	await page.goto('/settings/security');
	await page.getByRole('button', { name: 'Eliminar mi cuenta…' }).click();
	const dialog = page.getByRole('dialog', { name: 'Eliminar la cuenta' });
	await dialog.getByLabel('Contraseña', { exact: true }).fill('nope');
	await dialog.getByRole('button', { name: 'Eliminar definitivamente' }).click();
	await expect(dialog.getByRole('alert')).toHaveText('La contraseña no es correcta.');

	await dialog.getByLabel('Contraseña', { exact: true }).fill('secreto');
	await dialog.getByRole('button', { name: 'Eliminar definitivamente' }).click();
	await expect(page).toHaveURL(/\/login/);
	expect(accountState(state).accountDeleted).toBe(true);
});

test('chooses the theme and the language', async ({ page }) => {
	await fakeApi(page, { signedIn: true });

	await page.goto('/settings/appearance');
	await page.getByRole('radio', { name: /Oscuro/ }).check();
	await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
	expect(await page.evaluate(() => localStorage.getItem('photonne.theme'))).toBe('dark');
	// The browser's bar follows the chosen theme, whatever the system's.
	const barColors = () =>
		page.evaluate(() =>
			[...document.querySelectorAll<HTMLMetaElement>('meta[name="theme-color"]')].map(
				(meta) => meta.content
			)
		);
	expect(await barColors()).toEqual(['#0a0a0c', '#0a0a0c']);
	await page.reload();
	expect(await barColors()).toEqual(['#0a0a0c', '#0a0a0c']);

	await page.getByRole('radio', { name: /Del sistema/ }).check();
	await expect(page.locator('html')).not.toHaveAttribute('data-theme');
	expect(await barColors()).toEqual(['#f8f9fa', '#0a0a0c']);

	await page.getByRole('radio', { name: 'English' }).check();
	await expect(
		page.getByRole('heading', { name: 'Appearance and language', level: 1 })
	).toBeVisible();
	await expect(page.getByRole('radio', { name: 'English' })).toBeChecked();
});

test('chooses how collections lay their photos out', async ({ page }) => {
	await fakeApi(page, { signedIn: true });

	// A masonry by default: the cells of a row don't share a top.
	await page.goto('/favorites');
	const cells = page.locator('.cell');
	await expect(cells.first()).toBeVisible();
	const tops = async () =>
		cells.evaluateAll((all) => all.map((cell) => (cell as HTMLElement).style.top));
	expect(new Set(await tops()).size).toBeGreaterThan(2);

	await page.goto('/settings/appearance');
	await expect(page.getByRole('radio', { name: /^1:1/ })).toHaveCount(0);
	await page.getByRole('radio', { name: /Cuadrícula/ }).check();
	expect(await page.evaluate(() => localStorage.getItem('photonne.grid.layout'))).toBe('rows');
	// A grid of squares by default.
	await expect(page.getByRole('radio', { name: /^1:1/ })).toBeChecked();

	// Rows of equal squares: the first row's cells share their top and size.
	await page.goto('/favorites');
	await expect(cells.first()).toBeVisible();
	const rowTops = await tops();
	expect(rowTops.filter((top) => top === rowTops[0]).length).toBeGreaterThan(1);
	const sizes = async () =>
		cells.evaluateAll((all) =>
			all.map(
				(cell) => `${(cell as HTMLElement).style.width}×${(cell as HTMLElement).style.height}`
			)
		);
	expect(new Set(await sizes()).size).toBe(1);

	// Each photo's own shape, from the page's view options: the same rows,
	// cells as wide as their photos.
	await page.getByRole('button', { name: 'Opciones de visualización' }).click();
	const options = page.getByRole('dialog', { name: 'Opciones de visualización' });
	await options.getByRole('radio', { name: 'Original' }).check();
	expect(await page.evaluate(() => localStorage.getItem('photonne.grid.ratio'))).toBe('original');
	await expect.poll(async () => new Set(await sizes()).size).toBeGreaterThan(1);

	// The ratio is only for a grid.
	await options.getByRole('radio', { name: 'Mosaico' }).check();
	await expect(options.getByRole('radio', { name: 'Original' })).toHaveCount(0);
});

test('hides a shared folder from the timeline, with undo', async ({ page }) => {
	const { state } = await fakeApi(page, { signedIn: true });
	const shared = (id: string, path: string, excluded: boolean) => ({
		id,
		path,
		name: path.split('/').at(-1),
		parentFolderId: null,
		createdAt: '2026-01-01T00:00:00Z',
		assetCount: 120,
		firstAssetId: null,
		previewAssetIds: [],
		hasCustomCover: false,
		isShared: true,
		isOwner: false,
		canWrite: false,
		canDelete: false,
		sharedWithCount: 2,
		externalLibraryId: null,
		excludedFromDiscovery: excluded,
		isPinned: false,
		pinnedAt: null,
		pinPosition: null,
		subFolders: []
	});
	await page.route('**/api/folders', (route) =>
		route.fulfill({
			json: [
				shared('f-fam', '/assets/shared/Familia', false),
				shared('f-old', '/assets/shared/Familia/Antiguas', true)
			]
		})
	);

	await page.goto('/settings/shared-folders');
	await expect(page.getByText('1 oculta de tus fotos')).toBeVisible();
	const familia = page.getByRole('switch', { name: /^Familia/ });
	await expect(familia).toBeChecked();
	await expect(page.getByRole('switch', { name: /^Antiguas/ })).not.toBeChecked();

	await familia.uncheck();
	await expect(page.getByText('«Familia» ya no aparece en tus fotos')).toBeVisible();
	await page.getByRole('button', { name: 'Deshacer' }).click();
	await expect
		.poll(() => accountState(state).discovery)
		.toEqual([
			{ folderId: 'f-fam', included: false },
			{ folderId: 'f-fam', included: true }
		]);
});

test('the mobile app section shows a QR code to connect to this server', async ({ page }) => {
	await fakeApi(page, { signedIn: true });
	await page.goto('/settings/mobile');

	await expect(page.getByRole('heading', { name: 'App móvil', level: 1 })).toBeVisible();
	const qr = page.getByRole('figure', { name: 'Código QR para conectar la app' });
	await expect(qr.locator('svg')).toBeVisible();
	const origin = new URL(page.url()).origin;
	await expect(page.locator('code')).toHaveText(origin);
});

test('turns two-step verification on with a QR code and shows the recovery codes once', async ({
	page
}) => {
	await fakeApi(page, { signedIn: true });
	let enabled = false;
	await page.route('**/api/auth/totp**', async (route) => {
		const path = new URL(route.request().url()).pathname;
		const json = (body: unknown, status = 200) =>
			route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) });
		if (path.endsWith('/setup'))
			return json({
				secret: 'JBSWY3DPEHPK3PXP',
				otpAuthUri: 'otpauth://totp/Photonne:ana?secret=JBSWY3DPEHPK3PXP'
			});
		if (path.endsWith('/enable')) {
			if (route.request().postDataJSON().code !== '123456')
				return json({ error: 'No', code: 'totp_invalid' }, 400);
			enabled = true;
			return json({ recoveryCodes: ['abcd-efgh', 'jkmn-pqrs'] });
		}
		return json({ enabled, recoveryCodesLeft: enabled ? 2 : 0 });
	});
	await page.goto('/settings/security');

	const card = page.getByRole('region', { name: 'Verificación en dos pasos' });
	await card.getByRole('button', { name: 'Activar' }).click();
	await expect(
		card.getByRole('figure', { name: 'Código QR para la app de autenticación' })
	).toBeVisible();
	await expect(card.getByText('JBSWY3DPEHPK3PXP')).toBeVisible();

	await card.getByLabel('Código de la app').fill('111111');
	await card.getByRole('button', { name: 'Activar' }).click();
	await expect(card.getByRole('alert')).toHaveText(/Ese código no es correcto/);

	await card.getByLabel('Código de la app').fill('123456');
	await card.getByRole('button', { name: 'Activar' }).click();
	await expect(
		card.getByRole('list', { name: 'Códigos de recuperación.' }).getByRole('listitem')
	).toHaveText(['abcd-efgh', 'jkmn-pqrs']);
	await card.getByRole('button', { name: 'Ya los he guardado' }).click();
	await expect(card.getByText('Activada · quedan 2 códigos de recuperación')).toBeVisible();
});
