package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SpeakerPhone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarGender
import com.example.data.VoiceProfile
import com.example.data.VoiceTone
import com.example.model.BridgeConnectionState
import com.example.model.PlatformAppearanceStyle
import com.example.model.SpeakerRole
import com.example.model.SubtitleTurn
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniVoiceThemeTokens
import com.example.viewmodel.LiveBridgeUiState

/**
 * Appearance-aware surface tokens so both iOS Liquid Crystal and Android Adaptive Dark styles
 * render consistently with crisp high-contrast #FFFFFF/#CBD5E1 typography.
 */
data class CallSurfaceTokens(
    val isCrystal: Boolean,
    val backdropGradient: Brush,
    val sheetSurface: Color,
    val sheetScrim: Color,
    val surfaceSubtle: Color,
    val surfacePrimary: Color,
    val surfaceElevated: Color,
    val surfaceDock: Color,
    val hairlineBorder: Color,
    val hairlineBorderStrong: Color,
    val glassTopSheen: Brush,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val inkOnBright: Color,
    val crystalBlue: Color,
    val crystalBlueFill: Color,
    val crystalMint: Color,
    val crystalMintFill: Color,
    val crystalAmber: Color,
    val crystalAmberFill: Color,
    val crystalCoral: Color,
    val crystalCoralFill: Color,
    val cardRadius: Dp,
    val innerBubbleRadius: Dp,
    val dockRadius: Dp
)

@Composable
fun rememberCallSurfaceTokens(): CallSurfaceTokens {
    val style = OmniVoiceThemeTokens.appearanceStyle
    val palette = OmniVoiceThemeTokens.colors
    return remember(style, palette) {
        val isCrystal = style == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
        if (isCrystal) {
            CallSurfaceTokens(
                isCrystal = true,
                backdropGradient = LiquidCrystalTokens.backdropGradient,
                sheetSurface = LiquidCrystalTokens.sheetSurface,
                sheetScrim = LiquidCrystalTokens.sheetScrim,
                surfaceSubtle = LiquidCrystalTokens.surfaceSubtle,
                surfacePrimary = LiquidCrystalTokens.surfacePrimary,
                surfaceElevated = LiquidCrystalTokens.surfaceElevated,
                surfaceDock = LiquidCrystalTokens.surfaceDock,
                hairlineBorder = LiquidCrystalTokens.hairlineBorder,
                hairlineBorderStrong = LiquidCrystalTokens.hairlineBorderStrong,
                glassTopSheen = LiquidCrystalTokens.glassTopSheen,
                textPrimary = LiquidCrystalTokens.textPrimary,
                textSecondary = LiquidCrystalTokens.textSecondary,
                textMuted = LiquidCrystalTokens.textMuted,
                inkOnBright = LiquidCrystalTokens.inkOnBright,
                crystalBlue = LiquidCrystalTokens.crystalBlue,
                crystalBlueFill = LiquidCrystalTokens.crystalBlueFill,
                crystalMint = LiquidCrystalTokens.crystalMint,
                crystalMintFill = LiquidCrystalTokens.crystalMintFill,
                crystalAmber = LiquidCrystalTokens.crystalAmber,
                crystalAmberFill = LiquidCrystalTokens.crystalAmberFill,
                crystalCoral = LiquidCrystalTokens.crystalCoral,
                crystalCoralFill = LiquidCrystalTokens.crystalCoralFill,
                cardRadius = 24.dp,
                innerBubbleRadius = 18.dp,
                dockRadius = 32.dp
            )
        } else {
            CallSurfaceTokens(
                isCrystal = false,
                backdropGradient = SolidColor(palette.background),
                sheetSurface = palette.sheetSurface,
                sheetScrim = Color(0xCC000000),
                surfaceSubtle = palette.cardSurfaceNested,
                surfacePrimary = palette.cardSurface,
                surfaceElevated = palette.cardSurfaceElevated,
                surfaceDock = Color(0xFF0E131D),
                hairlineBorder = palette.borderSubtle,
                hairlineBorderStrong = palette.glassSpecularBorder,
                glassTopSheen = SolidColor(Color.Transparent),
                textPrimary = palette.textPrimary,
                textSecondary = palette.textSecondary,
                textMuted = Color(0xFF9AA5B6),
                inkOnBright = palette.ctaInkDark,
                crystalBlue = Color(0xFFFFFFFF),
                crystalBlueFill = Color(0xFF1F242D),
                crystalMint = Color(0xFFE5EAF2),
                crystalMintFill = Color(0xFF181C24),
                crystalAmber = Color(0xFFD8DEE9),
                crystalAmberFill = Color(0xFF1B1F28),
                crystalCoral = LiquidCrystalTokens.crystalCoral,
                crystalCoralFill = Color(0xFF2C1315),
                cardRadius = 18.dp,
                innerBubbleRadius = 14.dp,
                dockRadius = 22.dp
            )
        }
    }
}

