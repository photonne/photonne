import { describe, expect, it } from 'vitest';
import { page } from 'vitest/browser';
import { render } from 'vitest-browser-svelte';
import PopupMenu from './PopupMenu.svelte';

/**
 * A scroll box holding the menu's trigger, and another one beside it, so a
 * scroll can either move the trigger or leave it in place.
 */
function boxes() {
	const own = document.createElement('div');
	own.style.cssText = 'height: 120px; overflow: auto';
	const content = document.createElement('div');
	content.style.cssText = 'height: 600px; padding-top: 20px';
	own.append(content);

	const other = document.createElement('div');
	other.style.cssText = 'height: 120px; overflow: auto';
	other.innerHTML = '<div style="height: 600px"></div>';

	document.body.append(own, other);
	return { own, content, other };
}

const items = [{ label: 'Fechas', run: () => {} }];

describe('PopupMenu', () => {
	it('stays open when something else scrolls and its trigger stays put', async () => {
		const { content, other } = boxes();
		render(PopupMenu, { target: content, props: { label: 'Añadir condición', items } });

		await page.getByRole('button', { name: 'Añadir condición' }).click();
		await expect.element(page.getByRole('menuitem', { name: 'Fechas' })).toBeVisible();

		other.scrollTop = 200;
		other.dispatchEvent(new Event('scroll'));
		await new Promise((resolve) => setTimeout(resolve, 50));

		await expect.element(page.getByRole('menuitem', { name: 'Fechas' })).toBeVisible();
	});

	it('closes when a scroll moves its trigger away', async () => {
		const { own, content } = boxes();
		render(PopupMenu, { target: content, props: { label: 'Añadir condición', items } });

		await page.getByRole('button', { name: 'Añadir condición' }).click();
		await expect.element(page.getByRole('menuitem', { name: 'Fechas' })).toBeVisible();

		own.scrollTop = 200;
		own.dispatchEvent(new Event('scroll'));

		await expect.element(page.getByRole('menu')).not.toBeInTheDocument();
	});
});
