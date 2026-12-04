package com.photonne.app.ui.grid

import com.photonne.app.data.models.TimelineItem
import com.photonne.app.data.settings.TimelineGrouping
import com.photonne.app.data.timeline.TimelineBucketState
import com.photonne.app.ui.timeline.captureLocalDate
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * Server-bucket month key ("yyyy-MM") of an instant. Capture dates are the
 * photo's local wall-clock (decoded via [captureLocalDate]); the server groups
 * buckets on the same stored value, so client keys and headers — month and the
 * per-day headers inside a loaded bucket alike — all derive from that one frame
 * and can never disagree (see docs/development/features/timeline-buckets.md).
 */
internal fun bucketKeyOf(instant: Instant): String {
    val date = instant.captureLocalDate()
    return "${date.year}-${date.monthNumber.toString().padStart(2, '0')}"
}

/**
 * The flattened, render-ready form of the bucket timeline.
 *
 * [mergedItems] is the concatenation of every loaded bucket's items (server
 * merged with device-local), in display order — cell indices in [entries]
 * point into it, exactly like the old flat-list contract, so the click
 * callbacks and the detail pager keep working unchanged.
 */
internal data class BucketEntriesResult(
    val entries: List<TimelineEntry>,
    val mergedItems: List<TimelineItem>,
    /** Loaded buckets' slices of [mergedItems], in display order. */
    val loadedRanges: List<BucketRange>,
    /** Every renderable bucket key, newest first (loaded or not). */
    val bucketOrder: List<String>
)

/**
 * One loaded bucket's slice of `mergedItems`. Ranges sharing a [runId] are
 * temporally contiguous (no unloaded month between them), so a detail pager
 * opened inside the run can swipe across its whole span without silently
 * skipping months.
 */
internal data class BucketRange(
    val bucketKey: String,
    val range: IntRange,
    val runId: Int
)

/**
 * Builds the timeline entry list from bucket states plus device-local items.
 *
 * - Loaded buckets contribute real cells (server items merged with that
 *   month's local items via [mergeTimelineWithLocal]).
 * - Unloaded buckets with NO local items contribute a single
 *   [TimelineEntry.SkeletonBucket] whose count reserves EXACT height
 *   (uniform grid → height is a pure function of the count, so hydration
 *   never shifts scroll).
 * - Unloaded buckets WITH local items render those local items immediately
 *   — photos already on the phone must never wait for the network — plus a
 *   skeleton for the server-count remainder, so the reserved height tracks
 *   the merged result as closely as the overlap allows. The month is
 *   isolated into its own pager run: swiping across it would silently skip
 *   the server-only photos that haven't arrived yet.
 * - Months that exist only on the device become synthetic loaded buckets.
 * - Headers follow [grouping]: one per year, one per month (from the bucket
 *   key, so header and bucket can never disagree), or one per local day
 *   inside loaded buckets.
 */
