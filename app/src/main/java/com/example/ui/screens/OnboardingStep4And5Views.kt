package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarGender
import com.example.data.TamilVoicePersona
import com.example.data.VoiceProfile
import com.example.data.VoiceTone
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.omniCardElevation
import com.example.ui.components.omniCardSurfaceColor
import com.example.ui.components.rememberOmni3DBorderBrush
import com.example.ui.components.rememberOmniSpecularSheen
import com.example.ui.components.rememberSampledDrawablePainter
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens
import kotlinx.coroutines.delay

enum class InterfaceLanguageMode(
    val id: String,
    val titleRes: Int,
    val subtitleRes: Int
) {
    ENGLISH(
        id = "en",
        titleRes = R.string.interface_lang_english,
        subtitleRes = R.string.interface_lang_english_sub
    ),
    TAMIL(
        id = "ta",
        titleRes = R.string.interface_lang_tamil,
        subtitleRes = R.string.interface_lang_tamil_sub
    ),
    BILINGUAL(
        id = "bilingual",
        titleRes = R.string.interface_lang_bilingual,
        subtitleRes = R.string.interface_lang_bilingual_sub
    )
}

private fun accentForInterfaceMode(mode: InterfaceLanguageMode): Color {
    return when (mode) {
        InterfaceLanguageMode.ENGLISH -> OmniThemeColors.googleBlue
        InterfaceLanguageMode.TAMIL -> OmniThemeColors.googleCoral
        InterfaceLanguageMode.BILINGUAL -> OmniThemeColors.primaryAccent
    }
}

/**
 * Step 4 of 5: Language & Voice Preferences
 * - High-contrast crisp #FFFFFF typography on deep obsidian 3D glass cards
 * - Balanced Google-inspired multi-tone accents (Blue, Mint, Amber, Coral)
 * - Smooth 60fps draw-phase & graphicsLayer micro-animations with zero clipping
 */
