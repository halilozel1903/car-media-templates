package io.github.halilozel1903.carmedia.sample

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import java.io.ByteArrayOutputStream

/** The player and session of the app. The car service and [PlaybackService] run in one process and share it. */
object Playback {
    private var session: MediaSession? = null

    fun session(context: Context): MediaSession = session ?: run {
        val player = ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.repeatMode = Player.REPEAT_MODE_ONE
        MediaSession.Builder(context.applicationContext, player).build().also { session = it }
    }

    @OptIn(UnstableApi::class)
    fun token(context: Context): android.media.session.MediaSession.Token = session(context).platformToken

    fun play(context: Context, id: String) {
        val (title, artist) = DemoLibrary.find(id)
        val artwork = ByteArrayOutputStream().use { out ->
            Artwork.bitmap(id.substringBefore('/').toIntOrNull() ?: 7)
                .compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        val player = session(context).player
        player.setMediaItem(
            MediaItem.Builder()
                .setMediaId(id)
                .setUri(Uri.fromFile(DemoTone.file(context, seed = id.hashCode())))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artist)
                        .setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                        .build(),
                )
                .build(),
        )
        player.prepare()
        player.play()
        context.startService(Intent(context, PlaybackService::class.java))
    }

    fun release() {
        session?.run {
            player.release()
            release()
        }
        session = null
    }
}

/** Keeps playback alive in the background and shows the media notification. */
class PlaybackService : MediaSessionService() {
    override fun onCreate() {
        super.onCreate()
        addSession(Playback.session(this))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = Playback.session(this)

    override fun onDestroy() {
        Playback.release()
        super.onDestroy()
    }
}
