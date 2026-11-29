package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AuthManager
import com.example.core.BrandConfig
import com.example.core.configureAppCheck
import com.example.data.FirestoreSessionRepository
import com.example.model.CallDisplayMode
import com.example.model.CallSessionRecord
import com.example.model.UiState
import com.example.ui.components.FloatingLiveCallOverlay
import androidx.compose.ui.graphics.Brush
import com.example.ui.screens.LanguageHubScreen
import com.example.ui.screens.LiveDashboardScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceTheme
import com.example.viewmodel.LiveBridgeViewModel
import com.example.viewmodel.SessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            OmniVoiceApp()
        }
    }
}

@Composable
fun OmniVoiceApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val bridgeViewModel: LiveBridgeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                LiveBridgeViewModel(app)
            }
        }
    )

    val bridgeState by bridgeViewModel.uiState.collectAsStateWithLifecycle()
    val isAudioSpeaking by bridgeViewModel.isSpeaking.collectAsStateWithLifecycle()

    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }
    var isSigningIn by remember { mutableStateOf(false) }
    var isSigningInApple by remember { mutableStateOf(false) }
    var isSigningInPassword by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val authPrefs = remember(context) {
        context.getSharedPreferences("omni_auth_prefs", android.content.Context.MODE_PRIVATE)
    }
    var loggedOutToLogin by remember {
        mutableStateOf(authPrefs.getBoolean("logged_out_to_login", false))
    }

    var authSuccessEpoch by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val authInstance = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        authInstance?.addAuthStateListener(listener)
        onDispose { authInstance?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(bridgeState.isSettingsLoaded, bridgeState.onboardingCompleted) {
        if (bridgeState.isSettingsLoaded && bridgeState.onboardingCompleted && !loggedOutToLogin && currentUser == null) {
            AuthManager.attemptAutoSignIn(context)
        }
    }

    val launchGoogleSignIn = {
        authError = null
        isSigningIn = true
        AuthManager.launchGoogleSignIn(
            context = context,
            scope = scope,
            onAuthSuccess = {
                isSigningIn = false
                currentUser = Firebase.auth.currentUser
                authSuccessEpoch += 1
            },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
            },
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    val launchAppleSignIn = {
        authError = null
        isSigningInApple = true
        AuthManager.launchAppleSignIn(
            context = context,
            scope = scope,
            onAuthSuccess = {
                isSigningInApple = false
                currentUser = Firebase.auth.currentUser
                authSuccessEpoch += 1
            },
            onAuthError = { msg ->
                isSigningInApple = false
                authError = msg
            },
            onAuthCancelled = {
                isSigningInApple = false
            }
        )
    }

    val launchPasswordSignIn: (String, String, Boolean) -> Unit = { usernameOrEmail, password, createAccount ->
        authError = null
        isSigningInPassword = true
        AuthManager.signInWithUsernameOrPassword(
            scope = scope,
            usernameOrEmail = usernameOrEmail,
            password = password,
            createAccount = createAccount,
            onAuthSuccess = {
                isSigningInPassword = false
                currentUser = Firebase.auth.currentUser
                authSuccessEpoch += 1
            },
            onAuthError = { msg ->
                isSigningInPassword = false
                authError = msg
            }
        )
    }

    if (!bridgeState.isSettingsLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OmniThemeColors.oledBlack)
        )
        return
    }

    var onboardingEntryStep by remember { mutableIntStateOf(0) }
    var onboardingEntryEpoch by remember { mutableIntStateOf(0) }

    val navigateToLoginAfterLogout: () -> Unit = {
        authPrefs.edit().putBoolean("logged_out_to_login", true).apply()
        loggedOutToLogin = true
        currentUser = null
        onboardingEntryStep = 1
        onboardingEntryEpoch += 1
        bridgeViewModel.reopenOnboarding()
    }

    val reopenFullSetup: () -> Unit = {
        authPrefs.edit().putBoolean("logged_out_to_login", false).apply()
        loggedOutToLogin = false
        onboardingEntryStep = 0
        onboardingEntryEpoch += 1
        bridgeViewModel.reopenOnboarding()
    }

    OmniVoiceTheme(platformAppearanceStyle = bridgeState.platformAppearanceStyle) {
        val user = currentUser
        if (!bridgeState.onboardingCompleted) {
            key(onboardingEntryEpoch) {
                OnboardingFlowScreen(
                    initialName = bridgeState.userName,
                    initialPhoneNumber = bridgeState.phoneNumber,
                    initialAvatar = bridgeState.avatarGender,
                    initialVoiceTone = bridgeState.voiceTone,
                    initialTamilPersona = bridgeState.tamilVoicePersona,
                    initialCustomPersonaName = bridgeState.customPersonaName,
                    initialVoicePitchScale = bridgeState.voicePitchScale,
                    initialPreferredCodes = bridgeState.preferredLanguageCodes,
                    initialVoiceProfile = bridgeState.voiceProfile,
                    previewingPersona = bridgeState.previewingPersona,
                    previewingTamilVoiceId = bridgeState.previewingTamilVoiceId,
                    previewLanguageCode = bridgeState.previewLanguageCode,
                    isAudioSpeaking = isAudioSpeaking,
                    isSigningInGoogle = isSigningIn,
                    isSigningInApple = isSigningInApple,
                    isSigningInPassword = isSigningInPassword,
                    googleAuthError = authError,
                    isGoogleSignedIn = user != null,
                    onGoogleSignInClick = launchGoogleSignIn,
                    onAppleSignInClick = launchAppleSignIn,
                    onPasswordSignInClick = launchPasswordSignIn,
                    onClearAuthError = { authError = null },
                    onSavePhoneNumber = bridgeViewModel::savePhoneIdentity,
                    onSavePersonalization = bridgeViewModel::savePersonalization,
                    onSaveStep2Personalization = bridgeViewModel::saveStep2Personalization,
                    onPreviewOnboardingVoice = bridgeViewModel::previewOnboardingVoice,
                    onSpeakIntroResponse = bridgeViewModel::speakScreen1Response,
                    onSavePreferredLanguages = bridgeViewModel::savePreferredLanguages,
                    onSelectVoicePersona = bridgeViewModel::setVoiceProfile,
                    onPreviewVoicePersona = bridgeViewModel::previewVoicePersona,
                    onStopVoicePreview = bridgeViewModel::stopVoicePreview,
                    onCompleteOnboarding = {
                        authPrefs.edit().putBoolean("logged_out_to_login", false).apply()
                        loggedOutToLogin = false
                        bridgeViewModel.completeOnboarding()
                    },
                    initialStep = onboardingEntryStep,
                    authSuccessEpoch = authSuccessEpoch,
                    isStandaloneLoginMode = false
                )
            }
        } else if (user != null) {
            val uid = user.uid
            key(uid) {
                val sessionViewModel: SessionViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            SessionViewModel(FirestoreSessionRepository(db), uid)
                        }
                    }
                )
                val savedPrefs by sessionViewModel.preferences.collectAsStateWithLifecycle()
                val sessionsState by sessionViewModel.sessionsState.collectAsStateWithLifecycle()

                AuthenticatedOrDeviceBridge(
                    bridgeViewModel = bridgeViewModel,
                    userDisplayName = bridgeState.userName.ifBlank {
                        user.displayName ?: user.phoneNumber ?: user.email ?: "${BrandConfig.APP_NAME} Member"
                    },
                    isAudioSpeaking = isAudioSpeaking,
                    isLocalDeviceMode = false,
                    sessionsState = sessionsState,
                    savedSourceCode = savedPrefs?.preferredSourceCode,
                    savedTargetCode = savedPrefs?.preferredTargetCode,
                    savedAutoSpeak = savedPrefs?.autoSpeak,
                    onDeleteSession = sessionViewModel::deleteCallSession,
                    onLogoutToLogin = navigateToLoginAfterLogout,
                    onReopenSetup = reopenFullSetup,
                    onSaveCompletedCall = { title, src, tgt, duration, turns, preview ->
                        sessionViewModel.saveCallSession(
                            title = title,
                            sourceLanguageCode = src,
                            targetLanguageCode = tgt,
                            durationSeconds = duration,
                            turnCount = turns,
                            lastPreview = preview
                        )
                    }
                )
            }
        } else {
            key("local_device") {
                val localHistory by bridgeViewModel.localCallHistory.collectAsStateWithLifecycle()
                AuthenticatedOrDeviceBridge(
                    bridgeViewModel = bridgeViewModel,
                    userDisplayName = bridgeState.userName.ifBlank { "This Device" },
                    isAudioSpeaking = isAudioSpeaking,
                    isLocalDeviceMode = true,
                    sessionsState = UiState.Success(localHistory),
                    savedSourceCode = null,
                    savedTargetCode = null,
                    savedAutoSpeak = null,
                    onDeleteSession = bridgeViewModel::deleteLocalCallSession,
                    onLogoutToLogin = navigateToLoginAfterLogout,
                    onReopenSetup = reopenFullSetup,
                    onSaveCompletedCall = { _, _, _, _, _, _ -> }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedOrDeviceBridge(
    bridgeViewModel: LiveBridgeViewModel,
    userDisplayName: String,
    isAudioSpeaking: Boolean,
    isLocalDeviceMode: Boolean,
    sessionsState: UiState<List<CallSessionRecord>>,
    savedSourceCode: String?,
    savedTargetCode: String?,
    savedAutoSpeak: Boolean?,
    onDeleteSession: (String) -> Unit,
    onLogoutToLogin: () -> Unit,
    onReopenSetup: () -> Unit,
    onSaveCompletedCall: (
        title: String,
        sourceCode: String,
        targetCode: String,
        durationSeconds: Long,
        turnCount: Long,
        lastPreview: String
    ) -> Unit
) {
    val bridgeState by bridgeViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(savedSourceCode, savedTargetCode, savedAutoSpeak) {
        if (savedSourceCode != null && savedTargetCode != null && savedAutoSpeak != null) {
            bridgeViewModel.applySavedPreferences(savedSourceCode, savedTargetCode, savedAutoSpeak)
        }
    }

    val finishAndSaveCall = {
        val endedState = bridgeViewModel.endCall()
        val postSummary = endedState.lastCallSummary
        if (postSummary != null || endedState.subtitles.isNotEmpty() || endedState.callDurationSeconds > 0 || endedState.tookOverLiveCall) {
            val effectiveSource = endedState.detectedSourceLanguage ?: endedState.sourceLanguage
            val effectiveTurns = (postSummary?.turnCount ?: endedState.subtitles.size).coerceAtLeast(1).toLong()
            val preview = endedState.subtitles.lastOrNull()?.translatedText
                ?: postSummary?.keyHighlights?.lastOrNull()?.translatedText
                ?: postSummary?.summaryHeadline
                ?: "Live ${effectiveSource.name} to ${endedState.targetLanguage.name} session"
            val contactPrefix = endedState.contactLabel?.let { "$it • " }.orEmpty()
            val title = "$contactPrefix${effectiveSource.name} <-> ${endedState.targetLanguage.name} (${endedState.presetMode.title})"
            if (isLocalDeviceMode) {
                bridgeViewModel.saveLocalCallSession(
                    title = title,
                    sourceCode = effectiveSource.code,
                    targetCode = endedState.targetLanguage.code,
                    durationSeconds = endedState.callDurationSeconds,
                    turnCount = effectiveTurns,
                    lastPreview = preview
                )
            } else {
                onSaveCompletedCall(
                    title,
                    effectiveSource.code,
                    endedState.targetLanguage.code,
                    endedState.callDurationSeconds,
                    effectiveTurns,
                    preview
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LanguageHubScreen(
            bridgeState = bridgeState,
            userDisplayName = userDisplayName,
            isLocalDeviceMode = isLocalDeviceMode,
            sessionsState = sessionsState,
            onSelectSourceLanguage = bridgeViewModel::selectSourceLanguage,
            onSelectTargetLanguage = bridgeViewModel::selectTargetLanguage,
            onSwapLanguages = bridgeViewModel::swapLanguages,
            onSelectPresetMode = bridgeViewModel::selectPresetMode,
            onSelectContactLabel = bridgeViewModel::setContactLabel,
            onAppendDialDigit = bridgeViewModel::appendDialDigit,
            onBackspaceDialDigit = bridgeViewModel::backspaceDialDigit,
            onClearDialedNumber = bridgeViewModel::clearDialedNumber,
            onSelectDialedPhoneFromContact = { chosenPhone ->
                bridgeViewModel.updateDialedNumber(chosenPhone.orEmpty())
            },
            onToggleOfflineMode = bridgeViewModel::toggleOfflineMode,
            onToggleBatterySaver = bridgeViewModel::toggleBatterySaver,
            onSelectVoiceProfile = bridgeViewModel::setVoiceProfile,
            onToggleAiAssistant = bridgeViewModel::toggleAiAssistant,
            onReopenOnboarding = onReopenSetup,
            onLaunchLiveBridge = bridgeViewModel::startCall,
            onCallBackFromSummary = bridgeViewModel::callBackFromSummary,
            onDismissPostCallSummary = bridgeViewModel::dismissPostCallSummary,
            onDeleteSession = onDeleteSession,
            onSignOutOrSwitchAccount = onLogoutToLogin,
            onSetPlatformAppearanceStyle = bridgeViewModel::setPlatformAppearanceStyle,
            onUpdateUserName = { updatedName ->
                bridgeViewModel.savePersonalization(updatedName, bridgeState.avatarGender)
            },
            isAudioSpeaking = isAudioSpeaking,
            onSelectVoiceTone = bridgeViewModel::selectVoiceTone,
            onSelectVoicePreviewLanguage = bridgeViewModel::selectVoicePreviewLanguage,
            onTestVoiceNow = bridgeViewModel::testVoiceNow
        )

        // Full-Screen Live Translation Overlay
        AnimatedVisibility(
            visible = bridgeState.isCallActive && bridgeState.callDisplayMode == CallDisplayMode.FULL_SCREEN,
            enter = slideInVertically { it / 5 } + fadeIn(),
            exit = slideOutVertically { it / 5 } + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            LiveDashboardScreen(
                uiState = bridgeState,
                audioAmplitudeFlow = bridgeViewModel.audioAmplitude,
                spectrumBarsFlow = bridgeViewModel.spectrumBars,
                hasMicPermission = bridgeViewModel::hasMicPermission,
                onOrbTapCapture = bridgeViewModel::toggleLiveAudioCapture,
                onSendTextUtterance = bridgeViewModel::sendTextUtterance,
                onReplaySubtitle = bridgeViewModel::replaySubtitleSpeech,
                onSelectSpeaker = bridgeViewModel::setActiveSpeaker,
                onToggleMute = bridgeViewModel::toggleMute,
                onToggleSpeakerphone = bridgeViewModel::toggleSpeakerphone,
                onToggleAutoSpeak = bridgeViewModel::toggleAutoSpeak,
                onToggleOfflineMode = bridgeViewModel::toggleOfflineMode,
                onToggleBatterySaver = bridgeViewModel::toggleBatterySaver,
                onSelectVoiceProfile = bridgeViewModel::setVoiceProfile,
                onQuickReconnect = bridgeViewModel::quickReconnect,
                onSelectSourceLanguage = bridgeViewModel::selectSourceLanguage,
                onSelectTargetLanguage = bridgeViewModel::selectTargetLanguage,
                onSwapLanguages = bridgeViewModel::swapLanguages,
                onTakeOverCall = bridgeViewModel::takeOverLiveCall,
                onMinimizeToFloating = {
                    bridgeViewModel.setCallDisplayMode(CallDisplayMode.FLOATING)
                },
                onEndCall = { finishAndSaveCall() },
                onDismissError = bridgeViewModel::clearError,
                onSelectVoiceTone = bridgeViewModel::selectVoiceTone,
                onSelectVoicePreviewLanguage = bridgeViewModel::selectVoicePreviewLanguage,
                onTestVoiceNow = bridgeViewModel::testVoiceNow,
                onToggleAiAssistant = bridgeViewModel::toggleAiAssistant,
                onTriggerSmartSummary = bridgeViewModel::triggerSmartSummary
            )
        }

        // Smooth Floating Live Translation Overlay when minimized
        AnimatedVisibility(
            visible = bridgeState.isCallActive && bridgeState.callDisplayMode == CallDisplayMode.FLOATING,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingLiveCallOverlay(
                uiState = bridgeState,
                audioAmplitudeFlow = bridgeViewModel.audioAmplitude,
                onExpand = { bridgeViewModel.setCallDisplayMode(CallDisplayMode.FULL_SCREEN) },
                onToggleMute = bridgeViewModel::toggleMute,
                onEndCall = { finishAndSaveCall() }
            )
        }
    }
}
