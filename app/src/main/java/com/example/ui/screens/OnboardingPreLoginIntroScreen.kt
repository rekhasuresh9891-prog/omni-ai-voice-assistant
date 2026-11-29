package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.Omni3DCharacterStage
import com.example.ui.components.Omni3DIntroBeat
import com.example.ui.components.omniMidnightBackdrop
import com.example.ui.components.rememberOmni3DBorderBrush
import com.example.ui.theme.OmniThemeColors
import kotlinx.coroutines.delay
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val ObsidianCard get() = Color(0xFF0D1016)
private val ObsidianCardElevated get() = Color(0xFF141822)
private val ObsidianSubtleChip get() = Color(0xFF171B26)
private val CrispWhite get() = OmniThemeColors.textPrimary
private val SilverMuted get() = OmniThemeColors.textSecondary
private val FocalMint get() = OmniThemeColors.primaryAccent
private val FocalMintPressed get() = OmniThemeColors.primaryAccentPressed
private val FocalMintHover get() = OmniThemeColors.primaryAccentHover
private val CtaInkDark get() = OmniThemeColors.ctaInkDark
private val DeclineRed get() = OmniThemeColors.dangerAccent
private val DeclineSurface get() = OmniThemeColors.dangerSurface
private val AcceptSurface get() = OmniThemeColors.acceptSurface

/**
 * Original First-Screen 3D Animated Character Introduction for "Omni AI Assistant".
 * - Pure deep black base (#000000 - #05070A) with crisp white/silver typography.
 * - Targeted subtle lighting accents strictly on the 3D character, active beat focal card, and primary CTA.
 * - Step-by-step interactive introduction (Greeting -> Multilingual Voice -> Call Screening & Summary)
 *   before transitioning cleanly into Sign-In / Login, Dialer, Live Call, and Call Summary.
 */
