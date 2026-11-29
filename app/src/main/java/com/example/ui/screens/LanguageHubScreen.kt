package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DeviceContact
import com.example.core.loadDeviceContacts
import com.example.data.CallLogDirection
import com.example.data.DialerContact
import com.example.data.DialerDirectorySnapshot
import com.example.data.DialerDirectoryStore
import com.example.data.DialerFilter
import com.example.data.DialerRecentCall
import com.example.data.VoiceProfile
import com.example.data.mergeContactsWithDevice
import com.example.data.mergeRecentCallsWithSessions
import com.example.model.CallPresetMode
import com.example.model.CallScreeningMode
import com.example.model.CallSessionRecord
import com.example.model.LanguageOption
import com.example.model.PlatformAppearanceStyle
import com.example.model.PostCallSummary
import com.example.model.SpeakerRole
import com.example.model.SubtitleTurn
import com.example.model.UiState
import com.example.ui.components.ClearCallHistoryConfirmDialog
import com.example.ui.components.ContactsOverlaySheet
import com.example.ui.components.DialerBlueChipBg
import com.example.ui.components.DialerBorderSubtle
import com.example.ui.components.DialerBottomTab
import com.example.ui.components.DialerGoogleBlue
import com.example.ui.components.DialerHelpFeedbackDialog
import com.example.ui.components.DialerObsidianBg
import com.example.ui.components.DialerSettingsSheet
import com.example.ui.components.DialerTextMuted
import com.example.ui.components.DialerTextPrimary
import com.example.ui.components.DialerVoiceSearchModal
import com.example.ui.components.GoogleDialerDrawerContent
import com.example.ui.components.GoogleDialerHomeView
import com.example.ui.components.GoogleDialerKeypadView
import com.example.ui.components.GoogleMessagingHubView
import com.example.ui.components.PostCallSummarySheet
import com.example.ui.components.VoiceHistorySheet
import com.example.core.AuthManager
import com.example.ui.components.TermsPrivacySheet
import com.example.viewmodel.LiveBridgeUiState
import kotlinx.coroutines.launch

