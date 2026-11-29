package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.AuthManager
import com.example.core.OtpChannelMode
import com.example.core.OtpVerificationEngine
import com.example.core.PermissionService
import com.example.core.RuntimePermissionStatus
import com.example.core.SmsOtpConsentEffect
import com.example.core.extractSixDigitOtp
import com.example.core.markPermissionRequested
import com.example.core.resolveNotificationPermissionStatus
import com.example.data.AvatarGender
import com.example.data.TamilVoicePersona
import com.example.data.VoiceProfile
import com.example.data.VoiceTone
import com.example.model.LanguageOption
import com.example.ui.components.OmniVoiceLegalFooter
import com.example.ui.components.TermsPrivacySheet
import com.example.ui.components.omniCardElevation
import com.example.ui.components.omniCardSurfaceColor
import com.example.ui.components.omniMidnightBackdrop
import com.example.ui.components.omniPressFeedback
import com.example.ui.components.rememberOmni3DBorderBrush
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoolGraySecondary
import com.example.ui.theme.CrimsonEnd
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintInk
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkSlateElevated
import com.example.ui.theme.DarkSlateSurface
import com.example.ui.theme.DisabledSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhitePrimary
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateBorder
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OnboardingFlowScreen(
    initialName: String,
    initialPhoneNumber: String,
    initialAvatar: AvatarGender,
    initialVoiceTone: VoiceTone = VoiceTone.NATURAL_CALM,
    initialTamilPersona: TamilVoicePersona = TamilVoicePersona.DIYA,
    initialCustomPersonaName: String = "",
    initialVoicePitchScale: Float = 1.0f,
    initialPreferredCodes: List<String>,
    initialVoiceProfile: VoiceProfile,
    previewingPersona: VoiceProfile?,
    previewingTamilVoiceId: String? = null,
    previewLanguageCode: String?,
    isAudioSpeaking: Boolean = false,
    isSigningInGoogle: Boolean,
    isSigningInApple: Boolean = false,
    isSigningInPassword: Boolean = false,
    googleAuthError: String?,
    isGoogleSignedIn: Boolean,
    onGoogleSignInClick: () -> Unit,
    onAppleSignInClick: () -> Unit = {},
    onPasswordSignInClick: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onClearAuthError: () -> Unit = {},
    onSavePhoneNumber: (String) -> Unit,
    onSavePersonalization: (String, AvatarGender) -> Unit,
    onSaveStep2Personalization: (String, AvatarGender, VoiceTone, TamilVoicePersona, Float, String) -> Unit = { name, avatar, _, _, _, _ ->
        onSavePersonalization(name, avatar)
    },
    onPreviewOnboardingVoice: (VoiceTone, TamilVoicePersona, Float, String, String) -> Unit = { _, _, _, _, _ -> },
    onSpeakIntroResponse: (String) -> Unit = {},
    onSavePreferredLanguages: (List<String>) -> Unit,
    onSelectVoicePersona: (VoiceProfile) -> Unit,
    onPreviewVoicePersona: (VoiceProfile, LanguageOption) -> Unit,
    onStopVoicePreview: () -> Unit,
    onCompleteOnboarding: () -> Unit,
    initialStep: Int? = null,
    authSuccessEpoch: Int = 0,
    isStandaloneLoginMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var currentStep by rememberSaveable {
        mutableIntStateOf(initialStep?.coerceIn(0, 5) ?: 0)
    }
    var showTermsSheet by remember { mutableStateOf(false) }
    var termsFocusPrivacy by remember { mutableStateOf(false) }

    if (showTermsSheet) {
        TermsPrivacySheet(
            focusPrivacy = termsFocusPrivacy,
            onDismiss = { showTermsSheet = false }
        )
    }

    var handledAuthEpoch by rememberSaveable { mutableIntStateOf(authSuccessEpoch) }
    var previousSignedIn by rememberSaveable { mutableStateOf(isGoogleSignedIn) }
    LaunchedEffect(authSuccessEpoch, isGoogleSignedIn) {
        val newAuthSuccess = authSuccessEpoch > handledAuthEpoch
        val newlySignedIn = !previousSignedIn && isGoogleSignedIn
        handledAuthEpoch = authSuccessEpoch
        previousSignedIn = isGoogleSignedIn
        if (currentStep == 1 && (newAuthSuccess || newlySignedIn)) {
            currentStep = 2
        }
    }

    BackHandler(enabled = currentStep > 0) {
        if (currentStep == 2 || currentStep == 5) {
            onStopVoicePreview()
        }
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose { }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .omniMidnightBackdrop(showOrbs = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            AnimatedVisibility(
                visible = currentStep >= 1,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
            ) {
                OnboardingTopHeader(
                    currentStep = currentStep.coerceAtLeast(1),
                    totalSteps = 5,
                    onBackClick = if (currentStep > 0) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (currentStep == 2 || currentStep == 5) onStopVoicePreview()
                            currentStep -= 1
                        }
                    } else null
                )
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        animationSpec = tween(200, easing = FastOutSlowInEasing)
                    ) { width -> if (forward) width / 5 else -width / 5 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(160)
                        ) { width -> if (forward) -width / 6 else width / 6 } + fadeOut(tween(140)))
                },
                label = "onboarding_step_transition",
                modifier = Modifier.weight(1f)
            ) { step ->
                when (step) {
                    0 -> OnboardingPreLoginIntroScreen(
                        isSpeakingAudio = isAudioSpeaking,
                        onSpeakResponse = onSpeakIntroResponse,
                        onStopSpeaking = onStopVoicePreview,
                        onSetupAssistantClick = {
                            onStopVoicePreview()
                            currentStep = 1
                        },
                        onOpenTermsPrivacy = { focusPrivacy ->
                            termsFocusPrivacy = focusPrivacy
                            showTermsSheet = true
                        }
                    )

                    1 -> Step1PhoneOtpScreen(
                        initialPhone = initialPhoneNumber,
                        isSigningInGoogle = isSigningInGoogle,
                        isSigningInApple = isSigningInApple,
                        isSigningInPassword = isSigningInPassword,
                        googleAuthError = googleAuthError,
                        onGoogleSignInClick = onGoogleSignInClick,
                        onAppleSignInClick = onAppleSignInClick,
                        onPasswordSignInClick = onPasswordSignInClick,
                        onClearAuthError = onClearAuthError,
                        onOpenTermsPrivacy = {
                            termsFocusPrivacy = false
                            showTermsSheet = true
                        },
                        onVerified = { formattedPhone ->
                            onSavePhoneNumber(formattedPhone)
                            currentStep = 2
                        }
                    )

                    2 -> Step2PersonalizationScreen(
                        initialName = initialName,
                        initialAvatar = initialAvatar,
                        initialVoiceTone = initialVoiceTone,
                        initialTamilPersona = initialTamilPersona,
                        initialCustomPersonaName = initialCustomPersonaName,
                        initialPitchScale = initialVoicePitchScale,
                        previewingTamilVoiceId = previewingTamilVoiceId,
                        onPreviewVoice = onPreviewOnboardingVoice,
                        onStopPreview = onStopVoicePreview,
                        onContinue = { name, avatar, tone, tamilPersona, pitchScale, customPersonaName ->
                            onSaveStep2Personalization(name, avatar, tone, tamilPersona, pitchScale, customPersonaName)
                            currentStep = 3
                        }
                    )

                    3 -> Step3PermissionsScreen(
                        onContinue = { currentStep = 4 }
                    )

                    4 -> Step4LanguageGridScreen(
                        initialSelectedCodes = initialPreferredCodes,
                        onContinue = { selectedCodes ->
                            onSavePreferredLanguages(selectedCodes)
                            currentStep = 5
                        }
                    )

                    else -> Step5VoicePersonaScreen(
                        selectedPersona = initialVoiceProfile,
                        selectedVoiceTone = initialVoiceTone,
                        selectedTamilPersona = initialTamilPersona,
                        customPersonaName = initialCustomPersonaName,
                        preferredCodes = initialPreferredCodes,
                        previewingPersona = previewingPersona,
                        previewLanguageCode = previewLanguageCode,
                        onSelectPersona = onSelectVoicePersona,
                        onPreviewLanguage = onPreviewVoicePersona,
                        onStopPreview = onStopVoicePreview,
                        onFinish = onCompleteOnboarding
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingTopHeader(
    currentStep: Int,
    totalSteps: Int,
    onBackClick: (() -> Unit)?
) {
    val themeColors = OmniVoiceThemeTokens.colors
    val backInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val stepAccents = remember(themeColors) {
        listOf(
            themeColors.googleBlue,
            themeColors.primaryAccent,
            themeColors.warningAccent,
            themeColors.googleCoral,
            themeColors.primaryAccent
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (onBackClick != null) {
                Surface(
                    shape = CircleShape,
                    color = omniCardSurfaceColor(elevated = true),
                    shadowElevation = omniCardElevation(),
                    border = BorderStroke(1.dp, rememberOmni3DBorderBrush()),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp)
                        .omniPressFeedback(backInteraction, pressedScale = 0.92f)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        interactionSource = backInteraction,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(44.dp))
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = omniCardSurfaceColor(elevated = true),
                shadowElevation = omniCardElevation(),
                border = BorderStroke(1.dp, rememberOmni3DBorderBrush()),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = stringResource(R.string.step_x_of_y, currentStep, totalSteps),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp)
                )
            }

            Spacer(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(44.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 1..totalSteps) {
                val active = i <= currentStep
                val isCurrent = i == currentStep
                val stepAccent = stepAccents[(i - 1) % stepAccents.size]
                val nextAccent = stepAccents[i % stepAccents.size]
                val startTint by animateColorAsState(
                    targetValue = when {
                        isCurrent -> stepAccent
                        active -> stepAccent.copy(alpha = 0.72f)
                        else -> themeColors.borderSubtle
                    },
                    animationSpec = tween(240),
                    label = "step_start_$i"
                )
                val endTint by animateColorAsState(
                    targetValue = when {
                        isCurrent -> nextAccent
                        active -> stepAccent.copy(alpha = 0.72f)
                        else -> themeColors.borderSubtle
                    },
                    animationSpec = tween(240),
                    label = "step_end_$i"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(startTint, endTint)))
                )
            }
        }
    }
}