@Composable
internal fun Step4LanguageGridScreen(
    initialSelectedCodes: List<String>,
    initialAutoSpeak: Boolean = true,
    initialOfflineCache: Boolean = false,
    onContinue: (List<String>) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val allTargetCodes = remember { LanguageCatalog.allTargetOptions.map { it.code }.toSet() }
    val selectedCodes = remember {
        mutableStateListOf<String>().apply {
            val validInit = initialSelectedCodes
                .filter { code -> allTargetCodes.any { it.equals(code, ignoreCase = true) } }
                .distinct()
            addAll(validInit.ifEmpty { listOf("ta-IN", "en-IN", "hi-IN") })
        }
    }
    var selectedInterfaceMode by rememberSaveable { mutableStateOf(InterfaceLanguageMode.BILINGUAL) }
    var autoSpeakEnabled by rememberSaveable { mutableStateOf(initialAutoSpeak) }
    var offlineCacheEnabled by rememberSaveable { mutableStateOf(initialOfflineCache) }

    // Shared 60fps border pulse read only inside drawBehind (zero recompositions)
    val pulseTransition = rememberInfiniteTransition(label = "step4_glow_pulse")
    val pulseState = pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "step4_pulse_alpha"
    )

    // Subtle pop animation on the "X / 3" count pill when selection changes
    var badgeTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(selectedCodes.size) {
        badgeTrigger = true
        delay(140L)
        badgeTrigger = false
    }
    val badgeScaleState = animateFloatAsState(
        targetValue = if (badgeTrigger) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "count_badge_scale"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        val isCompactHeight = maxHeight < 610.dp
        val needsFallbackScroll = maxHeight < 515.dp
        val sectionGap = if (isCompactHeight) 8.dp else 11.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                // Header: Pure #FFFFFF crisp title & high-contrast cool-silver subtitle
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_step4_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = if (isCompactHeight) 21.5.sp else 23.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.25).sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.voice_settings_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = Color(0xFFDCE5F2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 1. Primary Interface Language Selection (English / Tamil / Bilingual)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(OmniThemeColors.googleBlueSurface)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = OmniThemeColors.googleBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.interface_lang_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InterfaceLanguageMode.entries.forEach { mode ->
                            val isSelected = selectedInterfaceMode == mode
                            val modeAccent = accentForInterfaceMode(mode)
                            InterfaceModeCard(
                                mode = mode,
                                selected = isSelected,
                                accentColor = modeAccent,
                                pulseState = pulseState,
                                compact = isCompactHeight,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedInterfaceMode = mode
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("interface_lang_${mode.id}")
                            )
                        }
                    }
                }

                // 2. Live Voice Translation 3D Elevated Card
                val themeColors = OmniVoiceThemeTokens.colors
                val cardCorner = (themeColors.cardCornerDp - 2).coerceAtLeast(15).dp
                Surface(
                    shape = RoundedCornerShape(cardCorner),
                    color = omniCardSurfaceColor(),
                    shadowElevation = omniCardElevation(),
                    border = BorderStroke(1.dp, rememberOmni3DBorderBrush()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rememberOmniSpecularSheen())
                            .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(OmniThemeColors.secondarySurface)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = OmniThemeColors.warningAccent,
                                    modifier = Modifier.size(13.5.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.voice_settings_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                ),
                                color = Color.White
                            )
                        }

                        CompactToggleRow(
                            title = stringResource(R.string.voice_autospeak_title),
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            accentColor = OmniThemeColors.primaryAccent,
                            checked = autoSpeakEnabled,
                            onToggle = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                autoSpeakEnabled = it
                            },
                            testTag = "step4_autospeak_switch"
                        )

                        CompactToggleRow(
                            title = stringResource(R.string.voice_offline_title),
                            icon = Icons.Rounded.CloudDone,
                            accentColor = OmniThemeColors.warningAccent,
                            checked = offlineCacheEnabled,
                            onToggle = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                offlineCacheEnabled = it
                            },
                            testTag = "step4_offline_cache_switch"
                        )
                    }
                }

                // 3. Single Clean Unlimited Language Selector Trigger (opens full Indian & global picker)
                var showFullLanguagePicker by remember { mutableStateOf(false) }

                if (showFullLanguagePicker) {
                    LanguagePickerSheet(
                        title = "Select Translation Languages",
                        includeAutoDetect = false,
                        selectedCode = selectedCodes.lastOrNull() ?: "en-IN",
                        multiSelect = true,
                        selectedCodes = selectedCodes.toSet(),
                        onLanguageSelected = { chosen ->
                            if (selectedCodes.contains(chosen.code)) {
                                selectedCodes.remove(chosen.code)
                            } else {
                                selectedCodes.add(chosen.code)
                            }
                        },
                        onDone = { showFullLanguagePicker = false },
                        onDismiss = { showFullLanguagePicker = false }
                    )
                }

                val pickerInteraction = remember { MutableInteractionSource() }
                val pickerPressed by pickerInteraction.collectIsPressedAsState()
                val pickerScale by animateFloatAsState(
                    targetValue = if (pickerPressed) 0.98f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                    label = "step4_picker_scale"
                )
                val selectedLanguageNames = remember(selectedCodes.toList()) {
                    val names = selectedCodes.map { LanguageCatalog.findByCode(it).name }
                    when {
                        names.isEmpty() -> "Tap to choose any language"
                        names.size <= 3 -> names.joinToString(", ")
                        else -> "${names.take(3).joinToString(", ")} +${names.size - 3} more"
                    }
                }
                val pickerCorner = (themeColors.cardCornerDp - 2).coerceAtLeast(15).dp

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.step4_quick_languages_title),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = Color.White
                    )

                    Surface(
                        shape = RoundedCornerShape(pickerCorner),
                        color = omniCardSurfaceColor(elevated = true),
                        shadowElevation = omniCardElevation(active = true),
                        border = BorderStroke(1.3.dp, rememberOmni3DBorderBrush(accent = OmniThemeColors.googleCoral, active = true)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = pickerScale
                                scaleY = pickerScale
                            }
                            .clip(RoundedCornerShape(pickerCorner))
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = pickerInteraction,
                                indication = ripple(bounded = true, color = OmniThemeColors.googleCoral)
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showFullLanguagePicker = true
                            }
                            .testTag("open_full_language_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rememberOmniSpecularSheen(accent = OmniThemeColors.googleCoral, active = true))
                                .padding(horizontal = 14.dp, vertical = if (isCompactHeight) 12.dp else 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = OmniThemeColors.googleCoralSurface,
                                border = BorderStroke(1.dp, OmniThemeColors.googleCoral.copy(alpha = 0.55f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = "Open full language library",
                                        tint = OmniThemeColors.googleCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Choose Languages",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = OmniThemeColors.primaryAccent.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, OmniThemeColors.primaryAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "Any Language",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = OmniThemeColors.primaryAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = selectedLanguageNames,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color(0xFFE2E8F0)
                                )
                                Text(
                                    text = stringResource(R.string.step4_quick_languages_subtitle),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color(0xFFB8C4D6)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = OmniThemeColors.googleBlue.copy(alpha = 0.18f),
                                shadowElevation = 3.dp,
                                border = BorderStroke(1.dp, OmniThemeColors.googleBlue.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .graphicsLayer {
                                        val s = badgeScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .testTag("language_counter_badge")
                            ) {
                                Text(
                                    text = "${selectedCodes.size} active",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Continue CTA with subtle 3D elevation & tactile press spring
            val hasSelection = selectedCodes.isNotEmpty()
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaPressed by ctaInteraction.collectIsPressedAsState()
            val ctaScaleState = animateFloatAsState(
                targetValue = if (ctaPressed) 0.97f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                label = "step4_cta_scale"
            )

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onContinue(selectedCodes.toList())
                },
                enabled = hasSelection,
                interactionSource = ctaInteraction,
                shape = RoundedCornerShape(50),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 1.dp,
                    disabledElevation = 0.dp
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OmniThemeColors.primaryAccent,
                    contentColor = OmniThemeColors.ctaInkDark,
                    disabledContainerColor = OmniThemeColors.disabledSurface,
                    disabledContentColor = OmniThemeColors.textSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp)
                    .height(if (isCompactHeight) 48.dp else 52.dp)
                    .graphicsLayer {
                        val s = ctaScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("onboarding_languages_continue")
            ) {
                Text(
                    text = "Continue (${selectedCodes.size} selected)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hasSelection) OmniThemeColors.ctaInkDark else OmniThemeColors.textSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = if (hasSelection) OmniThemeColors.ctaInkDark else OmniThemeColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun InterfaceModeCard(
    mode: InterfaceLanguageMode,
    selected: Boolean,
    accentColor: Color,
    pulseState: State<Float>,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
        label = "mode_card_scale_${mode.id}"
    )

    val themeColors = OmniVoiceThemeTokens.colors
    val cardCorner = (themeColors.cardCornerDp - 5).coerceAtLeast(13).dp
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else themeColors.borderSubtle,
        animationSpec = tween(180),
        label = "interface_lang_border_${mode.id}"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) themeColors.cardSurfaceElevated else themeColors.cardSurface,
        animationSpec = tween(180),
        label = "interface_lang_bg_${mode.id}"
    )

    Surface(
        shape = RoundedCornerShape(cardCorner),
        color = bgColor,
        shadowElevation = omniCardElevation(active = selected),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                if (selected) {
                    val corner = cardCorner.toPx()
                    drawRoundRect(
                        color = accentColor.copy(alpha = pulseState.value * 0.30f),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                }
            }
            .clip(RoundedCornerShape(cardCorner))
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accentColor),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(rememberOmniSpecularSheen(accent = accentColor, active = selected))
                .padding(horizontal = 9.dp, vertical = if (compact) 7.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(mode.titleRes),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
                if (selected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = OmniThemeColors.ctaInkDark,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.55f))
                    )
                }
            }
            Text(
                text = stringResource(mode.subtitleRes),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (selected) Color(0xFFF1F5F9) else Color(0xFFC8D3E3),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CompactToggleRow(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 450f),
        label = "toggle_row_scale"
    )
    val rowBg by animateColorAsState(
        targetValue = if (checked) accentColor.copy(alpha = 0.09f) else Color(0x08FFFFFF),
        animationSpec = tween(180),
        label = "toggle_row_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accentColor)
            ) { onToggle(!checked) }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (checked) accentColor.copy(alpha = 0.20f) else Color(0x16FFFFFF))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accentColor else Color(0xFFC8D3E3),
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OmniThemeColors.ctaInkDark,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = Color(0xFFD6DFEB),
                uncheckedTrackColor = Color(0xFF172033),
                uncheckedBorderColor = Color(0x3DFFFFFF)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Step 5 of 5: Voice Persona & Ready State
 * - Zero-scroll single-screen layout fitted cleanly with [BoxWithConstraints]
 * - Plain, uncluttered surfaces using centralized [OmniThemeColors]
 */
