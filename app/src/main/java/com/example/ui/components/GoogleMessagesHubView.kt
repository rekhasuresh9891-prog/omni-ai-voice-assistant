package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ShareActionOutcome
import com.example.core.launchMessagesShare
import com.example.data.AiModelCatalog
import com.example.data.DialerContact
import com.example.data.DialerRecentCall
import com.example.data.contactMatchesQueryOrT9
import com.example.data.formatDialerTime
import com.example.model.LocalContinuityItem
import com.example.model.PlatformAppearanceStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

private val GmBlueAccent = Color(0xFFA8C7FA)
private val GmBlueFabBg = Color(0xFF004A77)
private val GmBlueFabContent = Color(0xFFC2E7FF)
private val GmSurfaceElevated = Color(0xFF141821)
private val GmSurfaceCard = Color(0xFF1B202C)
private val GmGeminiSurface = Color(0xFF171E2E)
private val GmReadyMint = Color(0xFF4ADE80)

private enum class MessagesSubScreen {
    CONVERSATIONS,
    NEW_CHAT,
    COMPOSE
}

private data class MessageThreadPreview(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val lastMessage: String,
    val timestampMillis: Long
)

private data class RecentChatContactItem(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val subtitle: String,
    val timestampMillis: Long,
    val timeLabel: String
)

