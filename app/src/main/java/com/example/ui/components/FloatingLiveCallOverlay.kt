package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BridgeConnectionState
import com.example.viewmodel.LiveBridgeUiState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

@Composable
fun FloatingLiveCallOverlay(
    uiState: LiveBridgeUiState,
    onExpand: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
    audioAmplitude: Float = 0f,
    audioAmplitudeFlow: StateFlow<Float>? = null
) {
    val tokens = rememberCallSurfaceTokens()
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val minutes = uiState.callDurationSeconds / 60
    val seconds = uiState.callDurationSeconds % 60
    val timerLabel = "%02d:%02d".format(minutes, seconds)

    val isReconnectingError = uiState.connectionState == BridgeConnectionState.RECONNECTING &&
        !uiState.errorMessage.isNullOrBlank()
    val statusDotColor by animateColorAsState(
        targetValue = when {
            uiState.connectionState == BridgeConnectionState.MUTED || isReconnectingError -> tokens.crystalCoral
            uiState.connectionState == BridgeConnectionState.LISTENING ||
                uiState.connectionState == BridgeConnectionState.TRANSLATING ||
                uiState.connectionState == BridgeConnectionState.SPEAKING -> tokens.textPrimary
            else -> tokens.crystalMint
        },
        label = "lc_floating_dot"
    )

    val latestTurn = uiState.subtitles.lastOrNull()
    val subtitlePreview = latestTurn?.translatedText
        ?: uiState.statusBanner?.takeUnless { it.contains("Reconnecting", ignoreCase = true) && !isReconnectingError }
        ?: "Live translation active"

    val headerLabel = buildString {
        if (!uiState.contactLabel.isNullOrBlank()) {
            append(uiState.contactLabel)
            append(" • ")
        }
        append(timerLabel)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(tokens.dockRadius),
            color = tokens.surfaceDock,
            border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(-220f, 220f)
                        offsetY = (offsetY + dragAmount.y).coerceIn(-800f, 80f)
                    }
                }
                .clickable(onClick = onExpand)
                .testTag("floating_call_overlay")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.glassTopSheen)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    FloatingPulseDot(
                        statusDotColor = statusDotColor,
                        audioAmplitudeFlow = audioAmplitudeFlow,
                        fallbackAmplitude = audioAmplitude
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitlePreview,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (uiState.isMuted) tokens.textPrimary else tokens.surfaceElevated,
                        border = BorderStroke(1.dp, tokens.hairlineBorder),
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleMute)
                            .testTag("floating_mute_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (uiState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = if (uiState.isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute),
                                tint = if (uiState.isMuted) tokens.inkOnBright else tokens.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = tokens.surfaceElevated,
                        border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onExpand)
                            .testTag("floating_expand_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.expand_call),
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = tokens.crystalCoral,
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onEndCall)
                            .testTag("floating_end_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.end_call),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingPulseDot(
    statusDotColor: Color,
    audioAmplitudeFlow: StateFlow<Float>?,
    fallbackAmplitude: Float
) {
    val liveAmplitude = if (audioAmplitudeFlow != null) {
        audioAmplitudeFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackAmplitude
    }
    val pulseScale = 1f + liveAmplitude.coerceIn(0f, 1f) * 0.45f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(20.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .background(statusDotColor.copy(alpha = 0.25f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(statusDotColor, CircleShape)
        )
    }
}
