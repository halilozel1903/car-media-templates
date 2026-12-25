package io.github.halilozel1903.carmedia.sample

import android.media.session.MediaSession
import io.github.halilozel1903.carmedia.CarMediaService
import io.github.halilozel1903.carmedia.Catalog
import io.github.halilozel1903.carmedia.CatalogItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The whole car app. */
class DemoCarService : CarMediaService() {
    override fun catalog(): Flow<Catalog> = flowOf(DemoLibrary.catalog(this))

    override suspend fun sessionToken(): MediaSession.Token = Playback.token(this)

    override fun onPlay(item: CatalogItem) = Playback.play(this, item.id)
}