@Suppress("UNUSED_PARAMETER")
@Composable
fun LanguageHubScreen(
    bridgeState: LiveBridgeUiState,
    savedContacts: List<DialerContact> = emptyList(),
    dialerCallHistory: List<DialerRecentCall> = emptyList(),
    userDisplayName: String = "",
    isLocalDeviceMode: Boolean = true,
    sessionsState: UiState<List<CallSessionRecord>>? = null,
    onSelectSourceLanguage: (LanguageOption) -> Unit = {},
    onSelectTargetLanguage: (LanguageOption) -> Unit = {},
    onSwapLanguages: () -> Unit = {},
    onSelectPresetMode: (CallPresetMode) -> Unit = {},
    onSelectContactLabel: (String?) -> Unit = {},
    onAppendDialDigit: (Char) -> Unit = {},
    onBackspaceDialDigit: () -> Unit = {},
    onClearDialedNumber: () -> Unit = {},
    onSelectDialedPhoneFromContact: (String?) -> Unit = {},
    onSendQuickChatMessage: (String, SpeakerRole) -> Unit = { _, _ -> },
    onReplayChatTurn: (SubtitleTurn) -> Unit = {},
    onDismissQuickChatError: () -> Unit = {},
    onToggleAiAssistant: () -> Unit = {},
    onSetCallScreeningMode: (CallScreeningMode) -> Unit = {},
    onToggleUrgentRepeatBypass: () -> Unit = {},
    onToggleVipContact: (String) -> Unit = {},
    onToggleOfflineMode: () -> Unit = {},
    onToggleBatterySaver: () -> Unit = {},
    onSelectVoiceProfile: (VoiceProfile) -> Unit = {},
    onReopenOnboarding: () -> Unit = {},
    onLaunchLiveBridge: () -> Unit = {},
    onCallBackFromSummary: (PostCallSummary) -> Unit = {},
    onDismissPostCallSummary: () -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
    onSignOutOrSwitchAccount: () -> Unit = {},
    onAddSavedContact: (DialerContact) -> Unit = {},
    onToggleContactFavourite: (String) -> Unit = {},
    onDeleteSavedContact: (String) -> Unit = {},
    onPlaceDialerCall: (String, String?) -> Unit = { _, _ -> },
    onClearCallHistory: () -> Unit = {},
    onTogglePlatformAppearance: () -> Unit = {},
    onSetPlatformAppearanceStyle: (PlatformAppearanceStyle) -> Unit = {},
    onOpenLogin: () -> Unit = {},
    onUpdateUserName: (String) -> Unit = {},
    isAudioSpeaking: Boolean = false,
    onSelectVoiceTone: (com.example.data.VoiceTone) -> Unit = {},
    onSelectVoicePreviewLanguage: (String) -> Unit = {},
    onTestVoiceNow: (String) -> Unit = {},
    continuityItems: List<com.example.model.LocalContinuityItem> = emptyList(),
    onSaveVoiceNote: (String, String) -> Unit = { _, _ -> },
    onReplayContinuityItem: (com.example.model.LocalContinuityItem) -> Unit = {},
    onSendContinuityDraft: (com.example.model.LocalContinuityItem) -> Unit = {},
    onSyncAllPendingContinuity: () -> Unit = {},
    onDeleteContinuityItem: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val directoryStore = remember(context) { DialerDirectoryStore(context.applicationContext) }
    val directorySnapshot by directoryStore.snapshotFlow.collectAsStateWithLifecycle(
        initialValue = DialerDirectorySnapshot()
    )

    var deviceContacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
    var deviceContactsRefreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(deviceContactsRefreshKey) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            deviceContacts = loadDeviceContacts(context)
        }
    }

    val mergedContacts = remember(directorySnapshot, deviceContacts) {
        mergeContactsWithDevice(directorySnapshot, deviceContacts)
    }

    val historyRecords = (sessionsState as? UiState.Success)?.data.orEmpty()
    val mergedRecents = remember(directorySnapshot, historyRecords, mergedContacts) {
        mergeRecentCallsWithSessions(directorySnapshot, historyRecords, mergedContacts)
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var selectedTab by rememberSaveable { mutableStateOf(DialerBottomTab.HOME) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(DialerFilter.ALL) }
    var favouritesCollapsed by rememberSaveable { mutableStateOf(false) }

    var showVoiceSearchModal by remember { mutableStateOf(false) }
    var showContactsSheet by remember { mutableStateOf(false) }
    var openAddContactOnSheetOpen by remember { mutableStateOf(false) }
    var prefillNewContactPhone by remember { mutableStateOf("") }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showHelpFeedbackDialog by remember { mutableStateOf(false) }
    var showTermsSheet by remember { mutableStateOf(false) }
    var showContinuitySheet by remember { mutableStateOf(false) }
    var showVoiceHistorySheet by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = !drawerState.isOpen && selectedTab != DialerBottomTab.HOME) {
        selectedTab = DialerBottomTab.HOME
    }

    val placeCallWithLog: (name: String?, phone: String) -> Unit = { name, phone ->
        val cleanName = name?.trim().orEmpty()
        val cleanPhone = phone.trim()
        onSelectContactLabel(cleanName.ifEmpty { null })
        onSelectDialedPhoneFromContact(cleanPhone.ifEmpty { null })
        scope.launch {
            directoryStore.logRecentCall(
                contactName = cleanName,
                phoneNumber = cleanPhone.ifEmpty { cleanName },
                direction = CallLogDirection.OUTGOING
            )
        }
        onLaunchLiveBridge()
    }

    val performLogoutToLogin: () -> Unit = {
        showSettingsSheet = false
        showContactsSheet = false
        scope.launch {
            if (drawerState.isOpen) drawerState.close()
        }
        AuthManager.signOut(context, scope)
        onSignOutOrSwitchAccount()
    }

    if (showVoiceSearchModal) {
        DialerVoiceSearchModal(
            onResultRecognized = { spokenText ->
                searchQuery = spokenText
            },
            onDismiss = { showVoiceSearchModal = false }
        )
    }

    if (showContactsSheet) {
        ContactsOverlaySheet(
            selectedPartnerName = bridgeState.contactLabel,
            onSelectPartner = { chosenName ->
                onSelectContactLabel(chosenName)
            },
            onSelectPartnerPhone = { chosenPhone ->
                onSelectDialedPhoneFromContact(chosenPhone)
            },
            onDismiss = {
                showContactsSheet = false
                openAddContactOnSheetOpen = false
                prefillNewContactPhone = ""
                deviceContactsRefreshKey++
            },
            savedContacts = mergedContacts,
            prefillNewContactPhone = prefillNewContactPhone,
            openAddDialogInitially = openAddContactOnSheetOpen,
            onAddContact = { newName, newPhone, isFav ->
                scope.launch {
                    directoryStore.addContact(newName, newPhone, isFav)
                }
            },
            onEditContact = { contact, updatedName, updatedPhone, isFav ->
                scope.launch {
                    directoryStore.updateContact(contact.id, updatedName, updatedPhone, isFav)
                }
            },
            onToggleFavourite = { contact ->
                scope.launch {
                    directoryStore.toggleFavourite(contact.name, contact.phoneNumber)
                }
            },
            onToggleSpam = { contact ->
                scope.launch {
                    directoryStore.toggleSpam(contact.name, contact.phoneNumber)
                }
            },
            onDeleteContact = { contact ->
                scope.launch {
                    directoryStore.deleteSavedContact(contact.id)
                }
            },
            onCallContact = { contact ->
                placeCallWithLog(contact.name, contact.phoneNumber)
            }
        )
    }

    if (showSettingsSheet) {
        DialerSettingsSheet(
            appearanceStyle = bridgeState.platformAppearanceStyle,
            onSelectAppearanceStyle = onSetPlatformAppearanceStyle,
            userName = bridgeState.userName.ifBlank { userDisplayName },
            sourceLanguage = bridgeState.sourceLanguage,
            targetLanguage = bridgeState.targetLanguage,
            voiceProfile = bridgeState.voiceProfile,
            onSaveProfileEdit = { updatedName, srcLang, tgtLang, voice ->
                onUpdateUserName(updatedName)
                onSelectSourceLanguage(srcLang)
                onSelectTargetLanguage(tgtLang)
                onSelectVoiceProfile(voice)
            },
            onOpenFullSetup = onReopenOnboarding,
            onOpenHowToUse = {
                showSettingsSheet = false
                showHelpFeedbackDialog = true
            },
            onLogout = performLogoutToLogin,
            onDismiss = { showSettingsSheet = false },
            aiAssistantEnabled = bridgeState.aiAssistantEnabled,
            voiceTone = bridgeState.voiceTone,
            voicePreviewLanguageCode = bridgeState.voicePreviewLanguageCode,
            isAudioSpeaking = isAudioSpeaking,
            onToggleVoiceEnabled = onToggleAiAssistant,
            onSelectVoiceProfile = onSelectVoiceProfile,
            onSelectVoiceTone = onSelectVoiceTone,
            onSelectVoicePreviewLanguage = onSelectVoicePreviewLanguage,
            onTestVoiceNow = onTestVoiceNow
        )
    }

    if (showClearHistoryConfirm) {
        ClearCallHistoryConfirmDialog(
            onConfirmClear = {
                showClearHistoryConfirm = false
                val sessionIds = historyRecords.map { it.id }
                scope.launch {
                    directoryStore.clearCallHistory(sessionIds)
                }
                sessionIds.forEach { onDeleteSession(it) }
            },
            onDismiss = { showClearHistoryConfirm = false },
            appearanceStyle = bridgeState.platformAppearanceStyle
        )
    }

    if (showHelpFeedbackDialog) {
        DialerHelpFeedbackDialog(
            onOpenTermsPrivacy = { showTermsSheet = true },
            onDismiss = { showHelpFeedbackDialog = false },
            appearanceStyle = bridgeState.platformAppearanceStyle
        )
    }

    if (showTermsSheet) {
        TermsPrivacySheet(onDismiss = { showTermsSheet = false })
    }

    if (showContinuitySheet) {
        com.example.ui.components.ContinuityQueueSheet(
            isOnline = bridgeState.isOnline,
            items = continuityItems,
            onSaveVoiceNote = onSaveVoiceNote,
            onReplayItem = onReplayContinuityItem,
            onSendDraftItem = { item ->
                showContinuitySheet = false
                onSendContinuityDraft(item)
            },
            onSyncAllPending = onSyncAllPendingContinuity,
            onDeleteItem = onDeleteContinuityItem,
            onDismiss = { showContinuitySheet = false }
        )
    }

    if (showVoiceHistorySheet) {
        VoiceHistorySheet(
            turns = bridgeState.subtitles,
            onReplayTurn = { turn ->
                showVoiceHistorySheet = false
                onReplayChatTurn(turn)
            },
            onDismiss = { showVoiceHistorySheet = false }
        )
    }

    val summary = bridgeState.lastCallSummary
    if (!bridgeState.isCallActive && summary != null) {
        PostCallSummarySheet(
            summary = summary,
            onCallBack = { onCallBackFromSummary(summary) },
            onMessageCaller = {
                val followUpNote = summary.keyHighlights.lastOrNull()?.translatedText
                    ?: summary.summaryHeadline
                com.example.core.launchSmsForwardComposer(
                    context = context,
                    recipientPhone = summary.dialedNumber,
                    messageBody = followUpNote
                )
                onDismissPostCallSummary()
            },
            onDismiss = onDismissPostCallSummary
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = DialerObsidianBg.copy(alpha = 0.78f),
        drawerContent = {
            GoogleDialerDrawerContent(
                appearanceStyle = bridgeState.platformAppearanceStyle,
                onOpenContacts = {
                    openAddContactOnSheetOpen = false
                    prefillNewContactPhone = ""
                    showContactsSheet = true
                },
                onOpenSettings = { showSettingsSheet = true },
                onOpenVoiceHistory = { showVoiceHistorySheet = true },
                onRequestClearHistory = { showClearHistoryConfirm = true },
                onOpenHelpFeedback = { showHelpFeedbackDialog = true },
                onLogout = performLogoutToLogin,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        },
        modifier = modifier
    ) {
        val isCrystal = bridgeState.platformAppearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
        val bottomBarBg = if (isCrystal) Color(0xEB07080B) else Color(0xFF06070A)

        Scaffold(
            containerColor = DialerObsidianBg,
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bottomBarBg)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = DialerBorderSubtle)
                    NavigationBar(
                        containerColor = bottomBarBg,
                        contentColor = DialerTextPrimary,
                        tonalElevation = 0.dp
                    ) {
                        DialerBottomTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTab = tab
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DialerTextPrimary,
                                    selectedTextColor = DialerTextPrimary,
                                    indicatorColor = Color(0x26FFFFFF),
                                    unselectedIconColor = DialerTextMuted,
                                    unselectedTextColor = DialerTextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DialerObsidianBg)
                    .padding(innerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.TopCenter)
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            (slideInHorizontally(
                                animationSpec = tween(170, easing = FastOutSlowInEasing)
                            ) { w -> if (forward) w / 10 else -w / 10 } + fadeIn(tween(150))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(130)
                                ) { w -> if (forward) -w / 12 else w / 12 } + fadeOut(tween(110)))
                        },
                        label = "dialer_home_keypad_transition"
                    ) { tab ->
                        when (tab) {
                            DialerBottomTab.HOME -> GoogleDialerHomeView(
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                selectedFilter = selectedFilter,
                                onSelectFilter = { selectedFilter = it },
                                favouritesCollapsed = favouritesCollapsed,
                                onToggleFavouritesCollapsed = { favouritesCollapsed = !favouritesCollapsed },
                                contacts = mergedContacts,
                                recentCalls = mergedRecents,
                                appearanceStyle = bridgeState.platformAppearanceStyle,
                                dialedNumber = bridgeState.dialedNumber,
                                onOpenDrawer = {
                                    scope.launch { drawerState.open() }
                                },
                                onOpenVoiceSearch = { showVoiceSearchModal = true },
                                onOpenContacts = {
                                    openAddContactOnSheetOpen = false
                                    prefillNewContactPhone = ""
                                    showContactsSheet = true
                                },
                                onOpenAddContact = { prefillPhone ->
                                    prefillNewContactPhone = prefillPhone
                                    openAddContactOnSheetOpen = true
                                    showContactsSheet = true
                                },
                                onCallContact = { contact: DialerContact ->
                                    placeCallWithLog(contact.name, contact.phoneNumber)
                                },
                                onCallRecent = { recent: DialerRecentCall ->
                                    placeCallWithLog(recent.contactName.ifBlank { null }, recent.phoneNumber)
                                },
                                onToggleRecentSpam = { recent ->
                                    scope.launch {
                                        directoryStore.toggleSpam(recent.contactName, recent.phoneNumber)
                                    }
                                },
                                onDeleteRecent = { recent ->
                                    scope.launch {
                                        directoryStore.deleteRecentCall(recent.id, recent.sessionId)
                                    }
                                    recent.sessionId?.let { onDeleteSession(it) }
                                },
                                onToggleFavourite = { contact ->
                                    scope.launch {
                                        directoryStore.toggleFavourite(contact.name, contact.phoneNumber)
                                    }
                                },
                                onLogout = performLogoutToLogin
                            )

                            DialerBottomTab.KEYPAD -> GoogleDialerKeypadView(
                                dialedNumber = bridgeState.dialedNumber,
                                contacts = mergedContacts,
                                appearanceStyle = bridgeState.platformAppearanceStyle,
                                onAppendDigit = onAppendDialDigit,
                                onBackspaceDigit = onBackspaceDialDigit,
                                onClearNumber = onClearDialedNumber,
                                onSelectSuggestedContact = { contact ->
                                    onSelectContactLabel(contact.name)
                                    onSelectDialedPhoneFromContact(contact.phoneNumber)
                                },
                                onCallSuggestedContact = { contact ->
                                    placeCallWithLog(contact.name, contact.phoneNumber)
                                },
                                onOpenAddContact = { prefill ->
                                    prefillNewContactPhone = prefill
                                    openAddContactOnSheetOpen = true
                                    showContactsSheet = true
                                },
                                onPlaceCall = {
                                    val matching = mergedContacts.firstOrNull { c ->
                                        c.phoneNumber.filter { it.isDigit() } ==
                                            bridgeState.dialedNumber.filter { it.isDigit() } &&
                                            bridgeState.dialedNumber.isNotBlank()
                                    }
                                    val targetName = matching?.name ?: bridgeState.contactLabel
                                    val targetNumber = bridgeState.dialedNumber
                                    if (targetNumber.isNotBlank() || !targetName.isNullOrBlank()) {
                                        placeCallWithLog(targetName, targetNumber)
                                    }
                                }
                            )

                            DialerBottomTab.MESSAGES -> GoogleMessagingHubView(
                                appearanceStyle = bridgeState.platformAppearanceStyle,
                                sampleShareText = summary?.summaryHeadline?.ifBlank { null }
                                    ?: bridgeState.subtitles.lastOrNull()?.translatedText
                                    ?: "",
                                recipientPhone = bridgeState.dialedNumber,
                                contacts = mergedContacts,
                                recentCalls = mergedRecents,
                                userDisplayName = bridgeState.userName.ifBlank { userDisplayName },
                                onOpenContacts = {
                                    openAddContactOnSheetOpen = false
                                    prefillNewContactPhone = ""
                                    showContactsSheet = true
                                },
                                onOpenProfile = {
                                    showSettingsSheet = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