@Composable
internal fun OnboardingPreLoginIntroScreen(
    isSpeakingAudio: Boolean = false,
    onSpeakResponse: (String) -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    onSetupAssistantClick: () -> Unit,
    onOpenTermsPrivacy: (focusPrivacy: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    var beatIndex by rememberSaveable { mutableIntStateOf(0) }
    var userInteracted by rememberSaveable { mutableStateOf(false) }

    val beats = remember { Omni3DIntroBeat.entries }
    val currentBeat = beats[beatIndex.coerceIn(0, beats.lastIndex)]

    // Gentle auto-showcase across the 3 intro beats until the user interacts
    LaunchedEffect(userInteracted, isImeVisible) {
        if (!userInteracted && !isImeVisible) {
            while (!userInteracted && !isImeVisible) {
                delay(4800L)
                if (!userInteracted && !isImeVisible) {
                    beatIndex = (beatIndex + 1) % beats.size
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .omniMidnightBackdrop(showOrbs = false)
    ) {
        val compact = maxHeight < 660.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimal Top Bar: Brand Eyebrow + Speaking Indicator / Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(FocalMint)
                        )
                        Text(
                            text = "OMNI AI VOICE ASSISTANT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.75.sp
                            ),
                            color = CrispWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = isSpeakingAudio,
                        enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.9f),
                        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f)
                    ) {
                        LiveSpeakingStatusBadge(compact = compact)
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStopSpeaking()
                                onSetupAssistantClick()
                            }
                            .testTag("intro_skip_button")
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = SilverMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 2. Scroll-safe Middle Stage: Original 3D Animated Character + Step Narrative Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = if (compact) 4.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                AnimatedVisibility(
                    visible = !isImeVisible,
                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    Omni3DCharacterStage(
                        beat = currentBeat,
                        isSpeakingAudio = isSpeakingAudio,
                        compact = compact,
                        onTapCharacter = {
                            userInteracted = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val phrase = when (currentBeat) {
                                Omni3DIntroBeat.GREETING ->
                                    "Hello! I am Omni AI Voice Assistant, your real-time voice guardian and translator."
                                Omni3DIntroBeat.TRANSLATING ->
                                    "I translate live calls naturally between English, Tamil, Hindi, and thirty global languages."
                                Omni3DIntroBeat.SCREENING ->
                                    "I screen unknown calls, show why they are calling, and summarize every conversation."
                            }
                            onSpeakResponse(phrase)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

                AnimatedContent(
                    targetState = currentBeat,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        (slideInHorizontally(
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) { w -> if (forward) w / 6 else -w / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(200)
                            ) { w -> if (forward) -w / 8 else w / 8 } + fadeOut(tween(160)))
                    },
                    label = "intro_beat_narrative"
                ) { beat ->
                    when (beat) {
                        Omni3DIntroBeat.GREETING -> IntroGreetingBeatContent(
                            compact = compact,
                            onHearGreeting = {
                                userInteracted = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSpeakResponse("Hello! I am Omni AI Voice Assistant, ready to translate and protect your calls.")
                            }
                        )

                        Omni3DIntroBeat.TRANSLATING -> IntroTranslationBeatContent(
                            compact = compact,
                            onPreviewTranslation = {
                                userInteracted = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSpeakResponse("Vanakkam! I am translating your call live in real time.")
                            }
                        )

                        Omni3DIntroBeat.SCREENING -> IntroScreeningBeatContent(
                            compact = compact,
                            onUserInteract = { userInteracted = true },
                            onSpeakResponse = { line ->
                                userInteracted = true
                                onSpeakResponse(line)
                            },
                            onStopSpeaking = {
                                userInteracted = true
                                onStopSpeaking()
                            }
                        )
                    }
                }
            }

            // 3. Step Controls + Persistent Primary CTA + Legal Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = if (compact || isImeVisible) 2.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp)
            ) {
                IntroBeatNavigationRow(
                    currentIndex = beatIndex,
                    totalCount = beats.size,
                    onSelectStep = { idx ->
                        userInteracted = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        beatIndex = idx
                    },
                    onPrev = {
                        userInteracted = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        beatIndex = (beatIndex - 1).coerceAtLeast(0)
                    },
                    onNext = {
                        userInteracted = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        beatIndex = (beatIndex + 1).coerceAtMost(beats.lastIndex)
                    }
                )

                SetupAssistantCtaButton(
                    compact = compact,
                    onClick = {
                        focusManager.clearFocus()
                        onStopSpeaking()
                        onSetupAssistantClick()
                    }
                )

                AnimatedVisibility(
                    visible = !isImeVisible,
                    enter = expandVertically(tween(160)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ai_disclaimer_message),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.sp
                            ),
                            color = SilverMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("intro_ai_disclaimer")
                        )
                        PreLoginLegalLine(
                            onOpenTerms = { onOpenTermsPrivacy(false) },
                            onOpenPrivacy = { onOpenTermsPrivacy(true) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntroGreetingBeatContent(
    compact: Boolean,
    onHearGreeting: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("intro_beat_greeting"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 23.sp else 27.sp,
                lineHeight = if (compact) 28.sp else 33.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            ),
            color = CrispWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Your real-time voice guardian & multilingual call companion.",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 13.sp else 14.5.sp,
                lineHeight = 20.sp
            ),
            color = SilverMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // Interactive Audio Preview Pill (targeted subtle mint accent on interactive focal button)
        Surface(
            shape = RoundedCornerShape(50),
            color = ObsidianCardElevated,
            border = BorderStroke(1.dp, FocalMint.copy(alpha = 0.65f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onHearGreeting)
                .testTag("intro_greet_audio_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = FocalMint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Hear Omni Greet",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = CrispWhite
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IntroCapabilityChip(
                icon = Icons.Rounded.Translate,
                label = "Live Translation",
                accent = Color(0xFF60A5FA)
            )
            IntroCapabilityChip(
                icon = Icons.Rounded.Shield,
                label = "Call Screening",
                accent = FocalMint
            )
            IntroCapabilityChip(
                icon = Icons.Rounded.GraphicEq,
                label = "Call Summary",
                accent = Color(0xFF5EEAD4)
            )
        }
    }
}

@Composable
private fun IntroCapabilityChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ObsidianCard,
        border = BorderStroke(1.dp, Color(0x26FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = CrispWhite
            )
        }
    }
}

@Composable
private fun IntroTranslationBeatContent(
    compact: Boolean,
    onPreviewTranslation: () -> Unit
) {
    val blueFocal = Color(0xFF60A5FA)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("intro_beat_translating"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        Text(
            text = "Live Multilingual Voice",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 22.sp else 25.sp,
                lineHeight = if (compact) 27.sp else 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            ),
            color = CrispWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Speak naturally across English, Tamil, Hindi & 30+ global languages.",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 13.sp else 14.sp,
                lineHeight = 20.sp
            ),
            color = SilverMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, rememberOmni3DBorderBrush(accent = blueFocal, active = true)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianSubtleChip,
                        border = BorderStroke(1.dp, blueFocal.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "English ↔ Tamil / Hindi",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CrispWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = blueFocal.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, blueFocal.copy(alpha = 0.60f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPreviewTranslation)
                            .testTag("intro_translate_sample_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Listen to translation sample",
                                tint = blueFocal,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Listen",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = CrispWhite
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "\"Hello, I am waiting at the main gate.\"",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = CrispWhite
                    )
                    Text(
                        text = "Tamil: \"Vanakkam — I am waiting at the main gate.\"",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = blueFocal
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroScreeningBeatContent(
    compact: Boolean,
    onUserInteract: () -> Unit,
    onSpeakResponse: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var callDecisionFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(callDecisionFeedback) {
        if (callDecisionFeedback != null) {
            delay(1300L)
            callDecisionFeedback = null
        }
    }
    val incomingSummarySpeech = stringResource(R.string.intro_turn1_source)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("intro_beat_screening"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
    ) {
        Text(
            text = "Screen Calls & Summarize",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 21.sp else 24.sp,
                lineHeight = if (compact) 26.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            ),
            color = CrispWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Know why someone is calling, reply in one tap, and get instant call summaries.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 12.5.sp else 13.5.sp,
                lineHeight = 18.sp
            ),
            color = SilverMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        // Clean Obsidian Interactive Screening Card (NO phone bezel mockup)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, rememberOmni3DBorderBrush(accent = FocalMint, active = true)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("intro_showcase_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = if (compact) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
            ) {
                // Header row: Caller info + Decline / Accept focal buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoldRupeeCoinIcon(modifier = Modifier.size(32.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IncomingRadarPulseDot(modifier = Modifier.size(9.dp))
                                Text(
                                    text = stringResource(R.string.intro_caller_name),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    ),
                                    color = CrispWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = stringResource(R.string.intro_caller_meta),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = SilverMuted,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TactilePhoneCallButton(
                            isAccept = false,
                            compact = true,
                            isHighlighted = callDecisionFeedback == "decline",
                            onClick = {
                                onUserInteract()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                callDecisionFeedback = "decline"
                                onStopSpeaking()
                            },
                            testTag = "intro_decline_call_button"
                        )
                        TactilePhoneCallButton(
                            isAccept = true,
                            compact = true,
                            isHighlighted = callDecisionFeedback == "accept",
                            onClick = {
                                onUserInteract()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                callDecisionFeedback = "accept"
                                onSpeakResponse("Call connected. $incomingSummarySpeech")
                            },
                            testTag = "intro_accept_call_button"
                        )
                    }
                }

                // Live Screening Summary Reveal Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, FocalMint.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        LoanSummaryRevealText(
                            summaryText = incomingSummarySpeech,
                            compact = compact
                        )
                    }
                }

                IntroQuickReplyPanel(
                    compact = compact,
                    onUserInteract = onUserInteract,
                    onSpeakResponse = onSpeakResponse
                )
            }
        }
    }
}

