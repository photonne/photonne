<script lang="ts">
	interface Props {
		size?: number;
		markOnly?: boolean;
	}

	let { size = 26, markOnly = false }: Props = $props();
</script>

<!-- The brand of TonneOS (its ui/iconos.js), in the menu when Photonne is its Fotos. -->
<span class="logo">
	<svg viewBox="7.5 11.5 81 81" width={size} height={size} aria-hidden="true">
		<rect class="blue" x="12" y="16" width="34" height="42" rx="9" />
		<path
			fill-rule="evenodd"
			d="M50 12H74A10 10 0 0 1 84 22V42A10 10 0 0 1 74 52H50A10 10 0 0 1 40 42V22A10 10 0 0 1 50 12ZM61 30A5 5 0 1 0 71 30A5 5 0 1 0 61 30Z"
		/>
		<rect x="66" y="56" width="18" height="14" rx="5" />
		<circle class="blue" cx="75" cy="83" r="9" />
	</svg>
	{#if !markOnly}<span class="word">TonneOS</span>{/if}
</span>

<style>
	.logo {
		display: inline-flex;
		align-items: center;
		gap: 10px;
		line-height: 1;
	}

	svg {
		flex: none;
		fill: var(--color-text);
	}

	.blue {
		fill: var(--color-accent);
	}

	.word {
		font-size: var(--font-size-md);
		font-weight: 600;
		letter-spacing: -0.02em;
		color: var(--color-text);
	}
</style>
