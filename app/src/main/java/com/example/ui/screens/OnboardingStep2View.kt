package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarGender
import com.example.data.GeminiVoiceCatalog
import com.example.data.GeminiVoiceOption
import com.example.data.TamilVoicePersona
import com.example.data.VoiceTone
import com.example.ui.components.OmniMultiAccentPalette
import com.example.ui.components.omniCardElevation
import com.example.ui.components.omniCardSurfaceColor
import com.example.ui.components.omniPressFeedback
import com.example.ui.components.rememberOmni3DBorderBrush
import com.example.ui.components.rememberOmniSpecularSheen
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val ElectricMint = OmniThemeColors.primaryAccent
private val GoogleBlue = OmniThemeColors.googleBlue
private val WarmAmber = OmniThemeColors.warningAccent
private val VibrantCoral = OmniThemeColors.googleCoral
private val DarkInk = OmniThemeColors.ctaInkDark
private val GlassCardBg get() = OmniThemeColors.cardSurface
private val GlassCardElevated get() = OmniThemeColors.cardSurfaceElevated
private val SpecularBorder = Color(0x3DFFFFFF)
private val TextWhite = Color(0xFFFFFFFF)
private val TextMuted = Color(0xFFC8D0DC)

/**
 * Screen 3 (Step 2 of 5 — Voice & Persona setup):
 * Ultra-clean international flagship mobile standard matching Screen 1's pure OLED Black + Mint aesthetic:
 * 1. Header: "Step 2 of 5", bold white title "Personalize Your AI", clean subtitle "Enter your name and preview your assistant's voice".
 * 2. Name Input: One sleek dark glass pill input box for user's name with crisp Mint focus border.
 * 3. Voice Selection (Hero Section): Two large, spacious side-by-side glass cards ("Female" and "Male")
 *    with high-resolution circular portraits, subtle specular 1px borders, and a prominent full-width Mint "▶ Voice" button.
 * 4. "Choose a voice →" button: Opens full, clearly visible "Choose a voice" modal/screen immediately.
 * 5. Bottom CTA: One full-width Mint "Continue" pill button anchored cleanly at bottom with generous dark breathing room.
 */