internal data class CountryDialOption(
    val iso: String,
    val name: String,
    val dialCode: String,
    val expectedDigits: Int,
    val minDigits: Int = expectedDigits,
    val placeholderMask: String,
    val splitGroups: List<Int>
)

internal val defaultIndiaCountry = CountryDialOption(
    iso = "IN",
    name = "India",
    dialCode = "+91",
    expectedDigits = 10,
    minDigits = 10,
    placeholderMask = "••••• •••••",
    splitGroups = listOf(5, 5)
)

internal val internationalDialOptions: List<CountryDialOption> = listOf(
    defaultIndiaCountry,
    CountryDialOption("US", "United States / Canada", "+1", 10, 10, "••• ••• ••••", listOf(3, 3, 4)),
    CountryDialOption("GB", "United Kingdom", "+44", 10, 10, "•••• ••••••", listOf(4, 6)),
    CountryDialOption("AE", "United Arab Emirates", "+971", 9, 9, "•• ••• ••••", listOf(2, 3, 4)),
    CountryDialOption("SG", "Singapore", "+65", 8, 8, "•••• ••••", listOf(4, 4)),
    CountryDialOption("JP", "Japan", "+81", 10, 10, "•• •••• ••••", listOf(2, 4, 4)),
    CountryDialOption("DE", "Germany", "+49", 11, 10, "••• ••••••••", listOf(3, 4, 4)),
    CountryDialOption("FR", "France", "+33", 9, 9, "• •• •• •• ••", listOf(1, 2, 2, 2, 2)),
    CountryDialOption("AU", "Australia", "+61", 9, 9, "••• ••• •••", listOf(3, 3, 3)),
    CountryDialOption("SA", "Saudi Arabia", "+966", 9, 9, "•• ••• ••••", listOf(2, 3, 4))
)

