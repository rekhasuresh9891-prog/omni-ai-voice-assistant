package com.example.data

import android.util.Log
import com.example.model.CallPresetMode
import com.example.model.LanguageOption
import com.example.model.SubtitleTurn
import com.example.model.TranslationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "OmniVoiceAiRepo"

data class SttTranscriptResult(
    val isSpeechPresent: Boolean,
    val detectedLanguageName: String,
    val detectedLanguageCode: String,
    val transcript: String,
    val modelUsed: String
)

data class CloudTtsAudioResult(
    val audioBytes: ByteArray,
    val mimeType: String,
    val modelUsed: String
)

class OmniVoiceAiRepository(
    private val isOnlineProvider: () -> Boolean = { true }
) {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "isSpeechPresent" to Schema.boolean(
                description = "True only if clear human speech is audible in the audio or meaningful text was provided; false if only background noise or silence."
            ),
            "detectedLanguageName" to Schema.string(
                description = "Human-readable name of the detected spoken language, e.g. Hindi or Tamil."
            ),
            "detectedLanguageCode" to Schema.string(
                description = "BCP-47 language code of the spoken input, e.g. hi-IN, ta-IN, en-US."
            ),
            "originalTranscript" to Schema.string(
                description = "Exact verbatim transcription of the spoken or written input in its original language, without brackets or annotations. Empty string if no speech."
            ),
            "translatedText" to Schema.string(
                description = "Natural, concise spoken translation in the target language without markdown, brackets, or commentary. Empty string if no speech."
            )
        )
    )

    private val sttSchema = Schema.obj(
        properties = mapOf(
            "isSpeechPresent" to Schema.boolean(
                description = "True only when intelligible human speech is heard."
            ),
            "detectedLanguageName" to Schema.string(
                description = "Detected spoken language name."
            ),
            "detectedLanguageCode" to Schema.string(
                description = "BCP-47 language code."
            ),
            "transcript" to Schema.string(
                description = "Exact verbatim speech transcription without commentary."
            )
        )
    )

    private val translationConfig by lazy {
        generationConfig {
            temperature = 0.15f
            responseMimeType = "application/json"
            responseSchema = translationSchema
        }
    }

    private val sttConfig by lazy {
        generationConfig {
            temperature = 0.05f
            responseMimeType = "application/json"
            responseSchema = sttSchema
        }
    }

    private val summaryConfig by lazy {
        generationConfig {
            temperature = 0.2f
            maxOutputTokens = 80
        }
    }

    private val ttsConfig by lazy {
        generationConfig {
            temperature = 0.2f
            responseModalities = listOf(ResponseModality.AUDIO)
        }
    }

    private val translationModels = ConcurrentHashMap<String, GenerativeModel>()
    private val sttModels = ConcurrentHashMap<String, GenerativeModel>()
    private val summaryModels = ConcurrentHashMap<String, GenerativeModel>()
    private val ttsModels = ConcurrentHashMap<String, GenerativeModel>()

    private fun getTranslationModel(modelId: String): GenerativeModel =
        translationModels.getOrPut(modelId) {
            Firebase.ai.generativeModel(modelName = modelId, generationConfig = translationConfig)
        }

    private fun getSttModel(modelId: String): GenerativeModel =
        sttModels.getOrPut(modelId) {
            Firebase.ai.generativeModel(modelName = modelId, generationConfig = sttConfig)
        }

    private fun getSummaryModel(modelId: String): GenerativeModel =
        summaryModels.getOrPut(modelId) {
            Firebase.ai.generativeModel(modelName = modelId, generationConfig = summaryConfig)
        }

    private fun getTtsModel(modelId: String): GenerativeModel =
        ttsModels.getOrPut(modelId) {
            Firebase.ai.generativeModel(modelName = modelId, generationConfig = ttsConfig)
        }

    /**
     * Dedicated Speech-to-Text cascade across `gemini-3.5-transcribe-live` -> `gemini-3.5-transcribe`.
     */
    suspend fun transcribeAudioWav(
        wavBytes: ByteArray,
        sourceLanguage: LanguageOption
    ): Result<SttTranscriptResult> = withContext(Dispatchers.IO) {
        if (wavBytes.size <= 44) {
            return@withContext Result.failure(IllegalArgumentException("Audio buffer is empty."))
        }
        if (!isOnlineProvider()) {
            return@withContext Result.failure(IllegalStateException("Device offline — using local voice continuity."))
        }
        val sourceHint = if (sourceLanguage.code == "auto") {
            "Auto-detect spoken language (Indian & global languages, including code-mixed speech)."
        } else {
            "Expected language: ${sourceLanguage.name} (${sourceLanguage.code})."
        }
        val sttPrompt = buildString {
            appendLine("Transcribe the spoken audio verbatim.")
            appendLine(sourceHint)
            appendLine("Return isSpeechPresent=false and empty transcript if only silence or ambient noise is present.")
        }
        val requestContent = content {
            inlineData(wavBytes, "audio/wav")
            text(sttPrompt)
        }

        var lastError: Throwable? = null
        for (modelId in AiModelCatalog.STT_MODELS) {
            try {
                val raw = generateTextWithTimeout(
                    generativeModel = getSttModel(modelId),
                    requestContent = requestContent,
                    timeoutMs = AiModelCatalog.STT_ATTEMPT_TIMEOUT_MS,
                    useStreaming = modelId.contains("live", ignoreCase = true)
                )
                val parsed = parseSttJson(raw, sourceLanguage, modelId)
                if (parsed.isSuccess) return@withContext parsed
                lastError = parsed.exceptionOrNull()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
                Log.w(TAG, "STT model $modelId unavailable/lagging, trying next", t)
                if (isConnectivityFailure(t)) break
            }
        }
        Result.failure(lastError ?: IllegalStateException("STT transcription unavailable."))
    }

    /**
     * Real-time audio translation cascade:
     * 1. Live Translation & Multimodal Voice (`gemini-3.5-live-translate-preview`, `gemini-3.1-flash-live-preview`,
     *    `gemini-omni-1.2-flash`, `gemini-omni-1.1-flash`)
     * 2. Dedicated STT (`gemini-3.5-transcribe-live` / `gemini-3.5-transcribe`) + Fast Text cascade
     * 3. Instant local/scripted fallback on API quota or network lag
     */
    suspend fun translateAudioWav(
        wavBytes: ByteArray,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode
    ): Result<TranslationResult> = withContext(Dispatchers.IO) {
        if (wavBytes.size <= 44) {
            return@withContext Result.failure(IllegalArgumentException("Audio buffer is empty."))
        }
        if (!isOnlineProvider()) {
            return@withContext Result.failure(IllegalStateException("Device offline — using local speech mode."))
        }
        val startMs = System.currentTimeMillis()
        val prompt = buildAudioTranslationPrompt(sourceLanguage, targetLanguage, presetMode)
        val requestContent = content {
            inlineData(wavBytes, "audio/wav")
            text(prompt)
        }

        var lastAudioError: Throwable? = null
        val boundedResult = withTimeoutOrNull(14_000L) {
            // Tier 1: Live Translation & Multimodal Voice models
            for (modelId in AiModelCatalog.LIVE_TRANSLATION_MODELS) {
                try {
                    val jsonText = generateTextWithTimeout(
                        generativeModel = getTranslationModel(modelId),
                        requestContent = requestContent,
                        timeoutMs = AiModelCatalog.LIVE_MULTIMODAL_ATTEMPT_TIMEOUT_MS,
                        useStreaming = true
                    )
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    val parsed = parseTranslationJson(jsonText, elapsed, sourceLanguage, targetLanguage)
                    if (parsed.isSuccess) return@withTimeoutOrNull parsed
                    lastAudioError = parsed.exceptionOrNull()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    lastAudioError = t
                    Log.w(TAG, "Live translation model $modelId failed/lagged; trying next", t)
                    if (isConnectivityFailure(t)) break
                }
            }

            val err = lastAudioError
            if (err != null && isConnectivityFailure(err)) {
                return@withTimeoutOrNull null
            }

            // Tier 2: Dedicated STT -> Fast Text cascade
            val sttOutcome = transcribeAudioWav(wavBytes, sourceLanguage)
            val sttResult = sttOutcome.getOrNull()
            if (sttResult != null) {
                if (!sttResult.isSpeechPresent || sttResult.transcript.isBlank()) {
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    return@withTimeoutOrNull Result.success(
                        TranslationResult(
                            detectedLanguageName = sttResult.detectedLanguageName,
                            detectedLanguageCode = sttResult.detectedLanguageCode,
                            originalTranscript = "",
                            translatedText = "",
                            latencyMs = elapsed,
                            isSpeechPresent = false
                        )
                    )
                }
                val detectedSource = com.example.model.LanguageCatalog.findByCode(sttResult.detectedLanguageCode)
                return@withTimeoutOrNull translateTextUtterance(
                    utterance = sttResult.transcript,
                    sourceLanguage = detectedSource,
                    targetLanguage = targetLanguage,
                    presetMode = presetMode
                )
            } else {
                lastAudioError = sttOutcome.exceptionOrNull() ?: lastAudioError
            }
            null
        }
        if (boundedResult != null) {
            return@withContext boundedResult
        }

        // Do not fabricate placeholder speech lines when live audio could not be transcribed
        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        Log.w(TAG, "Cloud audio pipeline unavailable/lagged after ${elapsed}ms")
        Result.failure(
            lastAudioError ?: IllegalStateException("Could not transcribe speech right now. Tap a quick phrase or type below.")
        )
    }

    /**
     * Fast Text / Routing translation cascade:
     * `gemini-3.6-flash` -> `gemini-3.5-flash-lite` -> `gemini-3.1-flash-lite` -> `gemini-3-flash-preview`
     * -> live translation fallback -> instant local/scripted fallback on quota/lag.
     */
    suspend fun translateTextUtterance(
        utterance: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode,
        allowInstantLocalFallback: Boolean = true
    ): Result<TranslationResult> = withContext(Dispatchers.IO) {
        val cleanText = sanitizeUtterance(utterance)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Message cannot be blank."))
        }
        val startMs = System.currentTimeMillis()
        if (!isOnlineProvider()) {
            if (allowInstantLocalFallback) {
                return@withContext Result.success(
                    LocalScriptedFallbackTranslator.translateUtterance(
                        utterance = cleanText,
                        sourceLanguage = sourceLanguage,
                        targetLanguage = targetLanguage,
                        presetMode = presetMode,
                        latencyMs = 2L
                    )
                )
            }
            return@withContext Result.failure(IllegalStateException("Device offline."))
        }
        val sourceHint = if (sourceLanguage.code == "auto") {
            "Auto-detect the language of the input message."
        } else {
            "Source language hint: ${sourceLanguage.name} (${sourceLanguage.code}), or detect accurately if written in another language."
        }
        val prompt = buildString {
            appendLine("You are OmniVoice, a real-time voice call translator.")
            appendLine("Context: ${presetMode.aiContextHint}")
            appendLine(sourceHint)
            appendLine("Translate the message below cleanly into natural spoken ${targetLanguage.name} (${targetLanguage.code}).")
            appendLine("Keep originalTranscript accurate to the input, set isSpeechPresent=true, and output only clean spoken translation text without markdown or quotes.")
            appendLine("Message: \"$cleanText\"")
        }
        val requestContent = content { text(prompt) }

        val routingChain = AiModelCatalog.FAST_TEXT_MODELS +
            AiModelCatalog.LIVE_TRANSLATION_MODELS.first()

        var lastError: Throwable? = null
        for (modelId in routingChain) {
            try {
                val jsonText = generateTextWithTimeout(
                    generativeModel = getTranslationModel(modelId),
                    requestContent = requestContent,
                    timeoutMs = AiModelCatalog.FAST_TEXT_ATTEMPT_TIMEOUT_MS,
                    useStreaming = true
                )
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val parsed = parseTranslationJson(jsonText, elapsed, sourceLanguage, targetLanguage)
                if (parsed.isSuccess) return@withContext parsed
                lastError = parsed.exceptionOrNull()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
                Log.w(TAG, "Fast text model $modelId failed/lagged; trying next", t)
                if (isConnectivityFailure(t)) break
            }
        }

        if (allowInstantLocalFallback) {
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            Log.w(TAG, "All cloud text models lagged/quota-limited; applying instant local scripted fallback")
            return@withContext Result.success(
                LocalScriptedFallbackTranslator.translateUtterance(
                    utterance = cleanText,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    presetMode = presetMode,
                    latencyMs = elapsed
                )
            )
        }

        Result.failure(Exception(lastError?.localizedMessage ?: "Message translation failed."))
    }

    /**
     * Attempts Cloud TTS audio synthesis via `gemini-3.8-flash-lite-tts` -> `gemini-3.1-flash-tts-preview`.
     * Returns null swiftly on lag, quota exhaustion, or non-audio response so Android local TTS takes over cleanly.
     */
    suspend fun synthesizeSpeechTts(
        text: String,
        targetLanguageCode: String,
        voiceProfile: VoiceProfile
    ): CloudTtsAudioResult? = withContext(Dispatchers.IO) {
        val clean = sanitizeUtterance(text)
        if (clean.isEmpty() || !isOnlineProvider()) return@withContext null

        val voiceHint = if (voiceProfile == VoiceProfile.MALE) "calm male" else "warm female"
        val prompt = "Speak naturally in $targetLanguageCode with a $voiceHint voice, no extra words: $clean"
        val requestContent = content { text(prompt) }

        for (modelId in AiModelCatalog.TTS_MODELS) {
            try {
                val response = withTimeout(AiModelCatalog.TTS_ATTEMPT_TIMEOUT_MS) {
                    getTtsModel(modelId).generateContent(requestContent)
                }
                val audioPart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull { part ->
                        part.mimeType.startsWith("audio/", ignoreCase = true) && part.inlineData.isNotEmpty()
                    }
                if (audioPart != null) {
                    return@withContext CloudTtsAudioResult(
                        audioBytes = audioPart.inlineData,
                        mimeType = audioPart.mimeType,
                        modelUsed = modelId
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Cloud TTS model $modelId unavailable/lagging; trying next", t)
                if (isConnectivityFailure(t)) break
            }
        }
        null
    }

    /**
     * Generates a crisp 1-sentence post-call summary headline via Fast Text models,
     * falling back immediately to a local highlight if offline or lagging.
     */
    suspend fun summarizeCallHeadline(
        subtitles: List<SubtitleTurn>,
        sourceName: String,
        targetName: String,
        fallbackHeadline: String
    ): String = withContext(Dispatchers.IO) {
        if (subtitles.isEmpty() || !isOnlineProvider()) return@withContext fallbackHeadline
        val transcriptExcerpt = subtitles.takeLast(6).joinToString("\n") { turn ->
            "${turn.speakerRole.label}: ${turn.translatedText}"
        }
        val prompt = buildString {
            appendLine("Summarize this $sourceName ↔ $targetName translated call in one short, plain sentence (max 14 words, no markdown or quotes):")
            appendLine(transcriptExcerpt)
        }
        val requestContent = content { text(prompt) }

        val refined = withTimeoutOrNull(3_500L) {
            for (modelId in AiModelCatalog.FAST_TEXT_MODELS.take(2)) {
                try {
                    val summary = withTimeout(AiModelCatalog.SUMMARY_ATTEMPT_TIMEOUT_MS.coerceAtMost(3_200L)) {
                        getSummaryModel(modelId).generateContent(requestContent).text
                    }?.let(::sanitizeOutput).orEmpty()
                    if (summary.isNotBlank()) return@withTimeoutOrNull summary
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "Summary refinement skipped on $modelId", t)
                    if (isConnectivityFailure(t)) break
                }
            }
            null
        }
        refined ?: fallbackHeadline
    }

    private fun isConnectivityFailure(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }.any { cause ->
            cause is TimeoutCancellationException ||
                cause is UnknownHostException ||
                cause is ConnectException ||
                cause is SocketTimeoutException ||
                cause is NoRouteToHostException ||
                (cause is IOException && (cause.message?.contains("network", ignoreCase = true) == true ||
                    cause.message?.contains("unable to resolve host", ignoreCase = true) == true ||
                    cause.message?.contains("failed to connect", ignoreCase = true) == true))
        }
    }

    private fun buildAudioTranslationPrompt(
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode
    ): String {
        val sourceHint = if (sourceLanguage.code == "auto") {
            "Automatically detect the spoken language (supporting Indian regional languages, code-mixed Hinglish/Tanglish, and global languages)."
        } else {
            "Expected source language: ${sourceLanguage.name} (${sourceLanguage.code}). If another language is clearly spoken, detect it accurately."
        }
        return buildString {
            appendLine("You are OmniVoice, a real-time speech-to-speech voice call translator.")
            appendLine("Context: ${presetMode.aiContextHint}")
            appendLine(sourceHint)
            appendLine("Target translation language: ${targetLanguage.name} (${targetLanguage.code}).")
            appendLine("Strict rules:")
            appendLine("1. Transcribe only genuine human speech faithfully in originalTranscript; never invent words or filler phrases.")
            appendLine("2. Produce a clean, natural conversational translation in ${targetLanguage.name} in translatedText.")
            appendLine("3. Never output markdown, emojis, stage directions, or bracketed notes.")
            appendLine("4. If the audio is silence, breath, or background noise with no intelligible speech, set isSpeechPresent=false and return empty strings for originalTranscript and translatedText.")
        }
    }

    private suspend fun generateTextWithTimeout(
        generativeModel: GenerativeModel,
        requestContent: Content,
        timeoutMs: Long,
        useStreaming: Boolean
    ): String = withTimeout(timeoutMs) {
        if (useStreaming) {
            val sb = StringBuilder()
            generativeModel.generateContentStream(requestContent).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            val result = sb.toString()
            if (result.isNotBlank()) result else {
                generativeModel.generateContent(requestContent).text.orEmpty()
            }
        } else {
            generativeModel.generateContent(requestContent).text.orEmpty()
        }
    }

    private fun parseSttJson(
        rawJson: String?,
        fallbackSource: LanguageOption,
        modelUsed: String
    ): Result<SttTranscriptResult> {
        if (rawJson.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Empty STT response."))
        }
        return try {
            val cleaned = cleanJsonEnvelope(rawJson)
            val json = JSONObject(cleaned)
            val isSpeech = json.optBoolean("isSpeechPresent", true)
            val transcript = sanitizeOutput(json.optString("transcript", ""))
            val validSpeech = isSpeech && transcript.isNotBlank()
            val detectedName = sanitizeOutput(json.optString("detectedLanguageName", ""))
                .ifEmpty { if (fallbackSource.code == "auto") "Detected" else fallbackSource.name }
            val detectedCode = sanitizeOutput(json.optString("detectedLanguageCode", ""))
                .ifEmpty { if (fallbackSource.code == "auto") "en-IN" else fallbackSource.code }
            Result.success(
                SttTranscriptResult(
                    isSpeechPresent = validSpeech,
                    detectedLanguageName = detectedName,
                    detectedLanguageCode = detectedCode,
                    transcript = if (validSpeech) transcript else "",
                    modelUsed = modelUsed
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse STT JSON from $modelUsed", e)
            Result.failure(e)
        }
    }

    private fun parseTranslationJson(
        rawJson: String?,
        latencyMs: Long,
        fallbackSource: LanguageOption,
        targetLanguage: LanguageOption
    ): Result<TranslationResult> {
        if (rawJson.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Empty translation response."))
        }
        return try {
            val cleanedJson = cleanJsonEnvelope(rawJson)
            val json = JSONObject(cleanedJson)
            val isSpeechPresent = json.optBoolean("isSpeechPresent", true)
            val original = sanitizeOutput(json.optString("originalTranscript", ""))
            val translated = sanitizeOutput(json.optString("translatedText", ""))
            val validSpeech = isSpeechPresent && original.isNotBlank() && translated.isNotBlank()

            val detectedName = sanitizeOutput(
                json.optString("detectedLanguageName", "")
            ).ifEmpty {
                if (fallbackSource.code == "auto") "Detected" else fallbackSource.name
            }
            val detectedCode = sanitizeOutput(
                json.optString("detectedLanguageCode", "")
            ).ifEmpty {
                if (fallbackSource.code == "auto") targetLanguage.code else fallbackSource.code
            }

            Result.success(
                TranslationResult(
                    detectedLanguageName = detectedName,
                    detectedLanguageCode = detectedCode,
                    originalTranscript = if (validSpeech) original else "",
                    translatedText = if (validSpeech) translated else "",
                    latencyMs = latencyMs,
                    isSpeechPresent = validSpeech
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse Gemini JSON: $rawJson", e)
            Result.failure(IllegalStateException("Could not read translation output."))
        }
    }

    private fun cleanJsonEnvelope(raw: String): String {
        return raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    private fun sanitizeUtterance(text: String): String {
        return text.replace(Regex("[\\p{Cntrl}&&[^\r\n\t]]"), "").trim()
    }

    private fun sanitizeOutput(text: String): String {
        return text
            .replace(Regex("[\\p{Cntrl}&&[^\r\n\t]]"), "")
            .trim()
            .removeSurrounding("\"")
            .trim()
    }
}
