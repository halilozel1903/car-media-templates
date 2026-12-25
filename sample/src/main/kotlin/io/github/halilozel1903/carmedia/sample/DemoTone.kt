package io.github.halilozel1903.carmedia.sample

import android.content.Context
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Writes a short, quiet melody as a WAV file, so the sample needs no audio files. */
object DemoTone {
    private const val RATE = 22_050
    private const val NOTE_SECONDS = 0.5
    private const val NOTES = 32
    private val scale = intArrayOf(0, 3, 5, 7, 10, 12, 15)

    fun file(context: Context, seed: Int): File {
        val file = File(context.cacheDir, "tone-${seed.toUInt()}.wav")
        if (!file.exists()) file.writeBytes(wav(seed))
        return file
    }

    fun wav(seed: Int): ByteArray {
        val random = Random(seed)
        val noteLength = (RATE * NOTE_SECONDS).toInt()
        val dataSize = noteLength * NOTES * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray()).putInt(36 + dataSize).put("WAVEfmt ".toByteArray())
        buffer.putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        buffer.put("data".toByteArray()).putInt(dataSize)
        repeat(NOTES) {
            val frequency = 220.0 * 2.0.pow(scale[random.nextInt(scale.size)] / 12.0)
            for (i in 0 until noteLength) {
                val time = i / RATE.toDouble()
                val envelope = exp(-4.0 * time) * minOf(1.0, i / 200.0) * minOf(1.0, (noteLength - i) / 200.0)
                buffer.putShort((sin(2 * PI * frequency * time) * envelope * 7_000).toInt().toShort())
            }
        }
        return buffer.array()
    }
}