/**
 * Centralized Black & White Liquid Glass design tokens for Calling, Sheets & Summary.
 * Deep obsidian/black surfaces, crisp #FFFFFF / silver typography, subtle glass sheen & 1.dp hairlines.
 */
object LiquidCrystalTokens {
    val backdropBase = Color(0xFF000000)
    val backdropGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF05070A),
            Color(0xFF020305),
            Color(0xFF000000)
        )
    )
    val sheetSurface = Color(0xFA080A0E)
    val sheetScrim = Color(0xD4000000)
    val surfaceSubtle = Color(0xBF0B0D12)
    val surfacePrimary = Color(0xD60F1218)
    val surfaceElevated = Color(0xE8171B23)
    val surfaceDock = Color(0xF20C0E13)

    val hairlineBorder = Color(0x2BFFFFFF)
    val hairlineBorderStrong = Color(0x52FFFFFF)
    val glassTopSheen = Brush.verticalGradient(
        colors = listOf(
            Color(0x1EFFFFFF),
            Color(0x06FFFFFF),
            Color.Transparent
        )
    )

    val textPrimary = Color(0xFFFFFFFF)
    val textSecondary = Color(0xFFD0D6E2)
    val textMuted = Color(0xFFA6B0C0)
    val inkOnBright = Color(0xFF05070A)

    val crystalBlue = Color(0xFFFFFFFF)
    val crystalBlueFill = Color(0x1EFFFFFF)
    val crystalMint = Color(0xFFE5EAF2)
    val crystalMintFill = Color(0x16FFFFFF)
    val crystalAmber = Color(0xFFD8DEE9)
    val crystalAmberFill = Color(0x1AFFFFFF)
    val crystalCoral = Color(0xFFFF453A)
    val crystalCoralFill = Color(0x28FF453A)

    val cardRadius = 24.dp
    val innerBubbleRadius = 18.dp
    val dockRadius = 32.dp
}