@Composable
internal fun Step2PersonalizationScreen(
    initialName: String,
    initialAvatar: AvatarGender,
    initialVoiceTone: VoiceTone = VoiceTone.NATURAL_CALM,
    initialTamilPersona: TamilVoicePersona = TamilVoicePersona.DIYA,
    initialCustomPersonaName: String = "",
    initialPitchScale: Float = 1.0f,
    previewingTamilVoiceId: String? = null,
    onPreviewVoice: (VoiceTone, TamilVoicePersona, Float, String, String) -> Unit = { _, _, _, _, _ -> },
    onStopPreview: () -> Unit = {},
    onContinue: (String, AvatarGender, VoiceTone, TamilVoicePersona, Float, String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    var lastTapTimestamp by remember { mutableLongStateOf(0L) }
    fun debouncedClick(action: () -> Unit) {
        val now = System.currentTimeMillis()
        if (now - lastTapTimestamp > 250L) {
            lastTapTimestamp = now
            action()
        }
    }

    var name by rememberSaveable {
        mutableStateOf(
            if (initialName.isNotBlank() && initialName.trim() != "Omni User") initialName.trim() else ""
        )
    }
    var selectedAvatar by rememberSaveable { mutableStateOf(initialAvatar) }
    var localPlayingVoiceId by remember { mutableStateOf<String?>(null) }

    // Chosen voice from the 11 Gemini Voice Catalog
    var selectedVoiceOptionName by rememberSaveable {
        mutableStateOf(
            initialCustomPersonaName.ifEmpty {
                if (initialAvatar == AvatarGender.FEMALE) "Glow" else "Dipper"
            }
        )
    }

    // Modal state for the full, clearly visible "Choose a voice" screen
    var showVoiceSelectorModal by remember { mutableStateOf(false) }

    val femaleVoice = rememberSaveable {
        if (initialTamilPersona.gender == AvatarGender.FEMALE) initialTamilPersona else TamilVoicePersona.DIYA
    }
    val maleVoice = rememberSaveable {
        if (initialTamilPersona.gender == AvatarGender.MALE) initialTamilPersona else TamilVoicePersona.ARJUN
    }

    LaunchedEffect(localPlayingVoiceId) {
        if (localPlayingVoiceId != null) {
            delay(4500L)
            localPlayingVoiceId = null
        }
    }

    val activeVoiceOption = GeminiVoiceCatalog.firstOrNull {
        it.name.equals(selectedVoiceOptionName, ignoreCase = true)
    }
    val activeTamilPersona = activeVoiceOption?.persona
        ?: if (selectedAvatar == AvatarGender.FEMALE) femaleVoice else maleVoice
    val activeVoiceTone = activeVoiceOption?.tone ?: initialVoiceTone
    val activePitchScale = activeVoiceOption?.pitch ?: initialPitchScale
    val trimmedName = name.trim()

    val themeColors = OmniVoiceThemeTokens.colors
    // Back button closes voice selector if open
    BackHandler(enabled = showVoiceSelectorModal) {
        onStopPreview()
        localPlayingVoiceId = null
        showVoiceSelectorModal = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        val density = LocalDensity.current
        val isImeVisible = WindowInsets.ime.getBottom(density) > 0

        // MAIN STEP 2 VIEW
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val compact = maxHeight < 630.dp
            val portraitSize: Dp = if (compact) 70.dp else 82.dp

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact || isImeVisible) 12.dp else 18.dp)
                ) {
                // 1. TOP: Header & Sleek Dark Glass Pill Name Input
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GoogleBlue.copy(alpha = 0.16f),
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, GoogleBlue.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "Step 2 of 5",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Personalize Your AI",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 21.sp else 23.sp,
                                letterSpacing = (-0.3).sp
                            ),
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Enter your name and preview your assistant's voice",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Name Input: One sleek dark glass pill input box
                    SleekDarkGlassNameInput(
                        name = name,
                        onNameChange = { name = it.take(30) },
                        onDone = { focusManager.clearFocus() }
                    )
                }

                // 2. HERO SECTION: Two Large Spacious Side-by-Side Glass Cards ("Female" & "Male")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val isFemalePlaying = previewingTamilVoiceId == femaleVoice.id ||
                        localPlayingVoiceId == femaleVoice.id

                    val femaleLabel = if (selectedAvatar == AvatarGender.FEMALE) {
                        "$selectedVoiceOptionName (Female)"
                    } else {
                        "Female"
                    }

                    SpaciousVoiceCard(
                        title = femaleLabel,
                        gender = AvatarGender.FEMALE,
                        drawableRes = R.drawable.img_avatar_female_scene,
                        selected = selectedAvatar == AvatarGender.FEMALE,
                        isPlaying = isFemalePlaying,
                        portraitSize = portraitSize,
                        compact = compact,
                        onSelect = {
                            debouncedClick {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedAvatar = AvatarGender.FEMALE
                                if (GeminiVoiceCatalog.find { it.name == selectedVoiceOptionName }?.gender != AvatarGender.FEMALE) {
                                    selectedVoiceOptionName = "Glow"
                                }
                                showVoiceSelectorModal = true
                            }
                        },
                        onVoiceTap = {
                            debouncedClick {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedAvatar = AvatarGender.FEMALE
                                if (GeminiVoiceCatalog.find { it.name == selectedVoiceOptionName }?.gender != AvatarGender.FEMALE) {
                                    selectedVoiceOptionName = "Glow"
                                }
                                showVoiceSelectorModal = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    val isMalePlaying = previewingTamilVoiceId == maleVoice.id ||
                        localPlayingVoiceId == maleVoice.id

                    val maleLabel = if (selectedAvatar == AvatarGender.MALE) {
                        "$selectedVoiceOptionName (Male)"
                    } else {
                        "Male"
                    }

                    SpaciousVoiceCard(
                        title = maleLabel,
                        gender = AvatarGender.MALE,
                        drawableRes = R.drawable.img_avatar_male_scene,
                        selected = selectedAvatar == AvatarGender.MALE,
                        isPlaying = isMalePlaying,
                        portraitSize = portraitSize,
                        compact = compact,
                        onSelect = {
                            debouncedClick {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedAvatar = AvatarGender.MALE
                                if (GeminiVoiceCatalog.find { it.name == selectedVoiceOptionName }?.gender != AvatarGender.MALE) {
                                    selectedVoiceOptionName = "Dipper"
                                }
                                showVoiceSelectorModal = true
                            }
                        },
                        onVoiceTap = {
                            debouncedClick {
                                focusManager.clearFocus()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedAvatar = AvatarGender.MALE
                                if (GeminiVoiceCatalog.find { it.name == selectedVoiceOptionName }?.gender != AvatarGender.MALE) {
                                    selectedVoiceOptionName = "Dipper"
                                }
                                showVoiceSelectorModal = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                }

                // 3. BOTTOM CTA: One Full-Width Mint "Continue" Pill Button
                val continueInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        debouncedClick {
                            focusManager.clearFocus()
                            localPlayingVoiceId = null
                            onStopPreview()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onContinue(
                                trimmedName.ifEmpty { "Omni User" },
                                selectedAvatar,
                                activeVoiceTone,
                                activeTamilPersona,
                                activePitchScale,
                                selectedVoiceOptionName
                            )
                        }
                    },
                    interactionSource = continueInteraction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricMint,
                        contentColor = DarkInk
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 7.dp, pressedElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 6.dp)
                        .height(if (compact) 48.dp else 52.dp)
                        .omniPressFeedback(continueInteraction)
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_step2_continue")
                ) {
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        ),
                        color = DarkInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // FULL, CLEARLY VISIBLE "CHOOSE A VOICE" MODAL / SCREEN OVERLAY
        AnimatedVisibility(
            visible = showVoiceSelectorModal,
            enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 4 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 4 }
        ) {
            FullChooseVoiceModalScreen(
                currentVoiceName = selectedVoiceOptionName,
                userName = trimmedName,
                onPreviewVoiceLine = { voice ->
                    localPlayingVoiceId = voice.persona.id
                    onPreviewVoice(
                        voice.tone,
                        voice.persona,
                        voice.pitch,
                        trimmedName,
                        voice.name
                    )
                },
                onConfirm = { confirmedVoice ->
                    selectedVoiceOptionName = confirmedVoice.name
                    selectedAvatar = confirmedVoice.gender
                    onStopPreview()
                    localPlayingVoiceId = null
                    showVoiceSelectorModal = false
                },
                onDismiss = {
                    onStopPreview()
                    localPlayingVoiceId = null
                    showVoiceSelectorModal = false
                }
            )
        }
    }
}

