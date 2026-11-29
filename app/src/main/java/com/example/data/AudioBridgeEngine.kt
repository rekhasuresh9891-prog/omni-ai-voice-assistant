package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "AudioBridgeEngine"
private const val SAMPLE_RATE_HZ = 16000
private const val MAX_CAPTURE_MS = 7_500L

class AudioBridgeEngine(
    private val appContext: Context,
    private val scope: CoroutineScope
) {
    private val audioManager = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _spectrumBars = MutableStateFlow(List(16) { 0.12f })
    val spectrumBars: StateFlow<List<Float>> = _spectrumBars.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSpeakerphoneOn = MutableStateFlow(true)
    val isSpeakerphoneOn: StateFlow<Boolean> = _isSpeakerphoneOn.asStateFlow()

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    @Volatile
    private var recordJob: Job? = null
    @Volatile
    private var speechWaveJob: Job? = null
    @Volatile
    private var ttsWatchdogJob: Job? = null
    @Volatile
    private var cloudPlaybackJob: Job? = null
    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null
    @Volatile
    private var audioRecord: AudioRecord? = null
    @Volatile
    private var nativeSpeechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private val pcmBuffer = ByteArrayOutputStream()

    @Volatile
    private var audioFocusRequest: AudioFocusRequest? = null
    @Volatile
    private var previewFocusRequest: AudioFocusRequest? = null
    @Volatile
    private var hasAudioFocus = false
    @Volatile
    private var hasPreviewAudioFocus = false
    @Volatile
    private var savedPreviousMode: Int? = null
    @Volatile
    private var savedPreviousSpeaker: Boolean? = null
    @Volatile
    private var onTtsCompletedCallback: (() -> Unit)? = null
    @Volatile
    private var activeFinalUtteranceId: String? = null
    @Volatile
    private var activeSessionUtteranceIds: Set<String> = emptySet()
    @Volatile
    private var pendingSpeakAction: (() -> Unit)? = null
    @Volatile
    private var currentVoiceProfile: VoiceProfile = VoiceProfile.FEMALE
    @Volatile
    private var currentVoiceTone: VoiceTone = VoiceTone.NATURAL_CALM
    @Volatile
    private var currentTamilPersona: TamilVoicePersona = TamilVoicePersona.DIYA
    @Volatile
    private var currentVoicePitchScale: Float = 1.0f
    @Volatile
    private var batterySaverEnabled: Boolean = false
    @Volatile
    private var preferOfflineVoices: Boolean = false
    @Volatile
    private var lastVisualEmitMs: Long = 0L
    @Volatile
    private var cachedVoices: List<Voice> = emptyList()
    private val cachedLocaleMap = ConcurrentHashMap<String, Locale>()
    private val ttsCommandSeq = AtomicLong(0L)
    private val ttsExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "OmniTtsWorker").apply { isDaemon = true }
    }
    private val ttsDispatcher = ttsExecutor.asCoroutineDispatcher()
    private val ttsLock = Any()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            Log.d(TAG, "Audio focus changed: $focusChange")
        }
    }

    init {
        scope.launch(ttsDispatcher) {
            delay(250L)
            if (tts == null) {
                initTts()
            }
        }
    }

    private fun isGoogleTtsInstalled(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    "com.google.android.tts",
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo("com.google.android.tts", 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun initTts(preferGoogleEngine: Boolean = isGoogleTtsInstalled()) {
        ttsReady = false
        cachedVoices = emptyList()
        cachedLocaleMap.clear()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        try {
            val listener = TextToSpeech.OnInitListener { status ->
                val ready = (status == TextToSpeech.SUCCESS)
                if (!ready && preferGoogleEngine) {
                    // Fallback to system default TTS engine if Google TTS package failed to bind
                    scope.launch(ttsDispatcher) {
                        initTts(preferGoogleEngine = false)
                    }
                    return@OnInitListener
                }
                if (ready) {
                    scope.launch(ttsDispatcher) {
                        synchronized(ttsLock) {
                            val engine = tts
                            if (engine != null) {
                                ttsReady = true
                                applyTtsAudioAttributes(isCallAudio = savedPreviousMode != null)
                                cachedVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
                                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                    override fun onStart(utteranceId: String?) {
                                        if (utteranceId != null && !activeSessionUtteranceIds.contains(utteranceId)) return
                                        scope.launch(Dispatchers.Main.immediate) {
                                            if (utteranceId != null && !activeSessionUtteranceIds.contains(utteranceId)) return@launch
                                            _isSpeaking.value = true
                                            startSpeakingWavePulse()
                                        }
                                    }

                                    override fun onDone(utteranceId: String?) {
                                        if (utteranceId != null && !activeSessionUtteranceIds.contains(utteranceId)) return
                                        val expectedFinal = activeFinalUtteranceId
                                        if (expectedFinal != null && utteranceId != null && utteranceId != expectedFinal) {
                                            return
                                        }
                                        scope.launch(Dispatchers.Main.immediate) {
                                            if (utteranceId == null || activeSessionUtteranceIds.contains(utteranceId)) {
                                                finishSpeakingState()
                                            }
                                        }
                                    }

                                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                        if (utteranceId != null && !activeSessionUtteranceIds.contains(utteranceId)) return
                                        scope.launch(Dispatchers.Main.immediate) {
                                            if (utteranceId == null || activeSessionUtteranceIds.contains(utteranceId)) {
                                                finishSpeakingState()
                                            }
                                        }
                                    }

                                    @Deprecated("Deprecated in Java")
                                    override fun onError(utteranceId: String?) {
                                        if (utteranceId != null && !activeSessionUtteranceIds.contains(utteranceId)) return
                                        scope.launch(Dispatchers.Main.immediate) {
                                            if (utteranceId == null || activeSessionUtteranceIds.contains(utteranceId)) {
                                                finishSpeakingState()
                                            }
                                        }
                                    }
                                })
                            }
                        }
                        val queued = pendingSpeakAction
                        pendingSpeakAction = null
                        queued?.invoke()
                    }
                } else {
                    ttsReady = false
                    pendingSpeakAction = null
                    scope.launch(Dispatchers.Main.immediate) {
                        finishSpeakingState()
                    }
                }
            }
            tts = if (preferGoogleEngine) {
                TextToSpeech(appContext, listener, "com.google.android.tts")
            } else {
                TextToSpeech(appContext, listener)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "TTS initialization skipped on this runtime", t)
            tts = null
            ttsReady = false
            pendingSpeakAction = null
        }
    }

    private fun applyTtsAudioAttributes(isCallAudio: Boolean) {
        try {
            val attrs = if (isCallAudio) {
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            } else {
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            }
            tts?.setAudioAttributes(attrs)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update TTS audio attributes", e)
        }
    }

    private fun finishSpeakingState() {
        ttsWatchdogJob?.cancel()
        ttsWatchdogJob = null
        activeSessionUtteranceIds = emptySet()
        activeFinalUtteranceId = null
        _isSpeaking.value = false
        stopSpeakingWavePulse()
        scope.launch(ttsDispatcher) {
            audioManager?.let { abandonPreviewAudioFocus(it) }
        }
        val cb = onTtsCompletedCallback
        onTtsCompletedCallback = null
        cb?.invoke()
    }

    private fun armTtsWatchdog(utteranceId: String, estimatedDurationMs: Long) {
        ttsWatchdogJob?.cancel()
        ttsWatchdogJob = scope.launch(Dispatchers.Main.immediate) {
            delay(estimatedDurationMs.coerceIn(8_000L, 28_000L))
            if (_isSpeaking.value && activeSessionUtteranceIds.contains(utteranceId)) {
                Log.w(TAG, "TTS utterance watchdog completed stale playback cleanly")
                finishSpeakingState()
            }
        }
    }

    private fun stopActiveUtteranceBeforeStart(engine: TextToSpeech) {
        ttsWatchdogJob?.cancel()
        ttsWatchdogJob = null
        pendingSpeakAction = null
        activeSessionUtteranceIds = emptySet()
        activeFinalUtteranceId = null
        onTtsCompletedCallback = null
        try {
            engine.stop()
        } catch (_: Exception) {
        }
    }

    /**
     * Unlocks and warms up audio focus + TextToSpeech directly on user interaction.
     */
    fun unlockAudioOnUserGesture() {
        audioManager?.let { am ->
            if (savedPreviousMode != null) {
                requestCallAudioFocus(am)
            } else {
                requestPreviewAudioFocus(am)
            }
        }
        if (tts == null) {
            scope.launch(ttsDispatcher) {
                if (tts == null) {
                    initTts()
                }
            }
        } else if (cachedVoices.isEmpty() && ttsReady) {
            scope.launch(ttsDispatcher) {
                synchronized(ttsLock) {
                    cachedVoices = runCatching { tts?.voices?.toList().orEmpty() }.getOrDefault(emptyList())
                }
            }
        }
    }

    fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun prepareCallAudioSession(speakerEnabled: Boolean = _isSpeakerphoneOn.value) {
        val am = audioManager ?: return
        try {
            if (savedPreviousMode == null) {
                savedPreviousMode = am.mode
            }
            @Suppress("DEPRECATION")
            if (savedPreviousSpeaker == null) {
                savedPreviousSpeaker = am.isSpeakerphoneOn
            }

            requestCallAudioFocus(am)
            if (am.mode != AudioManager.MODE_IN_CALL) {
                am.mode = AudioManager.MODE_IN_COMMUNICATION
            }
            setSpeakerphone(speakerEnabled)
        } catch (e: Exception) {
            Log.w(TAG, "Non-fatal audio session setup error; continuing safely", e)
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        _isSpeakerphoneOn.value = enabled
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val targetDevice = if (enabled) {
                    devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                } else {
                    devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                }
                if (targetDevice != null) {
                    am.setCommunicationDevice(targetDevice)
                }
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = enabled
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio routing fallback handled safely", e)
        }
    }

    fun toggleSpeakerphone(): Boolean {
        val next = !_isSpeakerphoneOn.value
        setSpeakerphone(next)
        return next
    }

    fun endCallAudioSession() {
        stopNativeSpeechListening()
        stopCaptureAndBuildWav()
        stopSpeaking()
        val am = audioManager ?: return
        try {
            abandonCallAudioFocus(am)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                savedPreviousSpeaker?.let { am.isSpeakerphoneOn = it }
            }
            savedPreviousMode?.let { prev ->
                if (am.mode == AudioManager.MODE_IN_COMMUNICATION) {
                    am.mode = prev
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Non-fatal audio teardown error", e)
        } finally {
            savedPreviousMode = null
            savedPreviousSpeaker = null
        }
    }

    private fun requestCallAudioFocus(am: AudioManager) {
        if (hasAudioFocus) return
        try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire audio focus", e)
        }
    }

    private fun abandonCallAudioFocus(am: AudioManager) {
        if (!hasAudioFocus) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to abandon audio focus", e)
        } finally {
            hasAudioFocus = false
        }
    }

    private fun requestPreviewAudioFocus(am: AudioManager) {
        if (hasPreviewAudioFocus) return
        try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                previewFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            hasPreviewAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire preview audio focus", e)
        }
    }

    private fun abandonPreviewAudioFocus(am: AudioManager) {
        if (!hasPreviewAudioFocus) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                previewFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                previewFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to abandon preview audio focus", e)
        } finally {
            hasPreviewAudioFocus = false
        }
    }

    fun startCapture(
        onAutoStopCaptured: (ByteArray) -> Unit,
        onSilenceCycleReset: () -> Unit = {}
    ): Boolean {
        if (!hasMicPermission()) return false
        if (_isRecording.value) return true

        stopSpeaking()
        pcmBuffer.reset()

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = createSafeAudioRecord(minBuf) ?: return false
        audioRecord = recorder
        attachAudioEffects(recorder.audioSessionId)
        _isRecording.value = true

        val captureSubmitted = AtomicBoolean(false)
        recordJob = scope.launch(Dispatchers.IO) {
            val shortBuf = ShortArray(minBuf / 2)
            val byteBuf = ByteArray(shortBuf.size * 2)
            var windowStartTime = System.currentTimeMillis()
            var consecutiveSpeechFrames = 0
            var consecutiveReadErrors = 0
            var hasHeardSpeech = false
            var silenceDurationMs = 0L
            var lastFrameTime = windowStartTime

            try {
                recorder.startRecording()
                while (isActive && _isRecording.value) {
                    val readCount = recorder.read(shortBuf, 0, shortBuf.size)
                    val now = System.currentTimeMillis()
                    val dt = (now - lastFrameTime).coerceAtLeast(1L)
                    lastFrameTime = now

                    if (readCount > 0) {
                        consecutiveReadErrors = 0
                        var sumSquares = 0.0
                        for (i in 0 until readCount) {
                            val s = shortBuf[i].toInt()
                            sumSquares += s * s
                            byteBuf[i * 2] = (s and 0xFF).toByte()
                            byteBuf[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                        }

                        val rms = sqrt(sumSquares / readCount) / 32768.0
                        val normalized = (rms * 5.5).toFloat().coerceIn(0.05f, 1f)
                        val emitIntervalMs = if (batterySaverEnabled) 125L else 32L
                        if (now - lastVisualEmitMs >= emitIntervalMs) {
                            lastVisualEmitMs = now
                            _amplitude.value = normalized
                            updateSpectrumFromSamples(shortBuf, readCount, normalized)
                        }

                        if (rms > 0.026) {
                            consecutiveSpeechFrames++
                            if (consecutiveSpeechFrames >= 3) {
                                hasHeardSpeech = true
                            }
                            silenceDurationMs = 0L
                        } else {
                            consecutiveSpeechFrames = 0
                            if (hasHeardSpeech) {
                                silenceDurationMs += dt
                            }
                        }

                        synchronized(pcmBuffer) {
                            // Keep buffer bounded before speech starts so silence doesn't bloat payload
                            if (!hasHeardSpeech && pcmBuffer.size() > SAMPLE_RATE_HZ) {
                                val tail = pcmBuffer.toByteArray()
                                pcmBuffer.reset()
                                val keepFrom = (tail.size - SAMPLE_RATE_HZ / 2).coerceAtLeast(0)
                                pcmBuffer.write(tail, keepFrom, tail.size - keepFrom)
                            }
                            pcmBuffer.write(byteBuf, 0, readCount * 2)
                        }

                        val elapsed = now - windowStartTime
                        if (hasHeardSpeech && ((silenceDurationMs >= 1050L && elapsed >= 750L) || elapsed >= MAX_CAPTURE_MS)) {
                            val capturedWav = finishRecordingInternal()
                            if (isActive && _isRecording.value && capturedWav.size > 44 &&
                                captureSubmitted.compareAndSet(false, true)
                            ) {
                                _isRecording.value = false
                                scope.launch(Dispatchers.Main.immediate) {
                                    onAutoStopCaptured(capturedWav)
                                }
                            }
                            break
                        } else if (!hasHeardSpeech && elapsed >= MAX_CAPTURE_MS) {
                            // Never transmit pure silence windows to Gemini
                            synchronized(pcmBuffer) { pcmBuffer.reset() }
                            windowStartTime = now
                            onSilenceCycleReset()
                        }
                    } else {
                        consecutiveReadErrors++
                        if (readCount < 0 && consecutiveReadErrors >= 10) {
                            Log.w(TAG, "AudioRecord read failed ($readCount) repeatedly; stopping capture")
                            break
                        }
                        delay(20L)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio capture loop error", e)
            } finally {
                releaseRecorderOnly()
                _isRecording.value = false
                _amplitude.value = 0f
                _spectrumBars.value = List(16) { 0.12f }
            }
        }
        return true
    }

    private fun createSafeAudioRecord(minBuf: Int): AudioRecord? {
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            try {
                val candidate = AudioRecord(
                    source,
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
                if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                    return candidate
                }
                candidate.release()
            } catch (se: SecurityException) {
                Log.e(TAG, "Missing RECORD_AUDIO permission", se)
                return null
            } catch (e: Exception) {
                Log.w(TAG, "AudioRecord source $source unavailable, trying fallback", e)
            }
        }
        return null
    }

    private fun attachAudioEffects(sessionId: Int) {
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply {
                    enabled = true
                }
            }
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply {
                    enabled = true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware audio effects unavailable", e)
        }
    }

    fun stopCaptureAndBuildWav(): ByteArray {
        _isRecording.value = false
        recordJob?.cancel()
        recordJob = null
        val wav = finishRecordingInternal()
        releaseRecorderOnly()
        _amplitude.value = 0f
        _spectrumBars.value = List(16) { 0.12f }
        return wav
    }

    private fun finishRecordingInternal(): ByteArray {
        val pcmBytes = synchronized(pcmBuffer) {
            val copy = pcmBuffer.toByteArray()
            pcmBuffer.reset()
            copy
        }
        return if (pcmBytes.isEmpty()) ByteArray(0) else wrapPcmAsWav(pcmBytes, SAMPLE_RATE_HZ, 1, 16)
    }

    private fun releaseRecorderOnly() {
        try {
            echoCanceler?.release()
        } catch (_: Exception) {
        }
        echoCanceler = null

        try {
            noiseSuppressor?.release()
        } catch (_: Exception) {
        }
        noiseSuppressor = null

        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }

    fun isSpeechRecognizerAvailable(): Boolean {
        return runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)
    }

    fun startNativeSpeechListening(
        languageCode: String,
        preferOffline: Boolean = preferOfflineVoices,
        onPartialTranscript: (String) -> Unit,
        onFinalTranscript: (String) -> Unit,
        onRecognitionError: (Int, String) -> Unit
    ): Boolean {
        if (!hasMicPermission() || !isSpeechRecognizerAvailable()) return false
        stopSpeaking()
        if (_isRecording.value) {
            stopCaptureAndBuildWav()
        }
        stopNativeSpeechListening()

        val startRunnable = Runnable {
            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                nativeSpeechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isRecording.value = true
                    }

                    override fun onBeginningOfSpeech() {
                        _isRecording.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                        _amplitude.value = normalized
                        _spectrumBars.value = List(16) { idx ->
                            val wave = sin(idx * 0.65f + normalized * 4f)
                            (normalized * 0.72f + abs(wave) * 0.28f).coerceIn(0.12f, 1f)
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _amplitude.value = 0.08f
                    }

                    override fun onError(error: Int) {
                        _isRecording.value = false
                        _amplitude.value = 0f
                        _spectrumBars.value = List(16) { 0.12f }
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Speak clearly or type below."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap mic to speak again."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech service offline. Switching to fallback."
                            else -> "Speech recognition paused."
                        }
                        onRecognitionError(error, msg)
                    }

                    override fun onResults(results: Bundle?) {
                        _isRecording.value = false
                        _amplitude.value = 0f
                        _spectrumBars.value = List(16) { 0.12f }
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (spoken.isNotEmpty()) {
                            onFinalTranscript(spoken)
                        } else {
                            onRecognitionError(SpeechRecognizer.ERROR_NO_MATCH, "No speech detected.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            onPartialTranscript(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val tag = if (languageCode.isBlank() || languageCode.equals("auto", ignoreCase = true)) {
                    "en-IN"
                } else {
                    languageCode
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    if (preferOffline) {
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    }
                }
                _isRecording.value = true
                recognizer.startListening(intent)
            } catch (t: Throwable) {
                Log.w(TAG, "Native SpeechRecognizer failed to start", t)
                _isRecording.value = false
                onRecognitionError(-1, "Unable to start speech recognition.")
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            startRunnable.run()
        } else {
            mainHandler.post(startRunnable)
        }
        return true
    }

    fun stopNativeSpeechListening() {
        val stopRunnable = Runnable {
            val active = nativeSpeechRecognizer
            nativeSpeechRecognizer = null
            if (active != null) {
                runCatching { active.cancel() }
                runCatching { active.destroy() }
            }
            if (_isRecording.value && recordJob == null) {
                _isRecording.value = false
                _amplitude.value = 0f
                _spectrumBars.value = List(16) { 0.12f }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stopRunnable.run()
        } else {
            mainHandler.post(stopRunnable)
        }
    }

    fun setVoiceProfile(profile: VoiceProfile) {
        currentVoiceProfile = profile
    }

    fun setVoiceStyle(
        tone: VoiceTone,
        persona: TamilVoicePersona,
        pitchScale: Float = currentVoicePitchScale
    ) {
        currentVoiceTone = tone
        currentTamilPersona = persona
        currentVoicePitchScale = pitchScale.coerceIn(0.75f, 1.25f)
    }

    fun speakVoiceConfirmationSample(
        profile: VoiceProfile = currentVoiceProfile,
        tone: VoiceTone = currentVoiceTone,
        persona: TamilVoicePersona = currentTamilPersona,
        languageCode: String = "en-IN",
        onCompleted: (() -> Unit)? = null
    ) {
        val targetGender = if (profile == VoiceProfile.MALE) AvatarGender.MALE else AvatarGender.FEMALE
        val alignedPersona = if (persona.gender == targetGender) persona else TamilVoicePersona.defaultFor(targetGender)
        setVoiceProfile(profile)
        setVoiceStyle(tone, alignedPersona, currentVoicePitchScale)
        unlockAudioOnUserGesture()

        val baseLang = languageCode.substringBefore("-").lowercase()
        val sampleText = when (baseLang) {
            "ta" -> "வணக்கம், நான் ${alignedPersona.tamilName}. உங்கள் குரல் அமைப்பு தயாராக உள்ளது."
            "hi" -> "नमस्ते, मैं ${alignedPersona.englishName} हूँ। आपकी नई आवाज़ अब सक्रिय है।"
            else -> "Hello, I am ${alignedPersona.englishName}, your ${profile.genderLabel.lowercase()} ${tone.titleEn.lowercase()} voice for Omni AI Voice Assistant."
        }
        speak(
            text = sampleText,
            languageCode = languageCode.ifBlank { "en-IN" },
            isCallAudio = false,
            onCompleted = onCompleted
        )
    }

    fun setBatterySaverMode(enabled: Boolean) {
        batterySaverEnabled = enabled
    }

    fun setPreferOfflineVoices(preferOffline: Boolean) {
        preferOfflineVoices = preferOffline
    }

    fun speak(
        text: String,
        languageCode: String,
        isCallAudio: Boolean = (savedPreviousMode != null),
        onCompleted: (() -> Unit)? = null
    ) {
        if (text.isBlank()) {
            onCompleted?.invoke()
            return
        }
        val seq = ttsCommandSeq.incrementAndGet()
        scope.launch(ttsDispatcher) {
            if (ttsCommandSeq.get() != seq) return@launch
            speakInternal(text = text, languageCode = languageCode, isCallAudio = isCallAudio, onCompleted = onCompleted)
        }
    }

    private fun speakInternal(
        text: String,
        languageCode: String,
        isCallAudio: Boolean,
        onCompleted: (() -> Unit)?
    ) {
        synchronized(ttsLock) {
            val engine = tts
            if (engine == null || !ttsReady) {
                val cmdSeq = ttsCommandSeq.get()
                pendingSpeakAction = {
                    speakInternal(text = text, languageCode = languageCode, isCallAudio = isCallAudio, onCompleted = onCompleted)
                }
                if (tts == null) {
                    initTts()
                }
                scope.launch(Dispatchers.Main.immediate) {
                    delay(2_800L)
                    if (!ttsReady && ttsCommandSeq.get() == cmdSeq && pendingSpeakAction != null) {
                        pendingSpeakAction = null
                        finishSpeakingState()
                        onCompleted?.invoke()
                    }
                }
                return
            }

            if (_isRecording.value) {
                stopNativeSpeechListening()
                stopCaptureAndBuildWav()
            }

            try {
                stopActiveUtteranceBeforeStart(engine)
                audioManager?.let { am ->
                    if (isCallAudio) requestCallAudioFocus(am) else requestPreviewAudioFocus(am)
                }
                applyTtsAudioAttributes(isCallAudio = isCallAudio)

                val resolvedLocale = resolveSupportedLocale(engine, languageCode)
                engine.language = resolvedLocale
                applyNeuralVoiceProfile(engine, resolvedLocale, currentVoiceProfile, preferOfflineVoices)

                val utteranceId = UUID.randomUUID().toString()
                activeSessionUtteranceIds = setOf(utteranceId)
                activeFinalUtteranceId = utteranceId
                onTtsCompletedCallback = onCompleted

                val streamType = if (!isCallAudio || _isSpeakerphoneOn.value) {
                    AudioManager.STREAM_MUSIC
                } else {
                    AudioManager.STREAM_VOICE_CALL
                }
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, streamType)
                }
                _isSpeaking.value = true
                startSpeakingWavePulse()
                armTtsWatchdog(utteranceId, 4_000L + text.length * 105L)
                val status = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (status == TextToSpeech.ERROR) {
                    finishSpeakingState()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "TTS speak fallback triggered", t)
                finishSpeakingState()
            }
        }
    }

    fun speakOnboardingSample(
        text: String,
        languageCode: String = "en-IN",
        targetPitch: Float,
        targetRate: Float,
        onCompleted: (() -> Unit)? = null
    ) {
        if (text.isBlank()) {
            onCompleted?.invoke()
            return
        }
        val seq = ttsCommandSeq.incrementAndGet()
        scope.launch(ttsDispatcher) {
            if (ttsCommandSeq.get() != seq) return@launch
            speakOnboardingSampleInternal(
                text = text,
                languageCode = languageCode,
                targetPitch = targetPitch,
                targetRate = targetRate,
                onCompleted = onCompleted
            )
        }
    }

    private fun speakOnboardingSampleInternal(
        text: String,
        languageCode: String,
        targetPitch: Float,
        targetRate: Float,
        onCompleted: (() -> Unit)?
    ) {
        synchronized(ttsLock) {
            val engine = tts
            if (engine == null || !ttsReady) {
                pendingSpeakAction = {
                    speakOnboardingSampleInternal(
                        text = text,
                        languageCode = languageCode,
                        targetPitch = targetPitch,
                        targetRate = targetRate,
                        onCompleted = onCompleted
                    )
                }
                if (tts == null) {
                    initTts()
                }
                return
            }

            if (_isRecording.value) {
                stopCaptureAndBuildWav()
            }

            try {
                stopActiveUtteranceBeforeStart(engine)
                audioManager?.let { requestPreviewAudioFocus(it) }
                applyTtsAudioAttributes(isCallAudio = false)

                val resolvedLocale = resolveSupportedLocale(engine, languageCode)
                engine.language = resolvedLocale
                applyNeuralVoiceProfile(engine, resolvedLocale, currentVoiceProfile, preferOfflineVoices)
                engine.setPitch(targetPitch.coerceIn(0.68f, 1.32f))
                engine.setSpeechRate(targetRate.coerceIn(0.84f, 1.15f))

                val utteranceId = UUID.randomUUID().toString()
                activeSessionUtteranceIds = setOf(utteranceId)
                activeFinalUtteranceId = utteranceId
                onTtsCompletedCallback = onCompleted

                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                }
                _isSpeaking.value = true
                startSpeakingWavePulse()
                armTtsWatchdog(utteranceId, 4_000L + text.length * 105L)
                val status = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (status == TextToSpeech.ERROR) {
                    finishSpeakingState()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "TTS sample preview fallback triggered", t)
                finishSpeakingState()
            }
        }
    }

    fun speakBilingualGreeting(
        tamilPrefix: String,
        brandSegment: String,
        tamilSuffix: String,
        englishFallback: String,
        onCompleted: (() -> Unit)? = null
    ) {
        val seq = ttsCommandSeq.incrementAndGet()
        scope.launch(ttsDispatcher) {
            if (ttsCommandSeq.get() != seq) return@launch
            speakBilingualGreetingInternal(
                tamilPrefix = tamilPrefix,
                brandSegment = brandSegment,
                tamilSuffix = tamilSuffix,
                englishFallback = englishFallback,
                onCompleted = onCompleted
            )
        }
    }

    private fun speakBilingualGreetingInternal(
        tamilPrefix: String,
        brandSegment: String,
        tamilSuffix: String,
        englishFallback: String,
        onCompleted: (() -> Unit)?
    ) {
        synchronized(ttsLock) {
            val engine = tts
            if (engine == null || !ttsReady) {
                pendingSpeakAction = {
                    speakBilingualGreetingInternal(tamilPrefix, brandSegment, tamilSuffix, englishFallback, onCompleted)
                }
                if (tts == null) {
                    initTts()
                }
                return
            }

            if (_isRecording.value) {
                stopCaptureAndBuildWav()
            }

            try {
                stopActiveUtteranceBeforeStart(engine)
                audioManager?.let { requestPreviewAudioFocus(it) }
                applyTtsAudioAttributes(isCallAudio = false)

                val taIn = Locale.forLanguageTag("ta-IN")
                val taBase = Locale.forLanguageTag("ta")
                val hasTamil = engine.isLanguageAvailable(taIn) >= TextToSpeech.LANG_AVAILABLE ||
                    engine.isLanguageAvailable(taBase) >= TextToSpeech.LANG_AVAILABLE

                if (!hasTamil) {
                    speakInternal(
                        text = englishFallback,
                        languageCode = "en-IN",
                        isCallAudio = false,
                        onCompleted = onCompleted
                    )
                    return
                }

                val tamilLocale = if (engine.isLanguageAvailable(taIn) >= TextToSpeech.LANG_AVAILABLE) taIn else taBase
                val englishLocale = resolveSupportedLocale(engine, "en-IN")

                val id1 = UUID.randomUUID().toString()
                val id2 = UUID.randomUUID().toString()
                val id3 = UUID.randomUUID().toString()
                activeSessionUtteranceIds = setOf(id1, id2, id3)
                activeFinalUtteranceId = id3
                onTtsCompletedCallback = onCompleted

                _isSpeaking.value = true
                startSpeakingWavePulse()

                // Segment 1: Tamil greeting prefix (strictly calibrated to selected Male/Female persona)
                engine.language = tamilLocale
                applyNeuralVoiceProfile(engine, tamilLocale, currentVoiceProfile, preferOfflineVoices)
                val status1 = engine.speak(
                    tamilPrefix,
                    TextToSpeech.QUEUE_FLUSH,
                    Bundle().apply {
                        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id1)
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                    },
                    id1
                )

                // Segment 2: "Omni Voice Assistant" in English strictly matching same Male/Female profile
                engine.language = englishLocale
                applyNeuralVoiceProfile(engine, englishLocale, currentVoiceProfile, preferOfflineVoices)
                engine.speak(
                    brandSegment,
                    TextToSpeech.QUEUE_ADD,
                    Bundle().apply {
                        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id2)
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                    },
                    id2
                )

                // Segment 3: Tamil closing phrase (marked as activeFinalUtteranceId)
                engine.language = tamilLocale
                applyNeuralVoiceProfile(engine, tamilLocale, currentVoiceProfile, preferOfflineVoices)
                val status3 = engine.speak(
                    tamilSuffix,
                    TextToSpeech.QUEUE_ADD,
                    Bundle().apply {
                        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id3)
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                    },
                    id3
                )

                if (status1 == TextToSpeech.ERROR || status3 == TextToSpeech.ERROR) {
                    finishSpeakingState()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Bilingual TTS preview fallback triggered", t)
                speakInternal(
                    text = englishFallback,
                    languageCode = "en-IN",
                    isCallAudio = false,
                    onCompleted = onCompleted
                )
            }
        }
    }

    private fun resolveSupportedLocale(engine: TextToSpeech, languageCode: String): Locale {
        cachedLocaleMap[languageCode]?.let { return it }
        val locale = Locale.forLanguageTag(languageCode)
        val resolved = when {
            engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE -> locale
            engine.isLanguageAvailable(Locale.forLanguageTag(locale.language)) >= TextToSpeech.LANG_AVAILABLE ->
                Locale.forLanguageTag(locale.language)
            engine.isLanguageAvailable(Locale.forLanguageTag("en-IN")) >= TextToSpeech.LANG_AVAILABLE ->
                Locale.forLanguageTag("en-IN")
            else -> Locale.US
        }
        cachedLocaleMap[languageCode] = resolved
        return resolved
    }

    private fun applyNeuralVoiceProfile(
        engine: TextToSpeech,
        locale: Locale,
        profile: VoiceProfile,
        offlinePreferred: Boolean
    ) {
        val targetGender = if (profile == VoiceProfile.MALE) AvatarGender.MALE else AvatarGender.FEMALE
        val alignedPersona = if (currentTamilPersona.gender == targetGender) {
            currentTamilPersona
        } else {
            TamilVoicePersona.defaultFor(targetGender)
        }
        try {
            val allVoices = cachedVoices.ifEmpty {
                runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList()).also {
                    if (it.isNotEmpty()) cachedVoices = it
                }
            }
            val allLangVoices = allVoices.filter { v ->
                v.locale.language.equals(locale.language, ignoreCase = true)
            }
            val candidatePool = allLangVoices.filter { v ->
                !offlinePreferred || !v.isNetworkConnectionRequired
            }.ifEmpty { allLangVoices }

            val verifiedMatches = candidatePool.filter { voice ->
                if (profile == VoiceProfile.MALE) isVerifiedMaleVoice(voice) else isVerifiedFemaleVoice(voice)
            }

            // Pick a distinct, deterministic verified voice for this persona if multiple exist
            val matchedVoice: Voice? = if (verifiedMatches.isNotEmpty()) {
                val sorted = verifiedMatches.sortedWith(
                    compareByDescending<Voice> { it.locale.country.equals(locale.country, ignoreCase = true) }
                        .thenByDescending { !it.isNetworkConnectionRequired && offlinePreferred }
                        .thenByDescending { it.quality }
                        .thenBy { it.name }
                )
                val sameGenderList = TamilVoicePersona.forGender(targetGender)
                val personaIdx = sameGenderList.indexOf(alignedPersona).coerceAtLeast(0)
                sorted[personaIdx % sorted.size]
            } else {
                // Exclude obvious opposite-gender voices from fallback pool
                val nonOpposite = candidatePool.filter { voice ->
                    if (profile == VoiceProfile.MALE) !isVerifiedFemaleVoice(voice) else !isVerifiedMaleVoice(voice)
                }.ifEmpty { candidatePool }
                nonOpposite.maxWithOrNull(
                    compareBy<Voice> { it.locale.country.equals(locale.country, ignoreCase = true) }
                        .thenBy { !it.isNetworkConnectionRequired && offlinePreferred }
                        .thenBy { it.quality }
                        .thenBy { -it.latency }
                )
            }

            if (matchedVoice != null) {
                engine.voice = matchedVoice
            }

            val (finalPitch, finalRate) = resolveVoiceTuning(
                profile = profile,
                persona = alignedPersona,
                tone = currentVoiceTone,
                userPitchScale = currentVoicePitchScale,
                hasVerifiedGenderVoice = verifiedMatches.isNotEmpty()
            )
            engine.setPitch(finalPitch)
            engine.setSpeechRate(finalRate)
        } catch (e: Exception) {
            Log.w(TAG, "Voice profile fallback applied", e)
            val (finalPitch, finalRate) = resolveVoiceTuning(
                profile = profile,
                persona = alignedPersona,
                tone = currentVoiceTone,
                userPitchScale = currentVoicePitchScale,
                hasVerifiedGenderVoice = false
            )
            engine.setPitch(finalPitch)
            engine.setSpeechRate(finalRate)
        }
    }

    /**
     * Plays synthesized Gemini cloud TTS audio bytes (PCM/WAV or encoded MP3/OGG/AAC).
     * Returns true when playback completes or starts cleanly, false if caller should trigger local TTS.
     */
    suspend fun playCloudAudioBytes(
        audioBytes: ByteArray,
        mimeType: String,
        isCallAudio: Boolean = (savedPreviousMode != null),
        onCompleted: (() -> Unit)? = null
    ): Boolean {
        if (audioBytes.isEmpty()) return false
        val seq = ttsCommandSeq.incrementAndGet()
        stopSpeakingInternalOnly()
        if (_isRecording.value) {
            stopCaptureAndBuildWav()
        }

        return withContext(Dispatchers.IO) {
            try {
                audioManager?.let { am ->
                    if (isCallAudio) requestCallAudioFocus(am) else requestPreviewAudioFocus(am)
                }
                _isSpeaking.value = true
                startSpeakingWavePulse()

                val lowerMime = mimeType.lowercase()
                val played = when {
                    lowerMime.contains("pcm") || lowerMime.contains("l16") -> {
                        val sampleRate = extractSampleRate(lowerMime) ?: 24_000
                        playRawPcmViaAudioTrack(audioBytes, sampleRate, isCallAudio, seq)
                    }
                    lowerMime.contains("wav") && audioBytes.size > 44 -> {
                        val headerRate = parseWavSampleRate(audioBytes) ?: 24_000
                        playRawPcmViaAudioTrack(
                            audioBytes.copyOfRange(44, audioBytes.size),
                            headerRate,
                            isCallAudio,
                            seq
                        )
                    }
                    else -> playEncodedAudioViaMediaPlayer(audioBytes, lowerMime, isCallAudio, seq)
                }

                withContext(Dispatchers.Main.immediate) {
                    if (ttsCommandSeq.get() == seq) {
                        _isSpeaking.value = false
                        stopSpeakingWavePulse()
                        audioManager?.let { abandonPreviewAudioFocus(it) }
                        if (played) {
                            onCompleted?.invoke()
                        }
                    }
                }
                played
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Cloud audio playback failed; falling back to local TTS", t)
                withContext(Dispatchers.Main.immediate) {
                    if (ttsCommandSeq.get() == seq) {
                        _isSpeaking.value = false
                        stopSpeakingWavePulse()
                    }
                }
                false
            }
        }
    }

    private fun extractSampleRate(mimeType: String): Int? {
        val match = Regex("rate=(\\d+)").find(mimeType) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()?.takeIf { it in 8000..48000 }
    }

    private fun parseWavSampleRate(wav: ByteArray): Int? {
        if (wav.size < 28) return null
        return ByteBuffer.wrap(wav, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
            .takeIf { it in 8000..48000 }
    }

    private fun playRawPcmViaAudioTrack(
        pcmData: ByteArray,
        sampleRateHz: Int,
        isCallAudio: Boolean,
        commandSeq: Long
    ): Boolean {
        if (pcmData.isEmpty() || ttsCommandSeq.get() != commandSeq) return false
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val usage = if (isCallAudio) {
            AudioAttributes.USAGE_VOICE_COMMUNICATION
        } else {
            AudioAttributes.USAGE_MEDIA
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRateHz)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuffer)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            return false
        }
        activeAudioTrack = track
        return try {
            track.play()
            var offset = 0
            while (offset < pcmData.size && ttsCommandSeq.get() == commandSeq) {
                val len = minOf(minBuffer, pcmData.size - offset)
                val written = track.write(pcmData, offset, len)
                if (written <= 0) break
                offset += written
            }
            if (ttsCommandSeq.get() == commandSeq) {
                runCatching { track.stop() }
                true
            } else {
                false
            }
        } finally {
            if (activeAudioTrack === track) activeAudioTrack = null
            runCatching { track.release() }
        }
    }

    private fun playEncodedAudioViaMediaPlayer(
        audioBytes: ByteArray,
        mimeType: String,
        isCallAudio: Boolean,
        commandSeq: Long
    ): Boolean {
        val ext = when {
            mimeType.contains("ogg") -> ".ogg"
            mimeType.contains("aac") -> ".aac"
            else -> ".mp3"
        }
        val tempFile = File.createTempFile("omni_tts_", ext, appContext.cacheDir)
        return try {
            tempFile.writeBytes(audioBytes)
            if (ttsCommandSeq.get() != commandSeq) return false
            val player = MediaPlayer()
            activeMediaPlayer = player
            val doneSignal = AtomicBoolean(false)
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(
                        if (isCallAudio) AudioAttributes.USAGE_VOICE_COMMUNICATION
                        else AudioAttributes.USAGE_MEDIA
                    )
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(tempFile.absolutePath)
            player.setOnCompletionListener { doneSignal.set(true) }
            player.setOnErrorListener { _, _, _ ->
                doneSignal.set(true)
                true
            }
            player.prepare()
            player.start()
            while (!doneSignal.get() && player.isPlaying && ttsCommandSeq.get() == commandSeq) {
                Thread.sleep(45L)
            }
            ttsCommandSeq.get() == commandSeq
        } finally {
            activeMediaPlayer?.let { p ->
                runCatching {
                    if (p.isPlaying) p.stop()
                    p.release()
                }
            }
            activeMediaPlayer = null
            runCatching { tempFile.delete() }
        }
    }

    private fun stopSpeakingInternalOnly() {
        cloudPlaybackJob?.cancel()
        cloudPlaybackJob = null
        activeAudioTrack?.let { t ->
            runCatching {
                t.pause()
                t.flush()
                t.stop()
            }
        }
        activeAudioTrack = null
        activeMediaPlayer?.let { p ->
            runCatching {
                if (p.isPlaying) p.stop()
                p.release()
            }
        }
        activeMediaPlayer = null
    }

    fun stopSpeaking() {
        ttsCommandSeq.incrementAndGet()
        ttsWatchdogJob?.cancel()
        ttsWatchdogJob = null
        stopSpeakingInternalOnly()
        pendingSpeakAction = null
        activeSessionUtteranceIds = emptySet()
        activeFinalUtteranceId = null
        onTtsCompletedCallback = null
        _isSpeaking.value = false
        stopSpeakingWavePulse()
        scope.launch(ttsDispatcher) {
            synchronized(ttsLock) {
                try {
                    tts?.stop()
                } catch (_: Exception) {
                }
                audioManager?.let { abandonPreviewAudioFocus(it) }
            }
        }
    }

    companion object {
        private val MALE_VOICE_TOKENS = listOf(
            "#male", "-male", "_male", "x-tam", "x-enm", "-m-", "_m_", "iom", "wavenet-b", "neural2-b"
        )
        private val FEMALE_VOICE_TOKENS = listOf(
            "#female", "-female", "_female", "female", "x-taf", "x-enf", "-f-", "_f_", "sfg", "wavenet-a", "neural2-a"
        )

        internal fun isVerifiedMaleVoice(voice: Voice): Boolean {
            val n = voice.name.lowercase()
            val features = voice.features?.joinToString(" ")?.lowercase().orEmpty()
            if (n.contains("female") || features.contains("female")) return false
            if (n.endsWith("-m") || n.endsWith("_m")) return true
            return MALE_VOICE_TOKENS.any { n.contains(it) || features.contains(it) }
        }

        internal fun isVerifiedFemaleVoice(voice: Voice): Boolean {
            val n = voice.name.lowercase()
            val features = voice.features?.joinToString(" ")?.lowercase().orEmpty()
            if (n.endsWith("-f") || n.endsWith("_f")) return true
            return FEMALE_VOICE_TOKENS.any { n.contains(it) || features.contains(it) }
        }

        /**
         * Guarantees strict Male vs. Female vocal separation for both Tamil and English utterances:
         * - Male: deep pitch in ~0.78f..0.85f (even lower when engine lacks a dedicated male voice) & ~0.95f rate
         * - Female: natural female pitch in ~1.05f..1.15f & distinct persona rate
         */
        internal fun resolveVoiceTuning(
            profile: VoiceProfile,
            persona: TamilVoicePersona,
            tone: VoiceTone,
            userPitchScale: Float,
            hasVerifiedGenderVoice: Boolean
        ): Pair<Float, Float> {
            val sliderDelta = (userPitchScale.coerceIn(0.75f, 1.25f) - 1.0f) * 0.24f
            val toneDelta = tone.pitchOffset * 0.5f

            val pitch = if (profile == VoiceProfile.MALE) {
                val base = persona.basePitch.coerceIn(0.78f, 0.85f)
                val target = if (hasVerifiedGenderVoice) base else (base - 0.01f).coerceAtLeast(0.78f)
                (target + sliderDelta + toneDelta).coerceIn(0.75f, 0.85f)
            } else {
                val base = persona.basePitch.coerceIn(1.05f, 1.15f)
                (base + sliderDelta + toneDelta).coerceIn(1.03f, 1.18f)
            }

            val rate = if (profile == VoiceProfile.MALE) {
                (persona.baseRate * (if (tone == VoiceTone.CLEAR_CRISP) 1.01f else 0.99f))
                    .coerceIn(0.91f, 0.98f)
            } else {
                (persona.baseRate * tone.rateScale).coerceIn(0.88f, 1.06f)
            }

            return pitch to rate
        }
    }

    fun reconnectAudioPipeline() {
        stopNativeSpeechListening()
        stopCaptureAndBuildWav()
        stopSpeaking()
        prepareCallAudioSession(_isSpeakerphoneOn.value)
        if (tts == null || !ttsReady) {
            scope.launch(ttsDispatcher) {
                initTts()
            }
        }
    }

    fun release() {
        endCallAudioSession()
        scope.launch(ttsDispatcher) {
            synchronized(ttsLock) {
                try {
                    tts?.shutdown()
                } catch (_: Exception) {
                }
                tts = null
                ttsReady = false
                cachedVoices = emptyList()
                cachedLocaleMap.clear()
            }
            runCatching { ttsDispatcher.close() }
        }
    }

    private fun startSpeakingWavePulse() {
        speechWaveJob?.cancel()
        speechWaveJob = scope.launch(Dispatchers.Default) {
            var phase = 0f
            while (isActive && _isSpeaking.value) {
                phase += if (batterySaverEnabled) 0.55f else 0.42f
                val pulse = (0.48f + 0.35f * sin(phase)).coerceIn(0.15f, 0.95f)
                _amplitude.value = pulse
                _spectrumBars.value = List(16) { index ->
                    val wave = sin(phase + index * 0.45f)
                    (0.35f + 0.5f * abs(wave)).coerceIn(0.15f, 1f)
                }
                delay(if (batterySaverEnabled) 130L else 64L)
            }
        }
    }

    private fun stopSpeakingWavePulse() {
        speechWaveJob?.cancel()
        speechWaveJob = null
        if (!_isRecording.value) {
            _amplitude.value = 0f
            _spectrumBars.value = List(16) { 0.12f }
        }
    }

    private fun updateSpectrumFromSamples(samples: ShortArray, count: Int, overall: Float) {
        val bins = 16
        val step = (count / bins).coerceAtLeast(1)
        val bars = List(bins) { b ->
            val idx = (b * step).coerceAtMost(count - 1)
            val s = abs(samples[idx].toInt()) / 32768f
            ((s * 4.2f) * 0.65f + overall * 0.35f).coerceIn(0.1f, 1f)
        }
        _spectrumBars.value = bars
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return header + pcmData
    }
}
