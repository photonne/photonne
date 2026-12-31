<script lang="ts">
	import { fromServer } from '#lib/base.js';
	import { untrack } from 'svelte';
	import { createQuery, useQueryClient } from '@tanstack/svelte-query';
	import { goto } from '$app/navigation';
	import { withAssetParam } from '#lib/viewer/asset-param.js';
	import BatchActionBar from '#lib/actions/BatchActionBar.svelte';
	import LibraryPickerDialog from '#lib/actions/LibraryPickerDialog.svelte';
	import type { BatchActions } from '#lib/actions/batch-actions.svelte.js';
	import {
		addAssetsToAlbumBatch,
		apiErrorCode,
		convertToManualAlbum,
		deleteAlbum,
		getAlbumAssets,
		leaveAlbum,
		removeAssetsFromAlbumBatch,
		restoreAlbumAssets,
		setAlbumCover
	} from '#lib/api/index.js';
	import { getAlbumByIdOptions } from '#lib/api/generated/@tanstack/svelte-query.gen.js';
	import Icon from '#lib/components/Icon.svelte';
	import { toasts } from '#lib/components/toasts.svelte.js';
	import { appHref } from '#lib/navigation/href.js';
	import { m } from '#lib/paraglide/messages.js';
	import CollectionView from '#lib/timeline/CollectionView.svelte';
	import ViewOptionsGroup from '#lib/timeline/ViewOptionsGroup.svelte';
	import type { Selection } from '#lib/timeline/selection.svelte.js';
	import { AlbumList } from './album-list-store.svelte.js';
	import { isSmart } from './album-list.js';
	import AlbumFormDialog from './AlbumFormDialog.svelte';
	import { invalidateAlbums, toggleAlbumPin } from './cache.js';
	import ConfirmDialog from '#lib/components/ConfirmDialog.svelte';
	import { icons } from './icons.js';
	import { orderItems, type ItemOrder } from './item-order.js';
	import PopupMenu, { type MenuEntry } from '#lib/components/ui/PopupMenu.svelte';
	import RemovedPhotosDialog from './RemovedPhotosDialog.svelte';
	import { removalNeedsConfirm } from './removed.js';
	import ShareDialog from './ShareDialog.svelte';
	import { ICON_MOVIE } from '#lib/summaries/icons.js';
	import VideoSummaryDialog from '#lib/summaries/VideoSummaryDialog.svelte';

	let { albumId }: { albumId: string } = $props();

	const queryClient = useQueryClient();
	const albumQuery = createQuery(() => getAlbumByIdOptions({ path: { albumId } }));
	const album = $derived(albumQuery.data);
	const smart = $derived(album ? isSmart(album) : false);

	// A smart album has no manual order: the server returns it newest first.
	let order = $state<ItemOrder>('album');
	/** Ids in the album's own order, to come back to it after a date sort. */
	let albumOrder: string[] = [];

	const list = new AlbumList(async () => {
		const { data } = await getAlbumAssets({ path: { albumId: untrack(() => albumId) } });
		if (!data) return undefined;
		albumOrder = data.map((item) => item.id);
		return orderItems(
			data,
			untrack(() => order),
			(item) => item.fileCreatedAt
		);
	});
	list.start();

	// A smart album has no order of its own: newest first is its order.
	const orders = $derived<{ value: ItemOrder; label: () => string }[]>([
		...(smart ? [] : [{ value: 'album' as const, label: m.albums_order_album }]),
		{ value: smart ? 'album' : 'newest', label: m.albums_order_newest },
		{ value: 'oldest', label: m.albums_order_oldest }
	]);

	function reorder(next: ItemOrder) {
		order = next;
		const index = new Map(albumOrder.map((id, i) => [id, i]));
		const inAlbumOrder = [...list.store.items].sort(
			(a, b) => (index.get(a.id) ?? 0) - (index.get(b.id) ?? 0)
		);
		list.store.items = orderItems(inAlbumOrder, next, (item) => item.capturedAt);
	}

	const canWrite = $derived(album?.canWrite ?? false);
	const canRemove = $derived(canWrite && !smart);
	const ownsPhotos = $derived(album?.isOwner ?? false);

	let editing = $state(false);
	let sharing = $state<'people' | 'links' | null>(null);
	let confirming = $state<'delete' | 'leave' | null>(null);
	let confirmingConvert = $state(false);
	let picking = $state(false);
	let summarising = $state(false);
	let reviewingRemoved = $state(false);
	/** A large removal waiting for its confirmation. */
	let confirmingRemoval = $state<Selection | null>(null);
	let busy = $state(false);

	const menu = $derived.by(() => {
		if (!album) return [];
		const items: MenuEntry[] = [];
		if (canWrite) items.push({ label: m.albums_edit(), icon: 'edit', run: () => (editing = true) });
		if (album.canManagePermissions)
			items.push({
				label: m.albums_share_people(),
				icon: { path: icons.personAdd },
				run: () => (sharing = 'people')
			});
		if (canWrite)
			items.push({ label: m.albums_share_links(), icon: 'link', run: () => (sharing = 'links') });
		if (smart && album.isOwner)
			items.push({
				label: m.albums_convert_manual(),
				icon: { path: icons.photoAlbum },
				run: () => (confirmingConvert = true)
			});
		if (canRemove)
			items.push({
				label: m.albums_removed_recent(),
				icon: 'history',
				run: () => (reviewingRemoved = true)
			});
		items.push({
			label: m.summaries_action_album(),
			icon: { path: ICON_MOVIE },
			run: () => (summarising = true)
		});
		if (album.isOwner || album.canDelete)
			items.push({
				label: m.albums_delete(),
				icon: 'delete',
				danger: true,
				run: () => (confirming = 'delete')
			});
		if (!album.isOwner)
			items.push({
				label: m.albums_leave(),
				icon: { path: icons.leave },
				danger: true,
				run: () => (confirming = 'leave')
			});
		return items;
	});

	/** Large removals ask first; any removal offers Undo and stays in "Quitadas recientemente". */
	function requestRemove(selection: Selection) {
		if (!selection.size || busy) return;
		if (removalNeedsConfirm(selection.size)) confirmingRemoval = selection;
		else void removeFromAlbum(selection);
	}

	async function removeFromAlbum(selection: Selection) {
		const ids = [...selection.ids];
		if (!ids.length || busy) return;
		busy = true;
		const { data, error } = await removeAssetsFromAlbumBatch({
			path: { albumId },
			body: { assetIds: ids }
		});
		busy = false;
		confirmingRemoval = null;
		if (error || !data) {
			toasts.error(m.action_failed());
			return;
		}
		const removed = data.removed;
		if (!removed.length) return;
		list.store.remove(removed);
		selection.set(removed, false);
		invalidateAlbums(queryClient, albumId);
		toasts.show(m.albums_removed({ count: removed.length }), {
			action: {
				label: m.action_undo(),
				run: async () => {
					const { error } = await restoreAlbumAssets({
						path: { albumId },
						body: { assetIds: removed }
					});
					if (error) toasts.error(m.action_failed());
					else restored();
				}
			}
		});
	}

	function restored() {
		invalidateAlbums(queryClient, albumId);
		list.store.reload();
	}

	async function setCover(assetId: string | undefined, selection?: Selection) {
		if (!assetId) return;
		const { error } = await setAlbumCover({ path: { albumId }, body: { assetId } });
		if (error) {
			toasts.error(m.action_failed());
			return;
		}
		selection?.clear();
		invalidateAlbums(queryClient, albumId);
		toasts.show(m.albums_cover_set());
	}

	async function confirm() {
		const action = confirming;
		if (!album || !action) return;
		busy = true;
		const { error } =
			action === 'delete'
				? await deleteAlbum({ path: { albumId } })
				: await leaveAlbum({ path: { albumId } });
		busy = false;
		confirming = null;
		if (error) {
			toasts.error(m.action_failed());
			return;
		}
		invalidateAlbums(queryClient);
		toasts.show(
			action === 'delete'
				? m.albums_deleted({ name: album.name })
				: m.albums_left({ name: album.name })
		);
		await goto(appHref('/albums'), { replace: true });
	}

	/** Adds photos chosen in the library picker; what was already in stays once. */
	async function addFromLibrary(ids: string[]) {
		const { data, error } = await addAssetsToAlbumBatch({
			path: { albumId },
			body: { assetIds: ids }
		});
		if (error || !data) {
			toasts.error(m.action_failed());
			return;
		}
		picking = false;
		invalidateAlbums(queryClient, albumId);
		list.store.reload();
		toasts.show(m.albums_added_from_library({ count: data.added }));
	}

	/** Freezes the smart album: it keeps today's photos and loses its rule. */
	async function convertToManual() {
		busy = true;
		const { error } = await convertToManualAlbum({ path: { albumId } });
		busy = false;
		confirmingConvert = false;
		if (error) {
			toasts.error(m.action_failed());
			return;
		}
		invalidateAlbums(queryClient, albumId);
		order = 'album';
		list.store.reload();
		toasts.show(m.albums_converted());
	}

	function saved() {
		editing = false;
		invalidateAlbums(queryClient, albumId);
		// A new rule means new contents.
		if (smart) list.store.reload();
		toasts.show(m.albums_saved());
	}

	const available = $derived(
		ownsPhotos
			? (['favorite', 'album', 'share', 'download', 'trash'] as const)
			: (['album', 'share', 'download'] as const)
	);
