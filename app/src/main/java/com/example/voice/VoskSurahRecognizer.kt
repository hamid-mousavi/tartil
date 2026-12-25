package com.example.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.data.DuaInfo
import com.example.data.SurahInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Serializable
private data class VoskPartialJson(val partial: String = "")

/**
 * Fully offline Persian Surah voice recognizer backed by Vosk Android
 * (`vosk-model-small-fa-0.42`) with a strict Surah grammar and `[unk]`.
 */
class VoskSurahRecognizer(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedModel: Model? = null
    private var speechService: SpeechService? = null
    private var activeRecognizer: Recognizer? = null

    suspend fun ensureModelLoaded(): Model {
        cachedModel?.let { return it }
        val model = unpackModelWithFallback()
        cachedModel = model
        return model
    }

    private suspend fun unpackModelWithFallback(): Model {
        return try {
            unpackViaStorageService()
        } catch (_: Exception) {
            withContext(Dispatchers.IO) {
                val targetDir = syncAssetFolderToInternal(MODEL_ASSET_NAME, MODEL_TARGET_NAME)
                Model(targetDir.absolutePath)
            }
        }
    }

    private suspend fun unpackViaStorageService(): Model =
        suspendCancellableCoroutine { cont ->
            StorageService.unpack(
                appContext,
                MODEL_ASSET_NAME,
                MODEL_TARGET_NAME,
                { model ->
                    if (cont.isActive) cont.resume(model)
                },
                { exception ->
                    if (cont.isActive) cont.resumeWithException(exception)
                }
            )
        }

    private fun syncAssetFolderToInternal(assetDir: String, targetName: String): File {
        val baseDir = File(appContext.filesDir, targetName)
        val modelDir = File(baseDir, assetDir)
        val assetUuid = appContext.assets.open("$assetDir/uuid").bufferedReader().use { it.readLine()?.trim() }
        val localUuidFile = File(baseDir, "$assetDir/uuid")
        val existingUuid = runCatching { localUuidFile.bufferedReader().use { it.readLine()?.trim() } }.getOrNull()
        if (assetUuid != null && assetUuid == existingUuid && modelDir.exists()) {
            return modelDir
        }
        baseDir.deleteRecursively()
        copyAssetDirRecursively(assetDir, modelDir)
        return modelDir
    }

    private fun copyAssetDirRecursively(assetPath: String, destDir: File) {
        val children = appContext.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            destDir.parentFile?.mkdirs()
            appContext.assets.open(assetPath).use { input ->
                destDir.outputStream().use { output -> input.copyTo(output) }
            }
        } else {
            destDir.mkdirs()
            for (child in children) {
                copyAssetDirRecursively("$assetPath/$child", File(destDir, child))
            }
        }
    }

    suspend fun startListening(
        surahs: List<SurahInfo>,
        onOutcome: (VoiceRecognitionOutcome) -> Unit
    ) {
        stopListening()
        val model = ensureModelLoaded()
        val grammarJson = VoiceSurahMatcher.buildVoskGrammarJson(surahs)

        val recognizer = withContext(Dispatchers.Default) {
            Recognizer(model, SAMPLE_RATE_HZ, grammarJson).apply {
                setMaxAlternatives(MAX_ALTERNATIVES)
            }
        }
        val service = withContext(Dispatchers.Main) {
            SpeechService(recognizer, SAMPLE_RATE_HZ)
        }
        activeRecognizer = recognizer
        speechService = service

        var delivered = false
        var lastPartialOutcome: VoiceRecognitionOutcome = VoiceRecognitionOutcome.NothingHeard

        fun deliver(outcome: VoiceRecognitionOutcome) {
            if (delivered) return
            delivered = true
            mainHandler.post {
                stopListening()
                onOutcome(outcome)
            }
        }

        val listener = object : RecognitionListener {
            override fun onPartialResult(hypothesis: String?) {
                if (delivered || hypothesis.isNullOrBlank()) return
                val partial = runCatching { json.decodeFromString<VoskPartialJson>(hypothesis).partial }
                    .getOrDefault("")
                    .trim()
                if (partial.isNotEmpty() && partial != "[unk]" && partial != "unk") {
                    VoiceSurahMatcher.findBestMatch(listOf(partial), surahs)?.let { matched ->
                        lastPartialOutcome = VoiceRecognitionOutcome.Ambiguous(
                            listOf(matched)
                        )
                    }
                }
            }

            override fun onResult(hypothesis: String?) {
                if (delivered || hypothesis.isNullOrBlank()) return
                val outcome = VoiceSurahMatcher.evaluateVoskResult(hypothesis, surahs)
                if (outcome !is VoiceRecognitionOutcome.NothingHeard) {
                    deliver(outcome)
                }
            }

            override fun onFinalResult(hypothesis: String?) {
                if (delivered) return
                val evaluated = if (!hypothesis.isNullOrBlank()) {
                    VoiceSurahMatcher.evaluateVoskResult(hypothesis, surahs)
                } else {
                    VoiceRecognitionOutcome.NothingHeard
                }
                deliver(
                    if (evaluated !is VoiceRecognitionOutcome.NothingHeard) evaluated
                    else lastPartialOutcome
                )
            }

            override fun onError(exception: Exception?) {
                deliver(VoiceRecognitionOutcome.NothingHeard)
            }

            override fun onTimeout() {
                deliver(lastPartialOutcome)
            }
        }

        val started = service.startListening(listener, LISTEN_TIMEOUT_MS)
        if (!started) {
            deliver(VoiceRecognitionOutcome.NothingHeard)
        }
    }

    suspend fun startListeningForDuas(
        duas: List<DuaInfo>,
        onOutcome: (VoiceDuaRecognitionOutcome) -> Unit
    ) {
        stopListening()
        val model = ensureModelLoaded()
        val grammarJson = VoiceDuaMatcher.buildVoskGrammarJson(duas)

        val recognizer = withContext(Dispatchers.Default) {
            Recognizer(model, SAMPLE_RATE_HZ, grammarJson).apply {
                setMaxAlternatives(MAX_ALTERNATIVES)
            }
        }
        val service = withContext(Dispatchers.Main) {
            SpeechService(recognizer, SAMPLE_RATE_HZ)
        }
        activeRecognizer = recognizer
        speechService = service

        var delivered = false
        var lastPartialOutcome: VoiceDuaRecognitionOutcome = VoiceDuaRecognitionOutcome.NothingHeard

        fun deliver(outcome: VoiceDuaRecognitionOutcome) {
            if (delivered) return
            delivered = true
            mainHandler.post {
                stopListening()
                onOutcome(outcome)
            }
        }

        val listener = object : RecognitionListener {
            override fun onPartialResult(hypothesis: String?) {
                if (delivered || hypothesis.isNullOrBlank()) return
                val partial = runCatching { json.decodeFromString<VoskPartialJson>(hypothesis).partial }
                    .getOrDefault("")
                    .trim()
                if (partial.isNotEmpty() && partial != "[unk]" && partial != "unk") {
                    VoiceDuaMatcher.findBestMatch(listOf(partial), duas)?.let { matched ->
                        lastPartialOutcome = VoiceDuaRecognitionOutcome.Ambiguous(
                            listOf(matched)
                        )
                    }
                }
            }

            override fun onResult(hypothesis: String?) {
                if (delivered || hypothesis.isNullOrBlank()) return
                val outcome = VoiceDuaMatcher.evaluateVoskResult(hypothesis, duas)
                if (outcome !is VoiceDuaRecognitionOutcome.NothingHeard) {
                    deliver(outcome)
                }
            }

            override fun onFinalResult(hypothesis: String?) {
                if (delivered) return
                val evaluated = if (!hypothesis.isNullOrBlank()) {
                    VoiceDuaMatcher.evaluateVoskResult(hypothesis, duas)
                } else {
                    VoiceDuaRecognitionOutcome.NothingHeard
                }
                deliver(
                    if (evaluated !is VoiceDuaRecognitionOutcome.NothingHeard) evaluated
                    else lastPartialOutcome
                )
            }

            override fun onError(exception: Exception?) {
                deliver(VoiceDuaRecognitionOutcome.NothingHeard)
            }

            override fun onTimeout() {
                deliver(lastPartialOutcome)
            }
        }

        val started = service.startListening(listener, LISTEN_TIMEOUT_MS)
        if (!started) {
            deliver(VoiceDuaRecognitionOutcome.NothingHeard)
        }
    }

    fun stopListening() {
        speechService?.let { svc ->
            runCatching {
                svc.cancel()
                svc.shutdown()
            }
        }
        speechService = null
        activeRecognizer?.let { rec ->
            runCatching { rec.close() }
        }
        activeRecognizer = null
    }

    fun release() {
        stopListening()
        cachedModel?.let { m ->
            runCatching { m.close() }
        }
        cachedModel = null
    }

    companion object {
        private const val MODEL_ASSET_NAME = "model-fa"
        private const val MODEL_TARGET_NAME = "vosk_model"
        private const val SAMPLE_RATE_HZ = 16000.0f
        private const val MAX_ALTERNATIVES = 6
        private const val LISTEN_TIMEOUT_MS = 7000
    }
}