internal fun parseInitialCountryAndDigits(initialPhone: String): Pair<CountryDialOption, String> {
    val trimmed = initialPhone.trim()
    val matched = internationalDialOptions
        .sortedByDescending { it.dialCode.length }
        .firstOrNull { trimmed.startsWith(it.dialCode) }
        ?: defaultIndiaCountry
    val rawDigits = trimmed
        .removePrefix(matched.dialCode)
        .filter { it.isDigit() }
        .take(matched.expectedDigits)
    return matched to rawDigits
}

internal fun formatSpacedDigits(digits: String, groups: List<Int>): String {
    if (digits.isEmpty() || groups.isEmpty()) return digits
    val sb = StringBuilder()
    var index = 0
    var groupIdx = 0
    while (index < digits.length) {
        val groupSize = groups.getOrElse(groupIdx) { digits.length - index }.coerceAtLeast(1)
        val end = (index + groupSize).coerceAtMost(digits.length)
        if (sb.isNotEmpty()) sb.append(' ')
        sb.append(digits, index, end)
        index = end
        groupIdx++
    }
    return sb.toString()
}

internal class SpacedPhoneVisualTransformation(
    private val groups: List<Int>
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty() || groups.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val sb = StringBuilder()
        val origToTrans = IntArray(digits.length + 1)
        val transToOrigList = mutableListOf<Int>()

        var groupIdx = 0
        var countInGroup = 0
        var currentGroupLimit = groups.getOrElse(0) { digits.length }.coerceAtLeast(1)

        for (i in digits.indices) {
            if (i > 0 && countInGroup >= currentGroupLimit) {
                transToOrigList.add(i)
                sb.append(' ')
                groupIdx++
                countInGroup = 0
                currentGroupLimit = groups.getOrElse(groupIdx) { digits.length - i }.coerceAtLeast(1)
            }
            origToTrans[i] = sb.length
            transToOrigList.add(i)
            sb.append(digits[i])
            countInGroup++
        }
        origToTrans[digits.length] = sb.length
        transToOrigList.add(digits.length)

        val formatted = sb.toString()
        val transToOrig = transToOrigList.toIntArray()

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, digits.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Step1PhoneOtpScreen(
    initialPhone: String,
    isSigningInGoogle: Boolean,
    isSigningInApple: Boolean,
    isSigningInPassword: Boolean,
    googleAuthError: String?,
    onGoogleSignInClick: () -> Unit,
    onAppleSignInClick: () -> Unit,
    onPasswordSignInClick: (String, String, Boolean) -> Unit,
    onClearAuthError: () -> Unit,
    onOpenTermsPrivacy: () -> Unit,
    onVerified: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val initialParsed = remember(initialPhone) { parseInitialCountryAndDigits(initialPhone) }
    var selectedCountryIso by rememberSaveable { mutableStateOf(initialParsed.first.iso) }
    val selectedCountry = remember(selectedCountryIso) {
        internationalDialOptions.firstOrNull { it.iso == selectedCountryIso } ?: defaultIndiaCountry
    }
    var authMethodTab by rememberSaveable { mutableIntStateOf(0) }
    var phoneDigits by rememberSaveable { mutableStateOf(initialParsed.second) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showPhoneAutofillSheet by remember { mutableStateOf(false) }
    var hasDismissedPhoneAutofill by rememberSaveable { mutableStateOf(false) }
    val phoneFocusRequester = remember { FocusRequester() }
    val selectablePhoneOption = remember(initialPhone) { buildSelectablePhoneAutofillOption(initialPhone) }

    var usernameInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var createAccountMode by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isOtpStage by rememberSaveable { mutableStateOf(false) }
    var otpChannelMode by rememberSaveable { mutableStateOf(OtpChannelMode.DEVICE_NOTIFICATION) }
    var otpInput by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf("") }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var countdownResetEpoch by rememberSaveable { mutableIntStateOf(0) }
    var otpError by rememberSaveable { mutableStateOf<String?>(null) }
    var promptedNotifInOtp by rememberSaveable { mutableStateOf(false) }
    var notifStatus by remember { mutableStateOf(resolveNotificationPermissionStatus(context, activity)) }
    var smsOtpConsentMessage by remember { mutableStateOf<String?>(null) }

    val formattedLocalNumber = remember(phoneDigits, selectedCountry) {
        formatSpacedDigits(phoneDigits, selectedCountry.splitGroups)
    }
    val formattedFullNumber = "${selectedCountry.dialCode} $formattedLocalNumber"
    val e164PhoneNumber = "${selectedCountry.dialCode}$phoneDigits"

    val otpNotifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val updated = resolveNotificationPermissionStatus(context, activity)
        notifStatus = updated
        if (updated == RuntimePermissionStatus.GRANTED && isOtpStage && otpChannelMode == OtpChannelMode.DEVICE_NOTIFICATION) {
            OtpVerificationEngine.dispatchActiveOtpNotification(context, e164PhoneNumber)
        }
    }

    DisposableEffect(lifecycleOwner, context, isOtpStage, otpChannelMode, e164PhoneNumber) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val updated = resolveNotificationPermissionStatus(context, activity)
                notifStatus = updated
                if (updated == RuntimePermissionStatus.GRANTED &&
                    isOtpStage &&
                    otpChannelMode == OtpChannelMode.DEVICE_NOTIFICATION
                ) {
                    OtpVerificationEngine.dispatchActiveOtpNotification(context, e164PhoneNumber)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Debounced so permission sheet never fights the AnimatedContent slide transition
    LaunchedEffect(isOtpStage, otpChannelMode) {
        if (isOtpStage &&
            otpChannelMode == OtpChannelMode.DEVICE_NOTIFICATION &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !promptedNotifInOtp
        ) {
            delay(260L)
            val status = resolveNotificationPermissionStatus(context, activity)
            notifStatus = status
            if (status == RuntimePermissionStatus.DENIED) {
                promptedNotifInOtp = true
                markPermissionRequested(context, Manifest.permission.POST_NOTIFICATIONS)
                runCatching { otpNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            } else if (status == RuntimePermissionStatus.GRANTED) {
                OtpVerificationEngine.dispatchActiveOtpNotification(context, e164PhoneNumber)
            }
        }
    }

    // Present Google-style SMS OTP prompt cleanly after entering OTP verification or resending
    LaunchedEffect(isOtpStage, countdownResetEpoch) {
        if (!isOtpStage) {
            smsOtpConsentMessage = null
            return@LaunchedEffect
        }
        smsOtpConsentMessage = null
        delay(360L)
        if (isOtpStage && otpInput.length < 6) {
            smsOtpConsentMessage = OtpVerificationEngine.buildActiveSmsPreviewMessage(
                appName = context.getString(R.string.app_name)
            )
        }
    }

    // Only register SMS Retriever / User Consent listeners when verifying carrier SMS
    SmsOtpConsentEffect(
        enabled = isOtpStage && otpChannelMode == OtpChannelMode.FIREBASE_SMS,
        onOtpExtracted = { extractedOtp ->
            otpInput = extractedOtp
            otpError = null
            smsOtpConsentMessage = null
        }
    )

    fun sendOtpCode(isResend: Boolean = false) {
        if (isSendingOtp) return
        isSendingOtp = true
        otpError = null
        smsOtpConsentMessage = null
        onClearAuthError()
        AuthManager.sendPhoneOtp(
            context = context,
            activity = activity,
            e164PhoneNumber = e164PhoneNumber,
            resendToken = if (isResend) resendToken else null,
            onAutoVerified = {
                isSendingOtp = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onVerified(formattedFullNumber)
            },
            onCodeSent = { mode, vId, token ->
                isSendingOtp = false
                otpChannelMode = mode
                verificationId = vId
                resendToken = token
                otpInput = ""
                countdownResetEpoch += 1
                notifStatus = resolveNotificationPermissionStatus(context, activity)
                if (isResend && mode == OtpChannelMode.DEVICE_NOTIFICATION) {
                    OtpVerificationEngine.dispatchActiveOtpNotification(context, e164PhoneNumber)
                }
                isOtpStage = true
            },
            onError = { msg ->
                isSendingOtp = false
                otpError = msg
            }
        )
    }

    fun verifyOtp() {
        if (isVerifyingOtp) return
        if (otpInput.length != 6) {
            otpError = context.getString(R.string.otp_error_enter_6_digits)
            return
        }
        isVerifyingOtp = true
        otpError = null
        AuthManager.verifyPhoneOtpCode(
            context = context,
            otpMode = otpChannelMode,
            e164PhoneNumber = e164PhoneNumber,
            verificationId = verificationId,
            otpCode = otpInput,
            scope = coroutineScope,
            onAuthSuccess = {
                isVerifyingOtp = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onVerified(formattedFullNumber)
            },
            onAuthError = { msg ->
                isVerifyingOtp = false
                otpError = msg
            }
        )
    }

    if (showCountryPicker) {
        CountryPickerSheet(
            selectedIso = selectedCountry.iso,
            onSelectCountry = { country ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedCountryIso = country.iso
                phoneDigits = phoneDigits.take(country.expectedDigits)
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    if (showPhoneAutofillSheet) {
        GooglePhonePickerBottomSheet(
            option = selectablePhoneOption,
            onSelectOption = { option ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val (parsedCountry, parsedDigits) = parseInitialCountryAndDigits(option.e164Phone)
                selectedCountryIso = parsedCountry.iso
                phoneDigits = parsedDigits
                if (!googleAuthError.isNullOrBlank()) onClearAuthError()
                showPhoneAutofillSheet = false
            },
            onDismiss = {
                hasDismissedPhoneAutofill = true
                showPhoneAutofillSheet = false
                coroutineScope.launch {
                    delay(120L)
                    runCatching { phoneFocusRequester.requestFocus() }
                }
            }
        )
    }

    val activeSmsPreview = smsOtpConsentMessage
    if (isOtpStage && activeSmsPreview != null) {
        GoogleSmsOtpPromptBottomSheet(
            messagePreview = activeSmsPreview,
            onDeny = {
                smsOtpConsentMessage = null
            },
            onAllow = {
                val extracted = extractSixDigitOtp(activeSmsPreview)
                if (extracted != null) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    otpInput = extracted
                    otpError = null
                }
                smsOtpConsentMessage = null
            }
        )
    }

    BackHandler(enabled = isOtpStage) {
        isOtpStage = false
    }

    LaunchedEffect(isOtpStage) {
        focusManager.clearFocus()
    }

    val displayError = otpError ?: googleAuthError
    LaunchedEffect(displayError) {
        if (!displayError.isNullOrBlank()) {
            delay(4200L)
            otpError = null
            onClearAuthError()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 620.dp
        val outerVertPad = if (isCompactHeight) 2.dp else 6.dp
        val cardInnerPad = if (isCompactHeight) 12.dp else 15.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = outerVertPad),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedVisibility(
                visible = !displayError.isNullOrBlank(),
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
            ) {
                displayError?.let { errText ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = OmniThemeColors.dangerSurface,
                        border = BorderStroke(1.dp, OmniThemeColors.dangerAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                otpError = null
                                onClearAuthError()
                            }
                            .testTag("step1_auth_notice")
                    ) {
                        Text(
                            text = errText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = OmniThemeColors.errorTextSoft,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = isOtpStage,
                transitionSpec = {
                    val forward = targetState
                    (slideInHorizontally(tween(240)) { w -> if (forward) w / 5 else -w / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { w -> if (forward) -w / 6 else w / 6 } + fadeOut(tween(180)))
                },
                label = "step1_phone_otp_stage",
                modifier = Modifier.weight(1f)
            ) { otpMode ->
                if (!otpMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 2.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight || isImeVisible) 12.dp else 16.dp)
                    ) {
                        val isSigningInAny = isSigningInGoogle || isSigningInApple || isSigningInPassword
                        val isPhoneReady = phoneDigits.length >= selectedCountry.minDigits
                        val isPasswordReady = usernameInput.trim().length >= 3 && passwordInput.length >= 6
                        val isCurrentFormReady = if (authMethodTab == 0) isPhoneReady else isPasswordReady

                        AnimatedVisibility(
                            visible = !isImeVisible,
                            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(140))
                        ) {
                            OmniCartoonMascotScene(
                                digitCount = if (authMethodTab == 0) phoneDigits.length else usernameInput.trim().length,
                                minDigits = if (authMethodTab == 0) selectedCountry.minDigits else 3,
                                isFormReady = isCurrentFormReady,
                                isSigningIn = isSigningInAny,
                                compact = isCompactHeight
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = if (isCompactHeight) 21.sp else 23.sp,
                                    lineHeight = 27.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = OmniThemeColors.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.step1_subtitle),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                ),
                                color = OmniThemeColors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = omniCardSurfaceColor(),
                            shadowElevation = omniCardElevation(),
                            border = BorderStroke(1.dp, rememberOmni3DBorderBrush(accent = OmniThemeColors.googleBlue)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(cardInnerPad),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = OmniThemeColors.background,
                                    border = BorderStroke(1.dp, OmniThemeColors.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(
                                            stringResource(R.string.tab_phone_number),
                                            stringResource(R.string.tab_username)
                                        ).forEachIndexed { idx, label ->
                                            val selected = authMethodTab == idx
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (selected) OmniThemeColors.primaryAccent else Color.Transparent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 38.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        focusManager.clearFocus()
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        authMethodTab = idx
                                                        otpError = null
                                                        onClearAuthError()
                                                    }
                                                    .testTag(if (idx == 0) "login_tab_phone" else "login_tab_username")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = FontFamily.SansSerif,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                        ),
                                                        color = if (selected) OmniThemeColors.ctaInkDark else OmniThemeColors.textSecondary,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (authMethodTab == 0) {
                                    PhoneCredentialInputs(
                                        selectedCountry = selectedCountry,
                                        phoneDigits = phoneDigits,
                                        isPhoneReady = isPhoneReady,
                                        phoneFocusRequester = phoneFocusRequester,
                                        onOpenCountryPicker = {
                                            focusManager.clearFocus()
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCountryPicker = true
                                        },
                                        onPhoneFieldTapped = {
                                            if (phoneDigits.isEmpty() && !hasDismissedPhoneAutofill) {
                                                focusManager.clearFocus()
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showPhoneAutofillSheet = true
                                            }
                                        },
                                        onOpenPhoneAutofill = {
                                            focusManager.clearFocus()
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showPhoneAutofillSheet = true
                                        },
                                        onPhoneDigitsChange = { raw ->
                                            phoneDigits = raw.filter { it.isDigit() }.take(selectedCountry.expectedDigits)
                                            if (!googleAuthError.isNullOrBlank()) onClearAuthError()
                                        },
                                        onDoneAction = {
                                            focusManager.clearFocus()
                                            if (isPhoneReady && !isSendingOtp) sendOtpCode(isResend = false)
                                        }
                                    )
                                } else {
                                    UsernamePasswordInputs(
                                        usernameInput = usernameInput,
                                        passwordInput = passwordInput,
                                        passwordVisible = passwordVisible,
                                        createAccountMode = createAccountMode,
                                        onUsernameChange = { usernameInput = it.take(64) },
                                        onPasswordChange = { passwordInput = it.take(64) },
                                        onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                                        onToggleCreateMode = { createAccountMode = !createAccountMode },
                                        onDoneAction = {
                                            focusManager.clearFocus()
                                            if (isPasswordReady && !isSigningInAny) {
                                                onPasswordSignInClick(usernameInput, passwordInput, createAccountMode)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Step1OrDivider()

                        Step1TopSocialButtons(
                            isSigningInAny = isSigningInGoogle || isSigningInApple || isSigningInPassword || isSendingOtp,
                            isSigningInGoogle = isSigningInGoogle,
                            isSigningInApple = isSigningInApple,
                            onGoogleSignInClick = {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onGoogleSignInClick()
                            },
                            onAppleSignInClick = {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAppleSignInClick()
                            }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp, bottom = 16.dp)
                    ) {
                        OnboardingVerifyOtpView(
                            formattedFullNumber = formattedFullNumber,
                            otpChannelMode = otpChannelMode,
                            notifStatus = notifStatus,
                            otpInput = otpInput,
                            isSendingOtp = isSendingOtp,
                            countdownResetEpoch = countdownResetEpoch,
                            onOtpChange = { cleaned ->
                                otpInput = cleaned
                                otpError = null
                                if (cleaned.length == 6) {
                                    smsOtpConsentMessage = null
                                }
                            },
                            onChangePhoneClick = {
                                focusManager.clearFocus()
                                isOtpStage = false
                                otpError = null
                            },
                            onRequestNotificationPermission = { perm ->
                                markPermissionRequested(context, perm)
                                runCatching { otpNotifPermLauncher.launch(perm) }
                            },
                            onOpenAppSettings = { PermissionService.openDeviceAppSettings(context) },
                            onResendClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                otpInput = ""
                                sendOtpCode(isResend = true)
                            },
                            onVerifyClick = {
                                focusManager.clearFocus()
                                verifyOtp()
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = if (isImeVisible) 8.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
            ) {
                AnimatedContent(
                    targetState = isOtpStage,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                    label = "step1_cta_stage"
                ) { otpMode ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
                    ) {
                        if (!otpMode) {
                            val isSigningInAny = isSigningInGoogle || isSigningInApple || isSigningInPassword || isSendingOtp
                            val isPhoneReady = phoneDigits.length >= selectedCountry.minDigits
                            val isPasswordReady = usernameInput.trim().length >= 3 && passwordInput.length >= 6
                            val isCurrentFormReady = if (authMethodTab == 0) isPhoneReady else isPasswordReady
                            val isPrimaryEnabled = isCurrentFormReady && !isSigningInAny

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (authMethodTab == 0) {
                                        sendOtpCode(isResend = false)
                                    } else {
                                        onPasswordSignInClick(usernameInput, passwordInput, createAccountMode)
                                    }
                                },
                                enabled = isPrimaryEnabled,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    1.dp,
                                    if (isPrimaryEnabled) OmniThemeColors.primaryAccent else OmniThemeColors.borderSubtle
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OmniThemeColors.primaryAccent,
                                    contentColor = OmniThemeColors.ctaInkDark,
                                    disabledContainerColor = OmniThemeColors.cardSurfaceElevated,
                                    disabledContentColor = OmniThemeColors.textSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCompactHeight) 48.dp else 52.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("send_otp_button")
                            ) {
                                if (isSendingOtp || isSigningInPassword) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = if (isSendingOtp) OmniThemeColors.textPrimary else OmniThemeColors.ctaInkDark,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            when {
                                                isSendingOtp -> R.string.otp_sending
                                                createAccountMode -> R.string.action_creating_account
                                                else -> R.string.action_signing_in
                                            }
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSendingOtp) OmniThemeColors.textPrimary else OmniThemeColors.ctaInkDark
                                    )
                                } else {
                                    val ctaText = stringResource(
                                        when {
                                            authMethodTab == 0 -> R.string.action_send_otp
                                            createAccountMode -> R.string.action_create_account
                                            else -> R.string.action_sign_in
                                        }
                                    )
                                    Text(
                                        text = ctaText,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isPrimaryEnabled) OmniThemeColors.ctaInkDark else OmniThemeColors.textSecondary
                                    )
                                    if (isPrimaryEnabled) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = OmniThemeColors.ctaInkDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            val isOtpReady = otpInput.length == 6 && !isVerifyingOtp
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    verifyOtp()
                                },
                                enabled = isOtpReady,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OmniThemeColors.primaryAccent,
                                    contentColor = OmniThemeColors.ctaInkDark,
                                    disabledContainerColor = OmniThemeColors.disabledSurface,
                                    disabledContentColor = OmniThemeColors.textSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("verify_otp_button")
                            ) {
                                if (isVerifyingOtp) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = OmniThemeColors.ctaInkDark,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.otp_verifying),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = OmniThemeColors.ctaInkDark
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.otp_verify_continue),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isOtpReady) OmniThemeColors.ctaInkDark else OmniThemeColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !isImeVisible,
                    enter = expandVertically(tween(160)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    OmniVoiceLegalFooter(
                        onOpenTermsPrivacy = onOpenTermsPrivacy,
                        showPrivacy = false,
                        showVersion = false,
                        compact = true
                    )
                }
            }
        }
    }
}

@Composable
private fun Step1TopSocialButtons(
    isSigningInAny: Boolean,
    isSigningInGoogle: Boolean,
    isSigningInApple: Boolean,
    onGoogleSignInClick: () -> Unit,
    onAppleSignInClick: () -> Unit
) {
    val googleInteractionSource = remember { MutableInteractionSource() }
    val appleInteractionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Button(
            onClick = onGoogleSignInClick,
            enabled = !isSigningInAny,
            interactionSource = googleInteractionSource,
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            border = BorderStroke(1.dp, OmniThemeColors.googleBlue.copy(alpha = 0.55f)),
            colors = ButtonDefaults.buttonColors(
                containerColor = OmniThemeColors.textPrimary,
                contentColor = DarkInk,
                disabledContainerColor = OmniThemeColors.textPrimary.copy(alpha = 0.7f),
                disabledContentColor = DarkInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .omniPressFeedback(googleInteractionSource)
                .minimumInteractiveComponentSize()
                .testTag("google_signin_button")
        ) {
            if (isSigningInGoogle) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = DarkInk,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Sign in with Google",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                GoogleGMark(modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Sign in with Google",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OutlinedButton(
            onClick = onAppleSignInClick,
            enabled = !isSigningInAny,
            interactionSource = appleInteractionSource,
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            border = BorderStroke(
                1.dp,
                rememberOmni3DBorderBrush(accent = OmniThemeColors.textPrimary.copy(alpha = 0.25f))
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = omniCardSurfaceColor(elevated = true),
                contentColor = OmniThemeColors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .omniPressFeedback(appleInteractionSource)
                .minimumInteractiveComponentSize()
                .testTag("apple_signin_button")
        ) {
            if (isSigningInApple) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = OmniThemeColors.textPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Sign in with Apple",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = OmniThemeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                AppleMark(modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Sign in with Apple",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = OmniThemeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Step1OrDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = OmniThemeColors.borderSubtle)
        Text(
            text = stringResource(R.string.divider_or),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            ),
            color = OmniThemeColors.textSecondary
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = OmniThemeColors.borderSubtle)
    }
}



@Composable
private fun PhoneCredentialInputs(
    selectedCountry: CountryDialOption,
    phoneDigits: String,
    isPhoneReady: Boolean,
    phoneFocusRequester: FocusRequester,
    onOpenCountryPicker: () -> Unit,
    onPhoneFieldTapped: () -> Unit,
    onOpenPhoneAutofill: () -> Unit,
    onPhoneDigitsChange: (String) -> Unit,
    onDoneAction: () -> Unit
) {
    val phoneInteractionSource = remember { MutableInteractionSource() }
    LaunchedEffect(phoneInteractionSource) {
        phoneInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                onPhoneFieldTapped()
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.label_mobile_number),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.35.sp
            ),
            color = OffWhitePrimary
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = ObsidianBg,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.clickable(onClick = onOpenCountryPicker)
        ) {
            Text(
                text = selectedCountry.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                color = CyberMint,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianBg,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .heightIn(min = 56.dp)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenCountryPicker)
                .testTag("country_code_selector")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = selectedCountry.iso,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.sp
                    ),
                    color = CyberMint
                )
                Text(
                    text = selectedCountry.dialCode,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp
                    ),
                    color = OffWhitePrimary
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Choose country code",
                    tint = CoolGraySecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        OutlinedTextField(
            value = phoneDigits,
            onValueChange = onPhoneDigitsChange,
            interactionSource = phoneInteractionSource,
            placeholder = {
                Text(
                    text = selectedCountry.placeholderMask,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.6.sp
                    ),
                    color = CoolGraySecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            },
            trailingIcon = {
                IconButton(
                    onClick = onOpenPhoneAutofill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("phone_autofill_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContactPhone,
                        contentDescription = "Choose a phone number",
                        tint = OmniThemeColors.googleBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp
            ),
            visualTransformation = SpacedPhoneVisualTransformation(selectedCountry.splitGroups),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDoneAction() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberMint,
                unfocusedBorderColor = SlateBorder,
                focusedTextColor = OffWhitePrimary,
                unfocusedTextColor = OffWhitePrimary,
                cursorColor = CyberMint,
                focusedContainerColor = ObsidianBg,
                unfocusedContainerColor = ObsidianBg
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(phoneFocusRequester)
                .testTag("onboarding_phone_input")
        )
    }

    val digitProgress by animateFloatAsState(
        targetValue = (phoneDigits.length.toFloat() / selectedCountry.expectedDigits.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(180),
        label = "digit_progress"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(SlateBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(digitProgress)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isPhoneReady) CyberMint else CyberMint.copy(alpha = 0.72f))
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.digits_progress_format,
                    phoneDigits.length,
                    selectedCountry.expectedDigits
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    letterSpacing = 0.15.sp
                ),
                color = if (isPhoneReady) CyberMint else CoolGraySecondary
            )
            if (isPhoneReady) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = CyberMint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.status_ready),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.15.sp
                        ),
                        color = CyberMint
                    )
                }
            }
        }
    }
}

