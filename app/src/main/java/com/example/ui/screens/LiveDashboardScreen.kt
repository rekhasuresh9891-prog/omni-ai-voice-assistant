package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ONBOARDING_PERMISSION_LIST
import com.example.core.readVoipPermissionState
import com.example.data.VoiceProfile
import com.example.data.VoiceTone
import com.example.model.BridgeConnectionState
import com.example.model.LanguageOption
import com.example.model.SpeakerRole
import com.example.model.SubtitleTurn
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.LiquidCrystalCallDock
import com.example.ui.components.LiquidCrystalCallHeader
import com.example.ui.components.LiquidCrystalComposerBar
import com.example.ui.components.LiquidCrystalLanguageMenuSheet
import com.example.ui.components.LiquidCrystalSpeakerBar
import com.example.ui.components.LiquidCrystalSubtitlesCard
import com.example.ui.components.VoiceWaveOrb
import com.example.ui.components.rememberCallSurfaceTokens
import com.example.viewmodel.LiveBridgeUiState
import kotlinx.coroutines.flow.StateFlow

private enum class ActiveLanguagePicker {
    NONE,
    MENU,
    SOURCE,
    TARGET
}

@Composable
fun LiveDashboardScreen(
    uiState: LiveBridgeUiState,
    hasMicPermission: () -> Boolean,
    onOrbTapCapture: () -> Unit,
    onSendTextUtterance: (String, SpeakerRole?) -> Unit,
    onReplaySubtitle: (SubtitleTurn) -> Unit,
    onSelectSpeaker: (SpeakerRole) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeakerphone: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onToggleBatterySaver: () -> Unit,
    onSelectVoiceProfile: (VoiceProfile) -> Unit,
    onQuickReconnect: () -> Unit,
    onSelectSourceLanguage: (LanguageOption) -> Unit,
    onSelectTargetLanguage: (LanguageOption) -> Unit,
    onSwapLanguages: () -> Unit,
    onTakeOverCall: () -> Unit,
    onMinimizeToFloating: () -> Unit,
    onEndCall: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    audioAmplitude: Float = 0f,
    spectrumBars: List<Float> = emptyList(),
    audioAmplitudeFlow: StateFlow<Float>? = null,
    spectrumBarsFlow: StateFlow<List<Float>>? = null,
    onSelectVoiceTone: (VoiceTone) -> Unit = {},
    onSelectVoicePreviewLanguage: (String) -> Unit = {},
    onTestVoiceNow: (String) -> Unit = {},
    onToggleAiAssistant: () -> Unit = {},
    onTriggerSmartSummary: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val tokens = rememberCallSurfaceTokens()
    BackHandler { onMinimizeToFloating() }

    var activePicker by remember { mutableStateOf(ActiveLanguagePicker.NONE) }
    var utteranceDraft by remember { mutableStateOf("") }
    var permissionState by remember { mutableStateOf(readVoipPermissionState(context)) }
    val audioRoutingGranted = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.MODIFY_AUDIO_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
    }
    var dismissPermissionPrompt by remember { mutableStateOf(false) }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionState = readVoipPermissionState(context)
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            onOrbTapCapture()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionState = readVoipPermissionState(context)
        if (granted) {
            onOrbTapCapture()
        }
    }

    val handleOrbClick: () -> Unit = {
        if (hasMicPermission()) {
            permissionState = readVoipPermissionState(context)
            onOrbTapCapture()
        } else {
            runCatching { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    when (activePicker) {
        ActiveLanguagePicker.MENU -> {
            LiquidCrystalLanguageMenuSheet(
                uiState = uiState,
                onPickSource = { activePicker = ActiveLanguagePicker.SOURCE },
                onPickTarget = { activePicker = ActiveLanguagePicker.TARGET },
                onSelectVoiceProfile = { profile ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectVoiceProfile(profile)
                },
                onToggleOfflineMode = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleOfflineMode()
                },
                onToggleBatterySaver = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleBatterySaver()
                },
                onSwapLanguages = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwapLanguages()
                    activePicker = ActiveLanguagePicker.NONE
                },
                onDismiss = { activePicker = ActiveLanguagePicker.NONE },
                onSelectVoiceTone = { tone ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectVoiceTone(tone)
                },
                onSelectVoicePreviewLanguage = { langCode ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectVoicePreviewLanguage(langCode)
                },
                onTestVoiceNow = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTestVoiceNow(uiState.voicePreviewLanguageCode)
                },
                onToggleAiAssistant = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleAiAssistant()
                }
            )
        }

        ActiveLanguagePicker.SOURCE -> {
            LanguagePickerSheet(
                title = stringResource(R.string.source_language_label),
                includeAutoDetect = true,
                selectedCode = uiState.sourceLanguage.code,
                onLanguageSelected = onSelectSourceLanguage,
                onDismiss = { activePicker = ActiveLanguagePicker.NONE }
            )
        }

        ActiveLanguagePicker.TARGET -> {
            LanguagePickerSheet(
                title = stringResource(R.string.target_language_label),
                includeAutoDetect = false,
                selectedCode = uiState.targetLanguage.code,
                onLanguageSelected = onSelectTargetLanguage,
                onDismiss = { activePicker = ActiveLanguagePicker.NONE }
            )
        }

        ActiveLanguagePicker.NONE -> Unit
    }

    val activeSourceLabel = if (uiState.sourceLanguage.code == "auto") {
        uiState.detectedSourceLanguage?.name ?: uiState.sourceLanguage.name
    } else {
        uiState.sourceLanguage.name
    }
    val subtitleDirectionLabel = "$activeSourceLabel → ${uiState.targetLanguage.name}"

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            LiquidCrystalCallDock(
                isMuted = uiState.isMuted,
                isSpeakerOn = uiState.isSpeakerOn,
                onToggleMute = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleMute()
                },
                onOpenLanguageSwitch = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activePicker = ActiveLanguagePicker.MENU
                },
                onToggleSpeakerphone = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleSpeakerphone()
                },
                onEndCall = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEndCall()
                }
            )
        },
        modifier = modifier
            .background(tokens.backdropGradient)
            .imePadding()
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backdropGradient)
                .padding(innerPadding)
        ) {
            val isWideLayout = maxWidth >= 700.dp
            val isCompactHeight = maxHeight < 560.dp
            val outerVerticalSpacing = if (isCompactHeight) 8.dp else 12.dp
            val innerVerticalSpacing = if (isCompactHeight) 8.dp else 10.dp
            val responsiveOrbSize = when {
                maxHeight < 420.dp -> 84.dp
                maxHeight < 560.dp -> 108.dp
                else -> 148.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isCompactHeight && !isWideLayout) {
                            Modifier.verticalScroll(rememberScrollState())
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 20.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(outerVerticalSpacing)
            ) {
                LiquidCrystalCallHeader(
                    uiState = uiState,
                    onMinimizeToFloating = onMinimizeToFloating,
                    onPickSource = { activePicker = ActiveLanguagePicker.SOURCE },
                    onPickTarget = { activePicker = ActiveLanguagePicker.TARGET },
                    onSwapLanguages = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwapLanguages()
                    },
                    onQuickReconnect = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickReconnect()
                    }
                )

                AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
                    uiState.errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(tokens.innerBubbleRadius),
                            color = tokens.crystalCoralFill,
                            border = BorderStroke(1.dp, tokens.crystalCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissError,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss error",
                                        tint = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            LiquidCrystalSpeakerBar(
                                activeSpeaker = uiState.activeSpeaker,
                                autoSpeak = uiState.autoSpeak,
                                onSelectSpeaker = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSpeaker(it)
                                },
                                onToggleAutoSpeak = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAutoSpeak()
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            LiveVoiceWaveOrb(
                                connectionState = uiState.connectionState,
                                audioAmplitudeFlow = audioAmplitudeFlow,
                                spectrumBarsFlow = spectrumBarsFlow,
                                fallbackAmplitude = audioAmplitude,
                                fallbackSpectrumBars = spectrumBars,
                                batterySaverEnabled = uiState.batterySaverEnabled,
                                hasError = !uiState.errorMessage.isNullOrBlank(),
                                onOrbClick = handleOrbClick,
                                orbSize = 200.dp
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LiquidCrystalSubtitlesCard(
                                subtitles = uiState.subtitles,
                                isTranslating = uiState.isTranslating,
                                connectionState = uiState.connectionState,
                                offlineModeEnabled = uiState.offlineModeEnabled,
                                onReplay = onReplaySubtitle,
                                directionLabel = subtitleDirectionLabel,
                                livePartialTranscript = uiState.livePartialTranscript,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            LiquidCrystalComposerBar(
                                uiState = uiState,
                                draft = utteranceDraft,
                                onDraftChange = { utteranceDraft = it },
                                onTakeOverCall = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTakeOverCall()
                                },
                                onTranslateNow = handleOrbClick,
                                onSend = { text, role ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSendTextUtterance(text, role)
                                    if (role == null) utteranceDraft = ""
                                },
                                onSmartSummary = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTriggerSmartSummary()
                                },
                                onTestVoice = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTestVoiceNow(uiState.voicePreviewLanguageCode)
                                }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isCompactHeight) Modifier else Modifier.weight(1f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(innerVerticalSpacing)
                    ) {
                        LiveVoiceWaveOrb(
                            connectionState = uiState.connectionState,
                            audioAmplitudeFlow = audioAmplitudeFlow,
                            spectrumBarsFlow = spectrumBarsFlow,
                            fallbackAmplitude = audioAmplitude,
                            fallbackSpectrumBars = spectrumBars,
                            batterySaverEnabled = uiState.batterySaverEnabled,
                            hasError = !uiState.errorMessage.isNullOrBlank(),
                            onOrbClick = handleOrbClick,
                            orbSize = responsiveOrbSize
                        )

                        LiquidCrystalSpeakerBar(
                            activeSpeaker = uiState.activeSpeaker,
                            autoSpeak = uiState.autoSpeak,
                            onSelectSpeaker = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSpeaker(it)
                            },
                            onToggleAutoSpeak = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoSpeak()
                            }
                        )

                        LiquidCrystalSubtitlesCard(
                            subtitles = uiState.subtitles,
                            isTranslating = uiState.isTranslating,
                            connectionState = uiState.connectionState,
                            offlineModeEnabled = uiState.offlineModeEnabled,
                            onReplay = onReplaySubtitle,
                            directionLabel = subtitleDirectionLabel,
                            livePartialTranscript = uiState.livePartialTranscript,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isCompactHeight) Modifier.height(140.dp) else Modifier.weight(1f)
                                )
                        )

                        LiquidCrystalComposerBar(
                            uiState = uiState,
                            draft = utteranceDraft,
                            onDraftChange = { utteranceDraft = it },
                            onTakeOverCall = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTakeOverCall()
                            },
                            onTranslateNow = handleOrbClick,
                            onSend = { text, role ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendTextUtterance(text, role)
                                if (role == null) utteranceDraft = ""
                            },
                            onSmartSummary = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTriggerSmartSummary()
                            },
                            onTestVoice = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTestVoiceNow(uiState.voicePreviewLanguageCode)
                            }
                        )
                    }
                }

                // Non-intrusive, secondary Call Bridging Access pill when optional permissions are pending
                AnimatedVisibility(visible = !permissionState.allGranted && !dismissPermissionPrompt) {
                    val missingSummary = buildList {
                        if (!permissionState.micGranted) add("Mic")
                        if (!permissionState.phoneStateGranted) add("Call State")
                        if (!permissionState.contactsGranted) add("Contacts")
                        if (!permissionState.notificationsGranted) add("Alerts")
                        if (!audioRoutingGranted) add("Audio")
                    }.joinToString(" · ")

                    Surface(
                        shape = CircleShape,
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(1.dp, tokens.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("in_call_permissions_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (missingSummary.isNotBlank()) {
                                    "Call Bridging Access · $missingSummary"
                                } else {
                                    "Call Bridging Access"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val missing = ONBOARDING_PERMISSION_LIST.filter { perm ->
                                        ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
                                    }.toTypedArray()
                                    if (missing.isNotEmpty()) {
                                        runCatching { callPermissionsLauncher.launch(missing) }
                                    }
                                },
                                shape = CircleShape,
                                color = tokens.surfaceElevated,
                                border = BorderStroke(1.dp, tokens.hairlineBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Enable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(
                                onClick = { dismissPermissionPrompt = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = tokens.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.ai_disclaimer_message),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary.copy(alpha = 0.85f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .testTag("live_call_ai_disclaimer")
                )
            }
        }
    }
}

@Composable
private fun LiveVoiceWaveOrb(
    connectionState: BridgeConnectionState,
    audioAmplitudeFlow: StateFlow<Float>?,
    spectrumBarsFlow: StateFlow<List<Float>>?,
    fallbackAmplitude: Float,
    fallbackSpectrumBars: List<Float>,
    batterySaverEnabled: Boolean,
    hasError: Boolean,
    onOrbClick: () -> Unit,
    orbSize: Dp
) {
    val amplitude = if (audioAmplitudeFlow != null) {
        audioAmplitudeFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackAmplitude
    }
    val spectrumBars = if (spectrumBarsFlow != null) {
        spectrumBarsFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackSpectrumBars
    }
    VoiceWaveOrb(
        connectionState = connectionState,
        amplitude = amplitude,
        spectrumBars = spectrumBars,
        batterySaverEnabled = batterySaverEnabled,
        hasError = hasError,
        onOrbClick = onOrbClick,
        orbSize = orbSize
    )
}
