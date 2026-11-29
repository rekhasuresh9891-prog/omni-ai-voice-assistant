package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlatformAppearanceStyle
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens
import kotlin.math.PI

/**
 * Shared 4-tone Google-inspired accent palette (Blue, Mint, Amber, Coral).
 */
val OmniMultiAccentPalette: List<Color> = listOf(
    OmniThemeColors.googleBlue,
    OmniThemeColors.primaryAccent,
    OmniThemeColors.warningAccent,
    OmniThemeColors.googleCoral
)

/**
 * 60fps tactile spring press scale performed purely on the GPU graphicsLayer (zero layout pass).
 */
fun Modifier.omniPressFeedback(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 440f
        ),
        label = "omni_press_scale"
    )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Adaptive top sheen brush: translucent crystal glass highlight in iOS Liquid Crystal,
 * clean subtle Material tonal highlight in Android Adaptive.
 */
@Composable
fun rememberOmniSpecularSheen(
    accent: Color? = null,
    active: Boolean = false
): Brush {
    val style = OmniVoiceThemeTokens.appearanceStyle
    val isCrystal = style == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    return remember(accent, active, style) {
        val topTint = when {
            active && accent != null -> accent.copy(alpha = if (isCrystal) 0.12f else 0.06f)
            accent != null -> accent.copy(alpha = if (isCrystal) 0.06f else 0.03f)
            else -> Color(if (isCrystal) 0x14FFFFFF else 0x06FFFFFF)
        }
        val midTint = if (isCrystal && active && accent != null) {
            Color(0x04FFFFFF)
        } else {
            Color.Transparent
        }
        Brush.verticalGradient(
            colors = listOf(
                topTint,
                midTint,
                Color.Transparent
            )
        )
    }
}

/**
 * Adaptive 3D specular border brush: crisp silver-white edge in iOS Liquid Crystal,
 * clean uniform hairline outline in Android Adaptive, with optional targeted accent when active.
 */
@Composable
fun rememberOmni3DBorderBrush(
    accent: Color? = null,
    active: Boolean = false
): Brush {
    val style = OmniVoiceThemeTokens.appearanceStyle
    val isCrystal = style == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    return remember(accent, active, style) {
        when {
            active && accent != null -> Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = if (isCrystal) 0.88f else 0.78f),
                    Color(if (isCrystal) 0x52FFFFFF else 0x38FFFFFF),
                    accent.copy(alpha = if (isCrystal) 0.45f else 0.40f)
                )
            )
            accent != null -> Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = if (isCrystal) 0.44f else 0.34f),
                    Color(if (isCrystal) 0x29FFFFFF else 0x1EFFFFFF)
                )
            )
            isCrystal -> Brush.linearGradient(
                colors = listOf(
                    Color(0x47FFFFFF),
                    Color(0x24C8D2E2),
                    Color(0x18FFFFFF)
                )
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color(0x30FFFFFF),
                    Color(0x1CFFFFFF)
                )
            )
        }
    }
}

@Composable
fun omniCardSurfaceColor(elevated: Boolean = false, active: Boolean = false): Color {
    val colors = OmniVoiceThemeTokens.colors
    return when {
        active -> colors.cardActiveTint
        elevated -> colors.cardSurfaceElevated
        else -> colors.cardSurface
    }
}

/**
 * Subtle, refined silver-mint-ice specular sweep for focal interactive containers
 * (replaces distracting rainbow loops).
 */
@Composable
fun rememberOmniRotatingBorderBrush(): Brush {
    val infiniteTransition = rememberInfiniteTransition(label = "omni_rotating_rim")
    val angleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rim_angle"
    )
    val angle = angleState.value
    return remember(angle) {
        val rad = angle * (PI / 180.0).toFloat()
        val cos = kotlin.math.cos(rad)
        val sin = kotlin.math.sin(rad)
        Brush.linearGradient(
            colors = listOf(
                Color(0x52FFFFFF),
                OmniThemeColors.primaryAccent.copy(alpha = 0.58f),
                Color(0x28C4CDD9),
                OmniThemeColors.googleBlue.copy(alpha = 0.45f),
                Color(0x52FFFFFF)
            ),
            start = Offset(120f * (1f - cos), 120f * (1f - sin)),
            end = Offset(120f * (1f + cos), 120f * (1f + sin))
        )
    }
}

@Composable
fun omniCardElevation(active: Boolean = false): Dp {
    val base = OmniVoiceThemeTokens.colors.cardElevationDp
    return if (active) (base + 2).dp else base.dp
}

/**
 * Clean deep black base backdrop (#05070A -> #020305 -> #000000) with optional whisper-subtle
 * monochrome silver depth vignette (no distracting violet/cyan background orbs).
 */
fun Modifier.omniMidnightBackdrop(
    showOrbs: Boolean = false
): Modifier = drawBehind {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                OmniThemeColors.midnightTop,
                OmniThemeColors.midnightMid,
                OmniThemeColors.midnightBottom
            )
        )
    )
    if (showOrbs) {
        val centerGlow = Offset(size.width * 0.5f, size.height * 0.24f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x12FFFFFF),
                    Color(0x068AB4F8),
                    Color.Transparent
                ),
                center = centerGlow,
                radius = size.minDimension * 0.62f
            ),
            radius = size.minDimension * 0.62f,
            center = centerGlow
        )
    }
}

