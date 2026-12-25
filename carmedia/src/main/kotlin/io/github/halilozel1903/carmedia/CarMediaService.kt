package io.github.halilozel1903.carmedia

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.media.session.MediaSession
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.media.MediaPlaybackManager
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * A templated media app for the car. Say what there is to browse and how to play it. The service builds the
 * templates, registers the media session, opens the playback view and keeps to the limits of the car.
 *
 * ```
 * class MusicCarService : CarMediaService() {
 *     override fun catalog(): Flow<Catalog> = repository.library.map(::toCatalog)
 *     override suspend fun sessionToken() = mediaSession.platformToken
 *     override fun onPlay(item: CatalogItem) = player.play(item.id)
 * }
 * ```
 *
 * The app also needs the manifest entries from the README.
 */
public abstract class CarMediaService : CarAppService() {
    private var carContext: CarContext? = null

    /** What the driver can browse. The screen is refreshed when the flow emits a different catalog. */
    public abstract fun catalog(): Flow<Catalog>

    /**
     * The token of the media session that the car should show and control. With Media3 this is
     * `mediaSession.platformToken`.
     */
    public abstract suspend fun sessionToken(): MediaSession.Token

    /** Starts playing an item without a page. The playback view opens right after this. */
    public abstract fun onPlay(item: CatalogItem)

    /** The title of the playback view. */
    public open val nowPlayingTitle: String get() = "Now playing"

    /** Shown until [catalog] emits for the first time. */
    public open val loadingMessage: String get() = "Loading\u2026"

    /** Shown when [catalog] fails. */
    public open fun errorMessage(error: Throwable): String = "Something went wrong. Try again later."

    internal val appName: String get() = applicationInfo.loadLabel(packageManager).toString()

    internal fun requireCarContext(): CarContext = checkNotNull(carContext) { "No car is connected" }

    /**
     * Which car hosts may connect. By default, any host in a debuggable build, for the Desktop Head Unit, and the
     * hosts of Android Auto and Android Automotive OS that the Car App Library knows in a release build.
     */
    override fun createHostValidator(): HostValidator =
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(this)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }

    final override fun onCreateSession(sessionInfo: SessionInfo): Session = CatalogSession(this)

    internal class CatalogSession(private val service: CarMediaService) : Session() {
        override fun onCreateScreen(intent: Intent): Screen {
            service.carContext = carContext
            lifecycleScope.launch { register(service.sessionToken()) }
            val home = CatalogScreen(carContext, service, service.catalog())
            if (intent.action != ACTION_SHOW_PLAYBACK) return home
            // Started from the media card of the car: playback on top, browsing behind it.
            carContext.getCarService(ScreenManager::class.java).push(home)
            return PlaybackScreen(carContext, service.nowPlayingTitle)
        }

        @Suppress("DEPRECATION") // The Car App Library still takes the compat token.
        private fun register(token: MediaSession.Token) {
            carContext.getCarService(MediaPlaybackManager::class.java)
                .registerMediaPlaybackToken(android.support.v4.media.session.MediaSessionCompat.Token.fromToken(token))
        }

        override fun onNewIntent(intent: Intent) {
            if (intent.action == ACTION_SHOW_PLAYBACK) {
                carContext.getCarService(ScreenManager::class.java).showPlayback(service)
            }
        }
    }

    internal companion object {
        const val ACTION_SHOW_PLAYBACK = "androidx.car.app.media.action.SHOW_MEDIA_PLAYBACK"
    }
}