private data class SentBubble(
    val id: String,
    val text: String,
    val timeLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleMessagingHubView(
    appearanceStyle: PlatformAppearanceStyle,
    sampleShareText: String = "",
    recipientPhone: String = "",
    contacts: List<DialerContact> = emptyList(),
    recentCalls: List<DialerRecentCall> = emptyList(),
    userDisplayName: String = "",
    isOnline: Boolean = true,
    queuedDrafts: List<LocalContinuityItem> = emptyList(),
    onQueueMessageDraft: (recipientName: String, recipientPhone: String, body: String) -> Unit = { _, _, _ -> },
    onSendQueuedDraft: (LocalContinuityItem) -> Unit = {},
    onOpenContinuityQueue: () -> Unit = {},
    onOpenContacts: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val styleBorder = if (isCrystal) Color(0x38FFFFFF) else DialerBorderSubtle

    var subScreen by rememberSaveable { mutableStateOf(MessagesSubScreen.CONVERSATIONS) }
    var openedFromConversations by rememberSaveable { mutableStateOf(false) }

    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var conversationSearchQuery by rememberSaveable { mutableStateOf("") }

    var toQuery by rememberSaveable { mutableStateOf("") }
    var usePhoneKeyboard by rememberSaveable { mutableStateOf(false) }

    var activeRecipientName by rememberSaveable { mutableStateOf("") }
    var activeRecipientPhone by rememberSaveable { mutableStateOf("") }
    var composeBody by rememberSaveable { mutableStateOf("") }
    var pendingDraftText by rememberSaveable { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    var showGeminiSheet by remember { mutableStateOf(false) }
    var geminiPrompt by rememberSaveable { mutableStateOf("") }
    var geminiResult by rememberSaveable { mutableStateOf("") }
    var geminiError by remember { mutableStateOf<String?>(null) }
    var isGeneratingGemini by remember { mutableStateOf(false) }

    val recentThreads = remember { mutableStateListOf<MessageThreadPreview>() }
    val sessionMessages = remember { mutableStateListOf<Pair<String, SentBubble>>() }

    val openComposeFor: (name: String, phone: String, fromList: Boolean) -> Unit =
        { name, phone, fromList ->
            activeRecipientName = name.ifBlank { phone }
            activeRecipientPhone = phone
            openedFromConversations = fromList
            if (composeBody.isBlank() && pendingDraftText.isNotBlank()) {
                composeBody = pendingDraftText
                pendingDraftText = ""
            }
            statusNotice = null
            subScreen = MessagesSubScreen.COMPOSE
        }

    BackHandler(enabled = subScreen != MessagesSubScreen.CONVERSATIONS || isSearchExpanded) {
        when {
            subScreen == MessagesSubScreen.COMPOSE -> {
                statusNotice = null
                subScreen = if (openedFromConversations) {
                    MessagesSubScreen.CONVERSATIONS
                } else {
                    MessagesSubScreen.NEW_CHAT
                }
            }
            subScreen == MessagesSubScreen.NEW_CHAT -> {
                subScreen = MessagesSubScreen.CONVERSATIONS
            }
            isSearchExpanded -> {
                isSearchExpanded = false
                conversationSearchQuery = ""
            }
        }
    }

    val launchSmsAndRecord: (String) -> Unit = { rawBody ->
        val body = rawBody.trim()
        if (body.isNotEmpty()) {
            val targetPhone = activeRecipientPhone.trim()
            val targetName = activeRecipientName.trim().ifBlank { targetPhone.ifBlank { "SMS Recipient" } }
            val outcome = launchMessagesShare(
                context = context,
                messageBody = body,
                recipientPhone = targetPhone.ifBlank { null }
            )
            val now = System.currentTimeMillis()
            val threadKey = targetPhone.filter { it.isDigit() }.ifBlank { targetName.lowercase() }
            recentThreads.removeAll { it.id == threadKey }
            recentThreads.add(
                0,
                MessageThreadPreview(
                    id = threadKey,
                    displayName = targetName,
                    phoneNumber = targetPhone,
                    lastMessage = body,
                    timestampMillis = now
                )
            )
            sessionMessages.add(
                threadKey to SentBubble(
                    id = "msg_${now}",
                    text = body,
                    timeLabel = formatDialerTime(now)
                )
            )
            composeBody = ""
            statusNotice = when (outcome) {
                ShareActionOutcome.LAUNCHED ->
                    if (targetPhone.isNotBlank()) "Opened Google Messages for $targetPhone"
                    else "Opened Google Messages composer"
                ShareActionOutcome.COPIED_FALLBACK ->
                    "SMS app unavailable here. Message copied to clipboard."
                ShareActionOutcome.FAILED ->
                    "Unable to launch Google Messages."
            }
        }
    }

    val runGeminiDraft: (String) -> Unit = { rawPrompt ->
        val cleanPrompt = rawPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            geminiError = "Enter a short prompt to generate a message draft."
        } else {
            scope.launch {
                isGeneratingGemini = true
                geminiError = null
                val result = generateSmsDraftWithGemini(cleanPrompt, isOnline = isOnline)
                isGeneratingGemini = false
                result.onSuccess { draft ->
                    geminiResult = draft
                }.onFailure { err ->
                    geminiError = err.message ?: "Unable to generate draft right now. Please try again."
                }
            }
        }
    }

    if (showGeminiSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGeminiSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF121620),
            contentColor = DialerTextPrimary,
            modifier = Modifier.testTag("gemini_draft_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GmBlueAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GmBlueAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Gemini",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DialerTextPrimary
                        )
                        Text(
                            text = "Write, plan, learn and more with Google AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = DialerTextMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Confirm a meeting tomorrow at 11 AM",
                        "Polite callback follow-up",
                        "Share location and arrival update"
                    ).forEach { suggestion ->
                        Surface(
                            shape = CircleShape,
                            color = GmSurfaceCard,
                            border = BorderStroke(1.dp, styleBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    geminiPrompt = suggestion
                                    runGeminiDraft(suggestion)
                                }
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = DialerTextPrimary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = geminiPrompt,
                    onValueChange = { geminiPrompt = it },
                    placeholder = {
                        Text(
                            text = "Ask Gemini to write a message...",
                            color = DialerTextMuted.copy(alpha = 0.6f)
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GmBlueAccent,
                        unfocusedBorderColor = styleBorder,
                        focusedContainerColor = GmSurfaceElevated,
                        unfocusedContainerColor = GmSurfaceElevated,
                        focusedTextColor = DialerTextPrimary,
                        unfocusedTextColor = DialerTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_prompt_input")
                )

                Button(
                    onClick = { runGeminiDraft(geminiPrompt) },
                    enabled = !isGeneratingGemini,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GmBlueAccent,
                        contentColor = Color(0xFF06162E)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("gemini_generate_button")
                ) {
                    if (isGeneratingGemini) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF06162E)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Drafting...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate draft", fontWeight = FontWeight.Bold)
                    }
                }

                geminiError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFF8A80)
                    )
                }

                if (geminiResult.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GmSurfaceElevated,
                        border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = geminiResult,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DialerTextPrimary
                            )
                            OutlinedButton(
                                onClick = {
                                    if (subScreen == MessagesSubScreen.COMPOSE) {
                                        composeBody = geminiResult
                                    } else {
                                        pendingDraftText = geminiResult
                                        val typedDigits = toQuery.filter { it.isDigit() }
                                        if (typedDigits.length >= 3) {
                                            openComposeFor(toQuery.trim(), toQuery.trim(), false)
                                        }
                                    }
                                    showGeminiSheet = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GmBlueAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("gemini_use_draft_button")
                            ) {
                                Text(
                                    text = "Use draft",
                                    color = GmBlueAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DialerObsidianBg)
            .testTag("google_messages_hub_screen")
    ) {
        AnimatedContent(
            targetState = subScreen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "google_messages_subscreen_transition"
        ) { screen ->
            when (screen) {
                MessagesSubScreen.CONVERSATIONS -> ConversationsHomeView(
                    recentThreads = recentThreads,
                    recentCalls = recentCalls,
                    isSearchExpanded = isSearchExpanded,
                    searchQuery = conversationSearchQuery,
                    userDisplayName = userDisplayName,
                    sampleShareText = sampleShareText,
                    isOnline = isOnline,
                    queuedDrafts = queuedDrafts,
                    styleBorder = styleBorder,
                    onToggleSearch = {
                        isSearchExpanded = !isSearchExpanded
                        if (!isSearchExpanded) conversationSearchQuery = ""
                    },
                    onSearchQueryChange = { conversationSearchQuery = it },
                    onOpenProfile = onOpenProfile,
                    onOpenContinuityQueue = onOpenContinuityQueue,
                    onSendQueuedDraft = { draft ->
                        val outcome = launchMessagesShare(
                            context = context,
                            messageBody = draft.body,
                            recipientPhone = draft.recipientPhone.ifBlank { null }
                        )
                        if (outcome != ShareActionOutcome.FAILED) {
                            onSendQueuedDraft(draft)
                        }
                    },
                    onOpenContactChat = { displayName, phone ->
                        openComposeFor(displayName, phone, true)
                    },
                    onStartChat = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        toQuery = ""
                        subScreen = MessagesSubScreen.NEW_CHAT
                    },
                    onUseCallSummary = {
                        pendingDraftText = sampleShareText
                        toQuery = ""
                        subScreen = MessagesSubScreen.NEW_CHAT
                    }
                )

                MessagesSubScreen.NEW_CHAT -> NewChatView(
                    toQuery = toQuery,
                    usePhoneKeyboard = usePhoneKeyboard,
                    contacts = contacts,
                    dialedNumberHint = recipientPhone,
                    styleBorder = styleBorder,
                    onBack = { subScreen = MessagesSubScreen.CONVERSATIONS },
                    onToggleKeyboard = { usePhoneKeyboard = !usePhoneKeyboard },
                    onToQueryChange = { toQuery = it },
                    onOpenGemini = {
                        geminiError = null
                        showGeminiSheet = true
                    },
                    onOpenContacts = onOpenContacts,
                    onSelectPhoneNumber = { number ->
                        openComposeFor(number, number, false)
                    },
                    onSelectContact = { contact ->
                        openComposeFor(contact.name, contact.phoneNumber, false)
                    }
                )

                MessagesSubScreen.COMPOSE -> {
                    val threadKey = activeRecipientPhone.filter { it.isDigit() }
                        .ifBlank { activeRecipientName.trim().lowercase() }
                    val sentInSession = sessionMessages
                        .filter { it.first == threadKey }
                        .map { it.second }

                    ComposeSmsView(
                        recipientName = activeRecipientName,
                        recipientPhone = activeRecipientPhone,
                        composeBody = composeBody,
                        sentBubbles = sentInSession,
                        sampleShareText = sampleShareText,
                        statusNotice = statusNotice,
                        styleBorder = styleBorder,
                        onBack = {
                            statusNotice = null
                            subScreen = if (openedFromConversations) {
                                MessagesSubScreen.CONVERSATIONS
                            } else {
                                MessagesSubScreen.NEW_CHAT
                            }
                        },
                        onComposeBodyChange = { composeBody = it },
                        onInsertSummary = {
                            if (sampleShareText.isNotBlank()) {
                                composeBody = if (composeBody.isBlank()) sampleShareText
                                else "${composeBody.trimEnd()}\n$sampleShareText"
                            }
                        },
                        onQueueDraft = {
                            val body = composeBody.trim()
                            if (body.isNotEmpty()) {
                                onQueueMessageDraft(activeRecipientName, activeRecipientPhone, body)
                                composeBody = ""
                                statusNotice = "Draft saved locally • Sync Ready"
                            }
                        },
                        onOpenGemini = {
                            geminiError = null
                            showGeminiSheet = true
                        },
                        onSendSms = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            launchSmsAndRecord(composeBody)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationsHomeView(
    recentThreads: List<MessageThreadPreview>,
    recentCalls: List<DialerRecentCall>,
    isSearchExpanded: Boolean,
    searchQuery: String,
    userDisplayName: String,
    sampleShareText: String,
    isOnline: Boolean,
    queuedDrafts: List<LocalContinuityItem>,
    styleBorder: Color,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenContinuityQueue: () -> Unit,
    onSendQueuedDraft: (LocalContinuityItem) -> Unit,
    onOpenContactChat: (displayName: String, phoneNumber: String) -> Unit,
    onStartChat: () -> Unit,
    onUseCallSummary: () -> Unit
) {
    val combinedRecentChats = remember(recentThreads.toList(), recentCalls, searchQuery) {
        val mergedByKey = LinkedHashMap<String, RecentChatContactItem>()

        fun interactionKey(name: String, phone: String): String {
            val digits = phone.filter { it.isDigit() }
            return if (digits.length >= 6) {
                "num_${digits.takeLast(10)}"
            } else {
                "name_${name.trim().lowercase()}"
            }
        }

        recentThreads.forEach { thread ->
            val key = interactionKey(thread.displayName, thread.phoneNumber)
            val existing = mergedByKey[key]
            if (existing == null || thread.timestampMillis >= existing.timestampMillis) {
                mergedByKey[key] = RecentChatContactItem(
                    id = key,
                    displayName = thread.displayName,
                    phoneNumber = thread.phoneNumber,
                    subtitle = thread.lastMessage,
                    timestampMillis = thread.timestampMillis,
                    timeLabel = formatDialerTime(thread.timestampMillis)
                )
            }
        }

        recentCalls.filter { !it.isSpam }.forEach { call ->
            val name = call.displayName
            val phone = call.phoneNumber
            if (name.isBlank() && phone.isBlank()) return@forEach
            val key = interactionKey(name, phone)
            val existing = mergedByKey[key]
            if (existing == null || call.timestampMillis > existing.timestampMillis) {
                mergedByKey[key] = RecentChatContactItem(
                    id = key,
                    displayName = name,
                    phoneNumber = phone,
                    subtitle = phone.ifBlank { "Recent call interaction" },
                    timestampMillis = call.timestampMillis,
                    timeLabel = call.timeLabel.ifBlank { formatDialerTime(call.timestampMillis) }
                )
            }
        }

        val q = searchQuery.trim()
        mergedByKey.values
            .sortedByDescending { it.timestampMillis }
            .filter { item ->
                q.isEmpty() ||
                    item.displayName.contains(q, ignoreCase = true) ||
                    item.phoneNumber.contains(q, ignoreCase = true) ||
                    item.subtitle.contains(q, ignoreCase = true)
            }
            .take(5)
    }

    val profileInitial = userDisplayName.trim()
        .firstOrNull { it.isLetterOrDigit() }
        ?.uppercaseChar()
        ?.toString()
        ?: "U"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DialerObsidianBg)
    ) {
        // Top App Bar: Chat logo + "Google Messages" + Search icon + Profile avatar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GmBlueAccent.copy(alpha = 0.18f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            tint = GmBlueAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Text(
                    text = "Google Messages",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp
                    ),
                    color = DialerTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("google_messages_header_title")
                )
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("messages_search_button")
            ) {
                Icon(
                    imageVector = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (isSearchExpanded) "Close search" else "Search messages",
                    tint = DialerTextPrimary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Surface(
                shape = CircleShape,
                color = Color(0xFF233046),
                border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("messages_profile_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = profileInitial,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = GmBlueAccent
                    )
                }
            }
        }

        AnimatedVisibility(visible = isSearchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search conversations",
                        color = DialerTextMuted.copy(alpha = 0.6f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = DialerTextMuted
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = DialerTextMuted
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GmBlueAccent,
                    unfocusedBorderColor = styleBorder,
                    focusedContainerColor = GmSurfaceElevated,
                    unfocusedContainerColor = GmSurfaceElevated,
                    focusedTextColor = DialerTextPrimary,
                    unfocusedTextColor = DialerTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp)
                    .testTag("messages_search_input")
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("messages_recent_chats_list"),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Empty / Intro State + "Start chat" Button
            item(key = "start_chat_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (recentThreads.isEmpty() && combinedRecentChats.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("messages_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = GmSurfaceElevated,
                                border = BorderStroke(1.dp, styleBorder),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = GmBlueAccent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (searchQuery.isBlank()) "No conversations yet" else "No matching chats",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = DialerTextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "Once you start a new conversation, you'll see it listed here"
                                } else {
                                    "Try a different name or tap Start chat below"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onStartChat,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GmBlueFabBg,
                            contentColor = GmBlueFabContent
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("messages_start_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Start chat",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (sampleShareText.isNotBlank() && searchQuery.isBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = GmSurfaceCard,
                            border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onUseCallSummary)
                                .testTag("messages_send_call_summary_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = GmBlueAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Send recent call summary",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GmBlueAccent
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContinuityStatusBadge(
                            isOnline = isOnline,
                            pendingCount = queuedDrafts.size,
                            onClick = onOpenContinuityQueue
                        )
                        if (queuedDrafts.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = GmSurfaceCard,
                                border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onSendQueuedDraft(queuedDrafts.first()) }
                                    .testTag("messages_send_queued_draft_pill")
                            ) {
                                Text(
                                    text = "Send queued (${queuedDrafts.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = GmBlueAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // "Recent Chats" Section Header directly below "Start chat"
            item(key = "recent_chats_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Chats",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DialerTextPrimary,
                        modifier = Modifier.testTag("messages_recent_chats_header")
                    )
                    Text(
                        text = if (combinedRecentChats.isEmpty()) {
                            "Last 5 contacts"
                        } else {
                            "${combinedRecentChats.size} recent"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DialerTextMuted
                    )
                }
            }

            if (combinedRecentChats.isEmpty()) {
                item(key = "recent_chats_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GmSurfaceElevated,
                        border = BorderStroke(1.dp, styleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("messages_recent_chats_empty")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No recent interacted contacts",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = DialerTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Your last 5 messaged or called contacts will appear here with timestamps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(combinedRecentChats, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenContactChat(item.displayName, item.phoneNumber) }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                            .testTag("recent_chat_item_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ContactLetterAvatar(name = item.displayName, size = 44.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = DialerTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.timeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DialerTextMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("recent_chat_timestamp_${item.id}")
                                )
                            }
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewChatView(
    toQuery: String,
    usePhoneKeyboard: Boolean,
    contacts: List<DialerContact>,
    dialedNumberHint: String,
    styleBorder: Color,
    onBack: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onToQueryChange: (String) -> Unit,
    onOpenGemini: () -> Unit,
    onOpenContacts: () -> Unit,
    onSelectPhoneNumber: (String) -> Unit,
    onSelectContact: (DialerContact) -> Unit
) {
    val filteredContacts = remember(contacts, toQuery) {
        contacts.filter { !it.isSpam && contactMatchesQueryOrT9(it, toQuery) }
    }
    val typedDigits = remember(toQuery) { toQuery.filter { it.isDigit() } }
    val showDirectSendRow = typedDigits.length >= 3

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DialerObsidianBg)
            .testTag("new_chat_screen")
    ) {
        // Top Bar: Back arrow, "New chat", Dialpad/Keyboard toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("new_chat_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Google Messages",
                    tint = DialerTextPrimary
                )
            }

            Text(
                text = "New chat",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = DialerTextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .testTag("new_chat_title")
            )

            IconButton(
                onClick = onToggleKeyboard,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("new_chat_keyboard_toggle")
            ) {
                Icon(
                    imageVector = if (usePhoneKeyboard) Icons.Rounded.Keyboard else Icons.Rounded.Dialpad,
                    contentDescription = if (usePhoneKeyboard) "Switch to text keyboard" else "Switch to number keypad",
                    tint = DialerTextPrimary
                )
            }
        }

        // "To: Name, phone number or group" Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "To",
                style = MaterialTheme.typography.bodyLarge,
                color = DialerTextMuted
            )

            Box(modifier = Modifier.weight(1f)) {
                if (toQuery.isEmpty()) {
                    Text(
                        text = "Name, phone number or group",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DialerTextMuted.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = toQuery,
                    onValueChange = onToQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = DialerTextPrimary),
                    cursorBrush = SolidColor(GmBlueAccent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (usePhoneKeyboard) KeyboardType.Phone else KeyboardType.Text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_chat_to_input")
                )
            }

            if (toQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onToQueryChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear recipient query",
                        tint = DialerTextMuted
                    )
                }
            }
        }

        HorizontalDivider(color = styleBorder)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("new_chat_contact_list"),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            if (showDirectSendRow) {
                item(key = "direct_send_row") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GmSurfaceCard,
                        border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPhoneNumber(toQuery.trim()) }
                            .testTag("new_chat_send_to_number_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = GmBlueAccent.copy(alpha = 0.18f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Phone,
                                        contentDescription = null,
                                        tint = GmBlueAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Send to ${toQuery.trim()}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = DialerTextPrimary
                                )
                                Text(
                                    text = "Compose SMS message",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DialerTextMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = DialerTextMuted
                            )
                        }
                    }
                }
            } else if (dialedNumberHint.isNotBlank() && toQuery.isBlank()) {
                item(key = "dialed_number_hint") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GmSurfaceElevated,
                        border = BorderStroke(1.dp, styleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPhoneNumber(dialedNumberHint) }
                            .testTag("new_chat_dialed_hint_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = GmBlueAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Message $dialedNumberHint",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = DialerTextPrimary
                                )
                                Text(
                                    text = "Recent dialed number",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DialerTextMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = DialerTextMuted
                            )
                        }
                    }
                }
            }

            // Gemini Quick-Action Card
            item(key = "gemini_quick_action") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GmGeminiSurface,
                    border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenGemini)
                        .testTag("new_chat_gemini_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GmBlueAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GmBlueAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Gemini",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DialerTextPrimary
                            )
                            Text(
                                text = "Write, plan, learn and more with Google AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = DialerTextMuted
                        )
                    }
                }
            }

            // Contacts Section Header
            item(key = "contacts_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (toQuery.isBlank()) "All contacts" else "Matching contacts",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = DialerTextMuted
                    )
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = GmBlueAccent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenContacts)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("new_chat_manage_contacts_button")
                    )
                }
            }

            if (filteredContacts.isEmpty()) {
                item(key = "empty_contacts") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GmSurfaceElevated,
                        border = BorderStroke(1.dp, styleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                tint = GmBlueAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (contacts.isEmpty()) {
                                    "No saved contacts yet"
                                } else {
                                    "No contacts match \"${toQuery.trim()}\""
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DialerTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Type any phone number above or add a contact to message quickly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onOpenContacts,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("new_chat_open_contacts_button")
                            ) {
                                Text("Open Contacts", color = GmBlueAccent)
                            }
                        }
                    }
                }
            } else {
                items(filteredContacts, key = { it.id }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectContact(contact) }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("new_chat_contact_${contact.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ContactLetterAvatar(name = contact.name, size = 44.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = DialerTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (contact.phoneNumber.isNotBlank()) {
                                Text(
                                    text = contact.phoneNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DialerTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeSmsView(
    recipientName: String,
    recipientPhone: String,
    composeBody: String,
    sentBubbles: List<SentBubble>,
    sampleShareText: String,
    statusNotice: String?,
    styleBorder: Color,
    onBack: () -> Unit,
    onComposeBodyChange: (String) -> Unit,
    onInsertSummary: () -> Unit,
    onQueueDraft: () -> Unit,
    onOpenGemini: () -> Unit,
    onSendSms: () -> Unit
) {
    val headerTitle = recipientName.ifBlank { recipientPhone.ifBlank { "New message" } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DialerObsidianBg)
            .testTag("messages_compose_screen")
    ) {
        // Compose Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("compose_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = DialerTextPrimary
                )
            }

            ContactLetterAvatar(name = headerTitle, size = 38.dp)
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = DialerTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (recipientPhone.isNotBlank() && recipientPhone != headerTitle) {
                    Text(
                        text = recipientPhone,
                        style = MaterialTheme.typography.labelSmall,
                        color = DialerTextMuted,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = GmSurfaceCard,
                border = BorderStroke(1.dp, styleBorder)
            ) {
                Text(
                    text = "SMS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = GmBlueAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        HorizontalDivider(color = styleBorder)

        // Messages history or prompt
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (sentBubbles.isEmpty()) {
                item(key = "compose_intro") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContactLetterAvatar(name = headerTitle, size = 56.dp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = DialerTextPrimary
                        )
                        Text(
                            text = "Messages will open in your device's SMS app via sms: intent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DialerTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(sentBubbles, key = { it.id }) { bubble ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = 18.dp,
                                bottomEnd = 4.dp
                            ),
                            color = Color(0xFF0B3B66),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                text = bubble.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DialerTextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                        Text(
                            text = "SMS • ${bubble.timeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DialerTextMuted,
                            modifier = Modifier.padding(top = 3.dp, end = 4.dp)
                        )
                    }
                }
            }
        }

        // Status / Clipboard Fallback Notice
        AnimatedVisibility(visible = !statusNotice.isNullOrBlank()) {
            statusNotice?.let { notice ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GmSurfaceElevated,
                    border = BorderStroke(1.dp, GmReadyMint.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("messages_status_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = GmReadyMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = DialerTextPrimary
                        )
                    }
                }
            }
        }

        // Optional quick chips (Gemini draft / Call Summary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = GmSurfaceCard,
                border = BorderStroke(1.dp, GmBlueAccent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onOpenGemini)
                    .testTag("compose_open_gemini_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = GmBlueAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Gemini draft",
                        style = MaterialTheme.typography.labelMedium,
                        color = GmBlueAccent
                    )
                }
            }

            if (sampleShareText.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = GmSurfaceCard,
                    border = BorderStroke(1.dp, styleBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onInsertSummary)
                        .testTag("compose_insert_summary_chip")
                ) {
                    Text(
                        text = "Insert call summary",
                        style = MaterialTheme.typography.labelMedium,
                        color = DialerTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (composeBody.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = GmSurfaceCard,
                    border = BorderStroke(1.dp, styleBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onQueueDraft)
                        .testTag("compose_queue_draft_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = GmBlueAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Save draft locally",
                            style = MaterialTheme.typography.labelMedium,
                            color = DialerTextPrimary
                        )
                    }
                }
            }
        }

        // Bottom Text Composer Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = composeBody,
                onValueChange = onComposeBodyChange,
                placeholder = {
                    Text(
                        text = "Text message",
                        color = DialerTextMuted.copy(alpha = 0.65f)
                    )
                },
                maxLines = 5,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GmBlueAccent,
                    unfocusedBorderColor = styleBorder,
                    focusedContainerColor = GmSurfaceElevated,
                    unfocusedContainerColor = GmSurfaceElevated,
                    focusedTextColor = DialerTextPrimary,
                    unfocusedTextColor = DialerTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("compose_message_input")
            )

            Surface(
                shape = CircleShape,
                color = if (composeBody.isNotBlank()) GmBlueAccent else GmSurfaceCard,
                modifier = Modifier
                    .size(48.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(enabled = composeBody.isNotBlank(), onClick = onSendSms)
                    .testTag("compose_send_sms_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send SMS",
                        tint = if (composeBody.isNotBlank()) Color(0xFF06162E) else DialerTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private suspend fun generateSmsDraftWithGemini(
    promptText: String,
    isOnline: Boolean = true
): Result<String> = withContext(Dispatchers.IO) {
    if (!isOnline) {
        return@withContext Result.success(buildLocalSmsDraftFallback(promptText))
    }
    val config = generationConfig {
        temperature = 0.4f
        maxOutputTokens = 180
    }
    val request = content {
        text(
            "Write a concise, polite, ready-to-send SMS text message (plain text only, no markdown, no quotes, under 60 words) for this request: $promptText"
        )
    }
    val modelIds = (AiModelCatalog.FAST_TEXT_MODELS + "gemini-2.5-flash").distinct().take(2)
    val generated = withTimeoutOrNull(5_500L) {
        for (modelId in modelIds) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = modelId,
                    generationConfig = config
                )
                val responseText = withTimeout(3_000L) {
                    model.generateContent(request).text
                }?.trim().orEmpty()
                if (responseText.isNotEmpty()) {
                    return@withTimeoutOrNull responseText
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Fall back swiftly to local draft on connectivity/model failure
            }
        }
        null
    }
    Result.success(generated ?: buildLocalSmsDraftFallback(promptText))
}

private fun buildLocalSmsDraftFallback(promptText: String): String {
    val norm = promptText.trim().lowercase()
    return when {
        norm.contains("meeting") || norm.contains("11 am") ->
            "Hi, confirming our meeting for tomorrow at 11:00 AM. Let me know if you need any updates before we connect."
        norm.contains("callback") || norm.contains("follow") ->
            "Hi! Sorry I missed connecting earlier—please let me know a good time for a quick callback today."
        norm.contains("location") || norm.contains("arrival") || norm.contains("way") ->
            "Hi, I am on the way and will share my live arrival update shortly. See you soon!"
        else ->
            "Hi! Following up regarding: ${promptText.trim().take(120)}. Please let me know when it's convenient to connect."
    }
}
