package com.photonne.app.ui.devicebackup

import com.photonne.app.data.devicebackup.EnrichmentRepository
import com.photonne.app.ui.TrackedViewModels
import com.photonne.app.ui.json
import com.photonne.app.ui.testApi
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class EnrichmentRetryFailedTest {

    private val vms = TrackedViewModels()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val page = """{"items":[
        {"assetId":"a","failed":1,"failedTaskTypes":["Exif"]},
        {"assetId":"b","pending":1},
        {"assetId":"c","failed":2,"failedTaskTypes":["Thumbnails"]}
    ],"totalAssets":3,"inFlightAssets":1,"failedAssets":2}"""

    /** Paths of the POSTs the screen sent, with [batchSupported] deciding the server's age. */
    private suspend fun retryAllFailed(batchSupported: Boolean): Pair<List<String>, EnrichmentStatusUiState> {
        val posts = mutableListOf<String>()
        val api = testApi { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("/enrichment/pending") -> json(page)
                path.endsWith("/enrichment/retry-failed") -> {
                    posts += path
                    if (batchSupported) json("""{"retried":3,"assets":2}""")
                    else respond("", HttpStatusCode.NotFound)
                }
                path.endsWith("/retry-all") -> {
                    posts += path
                    json("""{"assetId":"x","retried":1}""")
                }
                else -> respond("", HttpStatusCode.NotFound)
            }
        }
        val vm = vms.track(EnrichmentStatusViewModel(EnrichmentRepository(api)))
        vm.refresh()
        vm.state.first { it.items.isNotEmpty() }

        vm.retryAllFailed()
        val state = vm.state.first { !it.isRetryingFailed }
        return posts to state
    }

    @Test
    fun a_server_with_the_endpoint_gets_one_request() = vms.runTest {
        val (posts, state) = retryAllFailed(batchSupported = true)

        assertEquals(listOf("/api/assets/enrichment/retry-failed"), posts)
        assertNull(state.retryFailedError)
    }

    @Test
    fun an_older_server_gets_the_failed_photos_one_by_one() = vms.runTest {
        val (posts, state) = retryAllFailed(batchSupported = false)

        assertEquals(
            setOf("/api/assets/a/enrichment/retry-all", "/api/assets/c/enrichment/retry-all"),
            posts.drop(1).toSet()
        )
        assertEquals(3, posts.size)
        assertNull(state.retryFailedError)
    }
}
