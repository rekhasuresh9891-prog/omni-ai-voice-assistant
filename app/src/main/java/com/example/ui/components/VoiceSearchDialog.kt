package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceSearchDialog(
    onResultText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val themeColors = OmniVoiceThemeTokens.colors

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isListening by remember { mutableStateOf(false) }
    var liveTranscript by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Listening…") }
    var rmsLevel by remember { mutableFloatStateOf(0.2f) }
    var speechAvailable by remember { mutableStateOf(true) }

    val recognizer = remember {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
        }.getOrNull()
    }

    val startListening = remember(recognizer, context) {
        {
            if (recognizer == null) {
                speechAvailable = false
                isListening = false
                statusMessage = "Voice search isn't available on this device."
            } else {
                speechAvailable = true
                statusMessage = "Listening…"
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                runCatching {
                    recognizer.startListening(intent)
                    isListening = true
                }.onFailure {
                    isListening = false
                    statusMessage = "Unable to start microphone listening."
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            startListening()
        } else {
            statusMessage = "Microphone permission is required for Voice Search."
        }
    }

    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusMessage = "Speak a contact name or number"
                }

                override fun onBeginningOfSpeech() {
                    isListening = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.15f, 1.0f)
                    rmsLevel = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    rmsLevel = 0.15f
                    statusMessage = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic to try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap mic to retry."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed."
                        else -> "Voice search paused. Tap mic to try again."
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isNotEmpty()) {
                        liveTranscript = spoken
                        onResultText(spoken)
                    } else {
                        statusMessage = "Didn't catch that. Tap mic to try again."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        liveTranscript = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
        onDispose {
            runCatching {
                recognizer?.cancel()
                recognizer?.destroy()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (hasMicPermission) {
            startListening()
        } else {
            runCatching { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = themeColors.sheetSurface,
            border = BorderStroke(1.dp, themeColors.borderSubtle),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("voice_search_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Try saying something",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = themeColors.textPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close voice search",
                            tint = themeColors.textSecondary
                        )
                    }
                }

                VoiceSearchGoogleDotsCanvas(
                    isListening = isListening,
                    amplitude = rmsLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                )

                Surface(
                    shape = CircleShape,
                    color = if (isListening) OmniThemeColors.googleBlue else themeColors.cardSurfaceElevated,
                    border = BorderStroke(1.5.dp, OmniThemeColors.googleBlue.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                ) {
                    IconButton(
                        onClick = {
                            if (hasMicPermission) {
                                startListening()
                            } else {
                                runCatching { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_search_retry_mic")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Start voice search",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = liveTranscript.ifBlank { statusMessage },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (liveTranscript.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (liveTranscript.isNotBlank()) themeColors.primaryAccent else themeColors.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (!hasMicPermission) {
                    Button(
                        onClick = {
                            runCatching { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OmniThemeColors.googleBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Allow Microphone", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (!speechAvailable) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Cancel", color = themeColors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceSearchGoogleDotsCanvas(
    isListening: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voice_search_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_search_phase"
    )
    val dotColors = remember {
        listOf(
            OmniThemeColors.googleBlue,
            OmniThemeColors.googleCoral,
            OmniThemeColors.warningAccent,
            OmniThemeColors.primaryAccent
        )
    }

    Canvas(modifier = modifier) {
        val spacing = 22.dp.toPx()
        val totalWidth = spacing * (dotColors.size - 1)
        val startX = (size.width - totalWidth) / 2f
        val centerY = size.height / 2f
        val baseRadius = 5.dp.toPx()

        dotColors.forEachIndexed { idx, color ->
            val wave = if (isListening) {
                abs(sin(phase + idx * 0.85f)) * (0.4f + amplitude * 0.9f)
            } else {
                0f
            }
            val offsetY = if (isListening) -wave * 10.dp.toPx() else 0f
            drawCircle(
                color = color,
                radius = baseRadius + wave * 2.dp.toPx(),
                center = Offset(startX + idx * spacing, centerY + offsetY)
            )
        }
    }
}