@Composable
private fun IntroBeatNavigationRow(
    currentIndex: Int,
    totalCount: Int,
    onSelectStep: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (currentIndex > 0) {
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianCard,
                border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onPrev)
                    .testTag("intro_prev_step_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Previous intro step",
                        tint = SilverMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CrispWhite
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.width(68.dp))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until totalCount) {
                val active = idx == currentIndex
                val dotColor by animateColorAsState(
                    targetValue = if (active) FocalMint else Color(0x38FFFFFF),
                    animationSpec = tween(220),
                    label = "intro_dot_color_$idx"
                )
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(if (active) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable { onSelectStep(idx) }
                        .testTag("intro_step_dot_$idx")
                )
            }
        }

        if (currentIndex < totalCount - 1) {
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianCardElevated,
                border = BorderStroke(1.dp, FocalMint.copy(alpha = 0.50f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onNext)
                    .testTag("intro_next_step_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Next",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CrispWhite
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Next intro step",
                        tint = FocalMint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.width(68.dp))
        }
    }
}

@Composable
private fun LiveSpeakingStatusBadge(compact: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ObsidianCardElevated,
        border = BorderStroke(1.dp, FocalMint.copy(alpha = 0.72f)),
        modifier = Modifier.testTag("intro_speaking_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SpeakingSoundwaveCanvas(
                modifier = Modifier
                    .width(14.dp)
                    .height(10.dp)
            )
            Text(
                text = stringResource(R.string.intro_speaking_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = FocalMint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpeakingSoundwaveCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "intro_speaking_wave")
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "intro_speaking_phase"
    )
    Canvas(modifier = modifier) {
        val phase = phaseState.value
        val barCount = 4
        val gap = size.width * 0.14f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val h = size.height * (0.28f + 0.72f * abs(sin(phase + i * 0.9f)))
            drawRoundRect(
                color = FocalMint,
                topLeft = Offset(i * (barW + gap), (size.height - h) * 0.5f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}

@Composable
private fun IncomingRadarPulseDot(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "radar_dot_pulse")
    val normalizedState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_dot_progress"
    )
    Canvas(modifier = modifier) {
        val normalized = normalizedState.value
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f
        drawCircle(
            color = FocalMint.copy(alpha = (1f - normalized) * 0.65f),
            radius = maxRadius * (0.45f + 0.55f * normalized),
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
        )
        drawCircle(
            color = FocalMint,
            radius = maxRadius * 0.44f,
            center = center
        )
    }
}

@Composable
private fun TactilePhoneCallButton(
    isAccept: Boolean,
    compact: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isHovered || isHighlighted -> 1.07f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "call_btn_scale"
    )

    val containerBg = if (isAccept) AcceptSurface else DeclineSurface
    val borderStrokeColor = if (isAccept) FocalMint.copy(alpha = 0.78f) else DeclineRed.copy(alpha = 0.72f)
    val iconTint = if (isAccept) FocalMint else DeclineRed

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(if (compact) 38.dp else 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerBg)
            .border(1.1.dp, borderStrokeColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = iconTint),
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (isAccept) Icons.Rounded.Call else Icons.Rounded.CallEnd,
            contentDescription = stringResource(
                if (isAccept) R.string.intro_accept_call_cd else R.string.intro_decline_call_cd
            ),
            tint = iconTint,
            modifier = Modifier.size(if (compact) 17.dp else 19.dp)
        )
    }
}

