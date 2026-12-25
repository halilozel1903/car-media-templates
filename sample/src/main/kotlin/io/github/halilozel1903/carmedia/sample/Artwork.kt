package io.github.halilozel1903.carmedia.sample

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import kotlin.random.Random

/** Draws a cover for each demo album. */
object Artwork {
    private const val SIZE = 320
    private val hues = floatArrayOf(196f, 268f, 28f, 222f, 128f, 330f, 12f, 176f, 48f)
    private val bitmaps = mutableMapOf<Int, Bitmap>()

    fun icon(index: Int): IconCompat = IconCompat.createWithBitmap(bitmap(index))

    @Synchronized
    fun bitmap(index: Int): Bitmap = bitmaps.getOrPut(index) {
        val hue = hues[index % hues.size]
        val bitmap = createBitmap(SIZE, SIZE)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
            hsl(hue, 0.65f, 0.55f), hsl(hue + 40f, 0.7f, 0.25f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), paint)
        paint.shader = null
        val random = Random(index + 11)
        when (index % 3) {
            0 -> repeat(7) { ring ->
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 7f
                paint.color = hsl(hue + 20f, 0.8f, 0.8f, alpha = 220 - ring * 26)
                canvas.drawCircle(SIZE * 0.3f, SIZE * 0.72f, 26f + ring * 32f, paint)
            }
            1 -> repeat(9) { bar ->
                paint.color = hsl(hue + 30f, 0.8f, 0.78f, alpha = 200)
                val height = SIZE * (0.2f + random.nextFloat() * 0.6f)
                val x = 28f + bar * 30f
                canvas.drawRoundRect(x, (SIZE - height) / 2, x + 16f, (SIZE + height) / 2, 8f, 8f, paint)
            }
            else -> {
                paint.color = hsl(hue + 25f, 0.9f, 0.8f)
                canvas.drawCircle(SIZE * 0.62f, SIZE * 0.42f, SIZE * 0.2f, paint)
                paint.color = hsl(hue - 20f, 0.6f, 0.2f, alpha = 200)
                canvas.drawRect(0f, SIZE * 0.62f, SIZE.toFloat(), SIZE.toFloat(), paint)
            }
        }
        bitmap
    }

    private fun hsl(hue: Float, saturation: Float, lightness: Float, alpha: Int = 255): Int = ColorUtils.setAlphaComponent(
        ColorUtils.HSLToColor(floatArrayOf((hue + 360f) % 360f, saturation, lightness)),
        alpha,
    )
}