@Composable
private fun FullChooseVoiceModalScreen(
    currentVoiceName: String,
    userName: String,
    onPreviewVoiceLine: (GeminiVoiceOption) -> Unit,
    onConfirm: (GeminiVoiceOption) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val themeColors = OmniVoiceThemeTokens.colors

    var tempSelectedVoice by remember(currentVoiceName) {
        mutableStateOf(
            GeminiVoiceCatalog.firstOrNull { it.name.equals(currentVoiceName, ignoreCase = true) }
                ?: GeminiVoiceCatalog[0]
        )
    }

    // Caption toggle state
    var captionsEnabled by rememberSaveable { mutableStateOf(true) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    // Simple, clean settings modal
    if (showOptionsMenu) {
        AlertDialog(
            onDismissRequest = { showOptionsMenu = false },
            containerColor = themeColors.sheetSurface,
            titleContentColor = Color.White,
            textContentColor = themeColors.textSecondary,
            shape = RoundedCornerShape(themeColors.cardCornerDp.dp),
            title = {
                Text(
                    text = "Voice Settings",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Voice Quality",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        Text(
                            text = "High & Clear",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Captions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        Text(
                            text = if (captionsEnabled) "Ready" else "Off",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (captionsEnabled) ElectricMint else Color.White
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Response Speed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        Text(
                            text = "Fast",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricMint
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showOptionsMenu = false },
                    modifier = Modifier.testTag("voice_options_done_btn")
                ) {
                    Text(
                        text = "Done",
                        color = ElectricMint,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = themeColors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP SECTION: Header with Centered Title & Clean Top-Right Icon Buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                // Centered Title: "Choose a voice"
                Text(
                    text = "Choose a voice",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )

                // Top-right compact icons: High-contrast CC toggle + "..." menu icon
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // High-contrast Caption Toggle Icon (unmistakable ON vs OFF)
                    Surface(
                        shape = CircleShape,
                        color = if (captionsEnabled) ElectricMint else Color(0xFF151821),
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (captionsEnabled) ElectricMint else Color(0xCCFFFFFF)
                        ),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                captionsEnabled = !captionsEnabled
                            }
                            .testTag("voice_captions_toggle_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                                contentDescription = if (captionsEnabled) "Live captions ON" else "Live captions OFF",
                                tint = if (captionsEnabled) DarkInk else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // "..." Menu Icon
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF151821),
                        border = BorderStroke(1.2.dp, Color(0x77FFFFFF)),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showOptionsMenu = true
                            }
                            .testTag("voice_options_menu_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Voice settings",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // MIDDLE SECTION: Clean Vertical Voice List (NO extra taglines/subtitles next to each name)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 460.dp)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(GeminiVoiceCatalog, key = { it.name }) { voice ->
                    val isSelected = tempSelectedVoice.name == voice.name
                    val voiceIndex = GeminiVoiceCatalog.indexOf(voice).coerceAtLeast(0)
                    val rowAccent = OmniMultiAccentPalette[voiceIndex % OmniMultiAccentPalette.size]
                    val rowInteraction = remember(voice.name) { MutableInteractionSource() }

                    val selectedRowColor = omniCardSurfaceColor(active = true)
                    val idleRowColor = omniCardSurfaceColor()
                    val rowBg by animateColorAsState(
                        targetValue = if (isSelected) selectedRowColor else idleRowColor,
                        animationSpec = tween(150),
                        label = "voice_pill_bg"
                    )

                    val rowBorder by animateColorAsState(
                        targetValue = if (isSelected) themeColors.primaryAccent else themeColors.borderSubtle,
                        animationSpec = tween(150),
                        label = "voice_pill_border"
                    )
                    val itemCorner = (themeColors.cardCornerDp - 6).coerceAtLeast(13).dp

                    Surface(
                        shape = RoundedCornerShape(itemCorner),
                        color = rowBg,
                        shadowElevation = omniCardElevation(active = isSelected),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, rowBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .omniPressFeedback(rowInteraction, 0.98f)
                            .clip(RoundedCornerShape(itemCorner))
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = ripple(bounded = true, color = themeColors.primaryAccent)
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempSelectedVoice = voice
                                onPreviewVoiceLine(voice)
                            }
                            .testTag("voice_item_${voice.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rememberOmniSpecularSheen(themeColors.primaryAccent, isSelected))
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) ElectricMint else rowAccent.copy(alpha = 0.72f))
                                )
                                Text(
                                    text = voice.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    ),
                                    color = if (isSelected) ElectricMint else Color.White
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = ElectricMint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // BOTTOM SECTION: Live caption text (when enabled) + Cancel and Confirm action bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live Caption Text Box at the bottom (Visible ONLY if Caption toggle is ON)
                AnimatedVisibility(
                    visible = captionsEnabled,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(120))
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = omniCardSurfaceColor(elevated = true),
                        border = BorderStroke(1.dp, rememberOmni3DBorderBrush(themeColors.primaryAccent, active = true)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = ElectricMint,
                                modifier = Modifier.size(16.dp)
                            )
                            val displayedCaption = if (
                                userName.isNotEmpty() &&
                                userName != "Omni User" &&
                                tempSelectedVoice.name in setOf("Dipper", "Glow")
                            ) {
                                "Hi $userName, ${tempSelectedVoice.sampleText.removePrefix("Hi, ")}"
                            } else {
                                tempSelectedVoice.sampleText
                            }
                            Text(
                                text = "\"$displayedCaption\"",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. BOTTOM BAR: "Cancel" on bottom-left and "Confirm" on bottom-right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Cancel Button (bottom-left)
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0x281E293B),
                            contentColor = Color(0xFFE2E8F0)
                        ),
                        border = BorderStroke(1.dp, Color(0x35FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("choose_voice_cancel_btn")
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = Color(0xFFE2E8F0)
                        )
                    }

                    // Confirm Button (bottom-right)
                    Button(
                        onClick = { onConfirm(tempSelectedVoice) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricMint,
                            contentColor = DarkInk
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("choose_voice_confirm_btn")
                    ) {
                        Text(
                            text = "Confirm",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = DarkInk
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek dark glass pill input box for user's name with crisp Mint focus border.
 */
@Composable
private fun SleekDarkGlassNameInput(
    name: String,
    onNameChange: (String) -> Unit,
    onDone: () -> Unit
) {
    val themeColors = OmniVoiceThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) themeColors.primaryAccent else themeColors.googleBlue.copy(alpha = 0.65f),
        animationSpec = tween(150),
        label = "name_input_border"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = omniCardSurfaceColor(),
        shadowElevation = if (isFocused) omniCardElevation(active = true) else omniCardElevation(),
        border = BorderStroke(1.3.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = if (isFocused) ElectricMint else GoogleBlue,
                modifier = Modifier.size(20.dp)
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (name.isEmpty()) {
                    Text(
                        text = "Enter your name",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = TextMuted
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    interactionSource = interactionSource,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextWhite
                    ),
                    cursorBrush = SolidColor(ElectricMint),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )
            }
        }
    }
}

/**
 * Spacious Glass Card for Female / Male:
 * High-resolution circular portrait, subtle specular 1px border, bold title,
 * and a prominent full-width Mint "▶ Voice" button with live animated equalizer wave.
 */
@Composable
private fun SpaciousVoiceCard(
    title: String,
    gender: AvatarGender,
    drawableRes: Int,
    selected: Boolean,
    isPlaying: Boolean,
    portraitSize: Dp,
    compact: Boolean,
    onSelect: () -> Unit,
    onVoiceTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = OmniVoiceThemeTokens.colors
    val cardCorner = themeColors.cardCornerDp.dp
    val cardAccent = if (gender == AvatarGender.FEMALE) themeColors.googleCoral else themeColors.googleBlue
    val activeHighlight = if (isPlaying || selected) themeColors.primaryAccent else cardAccent
    val cardInteraction = remember { MutableInteractionSource() }
    val voiceButtonInteraction = remember { MutableInteractionSource() }

    val borderColor by animateColorAsState(
        targetValue = when {
            isPlaying -> themeColors.primaryAccent
            selected -> themeColors.primaryAccent
            else -> themeColors.glassSpecularBorder
        },
        animationSpec = tween(160),
        label = "spacious_card_border"
    )

    val surfaceBg by animateColorAsState(
        targetValue = when {
            isPlaying -> themeColors.cardActiveTint
            selected -> themeColors.cardSurfaceElevated
            else -> themeColors.cardSurface
        },
        animationSpec = tween(160),
        label = "spacious_card_bg"
    )

    Surface(
        shape = RoundedCornerShape(cardCorner),
        color = surfaceBg,
        shadowElevation = omniCardElevation(active = selected || isPlaying),
        border = BorderStroke(
            width = if (selected || isPlaying) 1.5.dp else 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    borderColor,
                    if (selected || isPlaying) borderColor.copy(alpha = 0.72f) else themeColors.borderSubtle
                )
            )
        ),
        modifier = modifier
            .omniPressFeedback(cardInteraction, 0.97f)
            .clip(RoundedCornerShape(cardCorner))
            .clickable(
                interactionSource = cardInteraction,
                indication = ripple(bounded = true, color = activeHighlight),
                onClick = onSelect
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    rememberOmniSpecularSheen(
                        accent = if (selected || isPlaying) themeColors.primaryAccent else cardAccent,
                        active = selected || isPlaying
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (compact) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                // High-Resolution Circular Portrait with Specular Border
                Image(
                    painter = com.example.ui.components.rememberSampledDrawablePainter(
                        resId = drawableRes,
                        targetMaxPx = 256
                    ),
                    contentDescription = "$title voice portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(portraitSize)
                        .clip(CircleShape)
                        .border(
                            width = if (selected || isPlaying) 1.8.dp else 1.2.dp,
                            color = if (selected || isPlaying) ElectricMint else cardAccent.copy(alpha = 0.72f),
                            shape = CircleShape
                        )
                )

                // Crisp #FFFFFF Title
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 14.sp else 15.5.sp
                    ),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Prominent Full-Width Mint "Voice" Button Inside Card Bottom
                Button(
                    onClick = onVoiceTap,
                    interactionSource = voiceButtonInteraction,
                    shape = RoundedCornerShape(50),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected || isPlaying) ElectricMint else Color(0xFF151821),
                        contentColor = if (selected || isPlaying) DarkInk else Color.White
                    ),
                    border = if (selected || isPlaying) null else BorderStroke(1.dp, cardAccent.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 36.dp else 40.dp)
                        .omniPressFeedback(voiceButtonInteraction, 0.95f)
                        .testTag(if (gender == AvatarGender.FEMALE) "voice_btn_female" else "voice_btn_male")
                ) {
                    val btnInk = if (selected || isPlaying) DarkInk else Color.White
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (selected || isPlaying) DarkInk else cardAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPlaying) "Playing…" else "Voice",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            ),
                            color = btnInk
                        )
                        if (isPlaying) {
                            Spacer(modifier = Modifier.width(5.dp))
                            AnimatedEqualizerWave(
                                color = btnInk,
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smooth animated equalizer wave while speaking.
 * Uses draw-phase reading of phaseState to completely eliminate recomposition lag.
 */
@Composable
private fun AnimatedEqualizerWave(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq_wave")
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Canvas(modifier = modifier) {
        val phase = phaseState.value
        val barCount = 4
        val gap = size.width * 0.16f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val maxH = size.height
        for (i in 0 until barCount) {
            val factor = 0.25f + 0.75f * abs(sin(phase + i * 1.15f))
            val barH = maxH * factor
            val topY = (maxH - barH) * 0.5f
            drawRoundRect(
                color = color,
                topLeft = Offset(x = i * (barWidth + gap), y = topY),
                size = Size(width = barWidth, height = barH),
                cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
            )
        }
    }
}