internal fun buildBucketEntries(
    buckets: List<TimelineBucketState>,
    localItems: List<TimelineItem>,
    grouping: TimelineGrouping
): BucketEntriesResult {
    val localByMonth = localItems.groupBy { bucketKeyOf(it.fileCreatedAt) }
    val serverByKey = buckets.associateBy { it.key }
    val allKeys = (buckets.map { it.key } + localByMonth.keys)
        .distinct()
        .sortedDescending()

    val entries = ArrayList<TimelineEntry>(allKeys.size * 4)
    val merged = ArrayList<TimelineItem>()
    val ranges = ArrayList<BucketRange>()
    val order = ArrayList<String>(allKeys.size)
    var lastHeaderKey: String? = null
    var runId = 0

    fun emitGroupHeader(key: String, title: String) {
        if (key != lastHeaderKey) {
            entries += TimelineEntry.Header(key = key, title = title)
            lastHeaderKey = key
        }
    }

    // Emits one bucket's cells (plus day headers when needed).
    fun emitBucketCells(bucketKey: String, items: List<TimelineItem>) {
        order += bucketKey
        val start = merged.size

        fun emitCell(item: TimelineItem) {
            merged += item
            entries += TimelineEntry.Cell(item = item, index = merged.size - 1)
        }

        if (grouping == TimelineGrouping.Day) {
            // Day headers derive from the items themselves (device timezone).
            var lastDayKey: String? = null
            items.forEach { item ->
                val dayKey = dayKeyOf(item.fileCreatedAt)
                if (dayKey != lastDayKey) {
                    emitGroupHeader(key = dayKey, title = dayLabelOf(item.fileCreatedAt))
                    lastDayKey = dayKey
                }
                emitCell(item)
            }
        } else {
            emitGroupHeader(
                key = monthOrYearKey(bucketKey, grouping),
                title = monthOrYearLabel(bucketKey, grouping)
            )
            items.forEach(::emitCell)
        }

        ranges += BucketRange(bucketKey, start until merged.size, runId)
    }

    for (bucketKey in allKeys) {
        val server = serverByKey[bucketKey]
        val local = localByMonth[bucketKey].orEmpty()

        if (server != null && !server.isLoaded) {
            if (local.isEmpty()) {
                if (server.count == 0) continue
                order += bucketKey
                val days = if (grouping == TimelineGrouping.Day) server.dayPieces() else null
                if (days != null) {
                    // Grouping by day, the month is sized as it will look:
                    // each day under its own heading, starting its own row.
                    var base = 0
                    days.forEach { (date, count) ->
                        emitGroupHeader(key = dayKeyOf(date), title = formatDayHeader(date))
                        entries += TimelineEntry.SkeletonBucket(bucketKey, count, rowIndexBase = base)
                        base += count
                    }
                    runId++
                    continue
                }
                emitGroupHeader(
                    key = monthOrYearKey(bucketKey, grouping),
                    title = monthOrYearLabel(bucketKey, grouping)
                )
                entries += TimelineEntry.SkeletonBucket(bucketKey = bucketKey, count = server.count)
                // An unloaded month interrupts pager continuity.
                runId++
                continue
            }
            // Local-first: the month's device photos render NOW; the server's
            // contribution hydrates in place when the bucket loads. Bump the
            // run before AND after so this partial month never joins a
            // neighbouring run — its server-side photos are still missing.
            runId++
            emitBucketCells(
                bucketKey = bucketKey,
                items = local.sortedByDescending { it.fileCreatedAt }
            )
            val remainder = server.count - local.size
            if (remainder > 0) {
                entries += TimelineEntry.SkeletonBucket(bucketKey = bucketKey, count = remainder)
            }
            runId++
            continue
        }

        val items = when {
            server?.items != null -> mergeTimelineWithLocal(server.items, local)
            else -> local.sortedByDescending { it.fileCreatedAt }
        }
        if (items.isEmpty()) continue
        emitBucketCells(bucketKey = bucketKey, items = items)
    }

    return BucketEntriesResult(
        entries = entries,
        mergedItems = merged,
        loadedRanges = ranges,
        bucketOrder = order
    )
}

/**
 * The month's days as dates with their counts, newest first, or null when
 * the server sent none or they don't add up to the month (then the month
 * stays one block, as with an older server).
 */
private fun TimelineBucketState.dayPieces(): List<Pair<LocalDate, Int>>? {
    val days = days?.takeIf { it.isNotEmpty() } ?: return null
    if (days.sumOf { it.count } != count || days.any { it.count <= 0 }) return null
    val year = key.substringBefore('-').toIntOrNull() ?: return null
    val month = key.substringAfter('-').toIntOrNull() ?: return null
    return days.sortedByDescending { it.day }.map { day ->
        val date = runCatching { LocalDate(year, month, day.day) }.getOrNull() ?: return null
        date to day.count
    }
}

private fun dayKeyOf(date: LocalDate): String =
    "${date.year}-${date.monthNumber.toString().padStart(2, '0')}-${date.dayOfMonth.toString().padStart(2, '0')}"

/**
 * Builds the compressed Year-view entry list from per-year summaries: one
 * header per year (carrying the year's total count) followed by the sampled
 * items as cells. No skeletons and no bucket plumbing — the summaries are
 * self-contained, so [BucketEntriesResult.loadedRanges]/[BucketEntriesResult.bucketOrder]
 * stay empty (Year-view clicks navigate to the Month view, never open the
 * detail pager, and bucket visibility loading is disabled at that level).
 */