@Composable
private fun UsernamePasswordInputs(
    usernameInput: String,
    passwordInput: String,
    passwordVisible: Boolean,
    createAccountMode: Boolean,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onToggleCreateMode: () -> Unit,
    onDoneAction: () -> Unit
) {
    OutlinedTextField(
        value = usernameInput,
        onValueChange = onUsernameChange,
        placeholder = {
            Text(
                text = stringResource(R.string.label_username_email),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.15.sp
                ),
                color = CoolGraySecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.15.sp
        ),
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = if (usernameInput.trim().length >= 3) CyberMint else CoolGraySecondary,
                modifier = Modifier.size(20.dp)
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberMint,
            unfocusedBorderColor = SlateBorder,
            focusedTextColor = OffWhitePrimary,
            unfocusedTextColor = OffWhitePrimary,
            cursorColor = CyberMint,
            focusedContainerColor = ObsidianBg,
            unfocusedContainerColor = ObsidianBg
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_username_input")
    )

    OutlinedTextField(
        value = passwordInput,
        onValueChange = onPasswordChange,
        placeholder = {
            Text(
                text = stringResource(R.string.label_password),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.15.sp
                ),
                color = CoolGraySecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.15.sp
        ),
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (passwordInput.length >= 6) CyberMint else CoolGraySecondary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            IconButton(
                onClick = onTogglePasswordVisible,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    tint = CoolGraySecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDoneAction() }),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberMint,
            unfocusedBorderColor = SlateBorder,
            focusedTextColor = OffWhitePrimary,
            unfocusedTextColor = OffWhitePrimary,
            cursorColor = CyberMint,
            focusedContainerColor = ObsidianBg,
            unfocusedContainerColor = ObsidianBg
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_password_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(
                if (passwordInput.length >= 6) R.string.password_ready else R.string.password_min_chars
            ),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.15.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (passwordInput.length >= 6) CyberMint else CoolGraySecondary
        )
        Text(
            text = stringResource(
                if (createAccountMode) R.string.toggle_have_account_signin else R.string.toggle_new_user_create
            ),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = ChampagneGold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleCreateMode)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("toggle_create_account_mode")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryPickerSheet(
    selectedIso: String,
    onSelectCountry: (CountryDialOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSlateSurface,
        contentColor = OffWhitePrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = CyberMint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Select Country",
                    style = MaterialTheme.typography.titleLarge,
                    color = OffWhitePrimary
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(internationalDialOptions, key = { it.iso }) { country ->
                    val isCurrent = country.iso == selectedIso
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) CyberMint.copy(alpha = 0.14f) else ObsidianBg,
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) CyberMint else SlateBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectCountry(country) }
                            .testTag("country_option_${country.iso}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) CyberMint.copy(alpha = 0.2f) else DarkSlateElevated,
                                border = BorderStroke(1.dp, if (isCurrent) CyberMint else SlateBorder),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = country.iso,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCurrent) CyberMint else ChampagneGold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = country.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffWhitePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${country.dialCode} ${country.placeholderMask}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolGraySecondary
                                )
                            }
                            Text(
                                text = country.dialCode,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) CyberMint else OffWhitePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

