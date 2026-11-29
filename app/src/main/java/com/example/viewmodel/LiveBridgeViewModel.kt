package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SystemCallObserver
import com.example.core.TranslationHapticCue
import com.example.core.TranslationHapticFeedback
import com.example.data.AudioBridgeEngine
import com.example.data.AvatarGender
import com.example.data.ConnectivityObserver
import com.example.data.GeminiVoiceCatalog
import com.example.data.LocalBridgeStore
import com.example.data.LocalScriptedFallbackTranslator
import com.example.data.OmniVoiceAiRepository
import com.example.data.TamilVoicePersona
import com.example.data.VoiceProfile
import com.example.data.VoiceTone
import com.example.service.*
import com.example.model.BridgeConnectionState
import com.example.model.CallDisplayMode
import com.example.model.CallPresetMode
import com.example.model.CallScreeningMode
import com.example.model.CallSessionRecord
import com.example.model.ContinuityItemType
import com.example.model.DialerCallDirection
import com.example.model.DialerCallRecord
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.model.LocalContinuityItem
import com.example.model.PlatformAppearanceStyle
import com.example.model.PostCallSummary
import com.example.model.SavedContact
import com.example.model.SpeakerRole
import com.example.model.SubtitleTurn
import com.example.model.SyncStatus
import com.example.ui.components.prewarmAvatarDrawables
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

data class LiveBridgeUiState(
    val sourceLanguage: LanguageOption = LanguageCatalog.autoDetect,
    val detectedSourceLanguage: LanguageOption? = null,
    val targetLanguage: LanguageOption = LanguageCatalog.findByCode("en-IN"),
    val presetMode: CallPresetMode = CallPresetMode.DELIVERY_BRIDGE,
    val activeSpeaker: SpeakerRole = SpeakerRole.LOCAL_SPEAKER,
    val connectionState: BridgeConnectionState = BridgeConnectionState.STANDBY,
    val callDisplayMode: CallDisplayMode = CallDisplayMode.FULL_SCREEN,
    val contactLabel: String? = null,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val autoSpeak: Boolean = true,
    val offlineModeEnabled: Boolean = false,
    val batterySaverEnabled: Boolean = false,
    val voiceProfile: VoiceProfile = VoiceProfile.FEMALE,
    val isSettingsLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val phoneNumber: String = "",
    val userName: String = "",
    val avatarGender: AvatarGender = AvatarGender.FEMALE,
    val voiceTone: VoiceTone = VoiceTone.NATURAL_CALM,
    val tamilVoicePersona: TamilVoicePersona = TamilVoicePersona.DIYA,
    val customPersonaName: String = "",
    val voicePitchScale: Float = 1.0f,
    val preferredLanguageCodes: List<String> = listOf("hi-IN", "en-IN", "ta-IN"),
    val aiAssistantEnabled: Boolean = true,
    val callScreeningMode: CallScreeningMode = CallScreeningMode.SMART_SCREEN_VIP_BYPASS,
    val urgentRepeatBypassEnabled: Boolean = true,
    val vipContactNames: Set<String> = emptySet(),
    val previewingPersona: VoiceProfile? = null,
    val previewingTamilVoiceId: String? = null,
    val previewLanguageCode: String? = null,
    val isCallActive: Boolean = false,
    val tookOverLiveCall: Boolean = false,
    val isTranslating: Boolean = false,
    val isSystemCallOngoing: Boolean = false,
    val callDurationSeconds: Long = 0L,
    val lastLatencyMs: Long? = null,
    val reconnectCount: Int = 0,
    val subtitles: List<SubtitleTurn> = emptyList(),
    val lastCallSummary: PostCallSummary? = null,
    val dialedNumber: String = "",
    val quickChatTurns: List<SubtitleTurn> = emptyList(),
    val isTranslatingQuickChat: Boolean = false,
    val quickChatError: String? = null,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val livePartialTranscript: String = "",
    val voicePreviewLanguageCode: String = "en-IN",
    val platformAppearanceStyle: PlatformAppearanceStyle = PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL,
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0
)