@Composable
internal fun Step5VoicePersonaScreen(
    selectedPersona: VoiceProfile,
    selectedVoiceTone: VoiceTone = VoiceTone.NATURAL_CALM,
    selectedTamilPersona: TamilVoicePersona = TamilVoicePersona.DIYA,
    customPersonaName: String = "",
    preferredCodes: List<String>,
    previewingPersona: VoiceProfile?,
    previewLanguageCode: String?,
    onSelectPersona: (VoiceProfile) -> Unit,
    onPreviewLanguage: (VoiceProfile, LanguageOption) -> Unit,
    onStopPreview: () -> Unit,
    onFinish: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val englishOption = remember { LanguageCatalog.findByCode("en-IN") }
    val toneDisplayTitle = selectedVoiceTone.titleEn

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_ready_dot")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        val isCompactHeight = maxHeight < 600.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
            ) {
                // Header
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_step5_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = if (isCompactHeight) 22.sp else 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.step5_ready_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = OmniThemeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Ready State Banner with subtle 3D specular rim & Amber/Mint status
                val themeColors = OmniVoiceThemeTokens.colors
                val step5Corner = themeColors.cardCornerDp.dp
                Surface(
                    shape = RoundedCornerShape((step5Corner - 4.dp).coerceAtLeast(14.dp)),
                    color = omniCardSurfaceColor(),
                    shadowElevation = omniCardElevation(),
                    border = BorderStroke(1.2.dp, themeColors.warningAccent.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("omni_ai_ready_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rememberOmniSpecularSheen(accent = themeColors.warningAccent, active = true))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .graphicsLayer { alpha = pulseAlphaState.value }
                                .clip(CircleShape)
                                .background(OmniThemeColors.primaryAccent)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = stringResource(R.string.step5_ready_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            val bannerPersonaName = customPersonaName.trim().ifEmpty {
                                selectedTamilPersona.englishName
                            }
                            Text(
                                text = "$bannerPersonaName · $toneDisplayTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = OmniThemeColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Ready",
                            tint = OmniThemeColors.warningAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Multi-Accent 3D Male / Female Persona Cards
                listOf(VoiceProfile.MALE, VoiceProfile.FEMALE).forEach { persona ->
                    val isSelected = selectedPersona == persona
                    val isPlaying = previewingPersona == persona
                    val personaAccent = if (persona == VoiceProfile.MALE) {
                        OmniThemeColors.googleBlue
                    } else {
                        OmniThemeColors.googleCoral
                    }
                    val activeAccent = if (isPlaying) OmniThemeColors.primaryAccent else personaAccent
                    val avatarRes = if (persona == VoiceProfile.MALE) {
                        R.drawable.img_avatar_male_scene
                    } else {
                        R.drawable.img_avatar_female_scene
                    }
                    val genderMatchedTamilVoice = remember(persona, selectedTamilPersona) {
                        val targetGender = if (persona == VoiceProfile.FEMALE) AvatarGender.FEMALE else AvatarGender.MALE
                        if (selectedTamilPersona.gender == targetGender) selectedTamilPersona
                        else TamilVoicePersona.defaultFor(targetGender)
                    }
                    val cardInteraction = remember(persona) { MutableInteractionSource() }
                    val cardPressed by cardInteraction.collectIsPressedAsState()
                    val cardScaleState = animateFloatAsState(
                        targetValue = if (cardPressed) 0.98f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 430f),
                        label = "step5_card_scale_${persona.id}"
                    )
                    val borderTint by animateColorAsState(
                        targetValue = if (isSelected || isPlaying) activeAccent else themeColors.borderSubtle,
                        animationSpec = tween(180),
                        label = "step5_card_border_${persona.id}"
                    )

                    Surface(
                        shape = RoundedCornerShape(step5Corner),
                        color = omniCardSurfaceColor(elevated = isSelected),
                        shadowElevation = omniCardElevation(active = isSelected || isPlaying),
                        border = BorderStroke(
                            width = if (isSelected || isPlaying) 1.5.dp else 1.dp,
                            color = borderTint
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val s = cardScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(step5Corner))
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = ripple(bounded = true, color = activeAccent)
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPersona(persona)
                            }
                            .testTag("persona_card_${persona.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .background(rememberOmniSpecularSheen(accent = activeAccent, active = isSelected))
                                .padding(if (isCompactHeight) 12.dp else 15.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 9.dp else 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = rememberSampledDrawablePainter(resId = avatarRes, targetMaxPx = 256),
                                    contentDescription = persona.personaTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(if (isCompactHeight) 46.dp else 52.dp)
                                        .clip(CircleShape)
                                        .border(
                                            1.6.dp,
                                            if (isSelected || isPlaying) activeAccent else Color(0x4DFFFFFF),
                                            CircleShape
                                        )
                                )

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = genderMatchedTamilVoice.englishName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${genderMatchedTamilVoice.subtitleEn} • ${persona.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OmniThemeColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = activeAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            val previewInteraction = remember(persona) { MutableInteractionSource() }
                            val previewPressed by previewInteraction.collectIsPressedAsState()
                            val previewScale by animateFloatAsState(
                                targetValue = if (previewPressed) 0.97f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 430f),
                                label = "step5_preview_scale_${persona.id}"
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isPlaying) themeColors.cardActiveTint else themeColors.cardSurfaceNested,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPlaying) themeColors.primaryAccent else activeAccent.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = previewScale
                                        scaleY = previewScale
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = previewInteraction,
                                        indication = ripple(bounded = true, color = activeAccent)
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isPlaying) {
                                            onStopPreview()
                                        } else {
                                            onPreviewLanguage(persona, englishOption)
                                        }
                                    }
                                    .testTag("preview_${persona.id}_en-IN")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = (if (isPlaying) OmniThemeColors.primaryAccent else activeAccent).copy(alpha = 0.18f),
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (isPlaying) "Stop preview" else "Play preview",
                                                    tint = if (isPlaying) OmniThemeColors.primaryAccent else activeAccent,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(
                                                if (isPlaying) R.string.step5_preview_playing else R.string.step5_preview_english_cta
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isPlaying) OmniThemeColors.primaryAccent else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isPlaying) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = OmniThemeColors.primaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val finishInteraction = remember { MutableInteractionSource() }
            val finishPressed by finishInteraction.collectIsPressedAsState()
            val finishScale by animateFloatAsState(
                targetValue = if (finishPressed) 0.97f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                label = "step5_finish_scale"
            )
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onFinish()
                },
                interactionSource = finishInteraction,
                shape = RoundedCornerShape(50),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 7.dp, pressedElevation = 1.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OmniThemeColors.primaryAccent,
                    contentColor = OmniThemeColors.ctaInkDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp)
                    .height(if (isCompactHeight) 50.dp else 54.dp)
                    .graphicsLayer {
                        scaleX = finishScale
                        scaleY = finishScale
                    }
                    .minimumInteractiveComponentSize()
                    .testTag("onboarding_finish_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = OmniThemeColors.ctaInkDark,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.step5_enter_app),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = OmniThemeColors.ctaInkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
