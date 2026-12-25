package com.jarvis.assistant.wake

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.google.gson.JsonParser
import com.jarvis.assistant.data.JarvisConstants
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.FileOutputStream

/**
 * Preserved offline Vosk wake-word engine ("hey jarvis", "ok jarvis", "jarvis").
 * Safely reports unavailable if assets/model-en-us is not bundled in the build.
 */
class WakeWordEngine(
    private val context: Context,
    private val onWakeDetected: (String) -> Unit,
    private val onStatus: (String) -> Unit
) {
    @Volatile private var running = false
    private var thread: Thread? = null
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var mic: AudioRecord? = null

    fun hasBundledModel(): Boolean = runCatching {
        context.assets.list("model-en-us")?.isNotEmpty() == true
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    @Synchronized
    fun start() {
        if (running) return
        if (!hasBundledModel()) {
            onStatus("Offline wake-word model not bundled in this build (tap mic to talk).")
            return
        }
        running = true
        thread = Thread({
            try {
                val modelDir = ensureModelCopied(context, "model-en-us")
                model = Model(modelDir.absolutePath)
                recognizer = Recognizer(model, JarvisConstants.SAMPLE_RATE_MIC.toFloat(), JarvisConstants.WAKE_GRAMMAR_JSON)

                val minBuf = AudioRecord.getMinBufferSize(
                    JarvisConstants.SAMPLE_RATE_MIC,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val record = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    JarvisConstants.SAMPLE_RATE_MIC,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    onStatus("Wake mic failed to initialize.")
                    stop()
                    return@Thread
                }
                mic = record
                record.startRecording()
                onStatus("Listening for \"Hey JARVIS\"...")

                val buf = ByteArray(2048)
                while (running) {
                    val read = record.read(buf, 0, buf.size)
                    if (read <= 0) continue
                    val rec = recognizer ?: break
                    val json = if (rec.acceptWaveForm(buf, read)) rec.result else rec.partialResult
                    val phrase = extractText(json)
                    if (phrase.isNotEmpty() && JarvisConstants.WAKE_PHRASES.any { phrase.contains(it, true) }) {
                        onWakeDetected(phrase)
                    }
                }
            } catch (t: Throwable) {
                onStatus("Wake engine stopped: ${t.message}")
            } finally {
                cleanup()
            }
        }, "JarvisWakeThread").apply { start() }
    }

    @Synchronized
    fun stop() {
        running = false
        runCatching { mic?.stop() }
        runCatching { thread?.join(400) }
        cleanup()
    }

    private fun cleanup() {
        runCatching { mic?.release() }
        runCatching { recognizer?.close() }
        runCatching { model?.close() }
        mic = null
        recognizer = null
        model = null
        thread = null
        running = false
    }

    private fun extractText(json: String): String = runCatching {
        val obj = JsonParser.parseString(json).asJsonObject
        (obj.get("text") ?: obj.get("partial"))?.asString.orEmpty().trim()
    }.getOrDefault("")

    private fun ensureModelCopied(context: Context, assetDir: String): File {
        val outDir = File(context.filesDir, assetDir)
        val marker = File(outDir, ".ready")
        if (marker.exists()) return outDir
        copyAssetDir(context, assetDir, outDir)
        marker.writeText("ok")
        return outDir
    }

    private fun copyAssetDir(context: Context, assetPath: String, dest: File) {
        val list = context.assets.list(assetPath).orEmpty()
        if (list.isEmpty()) {
            dest.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
        } else {
            dest.mkdirs()
            for (child in list) {
                copyAssetDir(context, "$assetPath/$child", File(dest, child))
            }
        }
    }
}
