package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import java.util.Locale

private val ModalBgDark = Color(0xFF090B10)
private val ModalBorderSubtle = Color(0x3DFFFFFF)
private val ModalAccentBlue = Color(0xFFFFFFFF)
private val ModalAccentMint = Color(0xFFFFFFFF)
private val ModalInkDark = Color(0xFF05070A)

private enum class VoiceModalPhase {
    REQUESTING_PERMISSION,
    LISTENING,
    ERROR,
    UNAVAILABLE
}

@Composable
fun DialerVoiceSearchModal(
    onResultRecognized: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var phase by remember {
        mutableStateOf(
            if (hasMicPermission) VoiceModalPhase.LISTENING else VoiceModalPhase.REQUESTING_PERMISSION
        )
    }
    var liveTranscript by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Listening…") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var retryCounter by remember { mutableIntStateOf(0) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            phase = VoiceModalPhase.LISTENING
            statusMessage = "Listening…"
            retryCounter++
        } else {
            phase = VoiceModalPhase.ERROR
            statusMessage = "Microphone permission is needed for voice search."
        }
    }

    val activitySpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                onResultRecognized(spoken)
                onDismiss()
                return@rememberLauncherForActivityResult
            }
        }
        phase = VoiceModalPhase.ERROR
        statusMessage = "Didn't catch that. Tap retry to speak."
    }

    LaunchedEffect(Unit) {
        if (!hasMicPermission) {
            runCatching { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    DisposableEffect(hasMicPermission, retryCounter) {
        if (!hasMicPermission) {
            return@DisposableEffect onDispose {}
        }

        val recognizerAvailable = runCatching {
            SpeechRecognizer.isRecognitionAvailable(context)
        }.getOrDefault(false)

        if (!recognizerAvailable) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Try saying something")
            }
            val canLaunchActivity = intent.resolveActivity(context.packageManager) != null
            if (canLaunchActivity) {
                runCatching { activitySpeechLauncher.launch(intent) }
                    .onFailure {
                        phase = VoiceModalPhase.UNAVAILABLE
                        statusMessage = "Speech recognition service is unavailable on this device."
                    }
            } else {
                phase = VoiceModalPhase.UNAVAILABLE
                statusMessage = "Speech recognition service is unavailable on this device."
            }
            return@DisposableEffect onDispose {}
        }

        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (recognizer == null) {
            phase = VoiceModalPhase.UNAVAILABLE
            statusMessage = "Unable to initialize speech recognizer."
            return@DisposableEffect onDispose {}
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                phase = VoiceModalPhase.LISTENING
                statusMessage = "Listening…"
            }

            override fun onBeginningOfSpeech() {
                statusMessage = "Speak now…"
            }

            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                statusMessage = "Processing…"
            }

            override fun onError(error: Int) {
                phase = VoiceModalPhase.ERROR
                statusMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Timed out waiting for voice."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network unavailable for speech recognition."
                    else -> "Voice search could not complete. Try again."
                }
            }

            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrEmpty()) {
                    onResultRecognized(spoken)
                    onDismiss()
                } else {
                    phase = VoiceModalPhase.ERROR
                    statusMessage = "No words recognized. Try again."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrEmpty()) {
                    liveTranscript = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        runCatching { recognizer.startListening(listenIntent) }
            .onFailure {
                phase = VoiceModalPhase.ERROR
                statusMessage = "Could not start voice listener."
            }

        onDispose {
            runCatching { recognizer.cancel() }
            runCatching { recognizer.destroy() }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_search_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ModalBgDark,
            border = BorderStroke(1.dp, ModalBorderSubtle),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dialer_voice_search_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close voice search",
                            tint = Color(0xFFB6C2D4)
                        )
                    }
                }

                Text(
                    text = "Try saying something",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Box(contentAlignment = Alignment.Center) {
                    val outerScale = if (phase == VoiceModalPhase.LISTENING) {
                        pulseScale + (rmsLevel * 0.18f)
                    } else {
                        1f
                    }
                    Surface(
                        shape = CircleShape,
                        color = ModalAccentBlue.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                scaleX = outerScale
                                scaleY = outerScale
                            }
                    ) {}

                    Surface(
                        shape = CircleShape,
                        color = if (phase == VoiceModalPhase.LISTENING) ModalAccentBlue else Color(0xFF1F2737),
                        modifier = Modifier.size(66.dp),
                        onClick = {
                            if (!hasMicPermission) {
                                runCatching { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            } else {
                                liveTranscript = ""
                                phase = VoiceModalPhase.LISTENING
                                statusMessage = "Listening…"
                                retryCounter++
                            }
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search microphone",
                                tint = if (phase == VoiceModalPhase.LISTENING) ModalInkDark else Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = liveTranscript.ifBlank { statusMessage },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (liveTranscript.isNotBlank()) ModalAccentMint else Color(0xFFD0D6E2),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (phase == VoiceModalPhase.ERROR || phase == VoiceModalPhase.UNAVAILABLE) {
                        Button(
                            onClick = {
                                if (!hasMicPermission) {
                                    runCatching { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                } else {
                                    liveTranscript = ""
                                    phase = VoiceModalPhase.LISTENING
                                    statusMessage = "Listening…"
                                    retryCounter++
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModalAccentBlue,
                                contentColor = ModalInkDark
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Try again", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "Cancel",
                            color = if (phase == VoiceModalPhase.LISTENING) Color(0xFFE2E8F0) else ModalInkDark.takeIf { false } ?: Color(0xFFB6C2D4),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
