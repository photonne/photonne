import type { BatchResult } from '#lib/api/index.js';

export interface BulkOutcome {
	succeeded: string[];
	failed: string[];
}

/**
 * What a batch endpoint answered, as an outcome. A request that failed as a
 * whole (no answer) failed every id.
 */
export function batchOutcome(ids: readonly string[], result: BatchResult | undefined): BulkOutcome {
	if (!result) return { succeeded: [], failed: [...ids] };
	return { succeeded: result.succeeded, failed: result.failed.map((failure) => failure.id) };
}

/**
 * Runs `action` on each id, one at a time, for the actions with no batch
 * endpoint. A failure doesn't stop the rest.
 */
export async function runBulk(
	ids: readonly string[],
	action: (id: string) => Promise<boolean>
): Promise<BulkOutcome> {
	const outcome: BulkOutcome = { succeeded: [], failed: [] };
	for (const id of ids) {
		let ok: boolean;
		try {
			ok = await action(id);
		} catch {
			ok = false;
		}
		(ok ? outcome.succeeded : outcome.failed).push(id);
	}
	return outcome;
}

/**
 * What a click on a selectable card does, file-manager style: Shift extends
 * from the anchor, Ctrl/Cmd toggles, and once something is selected a plain
 * click toggles too; otherwise it follows the link.
 */
export function cardClick(
	event: Pick<MouseEvent, 'shiftKey' | 'ctrlKey' | 'metaKey'>,
	selecting: boolean
): 'range' | 'toggle' | 'open' {
	if (event.shiftKey) return 'range';
	if (event.ctrlKey || event.metaKey || selecting) return 'toggle';
	return 'open';
}
