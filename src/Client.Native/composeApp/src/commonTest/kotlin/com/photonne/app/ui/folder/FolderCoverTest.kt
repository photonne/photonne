package com.photonne.app.ui.folder

import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.asset.AssetDetailRepository
import com.photonne.app.data.events.AssetMutationBus
import com.photonne.app.data.folder.FoldersRepository
import com.photonne.app.data.models.FolderCoverResult
import com.photonne.app.data.models.FolderSummary
import com.photonne.app.data.models.withCover
import com.photonne.app.ui.TrackedViewModels
import com.photonne.app.ui.json
import com.photonne.app.ui.testApi
import com.photonne.app.ui.testErrorFactory
import com.photonne.app.ui.timelineItemJson
import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class FolderCoverTest {

    private val vms = TrackedViewModels()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val folderJson =
        """{"id":"f","path":"/assets/users/marc/Viajes","name":"Viajes","createdAt":"2026-01-01T00:00:00Z","firstAssetId":"b"}"""

    @Test
    fun choosing_a_photo_sends_it_and_hands_back_the_cover() = vms.runTest {
        val calls = mutableListOf<String>()
        val api = testApi { request ->
            val path = request.url.encodedPath
            when {
                path == "/api/folders/f/cover" && request.method == HttpMethod.Put -> {
                    calls += "PUT " + request.body.toByteArray().decodeToString()
                    json("""{"folderId":"f","firstAssetId":"a","hasCustomCover":true}""")
                }
                path == "/api/folders/f/cover" && request.method == HttpMethod.Delete -> {
                    calls += "DELETE"
                    json("""{"folderId":"f","firstAssetId":"b","hasCustomCover":false}""")
                }
                path == "/api/folders/f/assets" -> json("[${timelineItemJson("a")},${timelineItemJson("b")}]")
                path == "/api/folders/f" -> json(folderJson)
                else -> respond("", HttpStatusCode.NotFound)
            }
        }
        val vm = vms.track(
            FolderDetailViewModel(
                repository = FoldersRepository(api),
                assetRepository = AssetDetailRepository(api),
                albumsRepository = AlbumsRepository(api),
                errorFactory = testErrorFactory(api),
                settings = MapSettings(),
                mutationBus = AssetMutationBus(),
            )
        )
        vm.open("f", "Viajes", null)
        vm.state.first { !it.isLoading && it.items.isNotEmpty() }
        vm.toggleSelection("a")

        val chosen = CompletableDeferred<FolderCoverResult>()
        vm.setCover("a") { chosen.complete(it) }
        val cover = chosen.await()

        assertEquals("a", cover.firstAssetId)
        assertTrue(cover.hasCustomCover)
        assertTrue(vm.state.value.selection.isEmpty(), "the photo used as cover leaves the selection")
        assertTrue(calls.single().startsWith("PUT") && "\"assetId\":\"a\"" in calls.single())

        val cleared = CompletableDeferred<FolderCoverResult>()
        vm.setCover(null) { cleared.complete(it) }
        assertEquals("b", cleared.await().firstAssetId)
        assertFalse(cleared.await().hasCustomCover)
        assertEquals("DELETE", calls.last())
    }

    @Test
    fun a_cover_lands_only_on_its_own_folder() {
        val folder = FolderSummary(
            id = "f", path = "/f", name = "f", createdAt = Instant.parse("2026-01-01T00:00:00Z"), firstAssetId = "b"
        )
        val updated = folder.withCover(FolderCoverResult("f", "a", hasCustomCover = true))
        assertEquals("a", updated.firstAssetId)
        assertTrue(updated.hasCustomCover)

        val other = folder.withCover(FolderCoverResult("g", "a", hasCustomCover = true))
        assertNotNull(other)
        assertEquals(folder, other)
    }
}
