package io.github.halilozel1903.carmedia

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.media.model.MediaPlaybackTemplate
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** The top level screen: tabs and sections of the latest [Catalog]. */
internal class CatalogScreen(
    carContext: CarContext,
    private val service: CarMediaService,
    catalogs: Flow<Catalog>,
) : Screen(carContext) {
    private val templates = CatalogTemplates(carContext) { open(it, service) }
    private var state: State = State.Loading
    private var activeTab: String? = null

    init {
        lifecycleScope.launch {
            catalogs
                .catch { update(State.Failed(service.errorMessage(it))) }
                .collect { update(State.Ready(it)) }
        }
    }

    private fun update(new: State) {
        if (new == state) return // refreshes are limited while driving
        state = new
        invalidate()
    }

    override fun onGetTemplate(): Template = when (val state = state) {
        State.Loading -> MessageTemplate.Builder(service.loadingMessage)
            .setHeader(Header.Builder().setTitle(service.appName).setStartHeaderAction(Action.APP_ICON).build())
            .setLoading(true)
            .build()
        is State.Failed -> MessageTemplate.Builder(state.message)
            .setHeader(Header.Builder().setTitle(service.appName).setStartHeaderAction(Action.APP_ICON).build())
            .build()
        is State.Ready -> templates.catalog(state.catalog, activeTab) { id ->
            activeTab = id
            invalidate()
        }
    }

    private sealed interface State {
        data object Loading : State
        data class Failed(val message: String) : State
        data class Ready(val catalog: Catalog) : State
    }
}

/** A page opened from an item. */
internal class PageScreen(
    carContext: CarContext,
    private val service: CarMediaService,
    private val page: CatalogPage,
) : Screen(carContext) {
    private val templates = CatalogTemplates(carContext) { open(it, service) }

    override fun onGetTemplate(): Template = templates.page(page)
}

/** What is playing. The car draws the artwork, progress and buttons from the media session. */
internal class PlaybackScreen(carContext: CarContext, private val title: String) : Screen(carContext) {
    override fun onGetTemplate(): Template = MediaPlaybackTemplate.Builder()
        .setHeader(Header.Builder().setTitle(title).setStartHeaderAction(Action.BACK).build())
        .build()
}

/** Plays the item or opens its page. The car allows five screens, and one is kept for playback. */
internal fun Screen.open(item: CatalogItem, service: CarMediaService) {
    val page = item.page
    if (page != null && screenManager.stackSize < MAX_SCREENS - 1) {
        screenManager.push(PageScreen(carContext, service, page))
    } else if (page == null) {
        service.onPlay(item)
        screenManager.showPlayback(service)
    }
}

internal fun ScreenManager.showPlayback(service: CarMediaService) {
    if (top !is PlaybackScreen) push(PlaybackScreen(service.requireCarContext(), service.nowPlayingTitle))
}

internal const val MAX_SCREENS = 5