internal data class PhoneAutofillOption(
    val id: String,
    val e164Phone: String,
    val displayPhone: String
)

internal fun buildSelectablePhoneAutofillOption(initialPhone: String): PhoneAutofillOption {
    val trimmed = initialPhone.trim()
    if (trimmed.isNotEmpty()) {
        val (country, digits) = parseInitialCountryAndDigits(trimmed)
        if (digits.length >= country.minDigits) {
            return PhoneAutofillOption(
                id = "primary",
                e164Phone = "${country.dialCode}$digits",
                displayPhone = "${country.dialCode} ${formatSpacedDigits(digits, country.splitGroups)}"
            )
        }
    }
    return PhoneAutofillOption(
        id = "primary",
        e164Phone = "+919876543210",
        displayPhone = "+91 98765 43210"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GooglePhonePickerBottomSheet(
    option: PhoneAutofillOption,
    onSelectOption: (PhoneAutofillOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = DarkSlateSurface,
        contentColor = OffWhitePrimary,
        modifier = Modifier.testTag("google_phone_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = OmniThemeColors.textPrimary,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("phone_autofill_google_icon")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleGMark(modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("phone_autofill_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = CoolGraySecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Choose a phone number",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp
                    ),
                    color = OffWhitePrimary
                )
                Text(
                    text = "To continue, Google will share your phone number with ${stringResource(R.string.app_name)}.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    ),
                    color = CoolGraySecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectOption(option) }
                    .testTag("phone_autofill_option_primary")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = OmniThemeColors.googleBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = option.displayPhone,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.5.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = OffWhitePrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))

            Text(
                text = "You can manage your phone numbers in your device's Google settings.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                color = CoolGraySecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoogleSmsOtpPromptBottomSheet(
    messagePreview: String,
    onDeny: () -> Unit,
    onAllow: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDeny,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = DarkSlateSurface,
        contentColor = OffWhitePrimary,
        modifier = Modifier.testTag("sms_otp_consent_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = OmniThemeColors.textPrimary,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleGMark(modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    text = "SMS Verification",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = CoolGraySecondary
                )
            }

            Text(
                text = "Allow ${stringResource(R.string.app_name)} to read the message below and enter the code?",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.5.sp,
                    lineHeight = 23.sp
                ),
                color = OffWhitePrimary
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = OmniThemeColors.googleBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Messages",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = OmniThemeColors.googleBlue
                        )
                    }
                    Text(
                        text = messagePreview,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = OffWhitePrimary.copy(alpha = 0.92f),
                        modifier = Modifier.testTag("sms_otp_preview_message")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDeny,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, SlateBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = OffWhitePrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sms_otp_deny_button")
                ) {
                    Text(
                        text = "Deny",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    )
                }
                Button(
                    onClick = onAllow,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OmniThemeColors.googleBlue,
                        contentColor = OmniThemeColors.ctaInkDark
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sms_otp_allow_button")
                ) {
                    Text(
                        text = "Allow",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = OmniThemeColors.ctaInkDark
                    )
                }
            }
        }
    }
}
