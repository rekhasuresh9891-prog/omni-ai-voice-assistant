package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.DialerContact
import com.example.data.DialerFilter
import com.example.data.DialerRecentCall
import com.example.data.VoiceProfile
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.model.PlatformAppearanceStyle
import com.example.ui.theme.ElectricCyan

val DialerObsidianBg = Color(0xFF000000)
val DialerBorderSubtle = Color(0x2BFFFFFF)
val DialerBlueChipBg = Color(0xFFFFFFFF)
val DialerTextPrimary = Color(0xFFFFFFFF)
val DialerTextMuted = Color(0xFFD0D6E2)
val DialerGoogleBlue = Color(0xFFFFFFFF)

enum class DialerBottomTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home),
    KEYPAD("Keypad", Icons.Rounded.Dialpad),
    MESSAGES("Messages", Icons.AutoMirrored.Rounded.Chat)
}

@Composable
fun ContactLetterAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    isSpam: Boolean = false
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar() ?: '?'
    val bgColor = if (isSpam) Color(0xFFFF453A) else Color(0xFFFFFFFF)

    Surface(
        shape = CircleShape,
        color = if (isSpam) Color(0x26FF453A) else Color(0xFF171B24),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSpam) Color(0x66FF453A) else Color(0x3DFFFFFF)
        ),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initial.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = bgColor
            )
        }
    }
}

