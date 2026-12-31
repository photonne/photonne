<script lang="ts" module>
	/**
	 * What changed on the open asset. `added`: a new asset was created next to
	 * it (a Live Photo frame saved as a still), so lists should reload.
	 */
	export type AssetChange = 'favorite' | 'description' | 'date' | 'tags' | 'added';

	// Material Icons (Apache 2.0) the shared set doesn't have.
	const slideshowPath =
		'M10 8v8l5-4-5-4zm9-5H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V5h14v14z';
	const framePath =
		'M18 4l2 4h-3l-2-4h-2l2 4h-3l-2-4H8l2 4H7L5 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V4h-4z';
	const playPath = 'M8 5v14l11-7z';
	const pausePath = 'M6 19h4V5H6v14zm8-14v14h4V5h-4z';
</script>

<script lang="ts">
	import { apiPath } from '#lib/base.js';
	import { onMount, tick, type Snippet } from 'svelte';
	import { createQuery, useQueryClient } from '@tanstack/svelte-query';
	import { setFavorite, type AssetDetailResponse } from '#lib/api/index.js';
	import { invalidateLibrary } from '#lib/api/query-client.js';
	import {
		listAssetFacesOptions,
		getAssetDetailOptions,
		getAssetDetailQueryKey
	} from '#lib/api/generated/@tanstack/svelte-query.gen.js';
	import Dialog from '#lib/components/Dialog.svelte';
	import { portal } from '#lib/components/portal.js';
	import Icon from '#lib/components/Icon.svelte';
	import { toasts } from '#lib/components/toasts.svelte.js';
	import { dateTime } from '#lib/format.js';
	import { thumbnailUrl } from '#lib/media.js';
	import { m } from '#lib/paraglide/messages.js';
	import { icons } from '#lib/people/icons.js';
	import { asUtc } from './capture-date.js';
	import FaceBoxes from './FaceBoxes.svelte';
	import { visibleFaces } from './faces.js';
	import FramePicker from './FramePicker.svelte';
	import {
		autoAdvanceDelay,
		parseInterval,
		SLIDESHOW_INTERVALS,
		slideshowCommand,
		type SlideshowInterval
	} from './slideshow.js';
	import ViewerPanel, { PANEL_TABS, type PanelTab } from './ViewerPanel.svelte';
	import PopupMenu, { type MenuEntry } from '#lib/components/ui/PopupMenu.svelte';
	import ZoomableImage from './ZoomableImage.svelte';
	import { IDENTITY } from './zoom.js';

	interface Props {
		assetId: string;
		/** `thumbnailsGeneratedAt` of the asset, to hit the cached Large thumbnail. */
		thumbnailVersion?: string | null;
		previous: string | null;
		next: string | null;
		onnavigate: (assetId: string) => void;
		onclose: () => void;
		onchanged: (assetId: string, change: AssetChange) => void;
		/** Large-thumbnail versions of the neighbours, to preload them. */
		neighborVersion?: (assetId: string) => string | null | undefined;
		/** Offered only when the host passes them (not every surface can). */
		ontrash?: () => void;
		onarchive?: () => void;
		onaddtoalbum?: () => void;
		onshare?: () => void;
		/** Download through the host (format choice); a plain link to the original otherwise. */
		ondownload?: () => void;
		/** A page's own buttons for the open photo (restore in the trash…), before the standard ones. */
		actions?: Snippet;
	}

	let {
		assetId,
		thumbnailVersion = null,
		previous,
		next,
		onnavigate,
		onclose,
		onchanged,
		neighborVersion = () => null,
		ontrash,
		onarchive,
		onaddtoalbum,
		onshare,
		ondownload,
		actions
	}: Props = $props();

	const INFO_KEY = 'photonne.viewer.info';
	const TAB_KEY = 'photonne.viewer.tab';
	const INTERVAL_KEY = 'photonne.viewer.slideshow';

	const queryClient = useQueryClient();
	const detail = createQuery(() => getAssetDetailOptions({ path: { assetId } }));

	let dialog = $state<HTMLDivElement>();
	// What the info panel takes at the side: the photo runs on beneath it.
	let viewerWidth = $state(0);
	let mainWidth = $state(0);
	const panelRoom = $derived(Math.max(0, viewerWidth - mainWidth));
	let closeButton = $state<HTMLButtonElement>();
	let image = $state<ZoomableImage>();
	let zoom = $state(IDENTITY);
	let showInfo = $state(readPreference(INFO_KEY) === '1');
	let tab = $state<PanelTab>(parseTab(readPreference(TAB_KEY)));
	let playingLive = $state(false);
	let showFaces = $state(false);
	let selectedFaceId = $state<string | null>(null);
	let pickingFrame = $state(false);
	let showingKeys = $state(false);
	let video = $state<HTMLVideoElement>();

	// Slideshow: `paused` keeps the chrome hidden; Space resumes.
	let slideshow = $state(false);
	let paused = $state(false);
	let interval = $state<SlideshowInterval>(parseInterval(readPreference(INTERVAL_KEY)));
	let enteredFullscreen = false;
	let controlsIdle = $state(false);

	const asset = $derived(detail.data);
	const isVideo = $derived(asset?.type === 'Video');
	const isLive = $derived(asset?.tags.includes('LivePhoto') ?? false);
	const canPickFrame = $derived(isLive && !isVideo && (asset?.canSaveMotionFrame ?? false));
	const previewSrc = $derived(thumbnailUrl(assetId, 'Large', thumbnailVersion));
	const contentSrc = $derived(
		apiPath(`/api/assets/${assetId}/content${asset ? `?v=${asset.checksum}` : ''}`)
	);
	// A video plays from its H.264 copy when the server made one (HEVC, 4K,
	// AVI…), from the original otherwise: /playback picks.
	const playbackSrc = $derived(
		apiPath(`/api/assets/${assetId}/playback${asset ? `?v=${asset.checksum}` : ''}`)
	);

	// Everything past favourite, share and info waits in the "⋮" menu; the
	// keys (S, Shift+F, Delete…) still work with it closed.
	const moreItems: MenuEntry[] = $derived.by(() => {
		const items: MenuEntry[] = [];
		if (onaddtoalbum)
			items.push({ label: m.action_add_to_album(), icon: 'albumAdd', run: onaddtoalbum });
		items.push(
			ondownload
				? { label: m.viewer_download(), icon: 'download', run: ondownload }
				: {
						kind: 'link',
						label: m.viewer_download(),
						icon: 'download',
						href: apiPath(`/api/assets/${assetId}/content?download=true`),
						download: true
					}
		);
		items.push({
			label: m.viewer_slideshow_start(),
			icon: { path: slideshowPath },
			shortcut: 'S',
			run: startSlideshow
		});
		if (!isVideo)
			items.push({
				kind: 'check',
				label: m.viewer_faces_boxes(),
				icon: { path: icons.face },
				shortcut: m.viewer_key_faces(),
				keys: 'Shift+F',
				checked: showFaces,
				disabled: !asset,
				run: toggleFaces
			});
		if (canPickFrame)
			items.push({ label: m.viewer_frame_title(), icon: { path: framePath }, run: pickFrame });
		if (onarchive || ontrash) items.push({ kind: 'separator', id: 'remove' });
		if (onarchive)
			items.push({ label: m.action_archive(), icon: 'archive', shortcut: 'A', run: onarchive });
		if (ontrash)
			items.push({
				label: m.action_trash(),
				icon: 'delete',
				shortcut: m.viewer_key_delete(),
				keys: 'Delete',
				danger: true,
				run: ontrash
			});
		items.push({ kind: 'separator', id: 'help' });
		items.push({
			label: m.viewer_shortcuts_title(),
			icon: 'info',
			shortcut: '?',
			run: () => (showingKeys = true)
		});
		return items;
	});

	function pickFrame() {
		pickingFrame = true;
	}

	// Boxes are drawn on demand; the list in the panel loads them on its own.
	const faces = createQuery(() => ({
		...listAssetFacesOptions({ path: { id: assetId } }),
		enabled: showFaces && !isVideo,
		retry: false
	}));
	const boxes = $derived(showFaces && !isVideo && !slideshow ? visibleFaces(faces.data ?? []) : []);

	// Each asset starts with its Live Photo still, not playing, and no face picked.
	$effect.pre(() => {
		void assetId;
		playingLive = false;
		selectedFaceId = null;
		pickingFrame = false;
	});

	// Warm the cache for the photos the arrows lead to.
	$effect(() => {
		for (const id of [previous, next]) {
			if (id) new Image().src = thumbnailUrl(id, 'Large', neighborVersion(id));
		}
	});

	// The slideshow moves on by itself after the interval; a video plays to
	// its end first (see onended), and at the last photo it waits.
	$effect(() => {
		void assetId;
		const delay = autoAdvanceDelay({
			running: slideshow && !paused,
			isVideo,
			hasNext: next !== null,
			interval
		});
		if (delay === null) return;
		const timer = setTimeout(advance, delay);
		return () => clearTimeout(timer);
	});

	onMount(() => {
		// The dialog itself takes focus, not its first button: no ring on open,
		// and Tab still reaches the controls from here.
		dialog?.focus();
		const previousOverflow = document.body.style.overflow;
		document.body.style.overflow = 'hidden';
		// Leaving fullscreen (the browser's own Esc) ends the slideshow too.
		const onFullscreen = () => {
			if (!document.fullscreenElement && enteredFullscreen) {
				enteredFullscreen = false;
				if (slideshow) stopSlideshow();
			}
		};
		document.addEventListener('fullscreenchange', onFullscreen);
		return () => {
			document.body.style.overflow = previousOverflow;
			document.removeEventListener('fullscreenchange', onFullscreen);
			if (enteredFullscreen && document.fullscreenElement) document.exitFullscreen?.();
		};
	});

	function readPreference(key: string) {
		try {
			return localStorage.getItem(key);
		} catch {
			return null;
		}
	}

	function writePreference(key: string, value: string) {
		try {
			localStorage.setItem(key, value);
		} catch {
			// Preference just isn't remembered.
		}
	}

	function parseTab(value: string | null): PanelTab {
		return PANEL_TABS.includes(value as PanelTab) ? (value as PanelTab) : 'info';
	}

	function toggleInfo() {
		showInfo = !showInfo;
		writePreference(INFO_KEY, showInfo ? '1' : '0');
	}

	function openTab(next: PanelTab) {
		tab = next;
		writePreference(TAB_KEY, next);
		if (!showInfo) toggleInfo();
	}

	function toggleFaces() {
		if (isVideo) return;
		showFaces = !showFaces;
		if (!showFaces) selectedFaceId = null;
	}

	/** A face picked on the photo: the panel shows it in the faces list. */
	function selectFace(faceId: string) {
		selectedFaceId = selectedFaceId === faceId ? null : faceId;
		if (selectedFaceId) openTab('faces');
	}

	// One request at a time: a second press while the first is on its way
	// would ask for the state the heart showed before it.
	let favoriting = false;

	async function favorite() {
		if (!asset || favoriting) return;
		const id = asset.id;
		favoriting = true;
		try {
			const { data } = await setFavorite({
				path: { assetId: id },
				body: { isFavorite: !asset.isFavorite }
			});
			if (!data) {
				toasts.error(m.action_failed());
				return;
			}
			queryClient.setQueryData<AssetDetailResponse>(
				getAssetDetailQueryKey({ path: { assetId: id } }),
				(detail) => detail && { ...detail, isFavorite: data.isFavorite }
			);
			onchanged(id, 'favorite');
			invalidateLibrary();
		} catch {
			toasts.error(m.action_failed());
		} finally {
			favoriting = false;
		}
	}

	function changed(change: AssetChange) {
		queryClient.invalidateQueries({
			queryKey: getAssetDetailQueryKey({ path: { assetId } })
		});
		onchanged(assetId, change);
		// A new date moves the photo in every view (months, map, memories).
		if (change === 'date') invalidateLibrary();
	}

	function frameSaved(newAssetId: string) {
		const original = assetId;
		pickingFrame = false;
		invalidateLibrary();
		onchanged(original, 'added');
		toasts.show(m.viewer_frame_saved(), {
			action: { label: m.viewer_frame_open(), run: () => onnavigate(newAssetId) }
		});
	}

	// --- Slideshow -------------------------------------------------------

	function advance() {
		if (next) onnavigate(next);
	}

	async function startSlideshow() {
		if (slideshow) return;
		image?.reset();
		playingLive = false;
		pickingFrame = false;
		slideshow = true;
		paused = false;
		controlsIdle = false;
		// Fullscreen when the browser allows it; the slideshow works without.
		if (!document.fullscreenElement && dialog?.requestFullscreen) {
			try {
				await dialog.requestFullscreen();
				enteredFullscreen = true;
			} catch {
				enteredFullscreen = false;
			}
		}
		dialog?.focus();
	}

	async function stopSlideshow() {
		slideshow = false;
		paused = false;
		if (enteredFullscreen && document.fullscreenElement) {
			enteredFullscreen = false;
			document.exitFullscreen?.().catch(() => {});
		}
		// The bar comes back: focus returns to it.
		await tick();
		closeButton?.focus();
	}

	function changeInterval(event: Event) {
		interval = parseInterval((event.currentTarget as HTMLSelectElement).value);
		writePreference(INTERVAL_KEY, String(interval));
		// Back to the slideshow's keys (Space pauses rather than reopening the list).
		dialog?.focus();
	}

	// The controls fade out while the photos play and come back on movement.
	$effect(() => {
		if (!slideshow || paused || controlsIdle) return;
		const timer = setTimeout(() => (controlsIdle = true), 2500);
		return () => clearTimeout(timer);
	});

	function wake() {
		controlsIdle = false;
	}

	function togglePlayback() {
		if (!video) return;
		if (video.paused) video.play().catch(() => {});
		else video.pause();
	}

	function videoEnded() {
		if (slideshow && !paused) advance();
	}

	// --- Keyboard --------------------------------------------------------

	/** The help dialog (?): only the keys this viewer answers right now. */
	const shortcutHelp = $derived(
		[
			{ keys: ['←', '→'], label: m.viewer_shortcuts_navigate() },
			{ keys: ['Esc'], label: m.viewer_shortcuts_close() },
			{ keys: ['I'], label: m.viewer_shortcuts_info() },
			{ keys: ['F'], label: m.viewer_shortcuts_favorite() },
			!isVideo && { keys: [m.viewer_key_faces()], label: m.viewer_shortcuts_faces() },
			{ keys: ['S'], label: m.viewer_shortcuts_slideshow() },
			!isVideo && { keys: ['+', '−', '0'], label: m.viewer_shortcuts_zoom() },
			isVideo && { keys: [m.viewer_key_space(), 'K'], label: m.viewer_shortcuts_play() },
			onarchive && { keys: ['A'], label: m.viewer_shortcuts_archive() },
			ontrash && {
				keys: [m.viewer_key_delete(), m.viewer_key_backspace()],
				label: m.viewer_shortcuts_trash()
			},
			{ keys: ['?'], label: m.viewer_shortcuts_help() }
		].filter((row) => !!row)
	);

	function onkeydown(event: KeyboardEvent) {
		const target = event.target as HTMLElement;
		// A dialog over the viewer (person picker…) owns its keys, Escape included.
		if (target.closest('dialog')) return;
		const typing = target.closest('input, textarea, select, [contenteditable="true"]');

		if (slideshow) return slideshowKey(event, !!typing);
		if (pickingFrame) {
			if (event.key === 'Escape') {
				event.preventDefault();
				pickingFrame = false;
			}
			if (event.key === 'Tab') trapFocus(event);
			return;
		}
		if (event.key === 'Escape') {
			event.preventDefault();
			if (zoom.scale > 1) image?.reset();
			else onclose();
			return;
		}
		if (event.key === 'Tab') return trapFocus(event);
		if (event.defaultPrevented) return;
		if (typing || event.ctrlKey || event.metaKey || event.altKey) return;
		// The video's own controls already answer Space while they have focus.
		if (event.key === ' ' && target.closest('video')) return;

		const shortcuts: Record<string, () => void> = {
			ArrowLeft: () => previous && zoom.scale === 1 && onnavigate(previous),
			ArrowRight: () => next && zoom.scale === 1 && onnavigate(next),
			i: toggleInfo,
			f: favorite,
			F: toggleFaces,
			s: startSlideshow,
			'+': () => image?.zoomBy(1.5),
			'=': () => image?.zoomBy(1.5),
			'-': () => image?.zoomBy(1 / 1.5),
			'0': () => image?.reset(),
			Delete: () => ontrash?.(),
			// A Mac keyboard's "delete" key.
			Backspace: () => ontrash?.(),
			a: () => onarchive?.(),
			' ': togglePlayback,
			k: togglePlayback,
			'?': () => (showingKeys = true)
		};
		const action = shortcuts[event.key];
		if (action) {
			event.preventDefault();
			action();
		}
	}

	function slideshowKey(event: KeyboardEvent, typing: boolean) {
		wake();
		const command = slideshowCommand(event.key);
		if (event.key === 'Tab') return trapFocus(event);
		// The interval picker keeps its own keys, except the way out.
		if (!command || (typing && command !== 'exit')) return;
		event.preventDefault();
		if (command === 'exit') stopSlideshow();
		else if (command === 'toggle') paused = !paused;
		else if (command === 'next') advance();
		else if (previous) onnavigate(previous);
	}

	function trapFocus(event: KeyboardEvent) {
		const focusable = [
			...dialog!.querySelectorAll<HTMLElement>(
				'a[href], button:not([disabled]), input, textarea, select, video, [tabindex]:not([tabindex="-1"])'
			)
		].filter((element) => element.offsetParent !== null || element === document.activeElement);
		if (focusable.length === 0) return;
		const first = focusable[0];
		const last = focusable.at(-1)!;
		if (document.activeElement === dialog) {
			event.preventDefault();
			(event.shiftKey ? last : first).focus();
		} else if (event.shiftKey && document.activeElement === first) {
			event.preventDefault();
			last.focus();
		} else if (!event.shiftKey && document.activeElement === last) {
			event.preventDefault();
			first.focus();
		}
	}