internal fun buildYearSummaryEntries(
    summaries: List<com.photonne.app.data.models.TimelineYearSummary>
): BucketEntriesResult {
    val entries = ArrayList<TimelineEntry>()
    val merged = ArrayList<TimelineItem>()
    summaries
        .sortedByDescending { it.year } // newest first, defensively re-pinned
        .forEach { summary ->
            if (summary.items.isEmpty()) return@forEach
            entries += TimelineEntry.Header(
                key = summary.year.toString(),
                title = summary.year.toString(),
                count = summary.count
            )
            summary.items.forEach { item ->
                merged += item
                entries += TimelineEntry.Cell(item = item, index = merged.size - 1)
            }
        }
    return BucketEntriesResult(
        entries = entries,
        mergedItems = merged,
        loadedRanges = emptyList(),
        bucketOrder = emptyList()
    )
}

/**
 * The contiguous loaded slice of `mergedItems` around [mergedIndex]: all
 * ranges sharing the clicked range's run. Returns the slice plus its start
 * offset so callers can rebase the clicked index; null when the index isn't
 * inside any loaded range (can't happen from a real cell click).
 */
internal fun contiguousRunAround(
    mergedIndex: Int,
    result: BucketEntriesResult
): Pair<List<TimelineItem>, Int>? {
    val clicked = result.loadedRanges.firstOrNull { mergedIndex in it.range } ?: return null
    val run = result.loadedRanges.filter { it.runId == clicked.runId }
    val start = run.first().range.first
    val end = run.last().range.last
    return result.mergedItems.subList(start, end + 1) to start
}

/**
 * Continuación hacia delante (meses más antiguos) de una tanda de visor abierta
 * con [contiguousRunAround]: los elementos de la tanda viva que siguen al último
 * de [opened] que aún existe, más la clave del siguiente mes que hay que cargar
 * para seguir (null cuando la tanda ya llega al mes más antiguo). Al cargar ese
 * mes, [buildBucketEntries] lo une a la misma tanda y aparece en la siguiente
 * llamada. Hacia atrás, ver [runContinuationBefore].
 */
internal data class RunContinuation(
    val items: List<TimelineItem>,
    val nextBucketKey: String?
)

internal fun runContinuationAfter(
    opened: List<TimelineItem>,
    result: BucketEntriesResult
): RunContinuation {
    val none = RunContinuation(emptyList(), null)
    if (opened.isEmpty() || result.loadedRanges.isEmpty()) return none
    val indexById = HashMap<String, Int>(result.mergedItems.size)
    result.mergedItems.forEachIndexed { i, item -> indexById[item.id] = i }
    // El último abierto puede haberse borrado; vale cualquiera anterior.
    val anchor = opened.asReversed().firstNotNullOfOrNull { indexById[it.id] } ?: return none
    val clicked = result.loadedRanges.firstOrNull { anchor in it.range } ?: return none
    val run = result.loadedRanges.filter { it.runId == clicked.runId }
    val end = run.last().range.last
    val openedIds = opened.mapTo(HashSet()) { it.id }
    val tail = result.mergedItems.subList(anchor + 1, end + 1).filterNot { it.id in openedIds }
    val lastKeyIndex = result.bucketOrder.indexOf(run.last().bucketKey)
    val next = if (lastKeyIndex >= 0) result.bucketOrder.getOrNull(lastKeyIndex + 1) else null
    return RunContinuation(tail, next)
}

/**
 * Continuación hacia atrás (meses más recientes) de una tanda de visor: los
 * elementos de la tanda viva que preceden al primero de [opened] que aún
 * existe, más la clave del mes anterior que hay que cargar para seguir (null
 * cuando la tanda ya empieza en el mes más reciente). El visor los antepone y
 * compensa el índice del pager (las páginas van por id), así que la foto bajo
 * el dedo no se mueve.
 */