@Composable
fun GoogleDialerDrawerContent(
    appearanceStyle: PlatformAppearanceStyle,
    onOpenContacts: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoiceHistory: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onOpenHelpFeedback: () -> Unit,
    onLogout: () -> Unit = {},
    onCloseDrawer: () -> Unit
) {
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)

    ModalDrawerSheet(
        drawerShape = drawerShape,
        drawerContainerColor = Color(0xFF0A0C10),
        drawerContentColor = DialerTextPrimary,
        drawerTonalElevation = 0.dp,
        modifier = Modifier
            .widthIn(max = 310.dp)
            .border(
                width = 1.dp,
                color = if (isCrystal) Color(0x38FFFFFF) else DialerBorderSubtle,
                shape = drawerShape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = DialerGoogleBlue.copy(alpha = 0.2f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = DialerGoogleBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Phone",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = DialerTextPrimary,
                    modifier = Modifier.testTag("drawer_phone_title")
                )
            }

            HorizontalDivider(
                color = DialerBorderSubtle,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            val itemColors = NavigationDrawerItemDefaults.colors(
                unselectedContainerColor = Color.Transparent,
                unselectedTextColor = DialerTextPrimary,
                unselectedIconColor = DialerTextMuted
            )

            NavigationDrawerItem(
                label = { Text("Contacts", fontWeight = FontWeight.Medium) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenContacts()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = null,
                        tint = DialerGoogleBlue
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_contacts_item")
            )

            NavigationDrawerItem(
                label = {
                    Column {
                        Text("Settings", fontWeight = FontWeight.Medium)
                        Text(
                            text = if (isCrystal) "Liquid Crystal glass style" else "Android UI",
                            style = MaterialTheme.typography.labelSmall,
                            color = DialerTextMuted
                        )
                    }
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenSettings()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = DialerTextPrimary
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_settings_item")
            )

            NavigationDrawerItem(
                label = {
                    Column {
                        Text("Voice History", fontWeight = FontWeight.Medium)
                        Text(
                            text = "Last 10 transcribed replays",
                            style = MaterialTheme.typography.labelSmall,
                            color = DialerTextMuted
                        )
                    }
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenVoiceHistory()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_voice_history_item")
            )

            NavigationDrawerItem(
                label = { Text("Clear call history", fontWeight = FontWeight.Medium) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onRequestClearHistory()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = DialerTextMuted
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_clear_history_item")
            )

            NavigationDrawerItem(
                label = { Text("Help and feedback", fontWeight = FontWeight.Medium) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenHelpFeedback()
                },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = DialerTextMuted
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_help_feedback_item")
            )

            NavigationDrawerItem(
                label = {
                    Text(
                        text = "Log out",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF28B82)
                    )
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onLogout()
                },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Log out",
                        tint = Color(0xFFF28B82)
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_logout_item")
            )
        }
    }
}



@Composable
fun GoogleDialerHomeView(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: DialerFilter,
    onSelectFilter: (DialerFilter) -> Unit,
    favouritesCollapsed: Boolean,
    onToggleFavouritesCollapsed: () -> Unit,
    contacts: List<DialerContact>,
    recentCalls: List<DialerRecentCall>,
    appearanceStyle: PlatformAppearanceStyle,
    dialedNumber: String = "",
    sampleShareText: String = "",
    isOnline: Boolean = true,
    pendingSyncCount: Int = 0,
    onOpenContinuitySheet: () -> Unit = {},
    onOpenDrawer: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenAddContact: (String) -> Unit,
    onCallContact: (DialerContact) -> Unit,
    onCallRecent: (DialerRecentCall) -> Unit,
    onToggleRecentSpam: (DialerRecentCall) -> Unit,
    onDeleteRecent: (DialerRecentCall) -> Unit,
    onToggleFavourite: (DialerContact) -> Unit,
    onLogout: () -> Unit = {}
) {
    val resolvedSampleText = sampleShareText.ifBlank {
        stringResource(R.string.quick_share_sample_text, BrandConfig.APP_NAME)
    }
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val searchSurfaceColor = if (isCrystal) Color(0xCC111620) else Color(0xFF0E1016)
    val searchBorderColor = if (isCrystal) Color(0x38FFFFFF) else DialerBorderSubtle
    val searchShape = RoundedCornerShape(if (isCrystal) 28.dp else 18.dp)

    val favourites = remember(contacts) { contacts.filter { it.isFavourite } }

    val filteredRecents = remember(recentCalls, selectedFilter, searchQuery) {
        recentCalls.filter { recent ->
            val matchesFilter = when (selectedFilter) {
                DialerFilter.ALL -> true
                DialerFilter.MISSED -> recent.direction == com.example.data.CallLogDirection.MISSED
                DialerFilter.CONTACTS -> contacts.any { c -> c.phoneNumber.filter { it.isDigit() } == recent.phoneNumber.filter { it.isDigit() } }
                DialerFilter.NON_SPAM -> !recent.isSpam
                DialerFilter.SPAM -> recent.isSpam
            }
            val matchesQuery = searchQuery.isBlank() ||
                recent.contactName.contains(searchQuery, ignoreCase = true) ||
                recent.phoneNumber.contains(searchQuery)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DialerObsidianBg),
        contentPadding = PaddingValues(bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Search Pill
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = searchShape,
                    color = searchSurfaceColor,
                    border = BorderStroke(1.dp, searchBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_profile_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open menu",
                                tint = DialerTextPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search contacts",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = DialerTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = DialerTextPrimary),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dialer_search_input")
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = DialerTextMuted
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenVoiceSearch,
                            modifier = Modifier.testTag("dialer_voice_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = DialerGoogleBlue
                            )
                        }
                    }
                }
            }
        }

        // Local Mode / Continuity Status Badge Indicator
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                ContinuityStatusBadge(
                    isOnline = isOnline,
                    pendingCount = pendingSyncCount,
                    onClick = onOpenContinuitySheet
                )
            }
        }

        // Filter Chips Row
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(DialerFilter.entries) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xCC0D1016),
                            selectedContainerColor = DialerBlueChipBg,
                            labelColor = DialerTextMuted,
                            selectedLabelColor = Color(0xFF05070A)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = DialerBorderSubtle,
                            selectedBorderColor = Color.White
                        ),
                        modifier = Modifier.testTag("dialer_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }



        // Favourites Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Favourites",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = DialerTextPrimary
                    )
                    TextButton(
                        onClick = onOpenContacts,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = DialerGoogleBlue
                        )
                    ) {
                        Text("View contacts")
                    }
                }

                if (!favouritesCollapsed) {
                    if (favourites.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Star contacts to see them here",
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(favourites, key = { it.id }) { contact ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clickable { onCallContact(contact) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Box {
                                        ContactLetterAvatar(name = contact.name, size = 52.dp)
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF1B2230),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .align(Alignment.BottomEnd)
                                                .border(1.dp, DialerBorderSubtle, CircleShape)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DialerTextPrimary,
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

        // Today Header / Recents List
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = DialerTextPrimary
                )
            }
        }

        if (filteredRecents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recent calls",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DialerTextMuted
                    )
                }
            }
        } else {
            items(filteredRecents, key = { it.id }) { recent ->
                Surface(
                    onClick = { onCallRecent(recent) },
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ContactLetterAvatar(name = recent.contactName.ifBlank { recent.phoneNumber })

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = recent.contactName.ifBlank { recent.phoneNumber },
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (recent.isSpam) Color(0xFFF28B82) else DialerTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when (recent.direction) {
                                        com.example.data.CallLogDirection.OUTGOING -> Icons.Rounded.Call
                                        com.example.data.CallLogDirection.INCOMING -> Icons.Rounded.Call
                                        com.example.data.CallLogDirection.MISSED -> Icons.Rounded.Call
                                    },
                                    contentDescription = null,
                                    tint = when (recent.direction) {
                                        com.example.data.CallLogDirection.MISSED -> Color(0xFFFF453A)
                                        else -> Color(0xFFD0D6E2)
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Mobile • ${recent.timeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DialerTextMuted
                                )
                                if (recent.isSpam) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFF28B82).copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "Spam",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFF28B82),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(onClick = { onCallRecent(recent) }) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call",
                                tint = DialerGoogleBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleDialerKeypadView(
    dialedNumber: String,
    contacts: List<DialerContact>,
    appearanceStyle: PlatformAppearanceStyle,
    sampleShareText: String = "",
    onAppendDigit: (Char) -> Unit,
    onBackspaceDigit: () -> Unit,
    onClearNumber: () -> Unit,
    onSelectSuggestedContact: (DialerContact) -> Unit,
    onCallSuggestedContact: (DialerContact) -> Unit,
    onOpenAddContact: (String) -> Unit,
    onPlaceCall: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val resolvedSampleText = sampleShareText.ifBlank {
        stringResource(R.string.quick_share_sample_text, BrandConfig.APP_NAME)
    }
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val cardSurface = if (isCrystal) Color(0xCC111722) else Color(0xFF10141D)
    val keySurface = if (isCrystal) Color(0xCC111622) else Color(0xFF0E1016)
    val styleBorder = if (isCrystal) Color(0x38FFFFFF) else DialerBorderSubtle
    val keyCorner = if (isCrystal) 24.dp else 16.dp

    val suggested = remember(contacts, dialedNumber) {
        val query = dialedNumber.filter { it.isDigit() }
        if (query.isEmpty()) {
            contacts.take(3)
        } else {
            contacts.filter { c ->
                c.phoneNumber.filter { it.isDigit() }.contains(query) || c.name.contains(query, ignoreCase = true)
            }.take(3)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DialerObsidianBg)
    ) {
        val viewportHeight = maxHeight
        val isCompact = viewportHeight < 520.dp
        val keyHeight = if (isCompact) 46.dp else 54.dp
        val rowSpacing = if (isCompact) 6.dp else 8.dp
        val callButtonHeight = if (isCompact) 48.dp else 52.dp
        val vertPadding = if (isCompact) 6.dp else 12.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = viewportHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = vertPadding),
            verticalArrangement = if (isCompact) {
                Arrangement.spacedBy(6.dp)
            } else {
                Arrangement.SpaceBetween
            }
        ) {
            // Suggested matching contacts top section
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Suggested",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = DialerTextMuted
                )

                if (suggested.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(if (isCrystal) 16.dp else 12.dp),
                        color = cardSurface,
                        border = BorderStroke(1.dp, styleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = if (isCompact) 8.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dialedNumber.ifEmpty { "Enter number or search" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DialerTextMuted
                            )
                            if (dialedNumber.isNotEmpty()) {
                                TextButton(onClick = { onOpenAddContact(dialedNumber) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add contact")
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (contact in suggested) {
                            Surface(
                                shape = RoundedCornerShape(if (isCrystal) 16.dp else 12.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, styleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSelectSuggestedContact(contact) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(if (isCompact) 6.dp else 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = DialerTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        style = MaterialTheme.typography.labelSmall,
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

            // Dialed Number Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isCompact) 2.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 48.dp)
                ) {
                    Text(
                        text = dialedNumber.ifEmpty { " " },
                        style = (if (isCompact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge).copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = DialerTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dialpad_number_display")
                    )
                }
                if (dialedNumber.isNotEmpty()) {
                    IconButton(
                        onClick = onBackspaceDigit,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .testTag("dialpad_backspace_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            tint = DialerTextMuted
                        )
                    }
                }
            }

            // 3x4 Keypad Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                val rows = listOf(
                    listOf(Triple('1', "", "1"), Triple('2', "ABC", "2"), Triple('3', "DEF", "3")),
                    listOf(Triple('4', "GHI", "4"), Triple('5', "JKL", "5"), Triple('6', "MNO", "6")),
                    listOf(Triple('7', "PQRS", "7"), Triple('8', "TUV", "8"), Triple('9', "WXYZ", "9")),
                    listOf(Triple('*', "", "*"), Triple('0', "+", "0"), Triple('#', "", "#"))
                )

                for (row in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for ((digit, letters, tagNum) in row) {
                            Surface(
                                shape = RoundedCornerShape(keyCorner),
                                color = keySurface,
                                border = BorderStroke(1.dp, styleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(keyHeight)
                                    .clickable { onAppendDigit(digit) }
                                    .testTag("dialpad_key_$tagNum")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = digit.toString(),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = DialerTextPrimary
                                    )
                                    if (letters.isNotEmpty()) {
                                        Text(
                                            text = letters,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = DialerTextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Call Button Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isCompact) 2.dp else 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPlaceCall,
                        shape = RoundedCornerShape(28.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp, pressedElevation = 2.dp),
                        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF05070A)
                        ),
                        modifier = Modifier
                            .width(180.dp)
                            .height(callButtonHeight)
                            .testTag("dialer_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Call",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }


            }
        }
    }
}

@Composable
fun DialerSettingsSheet(
    appearanceStyle: PlatformAppearanceStyle,
    onSelectAppearanceStyle: (PlatformAppearanceStyle) -> Unit,
    userName: String = "",
    sourceLanguage: LanguageOption = LanguageCatalog.autoDetect,
    targetLanguage: LanguageOption = LanguageCatalog.findByCode("en-IN"),
    voiceProfile: VoiceProfile = VoiceProfile.FEMALE,
    onSaveProfileEdit: (
        name: String,
        source: LanguageOption,
        target: LanguageOption,
        voice: VoiceProfile
    ) -> Unit = { _, _, _, _ -> },
    onOpenFullSetup: () -> Unit = {},
    onOpenHowToUse: () -> Unit = {},
    onLogout: () -> Unit = {},
    onDismiss: () -> Unit,
    aiAssistantEnabled: Boolean = true,
    voiceTone: com.example.data.VoiceTone = com.example.data.VoiceTone.NATURAL_CALM,
    voicePreviewLanguageCode: String = "en-IN",
    isAudioSpeaking: Boolean = false,
    onToggleVoiceEnabled: () -> Unit = {},
    onSelectVoiceProfile: (VoiceProfile) -> Unit = {},
    onSelectVoiceTone: (com.example.data.VoiceTone) -> Unit = {},
    onSelectVoicePreviewLanguage: (String) -> Unit = {},
    onTestVoiceNow: (String) -> Unit = {}
) {
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val dialogBg = if (isCrystal) Color(0xF00B1018) else Color(0xFF0D111A)
    val cardBg = if (isCrystal) Color(0xB8151B27) else Color(0xFF131822)
    val cardCorner = if (isCrystal) 18.dp else 14.dp
    val borderStroke = BorderStroke(1.dp, if (isCrystal) Color(0x38FFFFFF) else DialerBorderSubtle)

    var isEditing by remember { mutableStateOf(false) }
    var editedName by remember(userName) { mutableStateOf(userName) }
    var editedSource by remember(sourceLanguage) { mutableStateOf(sourceLanguage) }
    var editedTarget by remember(targetLanguage) { mutableStateOf(targetLanguage) }
    var editedVoice by remember(voiceProfile) { mutableStateOf(voiceProfile) }

    val availableTargets = remember {
        LanguageCatalog.onboardingGridLanguages.ifEmpty { listOf(LanguageCatalog.findByCode("en-IN")) }
    }
    val availableSources = remember {
        listOf(LanguageCatalog.autoDetect) + availableTargets
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        titleContentColor = DialerTextPrimary,
        textContentColor = DialerTextMuted,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Settings")
                TextButton(
                    onClick = { isEditing = !isEditing },
                    modifier = Modifier.testTag("settings_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit settings",
                        tint = DialerGoogleBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isEditing) "Cancel Edit" else "Edit",
                        color = DialerGoogleBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isEditing) {
                    Surface(
                        shape = RoundedCornerShape(cardCorner),
                        color = cardBg,
                        border = BorderStroke(1.dp, DialerGoogleBlue.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Edit Profile & Translation",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = DialerTextPrimary
                            )
                            OutlinedTextField(
                                value = editedName,
                                onValueChange = { editedName = it.take(40) },
                                label = { Text("Display Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DialerGoogleBlue,
                                    unfocusedBorderColor = DialerBorderSubtle,
                                    focusedTextColor = DialerTextPrimary,
                                    unfocusedTextColor = DialerTextPrimary,
                                    focusedLabelColor = DialerGoogleBlue,
                                    unfocusedLabelColor = DialerTextMuted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_edit_name_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = editedVoice == VoiceProfile.FEMALE,
                                    onClick = { editedVoice = VoiceProfile.FEMALE },
                                    label = { Text("Seema (Female)") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = editedVoice == VoiceProfile.MALE,
                                    onClick = { editedVoice = VoiceProfile.MALE },
                                    label = { Text("Aarav (Male)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val idx = availableSources.indexOfFirst { it.code == editedSource.code }
                                        editedSource = availableSources[(idx + 1) % availableSources.size]
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1A1E27),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("From: ${editedSource.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = {
                                        val idx = availableTargets.indexOfFirst { it.code == editedTarget.code }
                                        editedTarget = availableTargets[(idx + 1) % availableTargets.size]
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1A1E27),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("To: ${editedTarget.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Button(
                                onClick = {
                                    onSaveProfileEdit(editedName, editedSource, editedTarget, editedVoice)
                                    isEditing = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF05070A)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_save_edit_button")
                            ) {
                                Text("Save Changes", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(cardCorner),
                        color = cardBg,
                        border = borderStroke,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Name: ${userName.ifBlank { "This Device" }}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = DialerTextPrimary
                            )
                            Text(
                                text = "Languages: ${sourceLanguage.name} -> ${targetLanguage.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted
                            )
                            Text(
                                text = "Voice: ${voiceProfile.personaTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted
                            )
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenFullSetup()
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Edit Full Assistant Setup", color = DialerTextPrimary)
                            }
                        }
                    }
                }

                Text(
                    text = "Display Style",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = DialerTextPrimary
                )
                Text("Choose appearance for cards, buttons, and surfaces:")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isAndroidSelected = appearanceStyle == PlatformAppearanceStyle.ANDROID_ADAPTIVE
                    Button(
                        onClick = { onSelectAppearanceStyle(PlatformAppearanceStyle.ANDROID_ADAPTIVE) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAndroidSelected) Color.White else cardBg,
                            contentColor = if (isAndroidSelected) Color(0xFF05070A) else DialerTextPrimary
                        ),
                        border = BorderStroke(1.dp, if (isAndroidSelected) Color.White else DialerBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Android UI", fontWeight = FontWeight.SemiBold)
                    }
                    val isCrystalSelected = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
                    Button(
                        onClick = { onSelectAppearanceStyle(PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCrystalSelected) Color.White else cardBg,
                            contentColor = if (isCrystalSelected) Color(0xFF05070A) else DialerTextPrimary
                        ),
                        border = BorderStroke(1.dp, if (isCrystalSelected) Color.White else DialerBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Liquid Crystal", fontWeight = FontWeight.SemiBold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(cardCorner),
                    color = cardBg,
                    border = borderStroke,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Voice Engine",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DialerTextPrimary
                                )
                                Text(
                                    text = when {
                                        isAudioSpeaking -> "Speaking..."
                                        aiAssistantEnabled -> "Voice On"
                                        else -> "Voice Muted"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (aiAssistantEnabled) DialerGoogleBlue else Color(0xFFF28B82),
                                    modifier = Modifier.testTag("settings_voice_status_label")
                                )
                            }
                            Switch(
                                checked = aiAssistantEnabled,
                                onCheckedChange = { onToggleVoiceEnabled() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF05070A),
                                    checkedTrackColor = Color.White,
                                    uncheckedThumbColor = DialerTextMuted,
                                    uncheckedTrackColor = Color(0xFF1F2737)
                                ),
                                modifier = Modifier.testTag("settings_voice_toggle")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = voiceProfile == VoiceProfile.FEMALE,
                                onClick = {
                                    editedVoice = VoiceProfile.FEMALE
                                    onSelectVoiceProfile(VoiceProfile.FEMALE)
                                },
                                label = { Text("Seema (Female)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_voice_female")
                            )
                            FilterChip(
                                selected = voiceProfile == VoiceProfile.MALE,
                                onClick = {
                                    editedVoice = VoiceProfile.MALE
                                    onSelectVoiceProfile(VoiceProfile.MALE)
                                },
                                label = { Text("Aarav (Male)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_voice_male")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.data.VoiceTone.entries.forEach { tone ->
                                FilterChip(
                                    selected = voiceTone == tone,
                                    onClick = { onSelectVoiceTone(tone) },
                                    label = { Text(tone.titleEn, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_tone_${tone.id}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("en-IN" to "English", "ta-IN" to "தமிழ்", "hi-IN" to "हिन्दी").forEach { (code, label) ->
                                FilterChip(
                                    selected = voicePreviewLanguageCode.equals(code, ignoreCase = true),
                                    onClick = { onSelectVoicePreviewLanguage(code) },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_voice_lang_${code.substringBefore("-")}")
                                )
                            }
                        }

                        Button(
                            onClick = { onTestVoiceNow(voicePreviewLanguageCode) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF05070A)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_test_voice_button")
                        ) {
                            Icon(
                                imageVector = if (aiAssistantEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Voice / Speak Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(cardCorner),
                    color = cardBg,
                    border = borderStroke,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenHowToUse() }
                        .testTag("settings_how_to_use_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = DialerGoogleBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.how_to_use_title),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = DialerTextPrimary
                            )
                        }
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelMedium,
                            color = DialerGoogleBlue
                        )
                    }
                }
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    onDismiss()
                    onLogout()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF28B82).copy(alpha = 0.2f),
                    contentColor = Color(0xFFF28B82)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log out", fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ClearCallHistoryConfirmDialog(
    onConfirmClear: () -> Unit,
    onDismiss: () -> Unit,
    appearanceStyle: PlatformAppearanceStyle = PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
) {
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isCrystal) Color(0xF00B1018) else Color(0xFF0D111A),
        titleContentColor = DialerTextPrimary,
        textContentColor = DialerTextMuted,
        title = { Text("Clear call history?") },
        text = { Text("This will remove all recent call records from your history.") },
        confirmButton = {
            Button(
                onClick = onConfirmClear,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF28B82))
            ) {
                Text("Clear", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DialerHelpFeedbackDialog(
    onOpenTermsPrivacy: () -> Unit,
    onDismiss: () -> Unit,
    appearanceStyle: PlatformAppearanceStyle = PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
) {
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val dialogBg = if (isCrystal) Color(0xF00B1018) else Color(0xFF0D111A)
    val cardBg = if (isCrystal) Color(0xB8151B27) else Color(0xFF131822)
    val cardCorner = if (isCrystal) 16.dp else 12.dp
    val borderStroke = BorderStroke(1.dp, if (isCrystal) Color(0x38FFFFFF) else DialerBorderSubtle)

    val guideSteps = listOf(
        R.string.how_to_use_step1_title to R.string.how_to_use_step1_body,
        R.string.how_to_use_step2_title to R.string.how_to_use_step2_body,
        R.string.how_to_use_step3_title to R.string.how_to_use_step3_body,
        R.string.how_to_use_step4_title to R.string.how_to_use_step4_body,
        R.string.how_to_use_step5_title to R.string.how_to_use_step5_body
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        titleContentColor = DialerTextPrimary,
        textContentColor = DialerTextMuted,
        title = {
            Text(
                text = stringResource(R.string.how_to_use_title),
                modifier = Modifier.testTag("how_to_use_dialog_title")
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                guideSteps.forEach { (titleRes, bodyRes) ->
                    Surface(
                        shape = RoundedCornerShape(cardCorner),
                        color = cardBg,
                        border = borderStroke,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = DialerTextPrimary
                            )
                            Text(
                                text = stringResource(bodyRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = DialerTextMuted
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.ai_disclaimer_message),
                    style = MaterialTheme.typography.labelSmall,
                    color = DialerTextMuted,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("guide_ai_disclaimer")
                )

                TextButton(
                    onClick = onOpenTermsPrivacy,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Terms & Privacy", color = DialerGoogleBlue)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        modifier = Modifier.testTag("how_to_use_dialog")
    )
}



