package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlatformAppearanceStyle
import com.example.model.SavedContact
import com.example.ui.theme.DarkInk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens

enum class HomeSectionTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home),
    KEYPAD("Keypad", Icons.Rounded.Dialpad)
}

@Composable
fun HomeProfileDrawerSheet(
    appearanceStyle: PlatformAppearanceStyle,
    onOpenContacts: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearCallHistory: () -> Unit,
    onOpenHelpAndFeedback: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val themeColors = OmniVoiceThemeTokens.colors
    val isCrystal = appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
    val drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)

    ModalDrawerSheet(
        drawerShape = drawerShape,
        drawerContainerColor = themeColors.drawerSurface,
        drawerContentColor = themeColors.textPrimary,
        drawerTonalElevation = 0.dp,
        modifier = Modifier
            .widthIn(max = 300.dp)
            .border(
                width = 1.dp,
                color = if (isCrystal) themeColors.glassSpecularBorder else themeColors.borderSubtle,
                shape = drawerShape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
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
                    color = OmniThemeColors.googleBlue.copy(alpha = 0.18f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = OmniThemeColors.googleBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Phone",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = themeColors.textPrimary,
                    modifier = Modifier.testTag("drawer_phone_title")
                )
            }

            HorizontalDivider(
                color = themeColors.borderSubtle,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            val itemColors = NavigationDrawerItemDefaults.colors(
                unselectedContainerColor = Color.Transparent,
                unselectedTextColor = themeColors.textPrimary,
                unselectedIconColor = themeColors.textSecondary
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
                        tint = OmniThemeColors.googleBlue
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
                            color = themeColors.textSecondary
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
                        tint = themeColors.primaryAccent
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_settings_item")
            )

            NavigationDrawerItem(
                label = { Text("Clear call history", fontWeight = FontWeight.Medium) },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onClearCallHistory()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = OmniThemeColors.googleCoral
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
                    onOpenHelpAndFeedback()
                },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = OmniThemeColors.warningAccent
                    )
                },
                colors = itemColors,
                modifier = Modifier.testTag("drawer_help_feedback_item")
            )
        }
    }
}

private data class DialKeySpec(
    val primary: Char,
    val letters: String
)

private val DIAL_KEYS = listOf(
    listOf(DialKeySpec('1', ""), DialKeySpec('2', "ABC"), DialKeySpec('3', "DEF")),
    listOf(DialKeySpec('4', "GHI"), DialKeySpec('5', "JKL"), DialKeySpec('6', "MNO")),
    listOf(DialKeySpec('7', "PQRS"), DialKeySpec('8', "TUV"), DialKeySpec('9', "WXYZ")),
    listOf(DialKeySpec('*', ""), DialKeySpec('0', "+"), DialKeySpec('#', ""))
)

