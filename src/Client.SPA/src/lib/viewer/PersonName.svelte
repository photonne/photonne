<script lang="ts">
	import { m } from '#lib/paraglide/messages.js';
	import { displayName } from '#lib/people/people.js';

	// The faces of a photo come with their people's names (`personName`,
	// `suggestedPersonName`), so naming them takes no request of its own.
	let { name }: { name: string | null } = $props();
</script>

{displayName({ name }, m.people_unnamed())}