@Composable
private fun GoldRupeeCoinIcon(modifier: Modifier = Modifier) {
    val goldBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                OmniThemeColors.coinGoldLight,
                OmniThemeColors.coinGoldMid,
                OmniThemeColors.coinGoldDark
            )
        )
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(goldBrush)
            .border(1.2.dp, OmniThemeColors.coinGoldRim, CircleShape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize(0.76f)
                .clip(CircleShape)
                .border(0.8.dp, OmniThemeColors.coinGoldInk.copy(alpha = 0.55f), CircleShape)
        ) {
            Text(
                text = "₹",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = OmniThemeColors.coinGoldInk
            )
        }
    }
}

@Composable
private fun LoanSummaryRevealText(
    summaryText: String,
    compact: Boolean
) {
    val boundaries = remember(summaryText) { computeGraphemeEndIndices(summaryText) }
    var visibleCount by remember(summaryText) { mutableIntStateOf(0) }

    LaunchedEffect(summaryText, boundaries) {
        visibleCount = 0
        delay(90L)
        for (i in 1..boundaries.size) {
            visibleCount = i
            delay(18L)
        }
    }

    val isTyping = visibleCount in 1 until boundaries.size
    val displaySlice = remember(summaryText, boundaries, visibleCount, isTyping) {
        val endIdx = boundaries.getOrElse(visibleCount - 1) { 0 }
        val slice = if (visibleCount <= 0) "" else summaryText.substring(0, endIdx)
        if (isTyping) "$slice|" else slice
    }

    val summaryStyle = MaterialTheme.typography.titleMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = if (compact) 13.sp else 14.sp,
        lineHeight = if (compact) 17.sp else 19.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = summaryText,
            style = summaryStyle,
            color = Color.Transparent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = displaySlice,
            style = summaryStyle,
            color = CrispWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun computeGraphemeEndIndices(text: String): List<Int> {
    if (text.isEmpty()) return emptyList()
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(text)
    val boundaries = ArrayList<Int>(text.length)
    iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        boundaries.add(end)
        end = iterator.next()
    }
    return boundaries
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntroQuickReplyPanel(
    compact: Boolean,
    onUserInteract: () -> Unit,
    onSpeakResponse: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val replyChip1 = stringResource(R.string.intro_reply_chip_1)
    val replyChip2 = stringResource(R.string.intro_reply_chip_2)
    val replyChip3 = stringResource(R.string.intro_reply_chip_3)
    val defaultDraft = stringResource(R.string.intro_reply_default_draft)
    val replyLabels = remember(replyChip1, replyChip2, replyChip3) {
        listOf(replyChip1, replyChip2, replyChip3)
    }

    var selectedChipIndex by rememberSaveable { mutableIntStateOf(-1) }
    var replyDraft by rememberSaveable(defaultDraft) { mutableStateOf(defaultDraft) }
    var sentFeedbackVisible by remember { mutableStateOf(false) }

    val inputInteractionSource = remember { MutableInteractionSource() }
    val isInputFocused by inputInteractionSource.collectIsFocusedAsState()

    LaunchedEffect(sentFeedbackVisible) {
        if (sentFeedbackVisible) {
            delay(1400L)
            sentFeedbackVisible = false
        }
    }

    val submitReply = {
        if (replyDraft.isNotBlank()) {
            onUserInteract()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            focusManager.clearFocus()
            sentFeedbackVisible = true
            onSpeakResponse(replyDraft)
        }
    }

    val sendInteractionSource = remember { MutableInteractionSource() }
    val sendPressed by sendInteractionSource.collectIsPressedAsState()
    val sendHovered by sendInteractionSource.collectIsHoveredAsState()

    val sendScale by animateFloatAsState(
        targetValue = when {
            sendPressed -> 0.90f
            sendHovered -> 1.07f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "send_btn_scale"
    )
    val sendBgColor by animateColorAsState(
        targetValue = when {
            sendPressed -> FocalMintPressed
            sendHovered -> FocalMintHover
            else -> FocalMint
        },
        animationSpec = tween(120),
        label = "send_btn_color"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            replyLabels.forEachIndexed { idx, chipLabel ->
                val isSelected = selectedChipIndex == idx && replyDraft.equals(chipLabel, ignoreCase = true)
                val chipInteraction = remember(idx) { MutableInteractionSource() }
                val isChipPressed by chipInteraction.collectIsPressedAsState()
                val isChipHovered by chipInteraction.collectIsHoveredAsState()

                val chipScale by animateFloatAsState(
                    targetValue = when {
                        isChipPressed -> 0.95f
                        isChipHovered -> 1.03f
                        else -> 1f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "intro_chip_scale_$idx"
                )
                val chipBg by animateColorAsState(
                    targetValue = when {
                        isSelected -> Color(0xFF132620)
                        isChipHovered -> ObsidianCardElevated
                        else -> ObsidianSubtleChip
                    },
                    animationSpec = tween(130),
                    label = "intro_chip_bg_$idx"
                )
                val chipBorderColor = when {
                    isSelected -> FocalMint
                    isChipHovered || isChipPressed -> Color(0x66FFFFFF)
                    else -> Color(0x28FFFFFF)
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = chipBg,
                    border = BorderStroke(if (isSelected) 1.2.dp else 0.9.dp, chipBorderColor),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = chipScale
                            scaleY = chipScale
                        }
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = chipInteraction,
                            indication = ripple(bounded = true, color = FocalMint)
                        ) {
                            onUserInteract()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedChipIndex = idx
                            replyDraft = chipLabel
                            sentFeedbackVisible = false
                            onSpeakResponse(chipLabel)
                        }
                        .testTag("intro_quick_reply_$idx")
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = if (compact) 10.sp else 10.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) FocalMint else CrispWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val inputBorderColor by animateColorAsState(
                targetValue = if (sentFeedbackVisible || isInputFocused) {
                    FocalMint
                } else {
                    Color(0x38FFFFFF)
                },
                animationSpec = tween(140),
                label = "reply_input_border"
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianCardElevated,
                border = BorderStroke(1.dp, inputBorderColor),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        if (replyDraft.isEmpty()) {
                            Text(
                                text = stringResource(R.string.intro_reply_placeholder),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.5.sp
                                ),
                                color = SilverMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = replyDraft,
                            onValueChange = { updated ->
                                onUserInteract()
                                replyDraft = updated.take(64)
                                selectedChipIndex = replyLabels.indexOfFirst {
                                    it.equals(replyDraft, ignoreCase = true)
                                }
                                sentFeedbackVisible = false
                            },
                            singleLine = true,
                            interactionSource = inputInteractionSource,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (sentFeedbackVisible) FocalMint else CrispWhite
                            ),
                            cursorBrush = SolidColor(FocalMint),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitReply() }),
                            modifier = Modifier.testTag("intro_reply_input")
                        )
                    }

                    if (!isInputFocused && replyDraft.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(2.dp))
                        BlinkingElectricCursorBar()
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = sendBgColor,
                modifier = Modifier
                    .size(if (compact) 30.dp else 33.dp)
                    .graphicsLayer {
                        scaleX = sendScale
                        scaleY = sendScale
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = sendInteractionSource,
                        indication = ripple(bounded = true, color = CtaInkDark),
                        enabled = replyDraft.isNotBlank()
                    ) { submitReply() }
                    .testTag("intro_quick_reply_send")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = sentFeedbackVisible,
                        transitionSpec = {
                            (scaleIn(tween(160), initialScale = 0.72f) + fadeIn(tween(140))) togetherWith
                                (scaleOut(tween(120), targetScale = 0.72f) + fadeOut(tween(110)))
                        },
                        label = "send_icon_transition"
                    ) { sent ->
                        Icon(
                            imageVector = if (sent) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(
                                if (sent) R.string.intro_reply_sent_hint else R.string.intro_quick_replies_label
                            ),
                            tint = CtaInkDark,
                            modifier = Modifier.size(if (compact) 14.dp else 15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlinkingElectricCursorBar() {
    val transition = rememberInfiniteTransition(label = "intro_cursor_blink")
    val alphaState = transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )
    Canvas(
        modifier = Modifier
            .width(1.6.dp)
            .height(13.dp)
    ) {
        drawRoundRect(
            color = FocalMint.copy(alpha = alphaState.value),
            cornerRadius = CornerRadius(1f, 1f)
        )
    }
}

@Composable
private fun SetupAssistantCtaButton(
    compact: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.97f
            isHovered -> 1.015f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cta_press_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            isPressed -> FocalMintPressed
            isHovered -> FocalMintHover
            else -> FocalMint
        },
        animationSpec = tween(120),
        label = "cta_container_color"
    )

    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = CtaInkDark
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 48.dp else 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .testTag("intro_setup_assistant_button")
    ) {
        Text(
            text = stringResource(R.string.intro_cta_setup),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.15.sp
            ),
            color = CtaInkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = CtaInkDark,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PreLoginLegalLine(
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val prefix = stringResource(R.string.intro_legal_prefix).trim()
    val terms = stringResource(R.string.terms_conditions_label).trim()
    val andWord = stringResource(R.string.intro_legal_and).trim()
    val privacy = stringResource(R.string.privacy_statement_label).trim()
    val suffix = stringResource(R.string.intro_legal_suffix).trim()

    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = FocalMint,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.Underline
        )
    )

    val legalAnnotated = remember(prefix, terms, andWord, privacy, suffix) {
        buildAnnotatedString {
            append(prefix)
            append(" ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = "terms",
                    styles = linkStyles,
                    linkInteractionListener = { onOpenTerms() }
                )
            ) {
                append(terms)
            }
            append(" ")
            append(andWord)
            append(" ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = "privacy",
                    styles = linkStyles,
                    linkInteractionListener = { onOpenPrivacy() }
                )
            ) {
                append(privacy)
            }
            if (suffix.isNotEmpty()) {
                append(" ")
                append(suffix)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .testTag("intro_terms_privacy_link")
    ) {
        Text(
            text = legalAnnotated,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                letterSpacing = 0.1.sp
            ),
            color = SilverMuted,
            textAlign = TextAlign.Center
        )
    }
}
