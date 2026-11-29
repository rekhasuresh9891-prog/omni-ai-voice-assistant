package com.example.data

/**
 * Centralized Google AI Studio / Firebase AI Logic model routing catalog.
 * Edit model IDs or cascade order here to adjust stages without touching business logic.
 */
object AiModelCatalog {

    enum class PipelineStage(val label: String) {
        SPEECH_TO_TEXT("Speech-to-Text"),
        LIVE_TRANSLATION_MULTIMODAL("Live Translation & Multimodal Voice"),
        FAST_TEXT_ROUTING("Fast Text / Routing"),
        TEXT_TO_SPEECH("Text-to-Speech"),
        LOCAL_SCRIPTED_FALLBACK("Instant Local / Scripted Fallback")
    }

    /**
     * Dedicated Speech-to-Text models for live audio transcription.
     */
    val STT_MODELS: List<String> = listOf(
        "gemini-3.5-transcribe-live",
        "gemini-3.5-transcribe"
    )

    /**
     * Live Translation & Multimodal Voice models for direct speech-to-translation turns.
     */
    val LIVE_TRANSLATION_MODELS: List<String> = listOf(
        "gemini-3.5-live-translate-preview",
        "gemini-3.1-flash-live-preview",
        "gemini-omni-1.2-flash",
        "gemini-omni-1.1-flash"
    )

    /**
     * Fast Text / Routing / Cloud Fallback models for quick utterance translation and call summaries.
     */
    val FAST_TEXT_MODELS: List<String> = listOf(
        "gemini-3.6-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3-flash-preview"
    )

    /**
     * Cloud Text-to-Speech voice synthesis models, paired with instant Android TTS fallback.
     */
    val TTS_MODELS: List<String> = listOf(
        "gemini-3.8-flash-lite-tts",
        "gemini-3.1-flash-tts-preview"
    )

    // Tight per-attempt latency budgets so quota/network lag fails over smoothly without blocking calls
    const val LIVE_MULTIMODAL_ATTEMPT_TIMEOUT_MS: Long = 9_500L
    const val STT_ATTEMPT_TIMEOUT_MS: Long = 8_000L
    const val FAST_TEXT_ATTEMPT_TIMEOUT_MS: Long = 7_500L
    const val SUMMARY_ATTEMPT_TIMEOUT_MS: Long = 5_000L
    const val TTS_ATTEMPT_TIMEOUT_MS: Long = 2_600L

    fun allConfiguredModelIds(): List<String> =
        STT_MODELS + LIVE_TRANSLATION_MODELS + FAST_TEXT_MODELS + TTS_MODELS
}