@Composable
fun LiquidCrystalCallHeader(
    uiState: LiveBridgeUiState,
    onMinimizeToFloating: () -> Unit,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit,
    onSwapLanguages: () -> Unit,
    onQuickReconnect: () -> Unit
) {
    val tokens = rememberCallSurfaceTokens()
    val minutes = uiState.callDurationSeconds / 60
    val seconds = uiState.callDurationSeconds % 60
    val timerLabel = "%02d:%02d".format(minutes, seconds)

    val sourceLabel = if (uiState.sourceLanguage.code == "auto") {
        uiState.detectedSourceLanguage?.let { "Auto · ${it.name}" } ?: uiState.sourceLanguage.name
    } else {
        uiState.sourceLanguage.name
    }

    val isReconnecting = uiState.connectionState == BridgeConnectionState.RECONNECTING &&
        !uiState.errorMessage.isNullOrBlank()
    val statusDotColor = when {
        isReconnecting || uiState.isMuted -> tokens.crystalCoral
        uiState.connectionState == BridgeConnectionState.LISTENING ||
            uiState.connectionState == BridgeConnectionState.TRANSLATING ||
            uiState.connectionState == BridgeConnectionState.SPEAKING -> tokens.textPrimary
        else -> tokens.crystalMint
    }
    val statusLabel = when {
        isReconnecting -> "Reconnecting…"
        uiState.isMuted || !uiState.aiAssistantEnabled || !uiState.autoSpeak -> "Voice Muted"
        uiState.connectionState == BridgeConnectionState.SPEAKING -> "Speaking..."
        uiState.connectionState == BridgeConnectionState.LISTENING -> "Listening..."
        uiState.connectionState == BridgeConnectionState.TRANSLATING -> "Translating…"
        uiState.offlineModeEnabled -> "Offline Cache"
        uiState.isSystemCallOngoing -> "Call Synced"
        else -> "Live translation active"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = CircleShape,
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onMinimizeToFloating)
                    .testTag("minimize_call_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.glassTopSheen)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.minimize_call),
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.hairlineBorder),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(statusDotColor, CircleShape)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timerLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = tokens.textSecondary
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(44.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onQuickReconnect)
                    .testTag("quick_reconnect_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.glassTopSheen)
                ) {
                    if (isReconnecting) {
                        val spinTransition = rememberInfiniteTransition(label = "lc_reconnect_spin")
                        val spinAngle by spinTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
                            label = "lc_spin_angle"
                        )
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.quick_reconnect),
                            tint = tokens.crystalBlue,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = spinAngle }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.quick_reconnect),
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Caller identity + interactive language pair selector
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!uiState.contactLabel.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairlineBorder),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = tokens.crystalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = uiState.contactLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val avatarRes = if (uiState.avatarGender == AvatarGender.MALE) {
                    R.drawable.img_avatar_male
                } else {
                    R.drawable.img_avatar_female
                }
                Image(
                    painter = rememberSampledDrawablePainter(resId = avatarRes, targetMaxPx = 128),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.dp, tokens.hairlineBorder, CircleShape)
                )
            }

            Surface(
                shape = CircleShape,
                color = tokens.surfacePrimary,
                border = BorderStroke(1.dp, tokens.hairlineBorderStrong)
            ) {
                Row(
                    modifier = Modifier
                        .background(tokens.glassTopSheen)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.crystalMint,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onPickSource)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("in_call_source_chip")
                    )
                    Surface(
                        shape = CircleShape,
                        color = tokens.surfaceElevated,
                        border = BorderStroke(1.dp, tokens.hairlineBorder),
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(onClick = onSwapLanguages)
                            .testTag("in_call_swap_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Swap languages",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = uiState.targetLanguage.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.crystalBlue,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onPickTarget)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("in_call_target_chip")
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidCrystalSpeakerBar(
    activeSpeaker: SpeakerRole,
    autoSpeak: Boolean,
    onSelectSpeaker: (SpeakerRole) -> Unit,
    onToggleAutoSpeak: () -> Unit
) {
    val tokens = rememberCallSurfaceTokens()
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = tokens.surfacePrimary,
            border = BorderStroke(1.dp, tokens.hairlineBorder)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                SpeakerRole.entries.forEach { role ->
                    val selected = activeSpeaker == role
                    val selectedBg = if (role == SpeakerRole.LOCAL_SPEAKER) {
                        tokens.textPrimary
                    } else {
                        tokens.crystalBlue
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (selected) selectedBg else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectSpeaker(role) }
                            .testTag("speaker_toggle_${role.name.lowercase()}")
                    ) {
                        Text(
                            text = role.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) tokens.inkOnBright else tokens.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = if (autoSpeak) tokens.surfaceElevated else tokens.surfacePrimary,
            border = BorderStroke(
                1.dp,
                if (autoSpeak) tokens.hairlineBorderStrong else tokens.hairlineBorder
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onToggleAutoSpeak)
                .testTag("voice_playback_toggle")
        ) {
            Row(
                modifier = Modifier
                    .background(if (autoSpeak) tokens.glassTopSheen else SolidColor(Color.Transparent))
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (autoSpeak) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = if (autoSpeak) "Voice output on" else "Voice output off",
                    tint = if (autoSpeak) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (autoSpeak) "Voice" else "Silent",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (autoSpeak) tokens.textPrimary else tokens.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun LiquidCrystalSubtitlesCard(
    subtitles: List<SubtitleTurn>,
    isTranslating: Boolean,
    connectionState: BridgeConnectionState,
    offlineModeEnabled: Boolean,
    onReplay: (SubtitleTurn) -> Unit,
    modifier: Modifier = Modifier,
    directionLabel: String? = null,
    livePartialTranscript: String = ""
) {
    val tokens = rememberCallSurfaceTokens()
    val listState = rememberLazyListState()
    LaunchedEffect(subtitles.size) {
        if (subtitles.isNotEmpty()) {
            listState.animateScrollToItem(subtitles.lastIndex)
        }
    }

    Surface(
        shape = RoundedCornerShape(tokens.cardRadius),
        color = tokens.surfacePrimary,
        border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
        modifier = modifier.testTag("dual_subtitles_box")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.glassTopSheen)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live subtitles",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                val badgeText = when {
                    subtitles.isNotEmpty() && !directionLabel.isNullOrBlank() ->
                        "$directionLabel • ${subtitles.size} ${if (subtitles.size == 1) "turn" else "turns"}"
                    !directionLabel.isNullOrBlank() -> directionLabel
                    subtitles.isNotEmpty() -> "${subtitles.size} ${if (subtitles.size == 1) "turn" else "turns"}"
                    else -> "Ready"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.crystalBlue,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = tokens.hairlineBorder)

            if (livePartialTranscript.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("live_partial_transcript_banner")
                ) {
                    Text(
                        text = "Heard: $livePartialTranscript",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (subtitles.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val emptyTitle = when {
                            isTranslating -> "Translating…"
                            offlineModeEnabled -> "Offline Cache Ready"
                            connectionState == BridgeConnectionState.LISTENING -> "Listening…"
                            else -> "Live translation active"
                        }
                        val emptyHint = when {
                            isTranslating -> "Preparing voice and subtitle translation"
                            offlineModeEnabled -> "Tap a quick phrase or type below for instant translation"
                            connectionState == BridgeConnectionState.LISTENING -> "Speak naturally or tap a quick phrase below"
                            else -> "Tap the orb, pick a quick phrase, or type below"
                        }
                        Text(
                            text = emptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = emptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 12.dp,
                            bottom = if (isTranslating) 48.dp else 14.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(subtitles, key = { it.id }) { turn ->
                            LiquidCrystalSubtitleBubble(
                                turn = turn,
                                tokens = tokens,
                                onReplay = { onReplay(turn) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(200),
                                    fadeOutSpec = tween(160)
                                )
                            )
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isTranslating && subtitles.isNotEmpty(),
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(140)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.surfaceElevated,
                        border = BorderStroke(1.dp, tokens.hairlineBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                color = tokens.crystalBlue,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Translating…",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidCrystalSubtitleBubble(
    turn: SubtitleTurn,
    tokens: CallSurfaceTokens,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLocal = turn.speakerRole == SpeakerRole.LOCAL_SPEAKER
    val accent = when {
        turn.isFromOfflineCache -> tokens.crystalAmber
        isLocal -> tokens.crystalMint
        else -> tokens.crystalBlue
    }
    val accentFill = when {
        turn.isFromOfflineCache -> tokens.crystalAmberFill
        isLocal -> tokens.crystalMintFill
        else -> tokens.crystalBlueFill
    }

    Surface(
        shape = RoundedCornerShape(tokens.innerBubbleRadius),
        color = tokens.surfaceElevated,
        border = BorderStroke(1.dp, tokens.hairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(tokens.glassTopSheen)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentFill,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = turn.speakerRole.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    val directionMeta = buildString {
                        append("${turn.detectedLanguageName} → ${turn.targetLanguageName}")
                        if (turn.isFromOfflineCache) append(" • Instant")
                    }
                    Text(
                        text = directionMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = turn.timestampLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp
                        ),
                        color = tokens.textMuted
                    )
                    IconButton(
                        onClick = onReplay,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Replay voice",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = turn.translatedText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = tokens.textPrimary
            )

            if (turn.originalText.isNotBlank() && !turn.originalText.equals(turn.translatedText, ignoreCase = true)) {
                Text(
                    text = turn.originalText,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
fun LiquidCrystalComposerBar(
    uiState: LiveBridgeUiState,
    draft: String,
    onDraftChange: (String) -> Unit,
    onTakeOverCall: () -> Unit,
    onTranslateNow: () -> Unit,
    onSend: (String, SpeakerRole?) -> Unit,
    onSmartSummary: () -> Unit = {},
    onTestVoice: () -> Unit = {}
) {
    val tokens = rememberCallSurfaceTokens()
    val modePhrases = if (uiState.activeSpeaker == SpeakerRole.LOCAL_SPEAKER) {
        uiState.presetMode.quickPhrasesA
    } else {
        uiState.presetMode.quickPhrasesB
    }
    val phrases = remember(uiState.activeSpeaker, uiState.sourceLanguage.code, uiState.presetMode) {
        val sample = if (uiState.activeSpeaker == SpeakerRole.LOCAL_SPEAKER &&
            uiState.sourceLanguage.code != "auto"
        ) {
            listOf(uiState.sourceLanguage.sampleGreeting)
        } else {
            emptyList()
        }
        (sample + modePhrases).distinct().take(3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("composer_chips_row")
        ) {
            item {
                LiquidCrystalChip(
                    label = "Translate now",
                    containerColor = tokens.textPrimary,
                    contentColor = tokens.inkOnBright,
                    borderColor = tokens.textPrimary,
                    onClick = {
                        if (draft.isNotBlank()) onSend(draft, null) else onTranslateNow()
                    },
                    modifier = Modifier.testTag("chip_translate_now")
                )
            }

            item {
                val tookOver = uiState.tookOverLiveCall
                LiquidCrystalChip(
                    label = if (tookOver) "Direct Call Active" else "Take over call",
                    containerColor = if (tookOver) tokens.crystalBlue else tokens.surfaceElevated,
                    contentColor = if (tookOver) tokens.inkOnBright else tokens.crystalBlue,
                    borderColor = if (tookOver) tokens.crystalBlue else tokens.hairlineBorder,
                    onClick = onTakeOverCall,
                    modifier = Modifier.testTag("chip_take_over_call")
                )
            }

            item {
                LiquidCrystalChip(
                    label = "I'm on the way",
                    containerColor = tokens.surfaceElevated,
                    contentColor = tokens.textPrimary,
                    borderColor = tokens.hairlineBorder,
                    onClick = { onSend("I'm on the way", SpeakerRole.LOCAL_SPEAKER) },
                    modifier = Modifier.testTag("chip_on_the_way")
                )
            }

            item {
                LiquidCrystalChip(
                    label = "Ask caller reason",
                    containerColor = tokens.surfaceElevated,
                    contentColor = tokens.textSecondary,
                    borderColor = tokens.hairlineBorder,
                    onClick = { onSend("May I ask the reason for your call?", SpeakerRole.LOCAL_SPEAKER) },
                    modifier = Modifier.testTag("chip_ask_reason")
                )
            }

            item {
                LiquidCrystalChip(
                    label = "Smart Summary",
                    containerColor = tokens.surfaceElevated,
                    contentColor = tokens.crystalBlue,
                    borderColor = tokens.hairlineBorderStrong,
                    onClick = onSmartSummary,
                    modifier = Modifier.testTag("chip_smart_summary")
                )
            }

            item {
                LiquidCrystalChip(
                    label = "Test Voice",
                    containerColor = tokens.surfaceElevated,
                    contentColor = tokens.textPrimary,
                    borderColor = tokens.hairlineBorder,
                    onClick = onTestVoice,
                    modifier = Modifier.testTag("chip_test_voice")
                )
            }

            items(phrases) { phrase ->
                LiquidCrystalChip(
                    label = phrase,
                    containerColor = tokens.surfaceElevated,
                    contentColor = tokens.textPrimary,
                    borderColor = tokens.hairlineBorder,
                    onClick = { onSend(phrase, uiState.activeSpeaker) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = {
                    Text(
                        text = "Message",
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) onSend(clean, null)
                }),
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.crystalBlue,
                    unfocusedBorderColor = tokens.hairlineBorder,
                    focusedContainerColor = tokens.surfacePrimary,
                    unfocusedContainerColor = tokens.surfacePrimary,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("utterance_text_input")
            )

            Surface(
                shape = CircleShape,
                color = if (draft.isNotBlank()) tokens.textPrimary else tokens.surfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (draft.isNotBlank()) tokens.textPrimary else tokens.hairlineBorder
                ),
                modifier = Modifier
                    .size(50.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = draft.isNotBlank()) {
                        val clean = draft.trim()
                        if (clean.isNotEmpty()) onSend(clean, null)
                    }
                    .testTag("send_utterance_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (draft.isNotBlank()) tokens.inkOnBright else tokens.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidCrystalChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun LiquidCrystalCallDock(
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    onToggleMute: () -> Unit,
    onOpenLanguageSwitch: () -> Unit,
    onToggleSpeakerphone: () -> Unit,
    onEndCall: () -> Unit
) {
    val tokens = rememberCallSurfaceTokens()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(tokens.dockRadius),
            color = tokens.surfaceDock,
            border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.glassTopSheen)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidDockButton(
                    icon = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    label = if (isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute),
                    iconTint = if (isMuted) tokens.inkOnBright else tokens.textPrimary,
                    circleColor = if (isMuted) tokens.textPrimary else tokens.surfaceElevated,
                    tokens = tokens,
                    isActive = isMuted,
                    onClick = onToggleMute,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mute_button")
                )

                LiquidDockButton(
                    icon = Icons.Rounded.Translate,
                    label = stringResource(R.string.switch_languages),
                    iconTint = tokens.textPrimary,
                    circleColor = tokens.surfaceElevated,
                    tokens = tokens,
                    onClick = onOpenLanguageSwitch,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("switch_language_button")
                )

                LiquidDockButton(
                    icon = if (isSpeakerOn) Icons.Rounded.SpeakerPhone else Icons.Rounded.Hearing,
                    label = if (isSpeakerOn) stringResource(R.string.speaker) else stringResource(R.string.earpiece),
                    iconTint = if (isSpeakerOn) tokens.inkOnBright else tokens.textPrimary,
                    circleColor = if (isSpeakerOn) tokens.textPrimary else tokens.surfaceElevated,
                    tokens = tokens,
                    isActive = isSpeakerOn,
                    onClick = onToggleSpeakerphone,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auto_speak_button")
                )

                LiquidDockButton(
                    icon = Icons.Rounded.CallEnd,
                    label = stringResource(R.string.end_call),
                    iconTint = Color.White,
                    circleColor = tokens.crystalCoral,
                    tokens = tokens,
                    isPill = true,
                    isActive = true,
                    onClick = onEndCall,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("end_call_button")
                )
            }
        }
    }
}

@Composable
private fun LiquidDockButton(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    circleColor: Color,
    tokens: CallSurfaceTokens,
    isPill: Boolean = false,
    isActive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedCircle by animateColorAsState(
        targetValue = circleColor,
        animationSpec = tween(160),
        label = "lc_dock_circle_$label"
    )
    val animatedTint by animateColorAsState(
        targetValue = iconTint,
        animationSpec = tween(160),
        label = "lc_dock_tint_$label"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = animatedCircle,
            border = if (isPill) null else BorderStroke(1.dp, tokens.hairlineBorder),
            modifier = if (isPill) Modifier.width(66.dp).height(54.dp) else Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = animatedTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) tokens.textPrimary else tokens.textSecondary,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidCrystalLanguageMenuSheet(
    uiState: LiveBridgeUiState,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit,
    onSelectVoiceProfile: (VoiceProfile) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onToggleBatterySaver: () -> Unit,
    onSwapLanguages: () -> Unit,
    onDismiss: () -> Unit,
    onSelectVoiceTone: (VoiceTone) -> Unit = {},
    onSelectVoicePreviewLanguage: (String) -> Unit = {},
    onTestVoiceNow: () -> Unit = {},
    onToggleAiAssistant: () -> Unit = {}
) {
    val tokens = rememberCallSurfaceTokens()
    val sourceDisplayLabel = if (uiState.sourceLanguage.code == "auto" && uiState.detectedSourceLanguage != null) {
        "Auto-Detect (${uiState.detectedSourceLanguage.name})"
    } else {
        uiState.sourceLanguage.name
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.sheetSurface,
        contentColor = tokens.textPrimary,
        scrimColor = tokens.sheetScrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = tokens.hairlineBorderStrong,
                width = 38.dp
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Languages & Voice",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary
            )

            Surface(
                shape = RoundedCornerShape(tokens.innerBubbleRadius),
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onPickSource)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.glassTopSheen)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.source_language_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.crystalMint,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = sourceDisplayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("Change", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                }
            }

            Surface(
                shape = RoundedCornerShape(tokens.innerBubbleRadius),
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onPickTarget)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.glassTopSheen)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.target_language_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.crystalBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = uiState.targetLanguage.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("Change", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
                }
            }

            HorizontalDivider(color = tokens.hairlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Persona",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = uiState.voiceProfile.personaTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairlineBorder)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(VoiceProfile.MALE, VoiceProfile.FEMALE).forEach { profile ->
                            val selected = uiState.voiceProfile == profile
                            Surface(
                                shape = CircleShape,
                                color = if (selected) tokens.textPrimary else Color.Transparent,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSelectVoiceProfile(profile) }
                                    .testTag("sheet_voice_${profile.id}")
                            ) {
                                Text(
                                    text = profile.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) tokens.inkOnBright else tokens.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceTone.entries.forEach { tone ->
                    val selected = uiState.voiceTone == tone
                    Surface(
                        shape = CircleShape,
                        color = if (selected) tokens.textPrimary else tokens.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) tokens.textPrimary else tokens.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectVoiceTone(tone) }
                            .testTag("sheet_tone_${tone.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = tone.titleEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) tokens.inkOnBright else tokens.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("en-IN" to "English", "ta-IN" to "தமிழ்", "hi-IN" to "हिन्दी").forEach { (code, label) ->
                    val selected = uiState.voicePreviewLanguageCode.equals(code, ignoreCase = true)
                    Surface(
                        shape = CircleShape,
                        color = if (selected) tokens.crystalBlueFill else tokens.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) tokens.textPrimary else tokens.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectVoicePreviewLanguage(code) }
                            .testTag("sheet_lang_${code.substringBefore("-")}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (uiState.aiAssistantEnabled) tokens.crystalMintFill else tokens.crystalCoralFill,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.aiAssistantEnabled) tokens.hairlineBorderStrong else tokens.crystalCoral.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleAiAssistant)
                        .testTag("sheet_voice_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (uiState.aiAssistantEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = if (uiState.aiAssistantEnabled) tokens.textPrimary else tokens.crystalCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.aiAssistantEnabled) "Voice On" else "Voice Muted",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick = onTestVoiceNow,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.surfaceElevated,
                        contentColor = tokens.textPrimary
                    ),
                    border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                    modifier = Modifier
                        .weight(1.25f)
                        .minimumInteractiveComponentSize()
                        .testTag("sheet_test_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Test Voice / Speak Now",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (uiState.offlineModeEnabled) tokens.crystalAmberFill else tokens.surfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.offlineModeEnabled) tokens.crystalAmber.copy(alpha = 0.5f) else tokens.hairlineBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleOfflineMode)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (uiState.offlineModeEnabled) tokens.crystalAmber else tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.offline_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (uiState.batterySaverEnabled) tokens.crystalMintFill else tokens.surfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.batterySaverEnabled) tokens.crystalMint.copy(alpha = 0.5f) else tokens.hairlineBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleBatterySaver)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatterySaver,
                            contentDescription = null,
                            tint = if (uiState.batterySaverEnabled) tokens.crystalMint else tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.battery_saver),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Button(
                onClick = onSwapLanguages,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.textPrimary,
                    contentColor = tokens.inkOnBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = tokens.inkOnBright
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Swap Languages",
                    color = tokens.inkOnBright,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
