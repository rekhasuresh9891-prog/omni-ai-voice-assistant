package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LanguageCatalog
import com.example.model.SpeakerRole
import com.example.model.SubtitleTurn
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.SilverSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceHistorySheet(
    turns: List<SubtitleTurn>,
    onReplayTurn: (SubtitleTurn) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Take last 10 transcribed conversations
    val recentTurns = turns.takeLast(10).reversed()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OmniThemeColors.sheetSurface,
        contentColor = PureWhite,
        modifier = Modifier.testTag("voice_history_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Voice History",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "Last ${recentTurns.size} transcribed interactions • Tap to replay",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close voice history",
                        tint = SilverSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (recentTurns.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = SilverSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No transcribed conversations yet.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "Voice calls and spoken interactions will appear here instantly for local audio playback.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    itemsIndexed(recentTurns, key = { _, turn -> turn.id }) { index, turn ->
                        VoiceHistoryItemCard(
                            turn = turn,
                            index = recentTurns.size - index,
                            onReplay = { onReplayTurn(turn) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceHistoryItemCard(
    turn: SubtitleTurn,
    index: Int,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sourceLang = LanguageCatalog.findByCode(turn.detectedLanguageCode)
    val targetLang = LanguageCatalog.findByCode(turn.targetLanguageCode)
    val isUser = turn.speakerRole == SpeakerRole.LOCAL_SPEAKER

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onReplay)
            .testTag("voice_history_item_$index")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isUser) NeonGreen.copy(alpha = 0.15f) else ElectricCyan.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, if (isUser) NeonGreen.copy(alpha = 0.4f) else ElectricCyan.copy(alpha = 0.4f)),
                modifier = Modifier.size(38.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Replay audio",
                        tint = if (isUser) NeonGreen else ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isUser) "You (${sourceLang.name})" else "Assistant (${targetLang.name})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isUser) NeonGreen else ElectricCyan
                        )
                    }
                    if (turn.timestampLabel.isNotBlank()) {
                        Text(
                            text = turn.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverSecondary
                        )
                    }
                }

                if (turn.originalText.isNotBlank() && turn.originalText != turn.translatedText) {
                    Text(
                        text = "Orig: ${turn.originalText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = turn.translatedText.ifBlank { turn.originalText },
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
