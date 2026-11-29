package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.formatDialerTime
import com.example.model.ContinuityItemType
import com.example.model.LocalContinuityItem
import com.example.model.SyncStatus

private val ContinuitySurfaceDark = Color(0xFF141821)
private val ContinuityCardDark = Color(0xFF1B202C)
private val ContinuityMint = Color(0xFF4ADE80)
private val ContinuityAmber = Color(0xFFFBBF24)
private val ContinuitySky = Color(0xFFA8C7FA)

@Composable
fun ContinuityStatusBadge(
    isOnline: Boolean,
    pendingCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLocalMode = !isOnline || pendingCount > 0
    val badgeText = when {
        !isOnline && pendingCount > 0 -> "Local Mode • Sync Ready ($pendingCount)"
        !isOnline -> "Local Mode • Sync Ready"
        pendingCount > 0 -> "Local Mode • Sync Ready ($pendingCount)"
        else -> "Live Connected"
    }
    val dotColor = if (isLocalMode) ContinuityAmber else ContinuityMint
    val borderColor = if (isLocalMode) ContinuityAmber.copy(alpha = 0.42f) else ContinuityMint.copy(alpha = 0.36f)

    Surface(
        shape = CircleShape,
        color = ContinuitySurfaceDark,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("continuity_status_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = DialerTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContinuityQueueSheet(
    isOnline: Boolean,
    items: List<LocalContinuityItem>,
    onSaveVoiceNote: (title: String, body: String) -> Unit,
    onReplayItem: (LocalContinuityItem) -> Unit,
    onSendDraftItem: (LocalContinuityItem) -> Unit,
    onSyncAllPending: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteDraft by remember { mutableStateOf("") }
    val pendingCount = items.count { it.syncStatus == SyncStatus.PENDING_SYNC }
    val statusLabel = if (!isOnline || pendingCount > 0) {
        "Local Mode • Sync Ready"
    } else {
        "Live Connected"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0E121A),
        contentColor = DialerTextPrimary,
        modifier = Modifier.testTag("continuity_queue_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Live/Local status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isOnline) ContinuityMint.copy(alpha = 0.16f) else ContinuityAmber.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = statusLabel,
                                tint = if (isOnline) ContinuityMint else ContinuityAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DialerTextPrimary
                        )
                        Text(
                            text = if (isOnline) {
                                "Offline summaries, voice notes & queued drafts stay ready anytime"
                            } else {
                                "Offline — notes, summaries & drafts saved locally on device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DialerTextMuted
                        )
                    }
                }

                if (isOnline && pendingCount > 0) {
                    Button(
                        onClick = onSyncAllPending,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ContinuitySky,
                            contentColor = Color(0xFF06162E)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("continuity_sync_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Sync queued items",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Sync ($pendingCount)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }

            // Quick Local Voice Note Saver
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ContinuitySurfaceDark,
                border = BorderStroke(1.dp, DialerBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Quick Local Voice Note",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ContinuitySky
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = {
                                Text(
                                    text = "Save a local reminder or call note...",
                                    color = DialerTextMuted.copy(alpha = 0.6f)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ContinuitySky,
                                unfocusedBorderColor = DialerBorderSubtle,
                                focusedContainerColor = ContinuityCardDark,
                                unfocusedContainerColor = ContinuityCardDark,
                                focusedTextColor = DialerTextPrimary,
                                unfocusedTextColor = DialerTextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("continuity_voice_note_input")
                        )
                        Button(
                            onClick = {
                                val clean = noteDraft.trim()
                                if (clean.isNotEmpty()) {
                                    onSaveVoiceNote("Voice Note", clean)
                                    noteDraft = ""
                                }
                            },
                            enabled = noteDraft.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ContinuitySky,
                                contentColor = Color(0xFF06162E)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("continuity_save_note_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save voice note",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = DialerBorderSubtle)

            if (items.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ContinuitySurfaceDark,
                    border = BorderStroke(1.dp, DialerBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continuity_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "No queued items yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = DialerTextPrimary
                        )
                        Text(
                            text = "Call summaries, voice notes, and offline message drafts are saved here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DialerTextMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .testTag("continuity_items_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        ContinuityItemRow(
                            item = item,
                            onReplay = { onReplayItem(item) },
                            onSendDraft = { onSendDraftItem(item) },
                            onDelete = { onDeleteItem(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuityItemRow(
    item: LocalContinuityItem,
    onReplay: () -> Unit,
    onSendDraft: () -> Unit,
    onDelete: () -> Unit
) {
    val typeIcon = when (item.type) {
        ContinuityItemType.CALL_SUMMARY -> Icons.Rounded.PhoneCallback
        ContinuityItemType.VOICE_NOTE -> Icons.Rounded.Mic
        ContinuityItemType.MESSAGE_DRAFT -> Icons.AutoMirrored.Rounded.Send
    }
    val isPending = item.syncStatus == SyncStatus.PENDING_SYNC

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ContinuityCardDark,
        border = BorderStroke(1.dp, DialerBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continuity_item_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = item.type.label,
                    tint = ContinuitySky,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DialerTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.type.label} • ${formatDialerTime(item.createdAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DialerTextMuted
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (isPending) ContinuityAmber.copy(alpha = 0.16f) else ContinuityMint.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isPending) Icons.Rounded.Sync else Icons.Rounded.CheckCircle,
                            contentDescription = item.syncStatus.label,
                            tint = if (isPending) ContinuityAmber else ContinuityMint,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = item.syncStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isPending) ContinuityAmber else ContinuityMint
                        )
                    }
                }
            }

            Text(
                text = item.body,
                style = MaterialTheme.typography.bodySmall,
                color = DialerTextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onReplay,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, DialerBorderSubtle),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("continuity_item_replay_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Replay aloud",
                        tint = ContinuitySky,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Replay",
                        style = MaterialTheme.typography.labelMedium,
                        color = DialerTextPrimary
                    )
                }

                if (item.type == ContinuityItemType.MESSAGE_DRAFT) {
                    Button(
                        onClick = onSendDraft,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ContinuitySky,
                            contentColor = Color(0xFF06162E)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("continuity_item_send_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send queued message",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Send",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("continuity_item_delete_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete item",
                        tint = DialerTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
