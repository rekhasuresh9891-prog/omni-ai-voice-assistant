package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.BrandConfig
import com.example.core.ShareActionOutcome
import com.example.core.launchMessagesShare
import com.example.core.launchSystemShare
import com.example.core.launchWhatsAppShare
import com.example.model.PostCallSummary
import com.example.model.SpeakerRole
import com.example.ui.theme.JetBrainsMonoFontFamily

private fun normalizeSummaryTurnText(text: String): String {
    return text.trim()
        .lowercase()
        .replace(Regex("[।.!?,'\"“”]+"), "")
        .replace(Regex("\\s+"), " ")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostCallSummarySheet(
    summary: PostCallSummary,
    onCallBack: () -> Unit,
    onMessageCaller: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val tokens = rememberCallSurfaceTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showShareSheet by remember { mutableStateOf(false) }
    var shareFallbackNotice by remember { mutableStateOf<String?>(null) }
    var inlineShareNotice by remember { mutableStateOf<String?>(null) }

    val cleanHighlights = remember(summary.keyHighlights) {
        val seenKeys = mutableSetOf<String>()
        summary.keyHighlights.filter { turn ->
            val orig = turn.originalText.trim()
            val trans = turn.translatedText.trim()
            val isNoise = (orig.isEmpty() && trans.isEmpty()) ||
                orig.lowercase() in setOf("[inaudible]", "(inaudible)", "inaudible", "[silence]", "(silence)", "...", "…")
            if (isNoise) {
                false
            } else {
                val key = "${turn.speakerRole.name}|${turn.targetLanguageCode.lowercase()}|${normalizeSummaryTurnText(orig)}|${normalizeSummaryTurnText(trans)}"
                seenKeys.add(key)
            }
        }
    }

    val effectiveTurnCount = if (cleanHighlights.isNotEmpty()) {
        maxOf(summary.turnCount, cleanHighlights.size)
    } else {
        summary.turnCount
    }

    val mins = summary.durationSeconds / 60
    val secs = summary.durationSeconds % 60
    val durationLabel = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    val turnsOrModeLabel = when {
        effectiveTurnCount == 1 -> "1 turn"
        effectiveTurnCount > 1 -> "$effectiveTurnCount turns"
        summary.tookOverDirectly -> "Direct call"
        else -> "Voice call"
    }
    val callerTitle = summary.contactLabel
        ?: summary.dialedNumber
        ?: "Voice Translation Call"

    val trimmedHeadline = summary.summaryHeadline.trim()
    val headlineDuplicatesTurn = trimmedHeadline.isNotEmpty() && cleanHighlights.any { turn ->
        turn.translatedText.trim().equals(trimmedHeadline, ignoreCase = true) ||
            turn.originalText.trim().equals(trimmedHeadline, ignoreCase = true)
    }

    val shareText = buildString {
        appendLine("${BrandConfig.APP_NAME} — Call Summary")
        appendLine("Caller: $callerTitle")
        appendLine("Languages: ${summary.sourceLanguageName} → ${summary.targetLanguageName}")
        appendLine("Duration: $durationLabel • $turnsOrModeLabel")
        if (trimmedHeadline.isNotEmpty() && !headlineDuplicatesTurn) {
            appendLine("Overview: $trimmedHeadline")
        }
        if (cleanHighlights.isNotEmpty()) {
            appendLine()
            appendLine("Transcript ($effectiveTurnCount):")
            cleanHighlights.forEach { turn ->
                appendLine("- ${turn.speakerRole.label} (${turn.detectedLanguageName} → ${turn.targetLanguageName}): ${turn.translatedText}")
            }
        }
    }.trim()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        contentColor = tokens.textPrimary,
        scrimColor = tokens.sheetScrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = tokens.hairlineBorderStrong,
                width = 38.dp
            )
        },
        modifier = Modifier.testTag("post_call_summary_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = tokens.crystalMint,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Call Summary",
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = callerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dismiss_post_call_summary")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss call summary",
                        tint = tokens.textSecondary
                    )
                }
            }

            // Metadata Pills FlowRow (Language Pair, Duration & Turns/Mode, VIP)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = tokens.surfaceElevated,
                    border = BorderStroke(1.dp, tokens.hairlineBorderStrong)
                ) {
                    Text(
                        text = "${summary.sourceLanguageName} → ${summary.targetLanguageName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = tokens.surfacePrimary,
                    border = BorderStroke(1.dp, tokens.hairlineBorder)
                ) {
                    Text(
                        text = "$durationLabel • $turnsOrModeLabel",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = tokens.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (summary.isVipCaller) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.textPrimary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "VIP Caller",
                                tint = tokens.inkOnBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "VIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkOnBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = tokens.hairlineBorder)

            // Transcript & Overview Card
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = tokens.surfacePrimary,
                border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(tokens.glassTopSheen)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (cleanHighlights.isNotEmpty()) {
                            "Transcript ($effectiveTurnCount)"
                        } else {
                            "Session Overview"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.crystalBlue,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (cleanHighlights.isEmpty()) {
                        Text(
                            text = trimmedHeadline.ifEmpty {
                                "Completed ${summary.sourceLanguageName} ↔ ${summary.targetLanguageName} call"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                    } else {
                        if (trimmedHeadline.isNotEmpty() && !headlineDuplicatesTurn) {
                            Text(
                                text = trimmedHeadline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }

                        cleanHighlights.forEach { turn ->
                            val isLocal = turn.speakerRole == SpeakerRole.LOCAL_SPEAKER
                            val roleAccent = if (isLocal) {
                                tokens.crystalMint
                            } else {
                                tokens.crystalBlue
                            }
                            val roleFill = if (isLocal) {
                                tokens.crystalMintFill
                            } else {
                                tokens.crystalBlueFill
                            }

                            Surface(
                                shape = RoundedCornerShape(tokens.innerBubbleRadius),
                                color = tokens.surfaceElevated,
                                border = BorderStroke(1.dp, tokens.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(tokens.glassTopSheen)
                                        .padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = roleFill,
                                                border = BorderStroke(1.dp, roleAccent.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = turn.speakerRole.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = roleAccent,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "${turn.detectedLanguageName} to ${turn.targetLanguageName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = turn.timestampLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.5.sp
                                            ),
                                            color = tokens.textMuted
                                        )
                                    }

                                    Text(
                                        text = turn.translatedText,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.5.sp,
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = tokens.textPrimary
                                    )

                                    if (turn.originalText.isNotBlank() &&
                                        !turn.originalText.equals(turn.translatedText, ignoreCase = true)
                                    ) {
                                        Text(
                                            text = turn.originalText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary Next Actions Row: Call Back & Message
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCallBack()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.textPrimary,
                        contentColor = tokens.inkOnBright
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("summary_call_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = tokens.inkOnBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Call Back",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.inkOnBright,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMessageCaller()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tokens.surfaceElevated,
                        contentColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("summary_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Message",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SummaryShareSheet(
    summaryText: String,
    fallbackNotice: String?,
    onMessagesClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onSystemShareClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = rememberCallSurfaceTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        contentColor = tokens.textPrimary,
        scrimColor = tokens.sheetScrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = tokens.hairlineBorderStrong,
                width = 38.dp
            )
        },
        modifier = Modifier.testTag("summary_share_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Share Summary",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = tokens.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("summary_share_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close share options",
                        tint = tokens.textSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = tokens.surfacePrimary,
                border = BorderStroke(1.dp, tokens.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 19.sp
                    ),
                    color = tokens.textSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .background(tokens.glassTopSheen)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("summary_share_preview")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryShareActionTile(
                    icon = Icons.Rounded.Sms,
                    label = "Messages",
                    accent = tokens.crystalBlue,
                    fill = tokens.crystalBlueFill,
                    testTag = "share_action_messages",
                    onClick = onMessagesClick,
                    modifier = Modifier.weight(1f)
                )
                SummaryShareActionTile(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    label = "WhatsApp",
                    accent = tokens.crystalMint,
                    fill = tokens.crystalMintFill,
                    testTag = "share_action_whatsapp",
                    onClick = onWhatsAppClick,
                    modifier = Modifier.weight(1f)
                )
                SummaryShareActionTile(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    accent = tokens.textPrimary,
                    fill = tokens.surfaceElevated,
                    testTag = "share_action_system",
                    onClick = onSystemShareClick,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = !fallbackNotice.isNullOrBlank()) {
                fallbackNotice?.let { notice ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceElevated,
                        border = BorderStroke(1.dp, tokens.crystalMint.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_share_fallback_notice")
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryShareActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    fill: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = rememberCallSurfaceTokens()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.surfacePrimary,
        border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.glassTopSheen)
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = fill,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                ),
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
