package com.example.service

import android.content.Context
import com.example.core.SystemCallObserver
import com.example.data.AudioBridgeEngine
import com.example.data.LocalBridgeStore
import com.example.data.OmniVoiceAiRepository
import com.example.model.CallPresetMode
import com.example.model.LanguageOption
import com.example.model.PostCallSummary
import com.example.model.SpeakerRole
import com.example.model.SubtitleTurn
import com.example.model.TranslationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import java.util.Date
import java.util.UUID

/**
 * Modular Speech-to-Text Service with debouncing and silence/amplitude validation.
 */
class SpeechToTextService(
    context: Context,
    scope: CoroutineScope,
    val audioEngine: AudioBridgeEngine = AudioBridgeEngine(context, scope)
) {
    val amplitude: StateFlow<Float> = audioEngine.amplitude
    val spectrumBars: StateFlow<List<Float>> = audioEngine.spectrumBars
    val isRecording: StateFlow<Boolean> = audioEngine.isRecording
    val isSpeaking: StateFlow<Boolean> = audioEngine.isSpeaking
    val isSpeakerphoneOn: StateFlow<Boolean> = audioEngine.isSpeakerphoneOn

    fun hasMicPermission(): Boolean = audioEngine.hasMicPermission()

    fun setBatterySaverMode(enabled: Boolean) {
        audioEngine.setBatterySaverMode(enabled)
    }

    fun setVoiceProfile(profile: com.example.data.VoiceProfile) {
        audioEngine.setVoiceProfile(profile)
    }

    fun setVoiceStyle(
        tone: com.example.data.VoiceTone,
        persona: com.example.data.TamilVoicePersona,
        pitchScale: Float = 1.0f
    ) {
        audioEngine.setVoiceStyle(tone, persona, pitchScale)
    }

    fun setPreferOfflineVoices(preferOffline: Boolean) {
        audioEngine.setPreferOfflineVoices(preferOffline)
    }

    fun startCapture(
        onAutoStopCaptured: (ByteArray) -> Unit,
        onSilenceCycleReset: () -> Unit
    ): Boolean {
        return audioEngine.startCapture(onAutoStopCaptured, onSilenceCycleReset)
    }

    fun stopCaptureAndBuildWav(): ByteArray {
        return audioEngine.stopCaptureAndBuildWav()
    }

    fun speak(text: String, languageCode: String, onCompleted: () -> Unit) {
        audioEngine.speak(text = text, languageCode = languageCode, onCompleted = onCompleted)
    }

    suspend fun speakCloudOrFallback(
        text: String,
        languageCode: String,
        voiceProfile: com.example.data.VoiceProfile,
        allowCloudTts: Boolean,
        aiRepository: OmniVoiceAiRepository,
        onCompleted: () -> Unit
    ) {
        if (text.isBlank()) {
            onCompleted()
            return
        }
        if (allowCloudTts) {
            val cloudAudio = aiRepository.synthesizeSpeechTts(
                text = text,
                targetLanguageCode = languageCode,
                voiceProfile = voiceProfile
            )
            if (cloudAudio != null) {
                val played = audioEngine.playCloudAudioBytes(
                    audioBytes = cloudAudio.audioBytes,
                    mimeType = cloudAudio.mimeType,
                    isCallAudio = true,
                    onCompleted = onCompleted
                )
                if (played) return
            }
        }
        audioEngine.speak(text = text, languageCode = languageCode, onCompleted = onCompleted)
    }

    fun stopSpeaking() {
        audioEngine.stopSpeaking()
    }

    fun toggleSpeakerphone(): Boolean {
        return audioEngine.toggleSpeakerphone()
    }

    fun prepareCallAudioSession(speakerOn: Boolean) {
        audioEngine.prepareCallAudioSession(speakerOn)
    }

    fun endCallAudioSession() {
        audioEngine.endCallAudioSession()
    }

    fun reconnectAudioPipeline() {
        audioEngine.reconnectAudioPipeline()
    }
}

/**
 * Modular Translation Service backed by Google AI Studio models, Smart Cache, and instant scripted fallback.
 */
