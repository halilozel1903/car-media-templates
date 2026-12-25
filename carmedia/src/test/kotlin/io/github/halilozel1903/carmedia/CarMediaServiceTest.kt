package io.github.halilozel1903.carmedia

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.MediaSession
import androidx.car.app.OnDoneCallback
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.media.model.MediaPlaybackTemplate
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridSection
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.RowSection
import androidx.car.app.model.Section
import androidx.car.app.model.SectionedItemTemplate
import androidx.car.app.model.TabTemplate
import androidx.car.app.serialization.Bundleable
import androidx.car.app.testing.SessionController
import androidx.car.app.testing.TestCarContext
import androidx.car.app.testing.TestScreenManager
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal fun testIcon(): IconCompat = IconCompat.createWithBitmap(Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888))

class FakeMusicService : CarMediaService() {
    val catalogs = MutableSharedFlow<Catalog>(replay = 1)
    val played = mutableListOf<String>()
    var failure: Throwable? = null
    private val mediaSession by lazy { MediaSession(this, "test") }

    override fun catalog(): Flow<Catalog> = failure?.let { error -> flow { throw error } } ?: catalogs
    override suspend fun sessionToken(): MediaSession.Token = mediaSession.sessionToken
    override fun onPlay(item: CatalogItem) {
        played += item.id
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarMediaServiceTest {
    private val service = Robolectric.setupService(FakeMusicService::class.java)
    private val carContext = TestCarContext.createCarContext(RuntimeEnvironment.getApplication() as Context)
    private lateinit var controller: SessionController

    private val album = catalogPage("Slow Rivers") { rows { item("track-1", "Source") } }
    private val music = catalog {
        tab("Home", testIcon()) {
            grid("Albums", GridSize.Large, circular = true) {
                item("album", "Slow Rivers", "Demo", testIcon(), page = album)
                item("new", "Fresh", artwork = testIcon(), progress = 0.4f, badge = CatalogBadge.New)
            }
            rows("Songs") { item("song", "Tide", "Demo") }
        }
        tab("Library", testIcon()) { rows { item("other", "Other") } }
    }

    private fun start(action: String = Intent.ACTION_MAIN) {
        controller = SessionController(CarMediaService.CatalogSession(service), carContext, Intent(action))
        controller.moveToState(Lifecycle.State.RESUMED)
        idle()
    }

    private fun idle() = shadowOf(android.os.Looper.getMainLooper()).idle()

    private fun top(): Screen = carContext.getCarService(ScreenManager::class.java).top
    private fun tabs() = assertIs<TabTemplate>(top().onGetTemplate())
    private fun sections() = assertIs<SectionedItemTemplate>(tabs().tabContents.template).sections

    @Test
    fun `shows loading, then the tabs and sections of the catalog`() {
        start()
        assertTrue(assertIs<MessageTemplate>(top().onGetTemplate()).isLoading)

        service.catalogs.tryEmit(music)
        idle()
        assertEquals(listOf("Home", "Library"), tabs().tabs.map { it.contentId })
        val (grid, rows) = sections()
        assertEquals(GridSection.ITEM_SIZE_LARGE, assertIs<GridSection>(grid).itemSize)
        assertEquals(GridSection.ITEM_IMAGE_SHAPE_CIRCLE, grid.itemImageShape)
        assertEquals("Tide", assertIs<Row>(assertIs<RowSection>(rows).first()).title.toString())
    }

    @Test
    fun `selecting a tab shows its sections and survives a new catalog`() {
        service.catalogs.tryEmit(music)
        start()
        tabs().tabCallbackDelegate.sendTabSelected("Library", DoneCallback)
        idle()
        assertEquals("Library", tabs().activeTabContentId)

        service.catalogs.tryEmit(music.copy(tabs = music.tabs.reversed()))
        idle()
        assertEquals("Library", tabs().activeTabContentId)
    }

    @Test
    fun `an item with a page opens it and an item without one plays`() {
        service.catalogs.tryEmit(music)
        start()
        assertIs<GridItem>(sections()[0].first()).onClickDelegate!!.sendClick(DoneCallback)
        idle()
        val page = assertIs<SectionedItemTemplate>(top().onGetTemplate())
        assertEquals("Slow Rivers", page.header!!.title.toString())
        assertTrue(service.played.isEmpty())

        assertIs<Row>(page.sections[0].first()).onClickDelegate!!.sendClick(DoneCallback)
        idle()
        assertEquals(listOf("track-1"), service.played)
        assertIs<MediaPlaybackTemplate>(top().onGetTemplate())
    }

    @Test
    fun `opened from the media card, playback is on top of the catalog`() {
        service.catalogs.tryEmit(music)
        start(CarMediaService.ACTION_SHOW_PLAYBACK)
        assertIs<MediaPlaybackTemplate>(top().onGetTemplate())
        val stack = carContext.getCarService(TestScreenManager::class.java)
        assertEquals(2, stack.stackSize)
        assertIs<CatalogScreen>(stack.screensPushed.first())
    }

    @Test
    fun `a failing catalog shows the error message`() {
        service.failure = IllegalStateException("offline")
        start()
        val template = assertIs<MessageTemplate>(top().onGetTemplate())
        assertEquals("Something went wrong. Try again later.", template.message.toString())
    }

    /** Loads the first item the way a car does, over the binder interface. */
    private fun Section<*>.first(): Any? {
        var items: List<*> = emptyList<Any>()
        itemsDelegate.requestItemRange(
            0,
            0,
            object : OnDoneCallback {
                override fun onSuccess(response: Bundleable?) {
                    items = response!!.get() as List<*>
                }
            },
        )
        idle()
        return items.first()
    }

    private object DoneCallback : OnDoneCallback
}