private fun t9DigitsForName(name: String): String {
    val sb = StringBuilder(name.length)
    for (ch in name.lowercase()) {
        val digit = when (ch) {
            in 'a'..'c' -> '2'
            in 'd'..'f' -> '3'
            in 'g'..'i' -> '4'
            in 'j'..'l' -> '5'
            in 'm'..'o' -> '6'
            in 'p'..'s' -> '7'
            in 't'..'v' -> '8'
            in 'w'..'z' -> '9'
            else -> null
        }
        if (digit != null) sb.append(digit)
    }
    return sb.toString()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerSectionContent(
    dialedNumber: String,
    savedContacts: List<SavedContact>,
    onAppendDigit: (Char) -> Unit,
    onBackspaceDigit: () -> Unit,
    onClearDialedNumber: () -> Unit,
    onOpenAddContact: () -> Unit,
    onCallContact: (phoneNumber: String, contactName: String?) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val themeColors = OmniVoiceThemeTokens.colors
    val isCrystal = OmniVoiceThemeTokens.appearanceStyle == PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL

    val suggestedContacts = remember(savedContacts, dialedNumber) {
        val digitsQuery = dialedNumber.filter { it.isDigit() }
        if (digitsQuery.isEmpty()) {
            savedContacts.take(4)
        } else {
            savedContacts.filter { contact ->
                val phoneDigits = contact.phoneNumber.filter { it.isDigit() }
                phoneDigits.contains(digitsQuery) || t9DigitsForName(contact.name).contains(digitsQuery)
            }.take(4)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        val isCompactHeight = maxHeight < 610.dp
        val keyHeight = if (isCompactHeight) 48.dp else 56.dp
        val padGap = if (isCompactHeight) 8.dp else 10.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top "Suggested" list of user-saved contacts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Suggested",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = themeColors.textSecondary,
                        modifier = Modifier.testTag("keypad_suggested_header")
                    )
                    TextButton(
                        onClick = onOpenAddContact,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = OmniThemeColors.googleBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Add contact",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OmniThemeColors.googleBlue
                        )
                    }
                }

                if (suggestedContacts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = themeColors.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isCrystal) themeColors.glassSpecularBorder else themeColors.borderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenAddContact)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (savedContacts.isEmpty()) {
                                    "No saved contacts yet"
                                } else {
                                    "No contacts match $dialedNumber"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textSecondary
                            )
                            Text(
                                text = "+ Add Contact",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = themeColors.primaryAccent
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(suggestedContacts, key = { "sug_${it.id}" }) { contact ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = themeColors.cardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCrystal) themeColors.glassSpecularBorder else themeColors.borderSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onCallContact(contact.phoneNumber, contact.name)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isCrystal) Modifier.background(rememberOmniSpecularSheen()) else Modifier)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ContactLetterAvatar(name = contact.name, size = 36.dp, isSpam = contact.isSpam)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = contact.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = themeColors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = contact.phoneNumber,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = themeColors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Call ${contact.name}",
                                        tint = themeColors.primaryAccent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dialed Number Readout
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isCompactHeight) 4.dp else 8.dp)
            ) {
                Text(
                    text = dialedNumber.ifBlank { "Enter number" },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (isCompactHeight) 24.sp else 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = if (dialedNumber.isNotBlank()) themeColors.textPrimary else themeColors.textSecondary.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("dialer_number_display")
                )
            }

            // Clean 3x4 Rounded Pill Dialpad (1-9, *, 0, #)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(padGap)
            ) {
                DIAL_KEYS.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            val keyInteraction = remember(key.primary) { MutableInteractionSource() }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = themeColors.cardSurfaceElevated,
                                shadowElevation = if (isCrystal) 4.dp else 0.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCrystal) themeColors.glassSpecularBorder else themeColors.borderSubtle
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(keyHeight)
                                    .omniPressFeedback(keyInteraction, 0.94f)
                                    .clip(RoundedCornerShape(50))
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = keyInteraction,
                                        indication = ripple(bounded = true, color = OmniThemeColors.googleBlue)
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAppendDigit(key.primary)
                                    }
                                    .testTag("dialpad_key_${key.primary}")
                            ) {
                                Column(
                                    modifier = if (isCrystal) Modifier.background(rememberOmniSpecularSheen()) else Modifier,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = key.primary.toString(),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = if (isCompactHeight) 20.sp else 22.sp
                                        ),
                                        color = themeColors.textPrimary
                                    )
                                    if (key.letters.isNotEmpty()) {
                                        Text(
                                            text = key.letters,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.6.sp
                                            ),
                                            color = themeColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

            // Green Pill "Call" Button + Backspace Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.size(48.dp))

                val callInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (dialedNumber.isNotBlank()) {
                            onCallContact(dialedNumber, null)
                        } else if (suggestedContacts.isNotEmpty()) {
                            val first = suggestedContacts.first()
                            onCallContact(first.phoneNumber, first.name)
                        }
                    },
                    enabled = dialedNumber.isNotBlank() || suggestedContacts.isNotEmpty(),
                    interactionSource = callInteraction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = themeColors.primaryAccent,
                        contentColor = DarkInk,
                        disabledContainerColor = themeColors.cardSurfaceElevated,
                        disabledContentColor = themeColors.textSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(if (isCompactHeight) 48.dp else 54.dp)
                        .omniPressFeedback(callInteraction, 0.96f)
                        .minimumInteractiveComponentSize()
                        .testTag("dialer_start_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Call",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .combinedClickable(
                            enabled = dialedNumber.isNotEmpty(),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBackspaceDigit()
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClearDialedNumber()
                            }
                        )
                        .testTag("dialer_backspace_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace digit",
                        tint = if (dialedNumber.isNotEmpty()) themeColors.textPrimary else themeColors.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