class TranslationService(
    private val context: Context,
    private val aiRepository: OmniVoiceAiRepository = OmniVoiceAiRepository(),
    private val localStore: LocalBridgeStore = LocalBridgeStore(context)
) {
    suspend fun translateAudio(
        wavBytes: ByteArray,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode
    ): Result<TranslationResult> {
        if (wavBytes.size <= 44) {
            return Result.failure(IllegalArgumentException("Audio buffer empty."))
        }
        return aiRepository.translateAudioWav(wavBytes, sourceLanguage, targetLanguage, presetMode)
    }

    suspend fun translateText(
        utterance: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode
    ): Result<TranslationResult> {
        val clean = utterance.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Utterance is empty."))
        }
        // Check offline smart cache first for zero token waste
        val cached = localStore.lookupOfflineTranslation(clean, sourceLanguage, targetLanguage)
        if (cached != null) {
            return Result.success(cached)
        }
        val result = aiRepository.translateTextUtterance(clean, sourceLanguage, targetLanguage, presetMode)
        result.getOrNull()?.let { tr ->
            if (!tr.isFromOfflineCache) {
                runCatching { localStore.cacheTranslation(clean, targetLanguage.code, tr) }
            }
        }
        return result
    }

    suspend fun lookupOffline(
        utterance: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption
    ): TranslationResult? {
        return localStore.lookupOfflineTranslation(utterance, sourceLanguage, targetLanguage)
    }

    suspend fun cacheResult(sourceText: String, targetCode: String, result: TranslationResult) {
        runCatching { localStore.cacheTranslation(sourceText, targetCode, result) }
    }
}

/**
 * Modular Gemini Assistant & Call Preset Service.
 */
class GeminiAssistantService(
    private val aiRepository: OmniVoiceAiRepository = OmniVoiceAiRepository()
) {
    suspend fun processAssistantUtterance(
        utterance: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode
    ): Result<TranslationResult> {
        return aiRepository.translateTextUtterance(utterance, sourceLanguage, targetLanguage, presetMode)
    }
}

/**
 * Modular Call Bridge Service managing active calls, VIP bypass, and session summaries.
 */
class CallBridgeService(
    context: Context,
    private val localStore: LocalBridgeStore = LocalBridgeStore(context)
) {
    private val systemCallObserver = SystemCallObserver(context)

    val isSystemCallOngoing: StateFlow<Boolean> = systemCallObserver.isSystemCallOngoing

    fun startObserving() {
        systemCallObserver.startObserving()
    }

    fun stopObserving() {
        systemCallObserver.stopObserving()
    }

    suspend fun saveCallSession(
        title: String,
        sourceCode: String,
        targetCode: String,
        durationSeconds: Long,
        turnCount: Long,
        lastPreview: String
    ) {
        localStore.saveLocalCallSession(
            title = title,
            sourceLanguageCode = sourceCode,
            targetLanguageCode = targetCode,
            durationSeconds = durationSeconds,
            turnCount = turnCount,
            lastPreview = lastPreview
        )
    }

    fun buildSummary(
        contactLabel: String?,
        dialedNumber: String,
        sourceCode: String,
        sourceName: String,
        targetCode: String,
        targetName: String,
        durationSeconds: Long,
        subtitles: List<SubtitleTurn>,
        tookOverDirectly: Boolean,
        isVipCaller: Boolean
    ): PostCallSummary {
        val highlights = subtitles
        val headline = when {
            tookOverDirectly -> "Direct voice takeover active ($sourceName → $targetName)"
            subtitles.isNotEmpty() -> "$sourceName ↔ $targetName • ${subtitles.size} ${if (subtitles.size == 1) "turn" else "turns"}"
            else -> "Completed $sourceName ↔ $targetName call"
        }
        return PostCallSummary(
            id = UUID.randomUUID().toString(),
            contactLabel = contactLabel,
            dialedNumber = dialedNumber.takeIf { it.isNotBlank() },
            sourceLanguageCode = sourceCode,
            sourceLanguageName = sourceName,
            targetLanguageCode = targetCode,
            targetLanguageName = targetName,
            durationSeconds = durationSeconds,
            turnCount = subtitles.size,
            keyHighlights = highlights,
            summaryHeadline = headline,
            isVipCaller = isVipCaller,
            tookOverDirectly = tookOverDirectly
        )
    }
}
