package com.photonne.app.ui.map

import com.photonne.app.data.admin.AdminRepository
import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.asset.AssetDetailRepository
import com.photonne.app.data.events.AssetMutation
import com.photonne.app.data.events.AssetMutationBus
import com.photonne.app.data.map.MapRepository
import com.photonne.app.data.models.MapPoint
import com.photonne.app.ui.TrackedViewModels
import com.photonne.app.ui.json
import com.photonne.app.ui.testApi
import com.photonne.app.ui.testErrorFactory
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The badges a map point carries into the grid cell: video, favorite, Live Photo. */
@OptIn(ExperimentalCoroutinesApi::class)
class MapPointBadgesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val vms = TrackedViewModels()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun point(extra: String) = json.decodeFromString<MapPoint>(
        """{"id":"p","latitude":41.4,"longitude":2.2,"hasThumbnail":true,"date":"2026-01-01T00:00:00Z"$extra}"""
    )

    @Test
    fun a_video_point_reaches_the_grid_cell_as_a_video() {
        assertTrue(point(""","isVideo":true,"aspectRatio":1.78""").toSyntheticItem().isVideo)
    }

    @Test
    fun favorites_and_live_photos_keep_their_badges() {
        val favorite = point(""","isFavorite":true""").toSyntheticItem()
        assertTrue(favorite.isFavorite)
        assertFalse(favorite.isLivePhoto)

        val live = point(""","isLivePhoto":true""").toSyntheticItem()
        assertTrue(live.isLivePhoto)
        assertFalse(live.isFavorite)
    }

    @Test
    fun an_older_server_without_the_flags_leaves_a_plain_photo() {
        val item = point("").toSyntheticItem()
        assertFalse(item.isVideo)
        assertFalse(item.isFavorite)
        assertFalse(item.isLivePhoto)
    }

    @Test
    fun a_favorite_changed_elsewhere_reaches_the_map_without_reloading() = vms.runTest {
        var loads = 0
        val api = testApi { request ->
            when (request.url.encodedPath) {
                "/api/assets/map/points" -> {
                    loads++
                    json("""[{"id":"p","latitude":41.4,"longitude":2.2,"hasThumbnail":true,"date":"2026-01-01T00:00:00Z","isFavorite":false}]""")
                }
                else -> respond("", HttpStatusCode.NotFound)
            }
        }
        val bus = AssetMutationBus()
        val vm = vms.track(
            MapViewModel(
                repository = MapRepository(api),
                assetRepository = AssetDetailRepository(api),
                albumsRepository = AlbumsRepository(api),
                settingsRepository = AdminRepository(api),
                errorFactory = testErrorFactory(api),
                mutationBus = bus,
            )
        )
        vm.ensureLoaded()
        vm.state.first { it.firstLoadComplete }

        bus.emit(AssetMutation.FavoriteChanged("p", isFavorite = true))

        assertTrue(vm.state.first { s -> s.points.single().isFavorite }.points.single().isFavorite)
        assertEquals(1, loads)
    }
}
