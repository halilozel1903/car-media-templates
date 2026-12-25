package io.github.halilozel1903.carmedia.sample

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

/** Previews the catalog on the phone. The real templates are drawn by the car. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        // scripts/screenshots.sh opens a tab directly and waits for the log line.
        val scene = intent.getStringExtra("scene")
        val catalog = DemoLibrary.catalog(this)
        setContent {
            CatalogPreview(catalog, startTab = scene ?: "home", onPlay = { Playback.play(this, it.id) })
            if (scene != null) {
                LaunchedEffect(Unit) {
                    delay(1_500)
                    Log.i("SampleScene", "SCENE_READY $scene")
                }
            }
        }
    }
}