internal fun runContinuationBefore(
    opened: List<TimelineItem>,
    result: BucketEntriesResult
): RunContinuation {
    val none = RunContinuation(emptyList(), null)
    if (opened.isEmpty() || result.loadedRanges.isEmpty()) return none
    val indexById = HashMap<String, Int>(result.mergedItems.size)
    result.mergedItems.forEachIndexed { i, item -> indexById[item.id] = i }
    // El primero abierto puede haberse borrado; vale cualquiera posterior.
    val anchor = opened.firstNotNullOfOrNull { indexById[it.id] } ?: return none
    val clicked = result.loadedRanges.firstOrNull { anchor in it.range } ?: return none
    val run = result.loadedRanges.filter { it.runId == clicked.runId }
    val start = run.first().range.first
    val openedIds = opened.mapTo(HashSet()) { it.id }
    val head = result.mergedItems.subList(start, anchor).filterNot { it.id in openedIds }
    val firstKeyIndex = result.bucketOrder.indexOf(run.first().bucketKey)
    val previous = if (firstKeyIndex > 0) result.bucketOrder[firstKeyIndex - 1] else null
    return RunContinuation(head, previous)
}

/**
 * Sigue una tanda de visor abierta desde el timeline a medida que llegan meses:
 * acumula lo que se va añadiendo al final y al principio (nunca lo retira,
 * aunque el almacén descargue luego esos meses) y recuerda qué meses tocan
 * pedir a continuación por cada lado. Se crea una por apertura del visor;
 * [follow] y [followBefore] son baratas si el resultado no ha cambiado.
 */
internal class TimelineRunFollower(private val opened: List<TimelineItem>) {
    private var appended: List<TimelineItem> = emptyList()
    private var prepended: List<TimelineItem> = emptyList()
    private var lastResult: BucketEntriesResult? = null

    var nextBucketKey: String? = null
        private set

    /** Mes más reciente que falta por cargar antes de la tanda. */
    var previousBucketKey: String? = null
        private set

    /** Lo añadido al final de la tanda (meses más antiguos). */
    fun follow(result: BucketEntriesResult?): List<TimelineItem> {
        update(result)
        return appended
    }

    /** Lo antepuesto a la tanda (meses más recientes), en orden de visor. */
    fun followBefore(result: BucketEntriesResult?): List<TimelineItem> {
        update(result)
        return prepended
    }

    private fun update(result: BucketEntriesResult?) {
        if (result == null || result === lastResult) return
        lastResult = result
        val after = runContinuationAfter(opened + appended, result)
        if (after.items.isNotEmpty()) appended = appended + after.items
        nextBucketKey = after.nextBucketKey
        val before = runContinuationBefore(prepended + opened, result)
        if (before.items.isNotEmpty()) prepended = before.items + prepended
        previousBucketKey = before.nextBucketKey
    }
}

/**
 * Expands the visible bucket keys with their immediate neighbours in
 * [BucketEntriesResult.bucketOrder] so scrolling into a month never starts
 * from a cold skeleton. Preserves order, drops duplicates.
 */
internal fun expandWithNeighborBuckets(
    visible: List<String>,
    bucketOrder: List<String>
): List<String> {
    if (visible.isEmpty() || bucketOrder.isEmpty()) return visible
    val indexByKey = bucketOrder.withIndex().associate { (i, k) -> k to i }
    val out = LinkedHashSet<String>()
    visible.forEach { key ->
        val i = indexByKey[key] ?: return@forEach
        out += key
        bucketOrder.getOrNull(i - 1)?.let { out += it }
        bucketOrder.getOrNull(i + 1)?.let { out += it }
    }
    return out.toList()
}

private fun monthOrYearKey(bucketKey: String, grouping: TimelineGrouping): String =
    when (grouping) {
        TimelineGrouping.Year -> bucketKey.substringBefore('-')
        // Day grouping only lands here for unloaded buckets, whose day
        // breakdown is unknown — fall back to the month header.
        TimelineGrouping.Month, TimelineGrouping.Day -> bucketKey
    }

private fun monthOrYearLabel(bucketKey: String, grouping: TimelineGrouping): String {
    val year = bucketKey.substringBefore('-').toIntOrNull() ?: return bucketKey
    if (grouping == TimelineGrouping.Year) return year.toString()
    val month = bucketKey.substringAfter('-').toIntOrNull() ?: return bucketKey
    return formatLocalizedMonth(LocalDate(year, month, 1))
}
