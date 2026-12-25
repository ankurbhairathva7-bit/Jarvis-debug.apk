package com.jarvis.assistant.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.jarvis.assistant.data.JarvisConstants
import kotlin.math.sqrt

class MicRecorder(
    private val onPcmFrame: (ByteArray) -> Unit,
    private val onAmplitude: (Float) -> Unit
) {
    @Volatile
    private var running = false
    private var thread: Thread? = null
    private var audioRecord: AudioRecord? = null

    @SuppressLint("MissingPermission")
    fun start(): Result<Unit> {
        if (running) return Result.success(Unit)
        val minBuf = AudioRecord.getMinBufferSize(
            JarvisConstants.SAMPLE_RATE_MIC,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(JarvisConstants.MIC_FRAME_BYTES * 2)

        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                JarvisConstants.SAMPLE_RATE_MIC,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        }.getOrElse { return Result.failure(it) }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return Result.failure(IllegalStateException("Microphone initialization failed."))
        }

        audioRecord = record
        running = true
        record.startRecording()

        thread = Thread({
            val buf = ByteArray(JarvisConstants.MIC_FRAME_BYTES)
            while (running) {
                val read = record.read(buf, 0, buf.size)
                if (read > 0) {
                    val frame = if (read == buf.size) buf.copyOf() else buf.copyOf(read)
                    onAmplitude(computeRms(frame))
                    onPcmFrame(frame)
                }
            }
        }, "JarvisMicThread").apply { start() }
        return Result.success(Unit)
    }

    fun stop() {
        running = false
        runCatching { audioRecord?.stop() }
        runCatching { thread?.join(400) }
        runCatching { audioRecord?.release() }
        audioRecord = null
        thread = null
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
        if (count == 0) return 0f
        return (sqrt(sum / count) / 9000.0).toFloat().coerceIn(0f, 1f)
    }
}