</script>

<!-- Shortcuts work wherever the focus is while the viewer is open. -->
<svelte:window {onkeydown} />

<!-- The viewer lives at the end of <body> (portal): no stacking of the page
     it opens from (the map's panel) puts the floating chrome over it. -->
<div class="viewer-anchor">
	<div
		{@attach portal}
		class="viewer dark-surface"
		class:slideshow
		class:video={isVideo}
		class:idle={slideshow && controlsIdle}
		role="dialog"
		aria-modal="true"
		aria-label={asset?.fileName ?? m.viewer_title()}
		tabindex="-1"
		bind:this={dialog}
		bind:clientWidth={viewerWidth}
		style:--panel-room="{panelRoom}px"
		onpointermove={slideshow ? wake : undefined}
	>
		<div class="main" bind:clientWidth={mainWidth}>
			{#if !slideshow}
				<!-- A video gets the bar above it, not over it: its own controls stay reachable. -->
				<header class="bar" class:solid={isVideo}>
					<!-- Two glass capsules, the photo showing between them (as the
				     native viewer): where and when on the left, the tools right. -->
					<div class="lead glass">
						<button
							type="button"
							class="icon-btn"
							bind:this={closeButton}
							title="{m.viewer_close()} · Esc"
							aria-label={m.viewer_close()}
							aria-keyshortcuts="Escape"
							onclick={onclose}
						>
							<Icon name="close" />
						</button>
						<div class="title">
							{#if asset}
								<span>{dateTime(asUtc(asset.capturedAt))}</span>
								<span class="muted">{asset.fileName}</span>
							{/if}
						</div>
					</div>
					<div class="actions glass">
						{@render actions?.()}
						{#if isLive && !isVideo}
							<button
								type="button"
								class="live"
								aria-pressed={playingLive}
								onclick={() => (playingLive = !playingLive)}
							>
								<Icon name="livePhoto" size={18} />
								{m.viewer_live()}
							</button>
						{/if}
						<!-- A video keeps them up here: a dock would cover its controls. -->
						{#if isVideo}{@render quickActions()}{/if}
						{#if isVideo}{@render infoButton()}{/if}
						<PopupMenu label={m.viewer_more()} items={moreItems} />
					</div>
				</header>
			{/if}

			<!-- Before the stage in the tab order, wherever it floats: the arrows
		     stay the last stops. -->
			{#if !slideshow && !isVideo}
				<div class="dock glass">{@render quickActions()}{@render infoButton()}</div>
			{/if}

			<div class="stage">
				{#key slideshow ? assetId : null}
					<div class="slide">
						{#if isVideo}
							<!-- svelte-ignore a11y_media_has_caption -->
							<video
								bind:this={video}
								src={playbackSrc}
								poster={previewSrc}
								controls={!slideshow}
								autoplay
								playsinline
								aria-label={asset?.fileName}
								onended={videoEnded}
								onerror={videoEnded}
							></video>
						{:else}
							<ZoomableImage
								bind:this={image}
								bind:zoom
								{previewSrc}
								fullSrc={contentSrc}
								alt={asset?.caption || asset?.fileName || ''}
								overlay={boxes.length ? faceOverlay : undefined}
								onswipe={(direction) => {
									const target = direction > 0 ? next : previous;
									if (target) onnavigate(target);
								}}
								ondismiss={slideshow ? stopSlideshow : onclose}
							/>
							{#if playingLive}
								<video
									class="live-clip"
									src={apiPath(`/api/assets/${assetId}/motion`)}
									autoplay
									muted
									playsinline
									onended={() => (playingLive = false)}
								></video>
							{/if}
						{/if}
					</div>
				{/key}

				{#if !slideshow}
					{#if previous}
						<button
							type="button"
							class="nav previous glass"
							aria-label={m.viewer_previous()}
							onclick={() => onnavigate(previous)}
						>
							<Icon name="chevronLeft" size={28} />
						</button>
					{/if}
					{#if next}
						<button
							type="button"
							class="nav next glass"
							aria-label={m.viewer_next()}
							onclick={() => onnavigate(next)}
						>
							<Icon name="chevronRight" size={28} />
						</button>
					{/if}
				{/if}
			</div>

			{#if slideshow}
				<div class="slideshow-bar glass" role="toolbar" aria-label={m.viewer_slideshow_label()}>
					<button
						type="button"
						class="icon-btn"
						aria-label={m.viewer_previous()}
						disabled={!previous}
						onclick={() => previous && onnavigate(previous)}
					>
						<Icon name="chevronLeft" />
					</button>
					<button
						type="button"
						class="icon-btn"
						aria-keyshortcuts="Space"
						aria-label={paused ? m.viewer_slideshow_play() : m.viewer_slideshow_pause()}
						onclick={() => (paused = !paused)}
					>
						<Icon path={paused ? playPath : pausePath} />
					</button>
					<button
						type="button"
						class="icon-btn"
						aria-label={m.viewer_next()}
						disabled={!next}
						onclick={advance}
					>
						<Icon name="chevronRight" />
					</button>
					<select
						aria-label={m.viewer_slideshow_interval()}
						value={interval}
						onchange={changeInterval}
					>
						{#each SLIDESHOW_INTERVALS as seconds (seconds)}
							<option value={seconds}>{m.viewer_slideshow_seconds({ seconds })}</option>
						{/each}
					</select>
					<span class="state" role="status">
						{#if paused}{m.viewer_slideshow_paused()}{:else if !next}{m.viewer_slideshow_end()}{/if}
					</span>
					<button
						type="button"
						class="icon-btn"
						aria-keyshortcuts="Escape"
						aria-label={m.viewer_slideshow_exit()}
						onclick={stopSlideshow}
					>
						<Icon name="close" />
					</button>
				</div>
			{/if}

			{#if pickingFrame && !slideshow}
				<FramePicker {assetId} onclose={() => (pickingFrame = false)} onsaved={frameSaved} />
			{/if}
		</div>

		{#if showInfo && asset && !slideshow}
			<ViewerPanel
				{asset}
				{tab}
				ontab={openTab}
				onchanged={changed}
				onopen={onnavigate}
				{selectedFaceId}
				onselectface={(id) => (selectedFaceId = id)}
				showFaceBoxes={showFaces}
				ontogglefaceboxes={toggleFaces}
				onclose={toggleInfo}
			/>
		{/if}
	</div>
</div>

<Dialog open={showingKeys} title={m.viewer_shortcuts_title()} onclose={() => (showingKeys = false)}>
	<dl class="keys">
		{#each shortcutHelp as row (row.label)}
			<dt>
				{#each row.keys as key, index (key)}{#if index > 0}
						/
					{/if}<kbd>{key}</kbd>{/each}
			</dt>
			<dd>{row.label}</dd>
		{/each}
	</dl>
</Dialog>

{#snippet infoButton()}
	<button
		type="button"
		class="icon-btn"
		aria-pressed={showInfo}
		aria-keyshortcuts="I"
		title="{m.viewer_info()} · I"
		aria-label={m.viewer_info()}
		onclick={toggleInfo}
	>
		<Icon name="info" />
	</button>
{/snippet}

{#snippet quickActions()}
	<button
		type="button"
		class="icon-btn favorite"
		aria-pressed={asset?.isFavorite ?? false}
		aria-keyshortcuts="F"
		title="{asset?.isFavorite ? m.viewer_favorite_remove() : m.viewer_favorite_add()} · F"
		aria-label={asset?.isFavorite ? m.viewer_favorite_remove() : m.viewer_favorite_add()}
		disabled={!asset}
		onclick={favorite}
	>
		<Icon name={asset?.isFavorite ? 'favorite' : 'favoriteOutline'} />
	</button>
	{#if onshare}
		<button
			type="button"
			class="icon-btn"
			title={m.viewer_share()}
			aria-label={m.viewer_share()}
			onclick={onshare}
		>
			<Icon name="share" />
		</button>
	{/if}
{/snippet}

{#snippet faceOverlay(scale: number)}
	<FaceBoxes faces={boxes} selectedId={selectedFaceId} {scale} onselect={selectFace} />
{/snippet}

<style>
	/* The viewer is always dark, whatever the app theme (.dark-surface): the
	   photo is the light. A mid, see-through grey over the blurred grid, so
	   the floating panel and buttons stand apart from it; a slideshow and a
	   video, black, as on a screen. */
	.viewer {
		position: fixed;
		inset: 0;
		z-index: 50;
		display: flex;
		background: rgb(66 67 74 / 0.8);
		-webkit-backdrop-filter: blur(28px) saturate(1.2);
		backdrop-filter: blur(28px) saturate(1.2);
		color: #fff;
		outline: none;
	}

	.viewer.slideshow,
	.viewer.video {
		background: #000;
	}

	@media (prefers-reduced-transparency: reduce), (prefers-contrast: more) {
		.viewer {
			background: rgb(66 67 74);
			-webkit-backdrop-filter: none;
			backdrop-filter: none;
		}
	}

	.viewer.idle {
		cursor: none;
	}

	/* Opening: the black fades in and the photo grows into place, the
	   chrome settling a beat later (the native overlay's 320 ms). */
	.viewer {
		animation: viewer-in var(--duration-overlay) var(--ease-standard);
	}

	.stage {
		animation: photo-in var(--duration-overlay) var(--ease-standard);
	}

	.bar,
	.dock {
		animation: viewer-in var(--duration-overlay) var(--ease-standard) 80ms backwards;
	}

	@keyframes viewer-in {
		from {
			opacity: 0;
		}
	}

	@keyframes photo-in {
		from {
			opacity: 0;
			transform: scale(0.94);
		}
	}

	@media (prefers-reduced-motion: reduce) {
		.viewer,
		.stage,
		.bar,
		.dock {
			animation: none;
		}
	}

	.main {
		position: relative;
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
	}

	.bar {
		position: absolute;
		inset: 0 0 auto 0;
		z-index: 2;
		display: flex;
		align-items: center;
		gap: var(--space-3);
		padding: calc(env(safe-area-inset-top, 0px) + var(--float-margin)) var(--float-margin) 0;
		/* The photo between the capsules takes the pointer (swipes, zoom). */
		pointer-events: none;
		transition: opacity var(--duration-chrome);
	}

	.bar > * {
		pointer-events: auto;
	}

	.lead,
	.actions {
		display: flex;
		align-items: center;
		gap: 2px;
		min-width: 0;
		height: 52px;
		padding: 0 6px;
		border-radius: var(--radius-pill);
		box-shadow: var(--shadow-nav);
	}

	.lead {
		gap: var(--space-2);
		max-width: min(360px, 60%);
		padding-right: var(--space-4);
	}

	.title {
		display: grid;
		line-height: 1.25;
		min-width: 0;
		font-size: var(--font-size-sm);
		font-weight: 600;
	}

	.title span {
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	.muted {
		font-size: var(--font-size-xs);
		font-weight: 400;
		color: rgb(255 255 255 / 0.75);
	}

	.actions {
		margin-left: auto;
	}

	/* A video's bar sits above it, on black, so the video's own controls at
	   its bottom stay reachable. */
	.bar.solid {
		position: relative;
		flex: none;
		padding-bottom: var(--float-margin);
		background: #000;
	}

	/* On the photo, the buttons are white whatever is under them. */
	.bar :global(.icon-btn),
	.dock :global(.icon-btn) {
		color: #fff;
	}

	.bar :global(.icon-btn[aria-pressed='true']),
	.dock :global(.icon-btn[aria-pressed='true']) {
		color: var(--color-accent);
	}

	/* A favourite's heart is red, as in the native viewer. */
	.viewer :global(.favorite[aria-pressed='true']) {
		color: var(--color-favorite);
	}

	/* The photo's quick actions, floating over its bottom edge. */
	.dock {
		position: absolute;
		left: 50%;
		bottom: calc(env(safe-area-inset-bottom, 0px) + var(--space-6));
		z-index: 2;
		display: flex;
		gap: var(--space-2);
		padding: 6px var(--space-3);
		border-radius: var(--radius-pill);
		box-shadow: var(--shadow-nav);
		translate: -50% 0;
	}

	.dock :global(.icon-btn) {
		width: 44px;
		height: 44px;
	}

	.live {
		display: inline-flex;
		align-items: center;
		gap: var(--space-1);
		height: var(--control-h-sm);
		margin: 0 var(--space-1);
		padding: 0 var(--space-3);
		border: 1px solid rgb(255 255 255 / 0.5);
		border-radius: 999px;
		background: transparent;
		color: inherit;
		font-size: var(--font-size-xs);
		font-weight: 700;
		letter-spacing: 0.05em;
		cursor: pointer;
	}

	.live[aria-pressed='true'] {
		background: rgb(255 255 255 / 0.2);
	}

	/* The photo takes the whole width, the info panel floating over its
	   side: no strip of background between the two. */
	.stage {
		position: relative;
		flex: 1;
		min-height: 0;
		margin-right: calc(-1 * var(--panel-room, 0px));
		display: grid;
		place-items: center;
	}

	/* Pinned to the stage: the media is sized by the room left, never by its own pixels. */
	.slide {
		position: absolute;
		inset: 0;
		display: grid;
		place-items: center;
	}

	/* Each slide fades in; with reduced motion it just appears. */
	.slideshow .slide {
		animation: slide-in 600ms ease-out;
	}

	@media (prefers-reduced-motion: reduce) {
		.slideshow .slide {
			animation: none;
		}
	}

	@keyframes slide-in {
		from {
			opacity: 0;
		}
	}

	/* The whole slide, letterboxed: the controls (timeline included) sit on its edges. */
	video {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		object-fit: contain;
	}

	.live-clip {
		background: #000;
	}

	/* Glass circles at the edges, quiet until the pointer comes near. */
	.nav {
		position: absolute;
		top: 50%;
		transform: translateY(-50%);
		display: grid;
		place-items: center;
		width: 48px;
		height: 48px;
		padding: 0;
		border-radius: 50%;
		box-shadow: var(--shadow-pill);
		color: #fff;
		cursor: pointer;
		opacity: 0.55;
		transition:
			opacity var(--duration-normal),
			scale var(--duration-emphasis) var(--ease-spring);
	}

	.stage:hover .nav {
		opacity: 0.85;
	}

	.nav:hover,
	.nav:focus-visible {
		opacity: 1;
		scale: 1.06;
	}

	.previous {
		left: var(--float-margin);
	}

	/* Clear of the info panel, which floats over the photo's side. */
	.next {
		right: calc(var(--float-margin) + var(--panel-room, 0px));
	}

	.slideshow-bar {
		position: absolute;
		left: 50%;
		bottom: var(--space-4);
		z-index: 2;
		display: flex;
		align-items: center;
		gap: var(--space-1);
		padding: 6px var(--space-2);
		border-radius: var(--radius-pill);
		box-shadow: var(--shadow-nav);
		transform: translateX(-50%);
		transition: opacity var(--duration-normal);
	}

	.idle .slideshow-bar:not(:focus-within) {
		opacity: 0;
	}

	.slideshow-bar select {
		min-height: var(--control-h-sm);
		border-color: rgb(255 255 255 / 0.3);
		background-color: transparent;
	}

	.state {
		min-width: 0;
		padding: 0 var(--space-2);
		font-size: var(--font-size-sm);
		color: rgb(255 255 255 / 0.75);
		white-space: nowrap;
	}

	.state:empty {
		padding: 0;
	}

	.keys {
		display: grid;
		grid-template-columns: auto 1fr;
		gap: var(--space-2) var(--space-4);
		align-items: center;
		margin: 0;
	}

	.keys dt {
		white-space: nowrap;
		color: var(--color-text-muted);
	}

	.keys dd {
		margin: 0;
	}

	kbd {
		display: inline-block;
		min-width: 1.6em;
		padding: 0 var(--space-1);
		border: 1px solid var(--color-border-strong);
		border-radius: var(--radius-sm);
		font: inherit;
		font-size: var(--font-size-sm);
		text-align: center;
		color: var(--color-text);
	}
</style>