</script>

<svelte:head>
	<title>{album?.name ?? m.nav_albums()} · {m.app_name()}</title>
</svelte:head>

{#if albumQuery.isError}
	<!-- Gone is final; anything else (offline, a server error) may pass, so it gets a retry. -->
	{@const missing = apiErrorCode(albumQuery.error) === 'album_not_found'}
	<div class="missing">
		<p role="alert">{missing ? m.albums_not_found() : m.albums_load_failed()}</p>
		<div class="missing-actions">
			{#if !missing}
				<button type="button" class="btn primary" onclick={() => albumQuery.refetch()}>
					{m.albums_retry()}
				</button>
			{/if}
			<a class="btn" href={appHref('/albums')}>{m.albums_back()}</a>
		</div>
	</div>
{:else}
	<CollectionView
		store={list.store}
		title={album?.name ?? ''}
		cover={fromServer(album?.coverThumbnailUrl)}
		status={albumQuery.isPending ? 'pending' : list.status}
		emptyText={smart ? m.albums_empty_smart() : m.albums_empty_album()}
		emptyHint={smart ? m.albums_empty_smart_hint() : m.albums_empty_album_hint()}
		emptyIcon="album"
		emptyAction={canRemove ? addPhotosAction : undefined}
		headers={false}
		viewerActions={ownsPhotos ? ['trash', 'album'] : ['album']}
	>
		{#snippet viewOptionsExtra()}
			{#if album}
				<ViewOptionsGroup label={m.albums_order()}>
					<div class="orders">
						{#each orders as option (option.value)}
							<label>
								<input
									type="radio"
									name="album-order"
									checked={order === option.value}
									onchange={() => reorder(option.value)}
								/>
								{option.label()}
							</label>
						{/each}
					</div>
				</ViewOptionsGroup>
			{/if}
		{/snippet}

		{#snippet toolbar()}
			{#if album}
				{#if canRemove}
					<button
						type="button"
						class="btn sm tool"
						title={m.albums_add_photos()}
						onclick={() => (picking = true)}
					>
						<Icon name="add" size={18} /><span class="label">{m.albums_add_photos()}</span>
					</button>
				{/if}
				{#if album.canManagePermissions || canWrite}
					<button
						type="button"
						class="btn sm tool"
						title={m.albums_share()}
						onclick={() => (sharing = album.canManagePermissions ? 'people' : 'links')}
					>
						<Icon name="share" size={18} /><span class="label">{m.albums_share()}</span>
					</button>
				{/if}
				<button
					type="button"
					class="icon-btn"
					aria-pressed={album.isPinned}
					aria-label={album.isPinned ? m.albums_unpin() : m.albums_pin()}
					title={album.isPinned ? m.albums_unpin() : m.albums_pin()}
					onclick={() => toggleAlbumPin(queryClient, album)}
				>
					<Icon name="pin" size={18} />
				</button>
				<PopupMenu label={m.albums_more()} items={menu} />
			{/if}
		{/snippet}

		{#snippet header()}
			{#if album}
				<div class="about">
					{#if album.description}<p class="description">{album.description}</p>{/if}
					<p class="meta">
						<span>{m.albums_items({ count: album.assetCount })}</span>
						{#if smart && album.isOwner}
							<!-- The rule lives behind this pill: it opens the editor. -->
							<button
								type="button"
								class="pill"
								title={m.albums_smart_hint()}
								aria-label={m.albums_rules_edit()}
								onclick={() => (editing = true)}
							>
								<Icon path={icons.smart} size={14} />{m.albums_rules()}
							</button>
						{:else if smart}
							<span class="pill" title={m.albums_smart_hint()}>
								<Icon path={icons.smart} size={14} />{m.albums_smart()}
							</span>
						{/if}
						{#if !album.isOwner}
							<span class="pill"><Icon name="people" size={14} />{m.albums_shared_with_you()}</span>
						{:else if album.isShared}
							<span class="pill"><Icon name="people" size={14} />{m.albums_shared()}</span>
						{/if}
						{#if album.hasActiveShareLink}
							<span class="pill"><Icon name="link" size={14} />{m.albums_link_active()}</span>
						{/if}
					</p>
				</div>
			{/if}
		{/snippet}

		{#snippet viewerExtra(assetId: string)}
			{#if canWrite}
				<button
					type="button"
					class="icon-btn viewer-action"
					title={m.albums_set_cover()}
					aria-label={m.albums_set_cover()}
					onclick={() => setCover(assetId)}
				>
					<Icon path={icons.cover} />
				</button>
			{/if}
		{/snippet}

		{#snippet selectionActions(selection: Selection, batch: BatchActions)}
			{#if canRemove}
				<button
					type="button"
					class="icon-btn"
					title={m.albums_remove()}
					aria-label={m.albums_remove()}
					disabled={busy}
					onclick={() => requestRemove(selection)}
				>
					<Icon path={icons.remove} />
				</button>
			{/if}
			{#if canWrite && selection.size === 1}
				<button
					type="button"
					class="icon-btn"
					title={m.albums_set_cover()}
					aria-label={m.albums_set_cover()}
					onclick={() => setCover([...selection.ids][0], selection)}
				>
					<Icon path={icons.cover} />
				</button>
			{/if}
			<BatchActionBar actions={batch} {selection} {available} />
		{/snippet}
	</CollectionView>
{/if}

{#if editing && album}
	<AlbumFormDialog {album} onclose={() => (editing = false)} onsaved={saved} />
{/if}

{#if summarising && album}
	<VideoSummaryDialog
		album={{ id: albumId, name: album.name }}
		onclose={() => (summarising = false)}
	/>
{/if}

{#if reviewingRemoved}
	<RemovedPhotosDialog {albumId} onclose={() => (reviewingRemoved = false)} onrestored={restored} />
{/if}

{#if sharing && album}
	<ShareDialog
		kind="album"
		targetId={albumId}
		name={album.name}
		canManagePeople={album.canManagePermissions}
		canLink={canWrite}
		initialTab={sharing}
		onclose={() => (sharing = null)}
		onchanged={() => invalidateAlbums(queryClient, albumId)}
		onopenphoto={(assetId) => {
			sharing = null;
			goto(withAssetParam(location.href, assetId));
		}}
	/>
{/if}

<ConfirmDialog
	danger
	open={confirming !== null}
	title={confirming === 'leave' ? m.albums_leave_title() : m.albums_delete_title()}
	message={confirming === 'leave'
		? m.albums_leave_message({ name: album?.name ?? '' })
		: m.albums_delete_message({ name: album?.name ?? '' })}
	confirmLabel={confirming === 'leave' ? m.albums_leave() : m.albums_delete()}
	{busy}
	onconfirm={confirm}
	onclose={() => (confirming = null)}
/>

{#snippet addPhotosAction()}
	<button type="button" class="btn primary" onclick={() => (picking = true)}>
		<Icon name="add" size={18} />{m.albums_add_photos()}
	</button>
{/snippet}

{#if picking}
	<LibraryPickerDialog
		title={m.albums_add_photos_to({ name: album?.name ?? '' })}
		confirmLabel={(count) => m.albums_add_photos_confirm({ count })}
		onconfirm={addFromLibrary}
		onclose={() => (picking = false)}
	/>
{/if}

<ConfirmDialog
	open={confirmingConvert}
	title={m.albums_convert_manual_title()}
	message={m.albums_convert_manual_message({ count: album?.assetCount ?? 0 })}
	confirmLabel={m.albums_convert_manual_action()}
	{busy}
	onconfirm={convertToManual}
	onclose={() => (confirmingConvert = false)}
/>

<ConfirmDialog
	danger
	open={confirmingRemoval !== null}
	title={m.albums_remove_confirm_title({ count: confirmingRemoval?.size ?? 0 })}
	message={m.albums_remove_confirm_message()}
	confirmLabel={m.albums_remove()}
	{busy}
	onconfirm={() => confirmingRemoval && removeFromAlbum(confirmingRemoval)}
	onclose={() => (confirmingRemoval = null)}
/>

<style>
	/* The orders, one per row, as a menu's choices. */
	.orders {
		display: grid;
		gap: 2px;
	}

	.orders label {
		display: flex;
		align-items: center;
		gap: var(--space-3);
		min-height: 36px;
		padding: 0 var(--space-3);
		border-radius: var(--radius-pill);
		cursor: pointer;
	}

	.orders label:hover {
		background: var(--color-hover);
	}

	.orders label:has(:checked) {
		background: var(--color-active-pill);
		font-weight: 600;
	}

	.orders input {
		accent-color: var(--color-primary-fill);
	}

	/* Narrow windows keep the icon; the text stays as the accessible name. */
	@media (max-width: 1180px) {
		.tool .label {
			position: absolute;
			width: 1px;
			height: 1px;
			overflow: hidden;
			clip: rect(0 0 0 0);
			white-space: nowrap;
		}

		/* Icon only, it looks like its icon-only neighbours. */
		.tool:has(.label) {
			width: var(--control-h);
			min-height: var(--control-h);
			padding: 0;
			border-color: transparent;
			border-radius: 50%;
			background: transparent;
		}

		.tool:has(.label):hover {
			background: var(--color-hover);
		}
	}

	.about {
		padding: var(--space-1) var(--space-4) var(--space-2);
	}

	.description {
		margin: 0 0 var(--space-1);
		max-width: 80ch;
		white-space: pre-line;
	}

	.meta {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: var(--space-2);
		margin: 0;
		font-size: var(--font-size-sm);
		color: var(--color-text-muted);
	}

	/* On the banner, CollectionView turns --color-surface into white glass. */
	.pill {
		display: inline-flex;
		align-items: center;
		gap: var(--space-1);
		min-height: 24px;
		padding: 0 var(--space-2);
		border-radius: 999px;
		background: var(--color-surface);
		color: var(--color-text);
		font-size: var(--font-size-xs);
		font-weight: 600;
	}

	button.pill {
		border: 1px solid var(--color-border);
		cursor: pointer;
	}

	button.pill:hover {
		border-color: var(--color-accent);
		background: var(--color-accent-soft);
	}

	.viewer-action:hover {
		background: rgb(255 255 255 / 0.12);
	}

	.missing {
		padding: var(--space-6) var(--page-gutter);
		display: grid;
		gap: var(--space-3);
		justify-items: start;
	}

	.missing p {
		margin: 0;
		color: var(--color-text-muted);
	}

	.missing-actions {
		display: flex;
		flex-wrap: wrap;
		gap: var(--space-2);
	}
</style>
