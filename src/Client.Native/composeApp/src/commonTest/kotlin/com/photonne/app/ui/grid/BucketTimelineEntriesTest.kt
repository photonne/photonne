package com.photonne.app.ui.grid

import com.photonne.app.data.models.TimelineItem
import com.photonne.app.data.settings.TimelineGrouping
import com.photonne.app.data.timeline.TimelineBucketState
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun item(id: String, isoDate: String, localUri: String? = null) = TimelineItem(
    id = id,
    fileName = "$id.jpg",
    fullPath = "/photos/$id.jpg",
    fileSize = 1L,
    fileCreatedAt = Instant.parse(isoDate),
    fileModifiedAt = Instant.parse(isoDate),
    extension = ".jpg",
    scannedAt = Instant.parse(isoDate),
    type = "IMAGE",
    localUri = localUri
)

private fun loaded(key: String, vararg items: TimelineItem) =
    TimelineBucketState(key = key, count = items.size, items = items.toList())

private fun skeleton(key: String, count: Int) =
    TimelineBucketState(key = key, count = count)

class BucketTimelineEntriesTest {

    @Test
    fun loaded_and_unloaded_buckets_interleave_headers_cells_and_skeletons() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded("2026-02", item("feb-1", "2026-02-20T10:00:00Z")),
                skeleton("2026-01", 42),
                loaded("2025-12", item("dec-1", "2025-12-25T10:00:00Z"))
            ),
            localItems = emptyList(),
            grouping = TimelineGrouping.Month
        )

        val kinds = result.entries.map { it::class.simpleName }
        assertEquals(
            listOf("Header", "Cell", "Header", "SkeletonBucket", "Header", "Cell"),
            kinds
        )
        val skeletonEntry = result.entries.filterIsInstance<TimelineEntry.SkeletonBucket>().single()
        assertEquals("2026-01", skeletonEntry.bucketKey)
        assertEquals(42, skeletonEntry.count)
        // Merged list only contains loaded items, with sequential indices.
        assertEquals(listOf("feb-1", "dec-1"), result.mergedItems.map { it.id })
        assertEquals(
            listOf(0, 1),
            result.entries.filterIsInstance<TimelineEntry.Cell>().map { it.index }
        )
    }

    @Test
    fun year_grouping_emits_one_header_per_year_across_buckets() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded("2026-02", item("feb-1", "2026-02-20T10:00:00Z")),
                skeleton("2026-01", 10),
                loaded("2025-12", item("dec-1", "2025-12-25T10:00:00Z"))
            ),
            localItems = emptyList(),
            grouping = TimelineGrouping.Year
        )

        val headers = result.entries.filterIsInstance<TimelineEntry.Header>()
        assertEquals(listOf("2026", "2025"), headers.map { it.key })
    }

    @Test
    fun day_grouping_emits_day_headers_inside_loaded_buckets() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded(
                    "2026-02",
                    item("feb-1", "2026-02-20T10:00:00Z"),
                    item("feb-2", "2026-02-20T09:00:00Z"),
                    item("feb-3", "2026-02-10T10:00:00Z")
                ),
                skeleton("2026-01", 5)
            ),
            localItems = emptyList(),
            grouping = TimelineGrouping.Day
        )

        val headers = result.entries.filterIsInstance<TimelineEntry.Header>()
        // Two day headers for February + the month-level fallback header for
        // the unloaded January bucket.
        assertEquals(3, headers.size)
        assertEquals("2026-01", headers.last().key)
    }

    @Test
    fun local_only_months_become_synthetic_buckets_in_order() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded("2026-02", item("feb-1", "2026-02-20T10:00:00Z")),
                loaded("2025-12", item("dec-1", "2025-12-25T10:00:00Z"))
            ),
            localItems = listOf(item("local-jan", "2026-01-10T10:00:00Z", localUri = "uri")),
            grouping = TimelineGrouping.Month
        )

        assertEquals(listOf("2026-02", "2026-01", "2025-12"), result.bucketOrder)
        assertEquals(listOf("feb-1", "local-jan", "dec-1"), result.mergedItems.map { it.id })
    }

    @Test
    fun local_items_merge_into_their_loaded_bucket() {
        val result = buildBucketEntries(
            buckets = listOf(loaded("2026-02", item("feb-1", "2026-02-20T10:00:00Z"))),
            localItems = listOf(item("local-feb", "2026-02-25T10:00:00Z", localUri = "uri")),
            grouping = TimelineGrouping.Month
        )

        // Newer local item sorts before the server item, same bucket.
        assertEquals(listOf("local-feb", "feb-1"), result.mergedItems.map { it.id })
        assertEquals(1, result.loadedRanges.size)
    }

    @Test
    fun local_items_of_unloaded_months_render_immediately_with_skeleton_remainder() {
        val result = buildBucketEntries(
            buckets = listOf(skeleton("2026-02", 30)),
            localItems = listOf(item("local-feb", "2026-02-25T10:00:00Z", localUri = "uri")),
            grouping = TimelineGrouping.Month
        )

        // Local-first: photos already on the phone never wait for the network.
        // The skeleton only reserves the server-count remainder so hydration
        // doesn't shift scroll.
        assertEquals(listOf("local-feb"), result.mergedItems.map { it.id })
        assertEquals(29, result.entries.filterIsInstance<TimelineEntry.SkeletonBucket>().single().count)
    }

    @Test
    fun partial_local_month_is_isolated_from_neighbouring_pager_runs() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded("2026-03", item("mar-1", "2026-03-05T10:00:00Z")),
                skeleton("2026-02", 30),
                loaded("2026-01", item("jan-1", "2026-01-05T10:00:00Z"))
            ),
            localItems = listOf(item("local-feb", "2026-02-25T10:00:00Z", localUri = "uri")),
            grouping = TimelineGrouping.Month
        )

        // Swiping the pager inside the half-hydrated February must not bleed
        // into March or January: the server-only photos in between are still
        // missing, so each of the three months lives in its own run.
        val runIds = result.loadedRanges.map { it.runId }
        assertEquals(3, runIds.distinct().size)
    }

    @Test
    fun empty_unloaded_buckets_are_skipped_entirely() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded("2026-02", item("feb-1", "2026-02-20T10:00:00Z")),
                skeleton("2026-01", 0)
            ),
            localItems = emptyList(),
            grouping = TimelineGrouping.Month
        )

        assertEquals(listOf("2026-02"), result.bucketOrder)
        assertEquals(1, result.entries.filterIsInstance<TimelineEntry.Header>().size)
    }

    @Test
    fun run_follower_prepends_the_newer_month_once_it_loads() {
        val mar = item("mar-1", "2026-03-05T10:00:00Z")
        val feb1 = item("feb-1", "2026-02-20T10:00:00Z")
        val feb2 = item("feb-2", "2026-02-10T10:00:00Z")
        val before = buildBucketEntries(
            buckets = listOf(skeleton("2026-03", 1), loaded("2026-02", feb1, feb2)),
            localItems = emptyList(),
            grouping = TimelineGrouping.Month
        )
        val follower = TimelineRunFollower(listOf(feb1, feb2))

        // March isn't loaded yet: nothing to prepend, but it's the one to ask for.
        assertTrue(follower.followBefore(before).isEmpty())
        assertEquals("2026-03", follower.previousBucketKey)

        val after = buildBucketEntries(
            buckets = listOf(loaded("2026-03", mar), loaded("2026-02", feb1, feb2)),
            localItems = emptyList(),
            grouping = TimelineGrouping.Month
        )
        assertEquals(listOf("mar-1"), follower.followBefore(after).map { it.id })
        // Newest month reached: nothing more before it.
        assertNull(follower.previousBucketKey)
        // The forward side is untouched.
        assertTrue(follower.follow(after).isEmpty())
    }

    @Test
    fun run_continuation_before_skips_what_was_already_opened() {
        val mar = item("mar-1", "2026-03-05T10:00:00Z")
        val feb = item("feb-1", "2026-02-20T10:00:00Z")
        val result = buildBucketEntries(
            buckets = listOf(loaded("2026-03", mar), loaded("2026-02", feb)),
            localItems = emptyList(),
            grouping = TimelineGrouping.Month
        )

        val continuation = runContinuationBefore(listOf(mar, feb), result)

        assertTrue(continuation.items.isEmpty())
        assertNull(continuation.nextBucketKey)
    }

    @Test
    fun contiguous_run_is_bounded_by_unloaded_buckets() {
        val result = buildBucketEntries(
            buckets = listOf(
                loaded("2026-03", item("mar-1", "2026-03-05T10:00:00Z")),
                loaded("2026-02", item("feb-1", "2026-02-20T10:00:00Z")),
                skeleton("2026-01", 10),
                loaded("2025-12", item("dec-1", "2025-12-25T10:00:00Z"))
            ),
            localItems = emptyList(),
            grouping = TimelineGrouping.Month
        )

        // Clicking feb-1 (index 1): run covers mar+feb, not dec.
        val run = contiguousRunAround(mergedIndex = 1, result = result)
        assertNotNull(run)
        assertEquals(listOf("mar-1", "feb-1"), run.first.map { it.id })
        assertEquals(0, run.second)

        // Clicking dec-1 (index 2): its own single-bucket run.
        val decRun = contiguousRunAround(mergedIndex = 2, result = result)
        assertNotNull(decRun)
        assertEquals(listOf("dec-1"), decRun.first.map { it.id })
        assertEquals(2, decRun.second)

        // An index outside every loaded range has no run.
        assertNull(contiguousRunAround(mergedIndex = 99, result = result))
    }

    @Test
    fun neighbor_expansion_adds_adjacent_buckets_only() {
        val order = listOf("2026-03", "2026-02", "2026-01", "2025-12")

        assertEquals(
            listOf("2026-02", "2026-03", "2026-01"),
            expandWithNeighborBuckets(listOf("2026-02"), order)
        )
        assertEquals(
            listOf("2026-03", "2026-02"),
            expandWithNeighborBuckets(listOf("2026-03"), order)
        )
        // Unknown keys are dropped silently.
        assertTrue(expandWithNeighborBuckets(listOf("1999-01"), order).isEmpty())
    }

    @Test
    fun year_summaries_build_one_header_per_year_with_count() {
        val result = buildYearSummaryEntries(
            listOf(
                com.photonne.app.data.models.TimelineYearSummary(
                    year = 2025, // out of order on purpose — builder re-pins desc
                    count = 1,
                    items = listOf(item("dec-1", "2025-12-25T10:00:00Z"))
                ),
                com.photonne.app.data.models.TimelineYearSummary(
                    year = 2026,
                    count = 8214,
                    items = listOf(
                        item("feb-1", "2026-02-20T10:00:00Z"),
                        item("ene-1", "2026-01-10T10:00:00Z")
                    )
                )
            )
        )

        val headers = result.entries.filterIsInstance<TimelineEntry.Header>()
        assertEquals(listOf("2026", "2025"), headers.map { it.key })
        assertEquals(listOf(8214, 1), headers.map { it.count })
        assertEquals(listOf("feb-1", "ene-1", "dec-1"), result.mergedItems.map { it.id })
        // Year view has no bucket plumbing: no detail pager, no bucket loads.
        assertTrue(result.loadedRanges.isEmpty())
        assertTrue(result.bucketOrder.isEmpty())
    }

    @Test
    fun truncate_caps_rows_per_group_but_keeps_headers() {
        val rows = listOf(
            TimelineRowEntry.Header(key = "2026", title = "2026"),
            row("a"), row("b"), row("c"),
            TimelineRowEntry.Header(key = "2025", title = "2025"),
            row("d")
        )

        val truncated = truncateRowsPerGroup(rows, maxRows = 2)

        assertEquals(
            listOf("2026", "r:a", "r:b", "2025", "r:d"),
            truncated.map {
                when (it) {
                    is TimelineRowEntry.Header -> it.key
                    is TimelineRowEntry.Row -> "r:${it.row.cells.first().item.id}"
                    is TimelineRowEntry.SkeletonRow -> "s"
                }
            }
        )
    }

    @Test
    fun grouped_count_formats_with_thousands_separator() {
        assertEquals("999", formatGroupedCount(999))
        assertEquals("8 214", formatGroupedCount(8214))
        assertEquals("1 234 567", formatGroupedCount(1234567))
    }

    private fun row(id: String) = TimelineRowEntry.Row(
        TimelineRow(
            cells = listOf(TimelineEntry.Cell(item(id, "2026-01-01T10:00:00Z"), index = 0)),
            rowHeightDp = 35f,
            columns = 1
        )
    )

    @Test
    fun grouping_by_day_sizes_an_unloaded_month_day_by_day_from_its_counts() {
        val month = TimelineBucketState(
            key = "2026-01", count = 7,
            days = listOf(
                com.photonne.app.data.models.TimelineDayCount(20, 5),
                com.photonne.app.data.models.TimelineDayCount(3, 2)
            )
        )
        val result = buildBucketEntries(listOf(month), emptyList(), TimelineGrouping.Day)

        val headers = result.entries.filterIsInstance<TimelineEntry.Header>().map { it.key }
        assertEquals(listOf("2026-01-20", "2026-01-03"), headers)
        val pieces = result.entries.filterIsInstance<TimelineEntry.SkeletonBucket>()
        assertEquals(listOf(5, 2), pieces.map { it.count })
        assertTrue(pieces.all { it.bucketKey == "2026-01" })
        assertEquals(listOf("2026-01"), result.bucketOrder)

        // Each day starts its own row, and no two skeleton rows share a key.
        val rows = packUniformRows(result.entries, containerWidthDp = 400f, minCellSizeDp = 100f, spacingDp = 0f)
            .filterIsInstance<TimelineRowEntry.SkeletonRow>()
        assertEquals(listOf(4, 1, 2), rows.map { it.cellCount })
        assertEquals(rows.size, rows.map { it.rowIndex }.distinct().size)
    }

    @Test
    fun day_counts_that_dont_add_up_leave_the_month_as_one_block() {
        val month = TimelineBucketState(
            key = "2026-01", count = 9,
            days = listOf(com.photonne.app.data.models.TimelineDayCount(20, 5))
        )
        val result = buildBucketEntries(listOf(month), emptyList(), TimelineGrouping.Day)

        assertEquals(listOf("Header", "SkeletonBucket"), result.entries.map { it::class.simpleName })
        assertEquals(9, result.entries.filterIsInstance<TimelineEntry.SkeletonBucket>().single().count)
    }

    @Test
    fun grouping_by_month_ignores_the_day_counts() {
        val month = TimelineBucketState(
            key = "2026-01", count = 7,
            days = listOf(
                com.photonne.app.data.models.TimelineDayCount(20, 5),
                com.photonne.app.data.models.TimelineDayCount(3, 2)
            )
        )
        val result = buildBucketEntries(listOf(month), emptyList(), TimelineGrouping.Month)

        assertEquals(listOf("Header", "SkeletonBucket"), result.entries.map { it::class.simpleName })
    }
}