class LiveBridgeViewModel(
    appContext: Context,
    private val aiRepository: OmniVoiceAiRepository = OmniVoiceAiRepository(),
    private val translationHaptics: TranslationHapticFeedback = TranslationHapticFeedback(appContext.applicationContext)
) : ViewModel() {

    private val appCtx = appContext.applicationContext
    private val localStore = LocalBridgeStore(appCtx)
    private val connectivityObserver = ConnectivityObserver(appCtx)
    private val speechToTextService = SpeechToTextService(appCtx, viewModelScope)
    private val audioEngine = speechToTextService.audioEngine
    private val systemCallObserver = SystemCallObserver(appCtx)
    private val translationService = TranslationService(appCtx, aiRepository, localStore)
    private val geminiAssistantService = GeminiAssistantService(aiRepository)
    private val callBridgeService = CallBridgeService(appCtx, localStore)

    private val _uiState = MutableStateFlow(LiveBridgeUiState(isOnline = connectivityObserver.isOnline.value))
    val uiState: StateFlow<LiveBridgeUiState> = _uiState.asStateFlow()

    val localCallHistory: StateFlow<List<CallSessionRecord>> = localStore.localCallHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val savedContacts: StateFlow<List<SavedContact>> = localStore.savedContactsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val dialerCallHistory: StateFlow<List<DialerCallRecord>> = localStore.dialerCallHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val continuityItems: StateFlow<List<LocalContinuityItem>> = localStore.continuityItemsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val audioAmplitude: StateFlow<Float> = speechToTextService.amplitude
    val spectrumBars: StateFlow<List<Float>> = speechToTextService.spectrumBars
    val isRecording: StateFlow<Boolean> = speechToTextService.isRecording
    val isSpeaking: StateFlow<Boolean> = speechToTextService.isSpeaking
    val translationHapticEvents: kotlinx.coroutines.flow.SharedFlow<TranslationHapticCue> = translationHaptics.events

    private data class PendingUtterance(
        val speaker: SpeakerRole,
        val text: String,
        val sourceLang: LanguageOption,
        val targetLang: LanguageOption
    )

    private var timerJob: Job? = null
    private var activeTranslationJob: Job? = null
    private val translationMutex = Mutex()
    private val settingsWriteMutex = Mutex()
    private val pendingSettingsWrites = AtomicInteger(0)
    private var continuousListeningEnabled = false
    @Volatile
    private var pendingInFlightUtterance: PendingUtterance? = null
    @Volatile
    private var lastTranslationStartHapticMs: Long = 0L
    @Volatile
    private var cloudSummarySyncHandler: (suspend (LocalContinuityItem) -> Boolean)? = null

    private fun triggerTranslationStartedHaptic() {
        lastTranslationStartHapticMs = System.currentTimeMillis()
        translationHaptics.onTranslationStarted()
    }

    private fun triggerTranslationFinishedHaptic() {
        val elapsed = System.currentTimeMillis() - lastTranslationStartHapticMs
        if (elapsed in 0L until 65L) {
            viewModelScope.launch {
                delay(65L - elapsed)
                translationHaptics.onTranslationFinished()
            }
        } else {
            translationHaptics.onTranslationFinished()
        }
    }
    private var callHadActivity: Boolean = false
    private var lastSubmittedKey: String = ""
    private var lastSubmittedAtMs: Long = 0L
    private var lastSpokenOriginal: String = ""
    private var lastSpokenTranslated: String = ""
    private var lastSpokenAtMs: Long = 0L

    private fun normalizeTranscriptText(text: String): String {
        return text.trim()
            .lowercase()
            .replace(Regex("[।.!?,'\"“”]+"), "")
            .replace(Regex("\\s+"), " ")
    }

    private fun isNoisePlaceholderText(text: String): Boolean {
        val norm = text.trim().lowercase()
        return norm.isEmpty() ||
            norm in setOf(
                "[inaudible]", "(inaudible)", "inaudible",
                "[silence]", "(silence)", "silence",
                "[noise]", "(noise)", "[no speech]", "(no speech)",
                "...", "…"
            )
    }

    private fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("LiveBridgeVM", "Background operation failed safely", t)
            }
        }
    }

    private fun launchSettingsWrite(block: suspend () -> Unit) {
        pendingSettingsWrites.incrementAndGet()
        viewModelScope.launch {
            try {
                settingsWriteMutex.withLock {
                    block()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("LiveBridgeVM", "Settings write failed safely", t)
            } finally {
                pendingSettingsWrites.decrementAndGet()
            }
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { prewarmAvatarDrawables(appCtx) }
        }
        viewModelScope.launch {
            try {
                localStore.settingsFlow.collect { settings ->
                    if (_uiState.value.isSettingsLoaded && pendingSettingsWrites.get() > 0) {
                        return@collect
                    }
                    speechToTextService.setBatterySaverMode(settings.batterySaverEnabled)
                    speechToTextService.setVoiceProfile(settings.voiceProfile)
                    speechToTextService.setVoiceStyle(
                        settings.voiceTone,
                        settings.tamilVoicePersona,
                        settings.voicePitchScale
                    )
                    speechToTextService.setPreferOfflineVoices(settings.offlineModeEnabled)
                    _uiState.update { current ->
                        current.copy(
                            isSettingsLoaded = true,
                            offlineModeEnabled = settings.offlineModeEnabled,
                            batterySaverEnabled = settings.batterySaverEnabled,
                            voiceProfile = settings.voiceProfile,
                            onboardingCompleted = settings.onboardingCompleted,
                            phoneNumber = settings.phoneNumber,
                            userName = settings.userName,
                            avatarGender = settings.avatarGender,
                            voiceTone = settings.voiceTone,
                            tamilVoicePersona = settings.tamilVoicePersona,
                            customPersonaName = settings.customPersonaName,
                            voicePitchScale = settings.voicePitchScale,
                            preferredLanguageCodes = settings.preferredLanguageCodes,
                            aiAssistantEnabled = settings.aiAssistantEnabled,
                            callScreeningMode = settings.callScreeningMode,
                            urgentRepeatBypassEnabled = settings.urgentRepeatBypassEnabled,
                            vipContactNames = settings.vipContactNames,
                            platformAppearanceStyle = settings.platformAppearanceStyle
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("LiveBridgeVM", "Settings stream fallback applied", t)
                _uiState.update { it.copy(isSettingsLoaded = true) }
            }
        }

        viewModelScope.launch {
            speechToTextService.isSpeaking.collect { speaking ->
                _uiState.update { state ->
                    if (!state.isCallActive) state
                    else if (speaking) state.copy(connectionState = BridgeConnectionState.SPEAKING)
                    else if (state.connectionState == BridgeConnectionState.SPEAKING) {
                        state.copy(
                            connectionState = when {
                                state.isMuted -> BridgeConnectionState.MUTED
                                speechToTextService.isRecording.value -> BridgeConnectionState.LISTENING
                                else -> BridgeConnectionState.LIVE
                            }
                        )
                    } else state
                }
            }
        }

        viewModelScope.launch {
            speechToTextService.isSpeakerphoneOn.collect { speakerOn ->
                _uiState.update { it.copy(isSpeakerOn = speakerOn) }
            }
        }

        viewModelScope.launch {
            callBridgeService.isSystemCallOngoing.collect { ongoing ->
                _uiState.update { state ->
                    state.copy(
                        isSystemCallOngoing = ongoing,
                        statusBanner = if (state.isCallActive && ongoing) {
                            "Ongoing call audio synced"
                        } else {
                            state.statusBanner
                        }
                    )
                }
            }
        }

        viewModelScope.launch {
            var previousOnline = connectivityObserver.isOnline.value
            connectivityObserver.isOnline.collect { online ->
                applyConnectivityState(online, previousOnline)
                previousOnline = online
            }
        }

        viewModelScope.launch {
            localStore.continuityItemsFlow.collect { items ->
                val pendingCount = items.count { it.syncStatus == SyncStatus.PENDING_SYNC }
                _uiState.update { it.copy(pendingSyncCount = pendingCount) }
            }
        }
    }

    private fun isCurrentlyOnline(): Boolean = connectivityObserver.isOnline.value

    private fun applyConnectivityState(online: Boolean, previousOnline: Boolean) {
        val preferOffline = _uiState.value.offlineModeEnabled || !online
        speechToTextService.setPreferOfflineVoices(preferOffline)
        _uiState.update { state ->
            state.copy(
                isOnline = online,
                statusBanner = when {
                    !online && state.isCallActive -> "Local Mode • Sync Ready"
                    online && !previousOnline && state.isCallActive -> "Live Connected"
                    else -> state.statusBanner
                }
            )
        }
        if (online && !previousOnline) {
            syncPendingItemsNow()
        }
    }

    fun onNetworkConnectivityChanged(online: Boolean) {
        val previous = _uiState.value.isOnline
        connectivityObserver.setOverride(online)
        applyConnectivityState(online, previous)
    }

    fun registerCloudSyncHandler(handler: (suspend (LocalContinuityItem) -> Boolean)?) {
        cloudSummarySyncHandler = handler
        if (handler != null && isCurrentlyOnline()) {
            syncPendingItemsNow()
        }
    }

    fun saveLocalVoiceNote(
        title: String,
        body: String,
        languageCode: String = _uiState.value.voicePreviewLanguageCode
    ) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        launchSafe {
            val status = if (isCurrentlyOnline() && cloudSummarySyncHandler != null) {
                SyncStatus.SYNCED
            } else {
                SyncStatus.PENDING_SYNC
            }
            localStore.saveVoiceNote(
                title = title,
                body = cleanBody,
                languageCode = languageCode,
                syncStatus = status
            )
            _uiState.update { it.copy(statusBanner = "Voice note saved locally") }
        }
    }

    fun queueOutgoingMessageDraft(
        recipientName: String,
        recipientPhone: String,
        body: String,
        languageCode: String = _uiState.value.voicePreviewLanguageCode
    ) {
        if (body.isBlank()) return
        launchSafe {
            localStore.queueOutgoingMessageDraft(
                recipientName = recipientName,
                recipientPhone = recipientPhone,
                body = body,
                languageCode = languageCode
            )
            _uiState.update { it.copy(statusBanner = "Draft queued locally • Sync Ready") }
        }
    }

    fun replayContinuityItem(item: LocalContinuityItem) {
        audioEngine.unlockAudioOnUserGesture()
        audioEngine.speak(
            text = item.body,
            languageCode = item.languageCode.ifBlank { "en-IN" },
            isCallAudio = false
        )
        _uiState.update { it.copy(statusBanner = "Playing ${item.type.label.lowercase()}") }
    }

    fun markContinuityItemSynced(itemId: String) {
        launchSafe {
            localStore.markContinuityItemSynced(itemId)
        }
    }

    fun deleteContinuityItem(itemId: String) {
        launchSafe {
            localStore.deleteContinuityItem(itemId)
        }
    }

    fun syncPendingItemsNow() {
        if (!isCurrentlyOnline()) {
            _uiState.update { it.copy(statusBanner = "Local Mode • Sync Ready") }
            return
        }
        launchSafe {
            val handler = cloudSummarySyncHandler
            val items = continuityItems.value
            val syncable = items.filter {
                it.syncStatus == SyncStatus.PENDING_SYNC &&
                    (it.type == ContinuityItemType.CALL_SUMMARY || it.type == ContinuityItemType.VOICE_NOTE)
            }
            if (syncable.isEmpty()) return@launchSafe
            for (item in syncable) {
                val uploaded = if (handler != null) {
                    runCatching { handler(item) }.getOrDefault(false)
                } else {
                    true
                }
                if (uploaded) {
                    localStore.markContinuityItemSynced(item.id)
                }
            }
            _uiState.update { it.copy(statusBanner = "Live Connected • Synced") }
        }
    }

    fun applySavedPreferences(sourceCode: String, targetCode: String, autoSpeak: Boolean) {
        if (_uiState.value.isCallActive) return
        val src = LanguageCatalog.findByCode(sourceCode)
        val tgt = LanguageCatalog.findByCode(targetCode).let { target ->
            if (target.code == "auto") LanguageCatalog.findByCode("en-IN") else target
        }
        _uiState.update {
            it.copy(
                sourceLanguage = src,
                detectedSourceLanguage = if (src.code == "auto") null else src,
                targetLanguage = tgt,
                autoSpeak = autoSpeak
            )
        }
    }

    fun selectSourceLanguage(language: LanguageOption) {
        _uiState.update { current ->
            val nextTarget = if (language.code != "auto" &&
                language.code.equals(current.targetLanguage.code, ignoreCase = true)
            ) {
                if (current.sourceLanguage.code != "auto" &&
                    !current.sourceLanguage.code.equals(language.code, ignoreCase = true)
                ) {
                    current.sourceLanguage
                } else if (language.code.startsWith("en", ignoreCase = true)) {
                    LanguageCatalog.findByCode("hi-IN")
                } else {
                    LanguageCatalog.findByCode("en-IN")
                }
            } else {
                current.targetLanguage
            }
            current.copy(
                sourceLanguage = language,
                detectedSourceLanguage = if (language.code == "auto") null else language,
                targetLanguage = nextTarget,
                statusBanner = if (current.isCallActive) "${language.name} → ${nextTarget.name}" else current.statusBanner
            )
        }
    }

    fun selectTargetLanguage(language: LanguageOption) {
        if (language.code == "auto") return
        _uiState.update { current ->
            val nextSource = if (current.sourceLanguage.code != "auto" &&
                current.sourceLanguage.code.equals(language.code, ignoreCase = true)
            ) {
                current.targetLanguage
            } else {
                current.sourceLanguage
            }
            val nextDetected = if (nextSource.code == "auto") {
                current.detectedSourceLanguage?.takeUnless { it.code.equals(language.code, ignoreCase = true) }
            } else {
                nextSource
            }
            current.copy(
                sourceLanguage = nextSource,
                detectedSourceLanguage = nextDetected,
                targetLanguage = language,
                statusBanner = if (current.isCallActive) {
                    "${(nextDetected ?: nextSource).name} → ${language.name}"
                } else {
                    current.statusBanner
                }
            )
        }
    }

    fun swapLanguages() {
        _uiState.update { current ->
            val effectiveSource = if (current.sourceLanguage.code == "auto") {
                current.detectedSourceLanguage ?: if (current.targetLanguage.code.startsWith("hi", ignoreCase = true)) {
                    LanguageCatalog.findByCode("en-IN")
                } else {
                    LanguageCatalog.findByCode("hi-IN")
                }
            } else {
                current.sourceLanguage
            }
            val newSource = current.targetLanguage
            val newTarget = if (effectiveSource.code.equals(newSource.code, ignoreCase = true)) {
                if (newSource.code.startsWith("en", ignoreCase = true)) {
                    LanguageCatalog.findByCode("hi-IN")
                } else {
                    LanguageCatalog.findByCode("en-IN")
                }
            } else {
                effectiveSource
            }
            current.copy(
                sourceLanguage = newSource,
                detectedSourceLanguage = newSource,
                targetLanguage = newTarget,
                statusBanner = if (current.isCallActive) "${newSource.name} → ${newTarget.name}" else current.statusBanner
            )
        }
    }

    fun selectPresetMode(mode: CallPresetMode) {
        _uiState.update { it.copy(presetMode = mode) }
    }

    fun setContactLabel(name: String?) {
        _uiState.update { it.copy(contactLabel = name?.trim()?.takeIf { n -> n.isNotEmpty() }) }
    }

    fun setCallScreeningMode(mode: CallScreeningMode) {
        launchSettingsWrite {
            localStore.setCallScreeningMode(mode)
        }
        _uiState.update {
            it.copy(
                callScreeningMode = mode,
                statusBanner = mode.title
            )
        }
    }

    fun toggleUrgentRepeatBypass() {
        val next = !_uiState.value.urgentRepeatBypassEnabled
        launchSettingsWrite {
            localStore.setUrgentRepeatBypass(next)
        }
        _uiState.update {
            it.copy(
                urgentRepeatBypassEnabled = next,
                statusBanner = if (next) "Repeat-call Urgent Bypass on" else "Urgent repeat bypass off"
            )
        }
    }

    fun toggleVipContact(contactName: String) {
        val clean = contactName.trim()
        if (clean.isEmpty()) return
        launchSettingsWrite {
            localStore.toggleVipContact(clean)
        }
        _uiState.update { current ->
            val updated = current.vipContactNames.toMutableSet()
            val existing = updated.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (existing != null) updated.remove(existing) else updated.add(clean)
            current.copy(vipContactNames = updated)
        }
    }

    fun isContactVip(contactName: String?): Boolean {
        val target = contactName?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return _uiState.value.vipContactNames.any { it.equals(target, ignoreCase = true) }
    }

    fun updateDialedNumber(rawInput: String) {
        val cleaned = rawInput.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }.take(18)
        _uiState.update { it.copy(dialedNumber = cleaned) }
    }

    fun appendDialDigit(symbol: Char) {
        if (_uiState.value.dialedNumber.length >= 18) return
        _uiState.update { it.copy(dialedNumber = it.dialedNumber + symbol) }
    }

    fun backspaceDialDigit() {
        _uiState.update {
            it.copy(dialedNumber = it.dialedNumber.dropLast(1))
        }
    }

    fun clearDialedNumber() {
        _uiState.update { it.copy(dialedNumber = "") }
    }

    fun setActiveSpeaker(speaker: SpeakerRole) {
        _uiState.update { it.copy(activeSpeaker = speaker) }
    }

    fun setCallDisplayMode(mode: CallDisplayMode) {
        _uiState.update { it.copy(callDisplayMode = mode) }
    }

    fun toggleOfflineMode() {
        val next = !_uiState.value.offlineModeEnabled
        launchSettingsWrite {
            localStore.setOfflineMode(next)
        }
        audioEngine.setPreferOfflineVoices(next)
        _uiState.update {
            it.copy(
                offlineModeEnabled = next,
                statusBanner = if (next) "Offline Cache active" else "Live Cloud mode"
            )
        }
    }

    fun toggleBatterySaver() {
        val next = !_uiState.value.batterySaverEnabled
        launchSettingsWrite {
            localStore.setBatterySaver(next)
        }
        audioEngine.setBatterySaverMode(next)
        _uiState.update {
            it.copy(
                batterySaverEnabled = next,
                statusBanner = if (next) "Battery Saver on" else "Full visual mode"
            )
        }
    }

    fun setVoiceProfile(profile: VoiceProfile) {
        setVoiceProfileInternal(profile, playSample = true)
    }

    private fun setVoiceProfileInternal(profile: VoiceProfile, playSample: Boolean) {
        val currentState = _uiState.value
        val targetGender = if (profile == VoiceProfile.MALE) AvatarGender.MALE else AvatarGender.FEMALE
        val alignedPersona = if (currentState.tamilVoicePersona.gender == targetGender) {
            currentState.tamilVoicePersona
        } else {
            TamilVoicePersona.defaultFor(targetGender)
        }
        launchSettingsWrite {
            localStore.setVoiceProfile(profile)
            localStore.saveVoiceStyle(
                avatar = targetGender,
                tone = currentState.voiceTone,
                persona = alignedPersona,
                pitchScale = currentState.voicePitchScale,
                customPersonaName = currentState.customPersonaName
            )
        }
        audioEngine.setVoiceProfile(profile)
        audioEngine.setVoiceStyle(currentState.voiceTone, alignedPersona, currentState.voicePitchScale)
        _uiState.update {
            it.copy(
                voiceProfile = profile,
                avatarGender = targetGender,
                tamilVoicePersona = alignedPersona,
                statusBanner = "${alignedPersona.englishName} (${profile.genderLabel}) selected"
            )
        }
        if (playSample && currentState.aiAssistantEnabled && currentState.autoSpeak) {
            audioEngine.speakVoiceConfirmationSample(
                profile = profile,
                tone = currentState.voiceTone,
                persona = alignedPersona,
                languageCode = currentState.voicePreviewLanguageCode
            )
        }
    }

    fun selectVoiceTone(tone: VoiceTone) {
        val currentState = _uiState.value
        val alignedPersona = if (currentState.tamilVoicePersona.gender == currentState.avatarGender) {
            currentState.tamilVoicePersona
        } else {
            TamilVoicePersona.defaultFor(currentState.avatarGender)
        }
        launchSettingsWrite {
            localStore.saveVoiceStyle(
                avatar = currentState.avatarGender,
                tone = tone,
                persona = alignedPersona,
                pitchScale = currentState.voicePitchScale,
                customPersonaName = currentState.customPersonaName
            )
        }
        audioEngine.setVoiceProfile(currentState.voiceProfile)
        audioEngine.setVoiceStyle(tone, alignedPersona, currentState.voicePitchScale)
        _uiState.update {
            it.copy(
                voiceTone = tone,
                tamilVoicePersona = alignedPersona,
                statusBanner = "${tone.titleEn} voice active"
            )
        }
        if (currentState.aiAssistantEnabled && currentState.autoSpeak) {
            audioEngine.speakVoiceConfirmationSample(
                profile = currentState.voiceProfile,
                tone = tone,
                persona = alignedPersona,
                languageCode = currentState.voicePreviewLanguageCode
            )
        }
    }

    fun selectVoicePreviewLanguage(languageCode: String) {
        val cleanCode = languageCode.ifBlank { "en-IN" }
        val currentState = _uiState.value
        val langName = LanguageCatalog.findByCode(cleanCode).name
        _uiState.update {
            it.copy(
                voicePreviewLanguageCode = cleanCode,
                statusBanner = "Voice language: $langName"
            )
        }
        if (currentState.aiAssistantEnabled && currentState.autoSpeak) {
            audioEngine.speakVoiceConfirmationSample(
                profile = currentState.voiceProfile,
                tone = currentState.voiceTone,
                persona = currentState.tamilVoicePersona,
                languageCode = cleanCode
            )
        }
    }

    fun testVoiceNow(languageCode: String = _uiState.value.voicePreviewLanguageCode) {
        val cleanCode = languageCode.ifBlank { _uiState.value.voicePreviewLanguageCode }
        val currentState = _uiState.value
        audioEngine.unlockAudioOnUserGesture()
        _uiState.update {
            it.copy(
                aiAssistantEnabled = true,
                autoSpeak = true,
                isMuted = false,
                voicePreviewLanguageCode = cleanCode,
                statusBanner = "Speaking..."
            )
        }
        audioEngine.speakVoiceConfirmationSample(
            profile = currentState.voiceProfile,
            tone = currentState.voiceTone,
            persona = currentState.tamilVoicePersona,
            languageCode = cleanCode
        ) {
            _uiState.update { state ->
                if (state.statusBanner == "Speaking...") {
                    state.copy(
                        statusBanner = if (state.isCallActive) {
                            if (state.isMuted) "Voice Muted" else "Live translation active"
                        } else {
                            "Voice ready"
                        }
                    )
                } else {
                    state
                }
            }
        }
    }

    fun setPlatformAppearanceStyle(style: PlatformAppearanceStyle) {
        launchSettingsWrite {
            localStore.setPlatformAppearanceStyle(style)
        }
        _uiState.update {
            it.copy(
                platformAppearanceStyle = style,
                statusBanner = "${style.title} active"
            )
        }
    }

    fun togglePlatformAppearanceStyle() {
        val next = if (_uiState.value.platformAppearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL) {
            PlatformAppearanceStyle.ANDROID_ADAPTIVE
        } else {
            PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
        }
        setPlatformAppearanceStyle(next)
    }

    fun savePhoneIdentity(phoneNumber: String) {
        val clean = phoneNumber.trim()
        launchSettingsWrite {
            localStore.savePhoneIdentity(clean)
        }
        _uiState.update { it.copy(phoneNumber = clean) }
    }

    fun savePersonalization(name: String, avatar: AvatarGender) {
        val currentState = _uiState.value
        val alignedPersona = if (currentState.tamilVoicePersona.gender == avatar) {
            currentState.tamilVoicePersona
        } else {
            TamilVoicePersona.defaultFor(avatar)
        }
        saveStep2Personalization(name, avatar, currentState.voiceTone, alignedPersona)
    }

    fun saveStep2Personalization(
        name: String,
        avatar: AvatarGender,
        tone: VoiceTone,
        persona: TamilVoicePersona,
        pitchScale: Float = _uiState.value.voicePitchScale,
        customPersonaName: String = _uiState.value.customPersonaName
    ) {
        val cleanName = name.trim().take(40)
        val cleanCustomVoiceName = customPersonaName.trim().take(32)
        val resolvedPersona = if (persona.gender == avatar) persona else TamilVoicePersona.defaultFor(avatar)
        val clampedPitch = pitchScale.coerceIn(0.75f, 1.25f)
        val mappedProfile = if (avatar == AvatarGender.FEMALE) VoiceProfile.FEMALE else VoiceProfile.MALE
        audioEngine.setVoiceProfile(mappedProfile)
        audioEngine.setVoiceStyle(tone, resolvedPersona, clampedPitch)
        launchSettingsWrite {
            localStore.saveUserPersonalization(cleanName, avatar)
            localStore.saveVoiceStyle(avatar, tone, resolvedPersona, clampedPitch, cleanCustomVoiceName)
        }
        _uiState.update {
            it.copy(
                userName = cleanName,
                avatarGender = avatar,
                voiceProfile = mappedProfile,
                voiceTone = tone,
                tamilVoicePersona = resolvedPersona,
                customPersonaName = cleanCustomVoiceName,
                voicePitchScale = clampedPitch
            )
        }
    }

    fun savePreferredLanguages(codes: List<String>) {
        val normalized = codes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (normalized.isEmpty()) return
        launchSettingsWrite {
            localStore.savePreferredLanguages(normalized)
        }
        val first = LanguageCatalog.findByCode(normalized.first())
        val second = normalized.getOrNull(1)?.let { LanguageCatalog.findByCode(it) }
            ?: if (first.code == "en-IN") LanguageCatalog.findByCode("hi-IN") else LanguageCatalog.findByCode("en-IN")
        _uiState.update {
            it.copy(
                preferredLanguageCodes = normalized,
                sourceLanguage = first,
                detectedSourceLanguage = first,
                targetLanguage = second
            )
        }
    }

    fun completeOnboarding() {
        stopVoicePreview()
        launchSettingsWrite {
            localStore.completeOnboarding(true)
        }
        _uiState.update { it.copy(onboardingCompleted = true) }
    }

    fun reopenOnboarding() {
        stopVoicePreview()
        launchSettingsWrite {
            localStore.completeOnboarding(false)
        }
        _uiState.update { it.copy(onboardingCompleted = false) }
    }

    fun toggleAiAssistant() {
        setAiAssistantEnabled(!_uiState.value.aiAssistantEnabled)
    }

    fun setAiAssistantEnabled(enabled: Boolean) {
        launchSettingsWrite {
            localStore.setAiAssistantEnabled(enabled)
        }
        if (!enabled) {
            continuousListeningEnabled = false
            activeTranslationJob?.cancel()
            activeTranslationJob = null
            audioEngine.stopNativeSpeechListening()
            audioEngine.stopCaptureAndBuildWav()
            audioEngine.stopSpeaking()
            _uiState.update {
                it.copy(
                    aiAssistantEnabled = false,
                    isTranslating = false,
                    livePartialTranscript = "",
                    connectionState = if (it.isCallActive) BridgeConnectionState.MUTED else BridgeConnectionState.STANDBY,
                    statusBanner = "Voice Muted"
                )
            }
        } else {
            audioEngine.unlockAudioOnUserGesture()
            _uiState.update {
                it.copy(
                    aiAssistantEnabled = true,
                    autoSpeak = true,
                    isMuted = false,
                    connectionState = if (it.isCallActive) BridgeConnectionState.LIVE else BridgeConnectionState.STANDBY,
                    statusBanner = if (it.isCallActive) "Listening..." else "AI Assistant is On"
                )
            }
            if (_uiState.value.isCallActive && hasMicPermission()) {
                continuousListeningEnabled = true
                startListeningInternal()
            }
        }
    }

    private var previewGeneration: Long = 0L

    fun previewOnboardingVoice(
        tone: VoiceTone,
        persona: TamilVoicePersona,
        pitchScale: Float = _uiState.value.voicePitchScale,
        userName: String = _uiState.value.userName,
        customPersonaName: String = _uiState.value.customPersonaName
    ) {
        val currentGen = ++previewGeneration
        val catalogVoice = GeminiVoiceCatalog.firstOrNull {
            it.name.equals(customPersonaName.trim(), ignoreCase = true)
        }
        val effectivePersona = catalogVoice?.persona ?: persona
        val effectiveTone = catalogVoice?.tone ?: tone
        val effectiveGender = catalogVoice?.gender ?: effectivePersona.gender
        val profile = if (effectiveGender == AvatarGender.FEMALE) VoiceProfile.FEMALE else VoiceProfile.MALE
        val clampedPitch = (catalogVoice?.pitch ?: pitchScale).coerceIn(0.75f, 1.25f)
        val effectiveRate = catalogVoice?.rate ?: effectivePersona.baseRate
        val cleanName = userName.trim()

        _uiState.update {
            it.copy(
                previewingPersona = profile,
                previewingTamilVoiceId = effectivePersona.id,
                previewLanguageCode = "en-IN",
                voiceTone = effectiveTone,
                tamilVoicePersona = effectivePersona,
                customPersonaName = customPersonaName.trim().take(32),
                voicePitchScale = clampedPitch,
                avatarGender = effectiveGender,
                voiceProfile = profile
            )
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            audioEngine.stopSpeaking()
            audioEngine.setVoiceProfile(profile)
            audioEngine.setVoiceStyle(effectiveTone, effectivePersona, clampedPitch)
            val completionCallback: () -> Unit = {
                _uiState.update { current ->
                    if (previewGeneration == currentGen && current.previewingTamilVoiceId == effectivePersona.id) {
                        current.copy(
                            previewingPersona = null,
                            previewingTamilVoiceId = null,
                            previewLanguageCode = null
                        )
                    } else {
                        current
                    }
                }
            }
            if (catalogVoice != null) {
                val sampleLine = if (cleanName.isNotEmpty() && cleanName != "Omni User" && catalogVoice.name in setOf("Dipper", "Glow")) {
                    "Hi $cleanName, ${catalogVoice.sampleText.removePrefix("Hi, ")}"
                } else {
                    catalogVoice.sampleText
                }
                audioEngine.speakOnboardingSample(
                    text = sampleLine,
                    languageCode = "en-IN",
                    targetPitch = catalogVoice.pitch,
                    targetRate = effectiveRate,
                    onCompleted = completionCallback
                )
            } else {
                val englishFallback = if (cleanName.isNotEmpty() && cleanName != "Omni User") {
                    "Hello $cleanName, I am ready to assist you."
                } else {
                    "Hello, I am ready to assist you."
                }
                audioEngine.speakBilingualGreeting(
                    tamilPrefix = englishFallback,
                    brandSegment = "Omni Voice Assistant.",
                    tamilSuffix = "I will help handle and translate your calls.",
                    englishFallback = englishFallback,
                    onCompleted = completionCallback
                )
            }
        }
    }

    fun speakScreen1Response(responseText: String) {
        val cleanText = responseText.trim()
        if (cleanText.isEmpty()) return
        audioEngine.stopSpeaking()
        previewGeneration++
        _uiState.update {
            it.copy(
                previewingPersona = null,
                previewingTamilVoiceId = null,
                previewLanguageCode = null
            )
        }
        val currentState = _uiState.value
        val profile = if (currentState.tamilVoicePersona.gender == AvatarGender.FEMALE) {
            VoiceProfile.FEMALE
        } else {
            VoiceProfile.MALE
        }
        audioEngine.setVoiceProfile(profile)
        audioEngine.setVoiceStyle(
            tone = currentState.voiceTone,
            persona = currentState.tamilVoicePersona,
            pitchScale = currentState.voicePitchScale
        )
        audioEngine.speak(
            text = cleanText,
            languageCode = "en-IN",
            isCallAudio = false
        )
    }

    fun previewVoicePersona(profile: VoiceProfile, language: LanguageOption) {
        audioEngine.stopSpeaking()
        val currentGen = ++previewGeneration
        setVoiceProfileInternal(profile, playSample = false)
        val currentState = _uiState.value
        val activePersona = if (currentState.tamilVoicePersona.gender == AvatarGender.FEMALE && profile == VoiceProfile.FEMALE ||
            currentState.tamilVoicePersona.gender == AvatarGender.MALE && profile == VoiceProfile.MALE
        ) {
            currentState.tamilVoicePersona
        } else {
            TamilVoicePersona.defaultFor(if (profile == VoiceProfile.FEMALE) AvatarGender.FEMALE else AvatarGender.MALE)
        }
        audioEngine.setVoiceStyle(currentState.voiceTone, activePersona, currentState.voicePitchScale)

        // Outside active call session, voice previews speak in English only
        val englishSample = "Hello, I am ${activePersona.englishName}, your Omni AI Voice Assistant voice."
        _uiState.update {
            it.copy(
                previewingPersona = profile,
                previewingTamilVoiceId = activePersona.id,
                previewLanguageCode = "en-IN"
            )
        }
        audioEngine.speak(englishSample, "en-IN") {
            _uiState.update { current ->
                if (previewGeneration == currentGen && current.previewingPersona == profile) {
                    current.copy(
                        previewingPersona = null,
                        previewingTamilVoiceId = null,
                        previewLanguageCode = null
                    )
                } else {
                    current
                }
            }
        }
    }

    fun stopVoicePreview() {
        previewGeneration++
        audioEngine.stopSpeaking()
        _uiState.update {
            it.copy(
                previewingPersona = null,
                previewingTamilVoiceId = null,
                previewLanguageCode = null
            )
        }
    }

    fun toggleSpeakerphone() {
        val next = audioEngine.toggleSpeakerphone()
        _uiState.update {
            it.copy(
                isSpeakerOn = next,
                statusBanner = if (next) "Speakerphone on" else "Earpiece routing on"
            )
        }
    }

    fun toggleAutoSpeak() {
        val nextAuto = !_uiState.value.autoSpeak
        if (!nextAuto) {
            audioEngine.stopSpeaking()
            _uiState.update {
                it.copy(
                    autoSpeak = false,
                    statusBanner = "Voice Muted"
                )
            }
        } else {
            audioEngine.unlockAudioOnUserGesture()
            _uiState.update {
                it.copy(
                    autoSpeak = true,
                    aiAssistantEnabled = true,
                    statusBanner = "Voice On"
                )
            }
        }
    }

    fun saveLocalCallSession(
        title: String,
        sourceCode: String,
        targetCode: String,
        durationSeconds: Long,
        turnCount: Long,
        lastPreview: String
    ) {
        launchSafe {
            localStore.saveLocalCallSession(
                title = title,
                sourceLanguageCode = sourceCode,
                targetLanguageCode = targetCode,
                durationSeconds = durationSeconds,
                turnCount = turnCount,
                lastPreview = lastPreview
            )
        }
    }

    fun deleteLocalCallSession(sessionId: String) {
        launchSafe {
            localStore.deleteLocalCallSession(sessionId)
        }
    }

    fun addSavedContact(
        name: String,
        phoneNumber: String,
        isFavourite: Boolean = false
    ) {
        launchSafe {
            localStore.addOrUpdateContact(
                name = name,
                phoneNumber = phoneNumber,
                isFavourite = isFavourite
            )
        }
    }

    fun toggleContactFavourite(contactId: String) {
        launchSafe {
            localStore.toggleContactFavourite(contactId)
        }
    }

    fun toggleContactSpam(contactId: String) {
        launchSafe {
            localStore.toggleContactSpam(contactId)
        }
    }

    fun deleteSavedContact(contactId: String) {
        launchSafe {
            localStore.deleteContact(contactId)
        }
    }

    fun toggleDialerCallSpam(recordId: String) {
        launchSafe {
            localStore.toggleCallRecordSpam(recordId)
        }
    }

    fun clearAllCallHistory() {
        launchSafe {
            localStore.clearDialerCallHistory()
        }
        _uiState.update { it.copy(statusBanner = "Call history cleared") }
    }

    fun placeDialerCall(phoneNumber: String, contactName: String? = null) {
        val cleanPhone = phoneNumber.trim()
        val cleanName = contactName?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanPhone.isEmpty() && cleanName == null) return

        val matched = savedContacts.value.firstOrNull { contact ->
            val digits = cleanPhone.filter { it.isDigit() }
            val cDigits = contact.phoneNumber.filter { it.isDigit() }
            (digits.isNotEmpty() && cDigits == digits) ||
                (cleanName != null && contact.name.equals(cleanName, ignoreCase = true))
        }
        val effectivePhone = cleanPhone.ifEmpty { matched?.phoneNumber.orEmpty() }
        val effectiveName = cleanName ?: matched?.name

        _uiState.update {
            it.copy(
                dialedNumber = effectivePhone,
                contactLabel = effectiveName
            )
        }
        launchSafe {
            localStore.logDialerCall(
                phoneNumber = effectivePhone,
                contactName = effectiveName,
                direction = DialerCallDirection.OUTGOING,
                isSpam = matched?.isSpam == true
            )
        }
        startCall()
    }

    fun startCall() {
        stopVoicePreview()
        if (!_uiState.value.aiAssistantEnabled) {
            setAiAssistantEnabled(true)
        }
        systemCallObserver.startObserving()
        audioEngine.prepareCallAudioSession(_uiState.value.isSpeakerOn)
        audioEngine.stopSpeaking()

        val useOffline = _uiState.value.offlineModeEnabled || !isCurrentlyOnline()
        continuousListeningEnabled = hasMicPermission() && (!useOffline || audioEngine.isSpeechRecognizerAvailable())

        pendingInFlightUtterance = null
        callHadActivity = false
        lastSubmittedKey = ""
        lastSubmittedAtMs = 0L
        lastSpokenOriginal = ""
        lastSpokenTranslated = ""
        lastSpokenAtMs = 0L

        _uiState.update { current ->
            val resolvedContact = current.contactLabel?.takeIf { it.isNotBlank() }
                ?: current.dialedNumber.takeIf { it.isNotBlank() }
            val isVip = resolvedContact?.let { c ->
                current.vipContactNames.any { it.equals(c, ignoreCase = true) }
            } == true
            current.copy(
                isCallActive = true,
                tookOverLiveCall = false,
                aiAssistantEnabled = true,
                contactLabel = resolvedContact,
                detectedSourceLanguage = if (current.sourceLanguage.code == "auto") null else current.sourceLanguage,
                callDisplayMode = CallDisplayMode.FULL_SCREEN,
                isMuted = false,
                isTranslating = false,
                callDurationSeconds = 0L,
                lastCallSummary = null,
                connectionState = BridgeConnectionState.LIVE,
                subtitles = emptyList(),
                errorMessage = null,
                statusBanner = when {
                    isVip -> "VIP Priority Bypass Active"
                    useOffline -> "Local Mode • Sync Ready"
                    else -> "Live translation active"
                }
            )
        }
        startCallTimer()

        if (continuousListeningEnabled) {
            startListeningInternal()
        }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        if (nextMuted) {
            continuousListeningEnabled = false
            audioEngine.stopNativeSpeechListening()
            audioEngine.stopCaptureAndBuildWav()
            audioEngine.stopSpeaking()
            _uiState.update {
                it.copy(
                    isMuted = true,
                    isTranslating = false,
                    livePartialTranscript = "",
                    connectionState = BridgeConnectionState.MUTED,
                    statusBanner = "Voice Muted"
                )
            }
        } else {
            audioEngine.unlockAudioOnUserGesture()
            _uiState.update {
                it.copy(
                    isMuted = false,
                    connectionState = BridgeConnectionState.LIVE,
                    statusBanner = "Microphone live"
                )
            }
            if (hasMicPermission() && _uiState.value.isCallActive && _uiState.value.aiAssistantEnabled) {
                continuousListeningEnabled = true
                startListeningInternal()
            }
        }
    }

    fun hasMicPermission(): Boolean = audioEngine.hasMicPermission()

    fun toggleLiveAudioCapture() {
        val state = _uiState.value
        audioEngine.unlockAudioOnUserGesture()
        if (state.isMuted || !state.aiAssistantEnabled) {
            _uiState.update {
                it.copy(
                    isMuted = false,
                    aiAssistantEnabled = true,
                    connectionState = BridgeConnectionState.LIVE,
                    statusBanner = "Listening..."
                )
            }
        }

        val recognizerAvailable = audioEngine.isSpeechRecognizerAvailable()
        if (!recognizerAvailable && (state.offlineModeEnabled || !isCurrentlyOnline())) {
            _uiState.update {
                it.copy(
                    connectionState = BridgeConnectionState.LIVE,
                    errorMessage = null,
                    statusBanner = "Local Mode • Sync Ready — tap a quick phrase or type below"
                )
            }
            return
        }

        if (audioEngine.isRecording.value) {
            continuousListeningEnabled = false
            audioEngine.stopNativeSpeechListening()
            val wavBytes = audioEngine.stopCaptureAndBuildWav()
            if (wavBytes.size > 44) {
                processCapturedAudio(wavBytes, resumeAfter = false)
            } else {
                _uiState.update {
                    it.copy(
                        livePartialTranscript = "",
                        connectionState = BridgeConnectionState.LIVE,
                        statusBanner = "Tap the orb to speak"
                    )
                }
            }
        } else {
            continuousListeningEnabled = true
            val started = startListeningInternal()
            if (!started) {
                continuousListeningEnabled = false
                _uiState.update {
                    it.copy(
                        connectionState = BridgeConnectionState.LIVE,
                        errorMessage = "Microphone permission is needed for live audio capture. You can also type a phrase below."
                    )
                }
            }
        }
    }

    private fun startListeningInternal(): Boolean {
        val current = _uiState.value
        if (!current.isCallActive || current.isMuted || !current.aiAssistantEnabled || !hasMicPermission()) {
            return false
        }
        if (audioEngine.isSpeechRecognizerAvailable()) {
            val (srcLang, _) = resolveDirectionForSpeaker(current.activeSpeaker)
            val listenLangCode = if (srcLang.code == "auto") {
                current.detectedSourceLanguage?.code ?: current.voicePreviewLanguageCode
            } else {
                srcLang.code
            }
            val startedNative = audioEngine.startNativeSpeechListening(
                languageCode = listenLangCode,
                preferOffline = current.offlineModeEnabled || !isCurrentlyOnline(),
                onPartialTranscript = { partial ->
                    _uiState.update { state ->
                        if (state.isCallActive && !state.isMuted && state.aiAssistantEnabled) {
                            state.copy(
                                livePartialTranscript = partial,
                                connectionState = BridgeConnectionState.LISTENING,
                                statusBanner = "Listening..."
                            )
                        } else {
                            state
                        }
                    }
                },
                onFinalTranscript = { finalSpoken ->
                    _uiState.update { it.copy(livePartialTranscript = "") }
                    if (_uiState.value.isCallActive && !_uiState.value.isMuted && _uiState.value.aiAssistantEnabled) {
                        processLiveSpokenText(finalSpoken, resumeListening = continuousListeningEnabled)
                    }
                },
                onRecognitionError = { errorCode, _ ->
                    _uiState.update { state ->
                        state.copy(
                            livePartialTranscript = "",
                            connectionState = when {
                                !state.isCallActive -> BridgeConnectionState.STANDBY
                                state.isMuted || !state.aiAssistantEnabled -> BridgeConnectionState.MUTED
                                else -> BridgeConnectionState.LIVE
                            },
                            statusBanner = when {
                                state.isMuted || !state.aiAssistantEnabled -> "Voice Muted"
                                !isCurrentlyOnline() -> "Local Mode • Sync Ready — type or tap quick phrase"
                                errorCode == android.speech.SpeechRecognizer.ERROR_NO_MATCH ||
                                    errorCode == android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tap the orb to speak"
                                else -> "Live translation active"
                            }
                        )
                    }
                }
            )
            if (startedNative) {
                _uiState.update {
                    it.copy(
                        livePartialTranscript = "",
                        connectionState = BridgeConnectionState.LISTENING,
                        errorMessage = null,
                        statusBanner = "Listening..."
                    )
                }
                return true
            }
        }

        val started = audioEngine.startCapture(
            onAutoStopCaptured = { autoWav ->
                viewModelScope.launch {
                    processCapturedAudio(autoWav, resumeAfter = continuousListeningEnabled)
                }
            },
            onSilenceCycleReset = {
                _uiState.update { state ->
                    if (state.isCallActive && !state.isMuted && !state.isTranslating) {
                        state.copy(statusBanner = "Listening...")
                    } else {
                        state
                    }
                }
            }
        )
        if (started) {
            _uiState.update {
                it.copy(
                    connectionState = BridgeConnectionState.LISTENING,
                    errorMessage = null,
                    statusBanner = "Listening..."
                )
            }
        }
        return started
    }

    fun triggerSmartSummary() {
        respondWithAssistantRecall("Smart Summary", resumeAfter = false)
    }

    private fun isAssistantRecallQuery(text: String): Boolean {
        val norm = text.trim().lowercase()
        return norm.contains("tell me") ||
            norm.contains("smart summary") ||
            norm.startsWith("summarize") ||
            norm == "summary" ||
            norm.contains("recap") ||
            norm.contains("what did") ||
            norm.contains("repeat last")
    }

    private fun processLiveSpokenText(rawText: String, resumeListening: Boolean) {
        val clean = rawText.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty() || isNoisePlaceholderText(clean)) return
        if (isAssistantRecallQuery(clean)) {
            respondWithAssistantRecall(clean, resumeAfter = resumeListening)
            return
        }
        sendTextUtteranceInternal(clean, speakerOverride = null, resumeListening = resumeListening)
    }

    private fun respondWithAssistantRecall(query: String, resumeAfter: Boolean) {
        val state = _uiState.value
        if (!state.isCallActive) return
        callHadActivity = true
        val subtitlesSnapshot = state.subtitles
        val contact = state.contactLabel?.takeIf { it.isNotBlank() } ?: "your caller"
        val localMemoryItems = continuityItems.value
            .filter { it.type == ContinuityItemType.VOICE_NOTE || it.type == ContinuityItemType.CALL_SUMMARY }
            .take(3)

        val localRecallReply = when {
            subtitlesSnapshot.isNotEmpty() -> {
                val recentHighlights = subtitlesSnapshot.takeLast(3).joinToString(" ") { turn ->
                    "${turn.speakerRole.label} said ${turn.translatedText}."
                }
                val noteHint = localMemoryItems.firstOrNull()?.let { item ->
                    " Saved ${item.type.label.lowercase()}: ${item.body.take(90)}."
                }.orEmpty()
                "Smart Summary for $contact (${subtitlesSnapshot.size} ${if (subtitlesSnapshot.size == 1) "turn" else "turns"}): $recentHighlights$noteHint"
            }
            localMemoryItems.isNotEmpty() -> {
                val memorySummary = localMemoryItems.joinToString(" ") { item ->
                    "${item.title}: ${item.body.take(100)}."
                }
                "Local Memory Recall: $memorySummary"
            }
            else -> {
                "No conversation turns yet with $contact. Speak into the mic or send a message below, and I will translate and summarize it live."
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTranslating = true,
                    connectionState = BridgeConnectionState.TRANSLATING,
                    errorMessage = null,
                    statusBanner = "Preparing Smart Summary…"
                )
            }
            val finalReply = if (subtitlesSnapshot.size > 1 &&
                !state.offlineModeEnabled &&
                isCurrentlyOnline()
            ) {
                kotlinx.coroutines.withTimeoutOrNull(3_500L) {
                    runCatching {
                        aiRepository.summarizeCallHeadline(
                            subtitles = subtitlesSnapshot,
                            sourceName = state.sourceLanguage.name,
                            targetName = state.targetLanguage.name,
                            fallbackHeadline = localRecallReply
                        )
                    }.getOrDefault(localRecallReply)
                }?.ifBlank { localRecallReply } ?: localRecallReply
            } else {
                localRecallReply
            }

            val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val assistantTurn = SubtitleTurn(
                id = UUID.randomUUID().toString(),
                speakerRole = SpeakerRole.REMOTE_SPEAKER,
                detectedLanguageName = "Omni Assistant",
                detectedLanguageCode = state.voicePreviewLanguageCode,
                targetLanguageName = "Smart Summary",
                targetLanguageCode = state.voicePreviewLanguageCode,
                originalText = query,
                translatedText = finalReply,
                latencyMs = 15L,
                timestampLabel = timeLabel,
                isFromOfflineCache = true
            )
            _uiState.update { current ->
                current.copy(
                    isTranslating = false,
                    subtitles = current.subtitles + assistantTurn,
                    connectionState = if (current.isMuted || !current.aiAssistantEnabled) {
                        BridgeConnectionState.MUTED
                    } else {
                        BridgeConnectionState.LIVE
                    },
                    statusBanner = if (current.autoSpeak && current.aiAssistantEnabled && !current.isMuted) {
                        "Speaking..."
                    } else {
                        "Smart Summary ready"
                    }
                )
            }
            if (_uiState.value.autoSpeak && _uiState.value.aiAssistantEnabled && !_uiState.value.isMuted) {
                audioEngine.speak(
                    text = finalReply,
                    languageCode = "en-IN",
                    isCallAudio = true
                ) {
                    viewModelScope.launch {
                        if (resumeAfter && continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                            delay(250L)
                            startListeningInternal()
                        }
                    }
                }
            } else if (resumeAfter && continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                startListeningInternal()
            }
        }
    }

    fun sendTextUtterance(rawText: String, speakerOverride: SpeakerRole? = null) {
        val text = rawText.replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty() || isNoisePlaceholderText(text)) return
        if (speakerOverride == null && isAssistantRecallQuery(text)) {
            respondWithAssistantRecall(text, resumeAfter = false)
            return
        }
        sendTextUtteranceInternal(text, speakerOverride, resumeListening = false)
    }

    private fun sendTextUtteranceInternal(
        text: String,
        speakerOverride: SpeakerRole?,
        resumeListening: Boolean
    ) {
        val speaker = speakerOverride ?: _uiState.value.activeSpeaker
        val (srcLang, tgtLang) = resolveDirectionForSpeaker(speaker)
        val normInput = normalizeTranscriptText(text)
        val submissionKey = "${speaker.name}|${tgtLang.code}|$normInput"

        // Guard against accidental duplicate transmissions from rapid double taps
        val now = System.currentTimeMillis()
        if (submissionKey == lastSubmittedKey && (now - lastSubmittedAtMs) < 2400L) {
            return
        }
        lastSubmittedKey = submissionKey
        lastSubmittedAtMs = now

        activeTranslationJob = viewModelScope.launch {
            translationMutex.withLock {
                if (!_uiState.value.isCallActive) return@withLock
                callHadActivity = true
                pendingInFlightUtterance = PendingUtterance(speaker, text, srcLang, tgtLang)
                _uiState.update {
                    it.copy(
                        activeSpeaker = speaker,
                        isTranslating = true,
                        connectionState = BridgeConnectionState.TRANSLATING,
                        errorMessage = null,
                        statusBanner = "Translating…"
                    )
                }
                triggerTranslationStartedHaptic()

                try {
                    if (_uiState.value.offlineModeEnabled) {
                        val cached = localStore.lookupOfflineTranslation(text, srcLang, tgtLang)
                        if (cached != null) {
                            pendingInFlightUtterance = null
                                    handleTranslationResult(
                                        Result.success(cached),
                                        speaker,
                                        srcLang,
                                        tgtLang,
                                        resumeListening = resumeListening
                                    )
                        } else {
                            pendingInFlightUtterance = null
                            _uiState.update { current ->
                                current.copy(
                                    isTranslating = false,
                                    connectionState = if (current.isMuted) BridgeConnectionState.MUTED else BridgeConnectionState.LIVE,
                                    errorMessage = "Offline Cache: this custom phrase isn't cached yet. Tap a quick phrase or reconnect.",
                                    statusBanner = "Offline Cache"
                                )
                            }
                        }
                        return@withLock
                    }

                    val cachedFirst = runCatching {
                        localStore.lookupOfflineTranslation(text, srcLang, tgtLang)
                    }.getOrNull()
                    if (cachedFirst != null) {
                        pendingInFlightUtterance = null
                        handleTranslationResult(
                            Result.success(cachedFirst),
                            speaker,
                            srcLang,
                            tgtLang,
                            resumeListening = resumeListening
                        )
                        return@withLock
                    }

                    if (!isCurrentlyOnline()) {
                        val scripted = LocalScriptedFallbackTranslator.translateUtterance(
                            utterance = text,
                            sourceLanguage = srcLang,
                            targetLanguage = tgtLang,
                            presetMode = _uiState.value.presetMode
                        )
                        pendingInFlightUtterance = null
                        handleTranslationResult(Result.success(scripted), speaker, srcLang, tgtLang, resumeListening = resumeListening)
                        return@withLock
                    }

                    val result = aiRepository.translateTextUtterance(
                        utterance = text,
                        sourceLanguage = srcLang,
                        targetLanguage = tgtLang,
                        presetMode = _uiState.value.presetMode,
                        allowInstantLocalFallback = true
                    )

                    pendingInFlightUtterance = null
                    if (result.isSuccess) {
                        result.getOrNull()?.let { tr ->
                            if (!tr.isFromOfflineCache) {
                                runCatching { localStore.cacheTranslation(text, tgtLang.code, tr) }
                            }
                        }
                        handleTranslationResult(result, speaker, srcLang, tgtLang, resumeListening = resumeListening)
                    } else {
                        val scripted = LocalScriptedFallbackTranslator.translateUtterance(
                            utterance = text,
                            sourceLanguage = srcLang,
                            targetLanguage = tgtLang,
                            presetMode = _uiState.value.presetMode
                        )
                        handleTranslationResult(Result.success(scripted), speaker, srcLang, tgtLang, resumeListening = resumeListening)
                    }
                } catch (ce: CancellationException) {
                    resetTranslatingStateAfterCancel()
                    throw ce
                } catch (t: Throwable) {
                    pendingInFlightUtterance = null
                    Log.w("LiveBridgeVM", "Text translation recovery", t)
                    val scripted = LocalScriptedFallbackTranslator.translateUtterance(
                        utterance = text,
                        sourceLanguage = srcLang,
                        targetLanguage = tgtLang,
                        presetMode = _uiState.value.presetMode
                    )
                    handleTranslationResult(Result.success(scripted), speaker, srcLang, tgtLang, resumeListening = resumeListening)
                }
            }
        }
    }

    private fun processCapturedAudio(wavBytes: ByteArray, resumeAfter: Boolean) {
        if (!_uiState.value.isCallActive || _uiState.value.isMuted) return
        if (wavBytes.size > 44) {
            callHadActivity = true
        }
        if (_uiState.value.offlineModeEnabled || !isCurrentlyOnline()) {
            _uiState.update {
                it.copy(
                    isTranslating = false,
                    connectionState = if (it.isMuted) BridgeConnectionState.MUTED else BridgeConnectionState.LIVE,
                    statusBanner = "Local Mode • Sync Ready — use quick phrases or text"
                )
            }
            return
        }

        val speaker = _uiState.value.activeSpeaker
        val (srcLang, tgtLang) = resolveDirectionForSpeaker(speaker)

        activeTranslationJob = viewModelScope.launch {
            translationMutex.withLock {
                if (!_uiState.value.isCallActive) return@withLock
                _uiState.update {
                    it.copy(
                        isTranslating = true,
                        connectionState = BridgeConnectionState.TRANSLATING,
                        errorMessage = null,
                        statusBanner = "Translating…"
                    )
                }
                triggerTranslationStartedHaptic()
                try {
                    val result = aiRepository.translateAudioWav(
                        wavBytes = wavBytes,
                        sourceLanguage = srcLang,
                        targetLanguage = tgtLang,
                        presetMode = _uiState.value.presetMode
                    )
                    result.getOrNull()?.let { tr ->
                        if (tr.isSpeechPresent &&
                            !isNoisePlaceholderText(tr.originalTranscript) &&
                            !tr.isFromOfflineCache
                        ) {
                            runCatching { localStore.cacheTranslation(tr.originalTranscript, tgtLang.code, tr) }
                        }
                    }
                    if (result.isFailure && resumeAfter) {
                        // Do not inject fake placeholder transcripts or spin an endless retry loop on background noise/lag
                        continuousListeningEnabled = false
                        _uiState.update { current ->
                            current.copy(
                                isTranslating = false,
                                connectionState = if (current.isMuted) BridgeConnectionState.MUTED else BridgeConnectionState.LIVE,
                                statusBanner = "Live translation active"
                            )
                        }
                    } else {
                        handleTranslationResult(result, speaker, srcLang, tgtLang, resumeListening = resumeAfter)
                    }
                } catch (ce: CancellationException) {
                    resetTranslatingStateAfterCancel()
                    throw ce
                } catch (t: Throwable) {
                    Log.w("LiveBridgeVM", "Audio translation recovery", t)
                    if (resumeAfter) {
                        continuousListeningEnabled = false
                    }
                    handleTranslationResult(Result.failure(t), speaker, srcLang, tgtLang, resumeListening = false)
                }
            }
        }
    }

    private fun resetTranslatingStateAfterCancel() {
        _uiState.update { current ->
            current.copy(
                isTranslating = false,
                connectionState = when {
                    !current.isCallActive -> BridgeConnectionState.STANDBY
                    current.isMuted -> BridgeConnectionState.MUTED
                    else -> BridgeConnectionState.LIVE
                }
            )
        }
    }

    private fun handleTranslationResult(
        result: Result<com.example.model.TranslationResult>,
        speaker: SpeakerRole,
        sourceLang: LanguageOption,
        targetLang: LanguageOption,
        resumeListening: Boolean
    ) {
        if (!_uiState.value.isCallActive) return
        result.fold(
            onSuccess = { tr ->
                val cleanOriginal = tr.originalTranscript.replace(Regex("\\s+"), " ").trim()
                val cleanTranslated = tr.translatedText.replace(Regex("\\s+"), " ").trim()
                if (!tr.isSpeechPresent ||
                    isNoisePlaceholderText(cleanOriginal) ||
                    isNoisePlaceholderText(cleanTranslated)
                ) {
                    val willListen = resumeListening && continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive
                    _uiState.update { current ->
                        current.copy(
                            isTranslating = false,
                            connectionState = when {
                                current.isMuted -> BridgeConnectionState.MUTED
                                willListen -> BridgeConnectionState.LISTENING
                                else -> BridgeConnectionState.LIVE
                            },
                            statusBanner = if (willListen) "Listening…" else "Live translation active"
                        )
                    }
                    if (willListen) {
                        startListeningInternal()
                    }
                    return
                }

                val nowMs = System.currentTimeMillis()
                val normOrig = normalizeTranscriptText(cleanOriginal)
                val normTrans = normalizeTranscriptText(cleanTranslated)

                // Acoustic echo guard for mic captures of our own TTS playback
                if (resumeListening && (nowMs - lastSpokenAtMs) < 6_500L &&
                    (normOrig == lastSpokenTranslated || normOrig == lastSpokenOriginal)
                ) {
                    val willListen = continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive
                    _uiState.update { current ->
                        current.copy(
                            isTranslating = false,
                            connectionState = when {
                                current.isMuted -> BridgeConnectionState.MUTED
                                willListen -> BridgeConnectionState.LISTENING
                                else -> BridgeConnectionState.LIVE
                            },
                            statusBanner = if (willListen) "Listening…" else "Live translation active"
                        )
                    }
                    if (willListen) {
                        startListeningInternal()
                    }
                    return
                }

                // Prevent duplicate consecutive turns (double-taps or repeated audio captures)
                val lastTurn = _uiState.value.subtitles.lastOrNull()
                val isDuplicateTurn = lastTurn != null &&
                    lastTurn.speakerRole == speaker &&
                    lastTurn.targetLanguageCode.equals(targetLang.code, ignoreCase = true) &&
                    normalizeTranscriptText(lastTurn.originalText) == normOrig &&
                    normalizeTranscriptText(lastTurn.translatedText) == normTrans
                if (isDuplicateTurn) {
                    _uiState.update { current ->
                        current.copy(
                            isTranslating = false,
                            connectionState = if (current.isMuted) BridgeConnectionState.MUTED else BridgeConnectionState.LIVE
                        )
                    }
                    if (resumeListening && continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                        startListeningInternal()
                    }
                    return
                }

                val resolvedDetectedName = when {
                    tr.detectedLanguageName.isNotBlank() && !tr.detectedLanguageName.equals("Detected", ignoreCase = true) ->
                        tr.detectedLanguageName
                    sourceLang.code != "auto" -> sourceLang.name
                    else -> LanguageCatalog.findByCode(tr.detectedLanguageCode).name
                }
                val resolvedDetectedCode = when {
                    tr.detectedLanguageCode.isNotBlank() && !tr.detectedLanguageCode.equals("auto", ignoreCase = true) ->
                        tr.detectedLanguageCode
                    sourceLang.code != "auto" -> sourceLang.code
                    else -> "en-IN"
                }

                val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                val newTurn = SubtitleTurn(
                    id = UUID.randomUUID().toString(),
                    speakerRole = speaker,
                    detectedLanguageName = resolvedDetectedName,
                    detectedLanguageCode = resolvedDetectedCode,
                    targetLanguageName = targetLang.name,
                    targetLanguageCode = targetLang.code,
                    originalText = cleanOriginal,
                    translatedText = cleanTranslated,
                    latencyMs = tr.latencyMs,
                    timestampLabel = timeLabel,
                    isFromOfflineCache = tr.isFromOfflineCache
                )
                val maybeDetected = if (
                    speaker == SpeakerRole.LOCAL_SPEAKER &&
                    _uiState.value.sourceLanguage.code == "auto"
                ) {
                    LanguageCatalog.findByCode(resolvedDetectedCode)
                } else {
                    _uiState.value.detectedSourceLanguage
                }

                _uiState.update { current ->
                    current.copy(
                        isTranslating = false,
                        detectedSourceLanguage = maybeDetected,
                        lastLatencyMs = tr.latencyMs,
                        subtitles = current.subtitles + newTurn,
                        connectionState = if (current.isMuted) BridgeConnectionState.MUTED else BridgeConnectionState.LIVE,
                        statusBanner = if (tr.isFromOfflineCache) {
                            "Offline Cache • $resolvedDetectedName → ${targetLang.name}"
                        } else {
                            "Live translation active"
                        }
                    )
                }
                triggerTranslationFinishedHaptic()

                if (_uiState.value.autoSpeak) {
                    lastSpokenOriginal = normOrig
                    lastSpokenTranslated = normTrans
                    lastSpokenAtMs = System.currentTimeMillis()
                    val canUseCloudTts = !_uiState.value.offlineModeEnabled &&
                        !tr.isFromOfflineCache &&
                        isCurrentlyOnline()
                    viewModelScope.launch {
                        speechToTextService.speakCloudOrFallback(
                            text = cleanTranslated,
                            languageCode = targetLang.code,
                            voiceProfile = _uiState.value.voiceProfile,
                            allowCloudTts = canUseCloudTts,
                            aiRepository = aiRepository
                        ) {
                            lastSpokenAtMs = System.currentTimeMillis()
                            viewModelScope.launch {
                                if (resumeListening && continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                                    delay(350L)
                                    if (continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                                        startListeningInternal()
                                    }
                                }
                            }
                        }
                    }
                } else if (resumeListening && continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                    startListeningInternal()
                }
            },
            onFailure = { err ->
                if (err is CancellationException) throw err
                _uiState.update { current ->
                    current.copy(
                        isTranslating = false,
                        connectionState = if (current.isMuted) BridgeConnectionState.MUTED else BridgeConnectionState.LIVE,
                        errorMessage = err.localizedMessage ?: "Translation unavailable right now.",
                        statusBanner = "Connection interrupted"
                    )
                }
            }
        )
    }

    fun replaySubtitleSpeech(turn: SubtitleTurn) {
        audioEngine.speak(turn.translatedText, turn.targetLanguageCode) {
            viewModelScope.launch {
                if (continuousListeningEnabled && !_uiState.value.isMuted && _uiState.value.isCallActive) {
                    startListeningInternal()
                }
            }
        }
    }

    fun quickReconnect() {
        val hadActiveError = !_uiState.value.errorMessage.isNullOrBlank()
        activeTranslationJob?.cancel()
        activeTranslationJob = null
        audioEngine.reconnectAudioPipeline()
        viewModelScope.launch {
            if (hadActiveError) {
                _uiState.update {
                    it.copy(
                        connectionState = BridgeConnectionState.RECONNECTING,
                        isTranslating = false,
                        statusBanner = "Reconnecting…"
                    )
                }
                delay(450L)
            }
            val onlineNow = connectivityObserver.refreshNow()
            val useOffline = _uiState.value.offlineModeEnabled || !onlineNow
            _uiState.update {
                it.copy(
                    isOnline = onlineNow,
                    isMuted = false,
                    isTranslating = false,
                    errorMessage = null,
                    reconnectCount = it.reconnectCount + 1,
                    connectionState = BridgeConnectionState.LIVE,
                    statusBanner = if (useOffline) "Local Mode • Sync Ready" else "Live translation active"
                )
            }
            if (onlineNow) {
                syncPendingItemsNow()
            }
            if (hasMicPermission() && _uiState.value.isCallActive && (!useOffline || audioEngine.isSpeechRecognizerAvailable())) {
                continuousListeningEnabled = true
                startListeningInternal()
            }
        }
    }

    fun takeOverLiveCall() {
        if (!_uiState.value.isCallActive) return
        callHadActivity = true
        audioEngine.stopSpeaking()
        if (_uiState.value.isMuted) {
            toggleMute()
        }
        _uiState.update {
            it.copy(
                tookOverLiveCall = true,
                autoSpeak = false,
                statusBanner = "Direct voice takeover active"
            )
        }
    }

    fun endCall(): LiveBridgeUiState {
        val snapshot = _uiState.value
        val pendingUtterance = pendingInFlightUtterance
        pendingInFlightUtterance = null
        continuousListeningEnabled = false
        activeTranslationJob?.cancel()
        activeTranslationJob = null
        timerJob?.cancel()
        timerJob = null
        systemCallObserver.stopObserving()
        audioEngine.endCallAudioSession()

        val effectiveSource = if (snapshot.sourceLanguage.code == "auto") {
            snapshot.detectedSourceLanguage ?: snapshot.sourceLanguage
        } else {
            snapshot.sourceLanguage
        }

        // Collapse any accidental consecutive duplicate turns while preserving real multi-turn history
        val sessionTurns = snapshot.subtitles
            .filter { turn ->
                !isNoisePlaceholderText(turn.originalText) &&
                    !isNoisePlaceholderText(turn.translatedText)
            }
            .fold(mutableListOf<SubtitleTurn>()) { acc, turn ->
                val prev = acc.lastOrNull()
                val sameAsPrev = prev != null &&
                    prev.speakerRole == turn.speakerRole &&
                    prev.targetLanguageCode.equals(turn.targetLanguageCode, ignoreCase = true) &&
                    normalizeTranscriptText(prev.originalText) == normalizeTranscriptText(turn.originalText) &&
                    normalizeTranscriptText(prev.translatedText) == normalizeTranscriptText(turn.translatedText)
                if (!sameAsPrev) {
                    acc.add(turn)
                }
                acc
            }

        // If user ended the call while an utterance was still translating, resolve it locally so turns aren't lost
        if (pendingUtterance != null && !isNoisePlaceholderText(pendingUtterance.text)) {
            val resolvedFallback = com.example.data.LocalScriptedFallbackTranslator.translateUtterance(
                utterance = pendingUtterance.text,
                sourceLanguage = pendingUtterance.sourceLang,
                targetLanguage = pendingUtterance.targetLang,
                presetMode = snapshot.presetMode
            )
            val normOrig = normalizeTranscriptText(resolvedFallback.originalTranscript)
            val normTrans = normalizeTranscriptText(resolvedFallback.translatedText)
            val prev = sessionTurns.lastOrNull()
            val alreadyRecorded = prev != null &&
                prev.speakerRole == pendingUtterance.speaker &&
                prev.targetLanguageCode.equals(pendingUtterance.targetLang.code, ignoreCase = true) &&
                normalizeTranscriptText(prev.originalText) == normOrig &&
                normalizeTranscriptText(prev.translatedText) == normTrans
            if (!alreadyRecorded && resolvedFallback.translatedText.isNotBlank()) {
                val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                sessionTurns.add(
                    SubtitleTurn(
                        id = UUID.randomUUID().toString(),
                        speakerRole = pendingUtterance.speaker,
                        detectedLanguageName = resolvedFallback.detectedLanguageName,
                        detectedLanguageCode = resolvedFallback.detectedLanguageCode,
                        targetLanguageName = pendingUtterance.targetLang.name,
                        targetLanguageCode = pendingUtterance.targetLang.code,
                        originalText = resolvedFallback.originalTranscript,
                        translatedText = resolvedFallback.translatedText,
                        latencyMs = resolvedFallback.latencyMs,
                        timestampLabel = timeLabel,
                        isFromOfflineCache = resolvedFallback.isFromOfflineCache
                    )
                )
            }
        }

        val hadRecordedActivity = sessionTurns.isNotEmpty() ||
            snapshot.callDurationSeconds > 0L ||
            snapshot.tookOverLiveCall ||
            callHadActivity

        val summaryCard = if (hadRecordedActivity) {
            val isVip = snapshot.contactLabel?.let { c ->
                snapshot.vipContactNames.any { it.equals(c, ignoreCase = true) }
            } == true
            val effectiveTurnCount = if (sessionTurns.isNotEmpty()) {
                sessionTurns.size
            } else {
                1
            }
            val summaryHighlights = if (sessionTurns.isNotEmpty()) {
                sessionTurns
            } else {
                val activityText = if (snapshot.tookOverLiveCall) {
                    "Direct voice call answered and handed over live."
                } else {
                    "Live voice call completed (${effectiveSource.name} ↔ ${snapshot.targetLanguage.name})."
                }
                listOf(
                    SubtitleTurn(
                        id = UUID.randomUUID().toString(),
                        speakerRole = SpeakerRole.LOCAL_SPEAKER,
                        detectedLanguageName = effectiveSource.name,
                        detectedLanguageCode = effectiveSource.code,
                        targetLanguageName = snapshot.targetLanguage.name,
                        targetLanguageCode = snapshot.targetLanguage.code,
                        originalText = activityText,
                        translatedText = activityText,
                        latencyMs = 0L,
                        timestampLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                        isFromOfflineCache = true
                    )
                )
            }
            val headline = when {
                snapshot.tookOverLiveCall ->
                    "Took over live call directly (${effectiveSource.name} → ${snapshot.targetLanguage.name})"
                sessionTurns.isNotEmpty() ->
                    "Translated ${sessionTurns.size} ${if (sessionTurns.size == 1) "turn" else "turns"} (${effectiveSource.name} ↔ ${snapshot.targetLanguage.name})"
                else ->
                    "Completed ${effectiveSource.name} ↔ ${snapshot.targetLanguage.name} call"
            }
            PostCallSummary(
                id = UUID.randomUUID().toString(),
                contactLabel = snapshot.contactLabel,
                dialedNumber = snapshot.dialedNumber.takeIf { it.isNotBlank() },
                sourceLanguageCode = effectiveSource.code,
                sourceLanguageName = effectiveSource.name,
                targetLanguageCode = snapshot.targetLanguage.code,
                targetLanguageName = snapshot.targetLanguage.name,
                durationSeconds = snapshot.callDurationSeconds,
                turnCount = effectiveTurnCount,
                keyHighlights = summaryHighlights,
                summaryHeadline = headline,
                isVipCaller = isVip,
                tookOverDirectly = snapshot.tookOverLiveCall
            )
        } else {
            null
        }

        _uiState.update {
            it.copy(
                isCallActive = false,
                tookOverLiveCall = false,
                isTranslating = false,
                livePartialTranscript = "",
                callDisplayMode = CallDisplayMode.FULL_SCREEN,
                connectionState = BridgeConnectionState.STANDBY,
                lastCallSummary = summaryCard,
                statusBanner = null
            )
        }

        if (summaryCard != null) {
            val contactPrefix = summaryCard.contactLabel?.let { "$it • " }.orEmpty()
            val summaryTitle = "$contactPrefix${effectiveSource.name} ↔ ${snapshot.targetLanguage.name}"
            val summaryBody = summaryCard.keyHighlights.lastOrNull()?.translatedText
                ?: summaryCard.summaryHeadline
            launchSafe {
                val savedSummaryItem = localStore.enqueueCallSummary(
                    title = summaryTitle,
                    body = summaryBody,
                    languageCode = snapshot.targetLanguage.code,
                    durationSeconds = snapshot.callDurationSeconds,
                    turnCount = summaryCard.turnCount,
                    syncStatus = SyncStatus.PENDING_SYNC
                )
                val handler = cloudSummarySyncHandler
                if (isCurrentlyOnline() && handler != null) {
                    if (runCatching { handler(savedSummaryItem) }.getOrDefault(false)) {
                        localStore.markContinuityItemSynced(savedSummaryItem.id)
                    }
                }
            }
        }

        if (summaryCard != null &&
            sessionTurns.isNotEmpty() &&
            !snapshot.offlineModeEnabled &&
            isCurrentlyOnline()
        ) {
            launchSafe {
                val refinedHeadline = aiRepository.summarizeCallHeadline(
                    subtitles = sessionTurns,
                    sourceName = effectiveSource.name,
                    targetName = snapshot.targetLanguage.name,
                    fallbackHeadline = summaryCard.summaryHeadline
                )
                if (refinedHeadline.isNotBlank() && refinedHeadline != summaryCard.summaryHeadline) {
                    _uiState.update { current ->
                        val activeSummary = current.lastCallSummary
                        if (activeSummary != null && activeSummary.id == summaryCard.id) {
                            current.copy(lastCallSummary = activeSummary.copy(summaryHeadline = refinedHeadline))
                        } else {
                            current
                        }
                    }
                }
            }
        }
        return snapshot.copy(subtitles = sessionTurns, lastCallSummary = summaryCard)
    }

    fun dismissPostCallSummary() {
        _uiState.update { it.copy(lastCallSummary = null) }
    }

    fun callBackFromSummary(summary: PostCallSummary) {
        _uiState.update { current ->
            current.copy(
                contactLabel = summary.contactLabel ?: current.contactLabel,
                dialedNumber = summary.dialedNumber ?: current.dialedNumber,
                lastCallSummary = null
            )
        }
        startCall()
    }

    fun sendQuickChatMessage(rawText: String, speaker: SpeakerRole = SpeakerRole.LOCAL_SPEAKER) {
        val text = rawText.replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty()) return

        val (srcLang, tgtLang) = resolveDirectionForSpeaker(speaker)
        viewModelScope.launch {
            translationMutex.withLock {
                _uiState.update {
                    it.copy(
                        isTranslatingQuickChat = true,
                        quickChatError = null
                    )
                }
                triggerTranslationStartedHaptic()
                try {
                    val result = when {
                        _uiState.value.offlineModeEnabled -> {
                            val cached = localStore.lookupOfflineTranslation(text, srcLang, tgtLang)
                            if (cached != null) {
                                Result.success(cached)
                            } else {
                                Result.failure(
                                    IllegalStateException("Offline Cache: this message isn't cached yet. Tap a quick phrase or go online.")
                                )
                            }
                        }
                        !isCurrentlyOnline() -> {
                            val cached = runCatching {
                                localStore.lookupOfflineTranslation(text, srcLang, tgtLang)
                            }.getOrNull()
                            Result.success(
                                cached ?: LocalScriptedFallbackTranslator.translateUtterance(
                                    utterance = text,
                                    sourceLanguage = srcLang,
                                    targetLanguage = tgtLang,
                                    presetMode = _uiState.value.presetMode
                                )
                            )
                        }
                        else -> {
                            val remote = aiRepository.translateTextUtterance(
                                utterance = text,
                                sourceLanguage = srcLang,
                                targetLanguage = tgtLang,
                                presetMode = _uiState.value.presetMode
                            )
                            if (remote.isSuccess) {
                                remote.getOrNull()?.let { tr ->
                                    runCatching { localStore.cacheTranslation(text, tgtLang.code, tr) }
                                }
                                remote
                            } else {
                                val fallback = runCatching {
                                    localStore.lookupOfflineTranslation(text, srcLang, tgtLang)
                                }.getOrNull()
                                if (fallback != null) Result.success(fallback) else remote
                            }
                        }
                    }

                    result.fold(
                        onSuccess = { tr ->
                            val timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            val turn = SubtitleTurn(
                                id = UUID.randomUUID().toString(),
                                speakerRole = speaker,
                                detectedLanguageName = tr.detectedLanguageName,
                                detectedLanguageCode = tr.detectedLanguageCode,
                                targetLanguageName = tgtLang.name,
                                targetLanguageCode = tgtLang.code,
                                originalText = tr.originalTranscript.ifBlank { text },
                                translatedText = tr.translatedText,
                                latencyMs = tr.latencyMs,
                                timestampLabel = timeLabel,
                                isFromOfflineCache = tr.isFromOfflineCache
                            )
                            _uiState.update { current ->
                                current.copy(
                                    isTranslatingQuickChat = false,
                                    quickChatTurns = current.quickChatTurns + turn,
                                    quickChatError = null
                                )
                            }
                            triggerTranslationFinishedHaptic()
                            if (_uiState.value.autoSpeak) {
                                audioEngine.speak(tr.translatedText, tgtLang.code)
                            }
                        },
                        onFailure = { err ->
                            if (err is CancellationException) throw err
                            _uiState.update { current ->
                                current.copy(
                                    isTranslatingQuickChat = false,
                                    quickChatError = err.localizedMessage ?: "Unable to translate message right now."
                                )
                            }
                        }
                    )
                } catch (ce: CancellationException) {
                    _uiState.update { it.copy(isTranslatingQuickChat = false) }
                    throw ce
                } catch (t: Throwable) {
                    _uiState.update {
                        it.copy(
                            isTranslatingQuickChat = false,
                            quickChatError = t.localizedMessage ?: "Unable to translate message right now."
                        )
                    }
                }
            }
        }
    }

    fun clearQuickChatError() {
        _uiState.update { it.copy(quickChatError = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun resolveDirectionForSpeaker(speaker: SpeakerRole): Pair<LanguageOption, LanguageOption> {
        val state = _uiState.value
        return if (speaker == SpeakerRole.LOCAL_SPEAKER) {
            state.sourceLanguage to state.targetLanguage
        } else {
            val returnTarget = if (state.sourceLanguage.code == "auto") {
                state.detectedSourceLanguage ?: LanguageCatalog.findByCode("hi-IN")
            } else {
                state.sourceLanguage
            }
            state.targetLanguage to returnTarget
        }
    }

    private fun startCallTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isCallActive) {
                delay(1000L)
                _uiState.update { it.copy(callDurationSeconds = it.callDurationSeconds + 1L) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        activeTranslationJob?.cancel()
        connectivityObserver.release()
        systemCallObserver.stopObserving()
        audioEngine.release()
    }
}
