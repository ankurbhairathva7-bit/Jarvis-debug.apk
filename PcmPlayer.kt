package com.jarvis.assistant.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.jarvis.assistant.data.JarvisConstants
import java.util.concurrent.LinkedBlockingQueue
import kotlin.math.sqrt

class PcmPlayer(
    private val onAmplitude: (Float) -> Unit
) {
    private val queue = LinkedBlockingQueue<ByteArray>()
    @Volatile private var running = false
    private var track: AudioTrack? = null
    private var worker: Thread? = null

    fun start() {
        if (running) return
        val minBuf = AudioTrack.getMinBufferSize(
            JarvisConstants.SAMPLE_RATE_PLAYBACK,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)

        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(JarvisConstants.SAMPLE_RATE_PLAYBACK)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        track?.play()
        running = true
        worker = Thread({
            while (running) {
                val chunk = runCatching { queue.take() }.getOrNull() ?: continue
                if (!running) break
                onAmplitude(computeRms(chunk))
                runCatching { track?.write(chunk, 0, chunk.size) }
                if (queue.isEmpty()) onAmplitude(0f)
            }
        }, "JarvisPcmPlayer").apply { start() }
    }

    fun enqueue(pcm: ByteArray) {
        if (running) queue.offer(pcm)
    }

    fun interrupt() {
        queue.clear()
        runCatching {
            track?.pause()
            track?.flush()
            track?.play()
        }
        onAmplitude(0f)
    }

    fun stop() {
        running = false
        queue.clear()
        worker?.interrupt()
        runCatching { track?.stop() }
        runCatching { track?.release() }
        track = null
        worker = null
        onAmplitude(0f)
    }

    private fun computeRms(pcm: ByteArray): Float {
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < pcm.size) {
            val sample = ((pcm[i + 1].toInt() shl 8) or (pcm[i].toInt() and 0xFF)).toShort().toDouble()
            sum += sample * sample
            count++
            i += 2
        }
        return if (count == 0) 0f else (sqrt(sum / count) / 9000.0).toFloat().coerceIn(0f, 1f)
    }
}
