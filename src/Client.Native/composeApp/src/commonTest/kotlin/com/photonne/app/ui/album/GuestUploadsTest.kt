package com.photonne.app.ui.album

import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.models.ShareUploadsResult
import com.photonne.app.ui.TrackedViewModels
import com.photonne.app.ui.json
import com.photonne.app.ui.testApi
import com.photonne.app.ui.testErrorFactory
import com.photonne.app.ui.timelineItemJson
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** The photos guests sent through a request link, as the album's share sheet opens them. */
@OptIn(ExperimentalCoroutinesApi::class)
class GuestUploadsTest {

    private val vms = TrackedViewModels()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun load(serverHasRoute: Boolean): ShareUploadsResult? {
        val api = testApi { request ->
            if (serverHasRoute && request.url.encodedPath == "/api/share/sent/tok/uploads") {
                json("""{"uploadCount":3,"notShown":1,"items":[${timelineItemJson("a")},${timelineItemJson("b")}]}""")
            } else respond("", HttpStatusCode.NotFound)
        }
        val vm = vms.track(AlbumSharesViewModel(AlbumsRepository(api), testErrorFactory(api)))
        val done = CompletableDeferred<ShareUploadsResult?>()
        vm.guestUploads("tok") { done.complete(it) }
        val result = done.await()
        assertFalse(vm.state.value.isMutating)
        return result
    }

    @Test
    fun the_links_photos_come_back_newest_first_with_what_cant_be_shown() = vms.runTest {
        val result = load(serverHasRoute = true)
        assertEquals(listOf("a", "b"), result?.items?.map { it.id })
        assertEquals(1, result?.notShown)
    }

    @Test
    fun a_server_without_the_route_answers_null() = vms.runTest {
        assertNull(load(serverHasRoute = false))
    }
}
