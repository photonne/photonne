<script lang="ts">
	import { onMount } from 'svelte';
	import { getShareLinkUploads, type ShareUploadsResponse } from '#lib/api/index.js';
	import { thumbnailUrl } from '#lib/media.js';
	import { m } from '#lib/paraglide/messages.js';

	/**
	 * The photos guests sent through one photo request link, as thumbnails
	 * under the link. Tapping one opens it in the album's viewer.
	 */
	interface Props {
		token: string;
		onopen: (assetId: string) => void;
	}

	let { token, onopen }: Props = $props();

	let uploads = $state<ShareUploadsResponse | null>(null);
	let failed = $state(false);

	onMount(async () => {
		const { data, error } = await getShareLinkUploads({ path: { token } });
		if (error || !data) failed = true;
		else uploads = data;
	});
</script>

<div class="uploads">
	{#if failed}
		<p role="alert" class="note">{m.action_failed()}</p>
	{:else if uploads === null}
		<p class="note" aria-busy="true">…</p>
	{:else}
		{#if uploads.items.length}
			<ul class="thumbs">
				{#each uploads.items as item (item.id)}
					<li>
						<button
							type="button"
							class="thumb"
							aria-label={item.fileName}
							title={item.fileName}
							onclick={() => onopen(item.id)}
						>
							{#if item.hasThumbnails}
								<img
									src={thumbnailUrl(item.id, 'Small', item.thumbnailsGeneratedAt)}
									alt=""
									loading="lazy"
								/>
							{/if}
						</button>
					</li>
				{/each}
			</ul>
		{:else}
			<p class="note">{m.albums_link_guest_photos_empty()}</p>
		{/if}
		{#if uploads.notShown > 0}
			<p class="note">{m.albums_link_guest_not_shown({ count: uploads.notShown })}</p>
		{/if}
	{/if}
</div>

<style>
	.uploads {
		margin-top: var(--space-2);
	}
	.thumbs {
		display: grid;
		grid-template-columns: repeat(auto-fill, minmax(72px, 1fr));
		gap: var(--space-1);
		margin: 0;
		padding: 0;
		list-style: none;
	}
	.thumb {
		display: block;
		width: 100%;
		aspect-ratio: 1;
		padding: 0;
		border: 0;
		border-radius: var(--radius-md);
		overflow: hidden;
		background: var(--color-surface);
		cursor: pointer;
	}
	.thumb img {
		width: 100%;
		height: 100%;
		object-fit: cover;
		display: block;
	}
	.note {
		margin: var(--space-2) 0 0;
		color: var(--color-text-muted);
		font-size: var(--font-size-sm);
	}
</style>
