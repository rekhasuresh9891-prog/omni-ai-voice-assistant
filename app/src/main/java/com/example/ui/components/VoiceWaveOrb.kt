package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BridgeConnectionState

/**
 * Black & White Liquid Glass voice orb.
 * Calm concentric frosted glass rings with a targeted crisp white/silver lighting accent when active.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun VoiceWaveOrb(
    connectionState: BridgeConnectionState,
    amplitude: Float,
    spectrumBars: List<Float>,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier,
    batterySaverEnabled: Boolean = false,
    hasError: Boolean = false,
    orbSize: Dp = 156.dp
) {
    val tokens = rememberCallSurfaceTokens()
    val haptics = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_crystal_orb")

    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (batterySaverEnabled) 3200 else 2100,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lc_breath"
    )

    val clampedAmplitude = amplitude.coerceIn(0f, 1f)
    val smoothAmplitude by animateFloatAsState(
        targetValue = clampedAmplitude,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "lc_amp"
    )

    val effectiveReconnecting = connectionState == BridgeConnectionState.RECONNECTING && hasError
    val isActiveVoiceState = connectionState == BridgeConnectionState.LISTENING ||
        connectionState == BridgeConnectionState.TRANSLATING ||
        connectionState == BridgeConnectionState.SPEAKING ||
        effectiveReconnecting

    val ringAccent by animateColorAsState(
        targetValue = when {
            effectiveReconnecting -> tokens.crystalCoral
            connectionState == BridgeConnectionState.MUTED -> tokens.crystalCoral
            connectionState == BridgeConnectionState.LISTENING -> tokens.textPrimary
            connectionState == BridgeConnectionState.TRANSLATING ||
                connectionState == BridgeConnectionState.SPEAKING -> tokens.crystalMint
            else -> tokens.hairlineBorderStrong
        },
        animationSpec = tween(220),
        label = "lc_ring_accent"
    )

    val actionLabel = when {
        effectiveReconnecting -> "Reconnecting…"
        connectionState == BridgeConnectionState.MUTED -> "Voice Muted"
        connectionState == BridgeConnectionState.SPEAKING -> "Speaking..."
        connectionState == BridgeConnectionState.LISTENING -> "Listening..."
        connectionState == BridgeConnectionState.TRANSLATING -> "Translating…"
        else -> "Live translation active"
    }

    val coreIcon = when (connectionState) {
        BridgeConnectionState.LISTENING -> Icons.Rounded.GraphicEq
        BridgeConnectionState.TRANSLATING -> Icons.Rounded.Sync
        BridgeConnectionState.SPEAKING -> Icons.AutoMirrored.Rounded.VolumeUp
        BridgeConnectionState.MUTED -> Icons.Rounded.MicOff
        else -> Icons.Rounded.Mic
    }

    val isMuted = connectionState == BridgeConnectionState.MUTED

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(orbSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension / 2f
                val activeBoost = if (isMuted) 0f else smoothAmplitude * 0.14f

                // Targeted subtle halo focused strictly behind the active voice orb
                if (isActiveVoiceState) {
                    val haloAlpha = 0.22f + smoothAmplitude * 0.14f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ringAccent.copy(alpha = haloAlpha),
                                ringAccent.copy(alpha = haloAlpha * 0.35f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxRadius * 0.96f
                        ),
                        radius = maxRadius * 0.96f,
                        center = center
                    )
                }

                // Outer quiet hairline crystal ring
                drawCircle(
                    color = ringAccent.copy(alpha = if (isMuted) 0.25f else 0.36f),
                    radius = maxRadius * (0.80f + activeBoost) * breathScale,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Inner precision voice ring
                drawCircle(
                    color = ringAccent.copy(alpha = if (isMuted) 0.42f else if (isActiveVoiceState) 0.90f else 0.68f),
                    radius = maxRadius * (0.64f + activeBoost * 0.65f),
                    center = center,
                    style = Stroke(width = 1.75.dp.toPx())
                )
            }

            val coreSize = orbSize * 0.50f
            val coreScale by animateFloatAsState(
                targetValue = when (connectionState) {
                    BridgeConnectionState.LISTENING, BridgeConnectionState.SPEAKING -> 1.0f + clampedAmplitude * 0.06f
                    BridgeConnectionState.TRANSLATING -> 1.02f
                    BridgeConnectionState.MUTED -> 0.95f
                    else -> 1.0f
                },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                label = "lc_core_scale"
            )
            val interactionSource = remember { MutableInteractionSource() }

            Surface(
                shape = CircleShape,
                color = tokens.surfaceElevated,
                border = BorderStroke(
                    width = 1.1.dp,
                    color = if (isActiveVoiceState) ringAccent.copy(alpha = 0.72f) else tokens.hairlineBorderStrong
                ),
                modifier = Modifier
                    .size(coreSize)
                    .graphicsLayer {
                        scaleX = coreScale
                        scaleY = coreScale
                    }
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = ringAccent),
                        role = Role.Button,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOrbClick()
                        }
                    )
                    .semantics { contentDescription = actionLabel }
                    .testTag("voice_orb_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.glassTopSheen)
                ) {
                    AnimatedContent(
                        targetState = coreIcon,
                        transitionSpec = {
                            (fadeIn(tween(160)) + scaleIn(initialScale = 0.9f, animationSpec = tween(160))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.9f, animationSpec = tween(120)))
                        },
                        label = "lc_orb_icon"
                    ) { targetIcon ->
                        Icon(
                            imageVector = targetIcon,
                            contentDescription = null,
                            tint = when {
                                isMuted || effectiveReconnecting -> tokens.crystalCoral
                                isActiveVoiceState -> tokens.textPrimary
                                else -> tokens.textSecondary
                            },
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        AnimatedContent(
            targetState = actionLabel,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
            label = "lc_orb_label"
        ) { targetLabel ->
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textSecondary
            )
        }
    }
}
