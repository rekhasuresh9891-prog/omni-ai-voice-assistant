package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.core.DeviceContact
import com.example.core.loadDeviceContacts
import com.example.data.DialerContact
import com.example.data.contactMatchesQueryOrT9

private val SheetObsidian = Color(0xFF080A0E)
private val SlateCardBg = Color(0xFF101319)
private val SlateCardActive = Color(0xFF1A1E26)
private val SlateBorderSubtle = Color(0x2BFFFFFF)
private val SlateBorderStrong = Color(0x52FFFFFF)
private val AccentBlue = Color(0xFFFFFFFF)
private val AccentMint = Color(0xFFFFFFFF)
private val AccentAmber = Color(0xFFE5EAF2)
private val AccentCoral = Color(0xFFFF453A)
private val InkDark = Color(0xFF05070A)
private val TextSecondarySlate = Color(0xFFD0D6E2)

private val AvatarPaletteColors = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFE5EAF2),
    Color(0xFFD0D6E2)
)

fun dialerAvatarTint(seed: String): Color {
    val idx = (seed.hashCode() and Int.MAX_VALUE) % AvatarPaletteColors.size
    return AvatarPaletteColors[idx]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsOverlaySheet(
    selectedPartnerName: String?,
    onSelectPartner: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSelectPartnerPhone: ((String?) -> Unit)? = null,
    vipContactNames: Set<String> = emptySet(),
    onToggleVipContact: ((String) -> Unit)? = null,
    savedContacts: List<DialerContact>? = null,
    prefillNewContactPhone: String = "",
    openAddDialogInitially: Boolean = false,
    onAddContact: ((name: String, phone: String, isFavourite: Boolean) -> Unit)? = null,
    onEditContact: ((contact: DialerContact, name: String, phone: String, isFavourite: Boolean) -> Unit)? = null,
    onToggleFavourite: ((DialerContact) -> Unit)? = null,
    onToggleSpam: ((DialerContact) -> Unit)? = null,
    onDeleteContact: ((DialerContact) -> Unit)? = null,
    onCallContact: ((DialerContact) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isLoading by remember { mutableStateOf(false) }
    var loadedDeviceContacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(openAddDialogInitially) }
    var editingContact by remember { mutableStateOf<DialerContact?>(null) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
    }

    LaunchedEffect(hasContactsPermission, savedContacts == null) {
        if (hasContactsPermission && savedContacts == null) {
            isLoading = true
            loadedDeviceContacts = loadDeviceContacts(context)
            isLoading = false
        }
    }

    val effectiveContacts: List<DialerContact> = remember(savedContacts, loadedDeviceContacts, vipContactNames) {
        savedContacts ?: loadedDeviceContacts.map { dev ->
            DialerContact(
                id = dev.id,
                name = dev.name,
                phoneNumber = dev.phoneLabel,
                isFavourite = vipContactNames.any { it.equals(dev.name, ignoreCase = true) },
                isSpam = false,
                isDeviceContact = true
            )
        }
    }

    val filtered = remember(effectiveContacts, searchQuery) {
        if (searchQuery.isBlank()) effectiveContacts
        else effectiveContacts.filter { contactMatchesQueryOrT9(it, searchQuery) }
    }

    if (showAddDialog && onAddContact != null) {
        AddDialerContactDialog(
            title = "Add contact",
            initialPhone = prefillNewContactPhone,
            onSave = { name, phone, isFav ->
                onAddContact(name, phone, isFav)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingContact?.let { target ->
        if (onEditContact != null) {
            AddDialerContactDialog(
                title = "Edit contact",
                initialName = target.name,
                initialPhone = target.phoneNumber,
                initialFavourite = target.isFavourite,
                onSave = { name, phone, isFav ->
                    onEditContact(target, name, phone, isFav)
                    editingContact = null
                },
                onDismiss = { editingContact = null }
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetObsidian,
        contentColor = Color.White,
        modifier = Modifier.testTag("contacts_overlay_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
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
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Contacts",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onAddContact != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AccentBlue,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showAddDialog = true }
                                .testTag("add_contact_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = InkDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Add Contact",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkDark
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close contacts",
                            tint = TextSecondarySlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!hasContactsPermission) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SlateCardBg,
                    border = BorderStroke(1.dp, SlateBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sync phonebook contacts from device",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondarySlate,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                runCatching {
                                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("grant_contacts_button")
                        ) {
                            Text("Sync", color = AccentBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search contacts", color = TextSecondarySlate) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextSecondarySlate
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondarySlate
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SlateBorderStrong,
                    unfocusedBorderColor = SlateBorderSubtle,
                    focusedContainerColor = SlateCardBg,
                    unfocusedContainerColor = SlateCardBg,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    CircularProgressIndicator(color = AccentBlue, strokeWidth = 2.dp)
                }
            } else if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SlateCardBg,
                    border = BorderStroke(1.dp, SlateBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 26.dp)
                    ) {
                        Text(
                            text = if (effectiveContacts.isEmpty()) {
                                "No saved contacts yet."
                            } else {
                                "No contacts match \"$searchQuery\"."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondarySlate
                        )
                        if (onAddContact != null) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentMint,
                                    contentColor = InkDark
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = InkDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Contact", color = InkDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        val isSelected = selectedPartnerName == contact.name
                        val isFav = contact.isFavourite ||
                            vipContactNames.any { it.equals(contact.name, ignoreCase = true) }
                        val avatarTint = dialerAvatarTint(contact.name)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) SlateCardActive else SlateCardBg,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) AccentBlue.copy(alpha = 0.65f) else SlateBorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onSelectPartner(contact.name)
                                    onSelectPartnerPhone?.invoke(contact.phoneNumber.takeIf { it.isNotBlank() })
                                    onDismiss()
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = avatarTint.copy(alpha = 0.22f),
                                            border = BorderStroke(1.dp, avatarTint.copy(alpha = 0.7f)),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = contact.initial,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = avatarTint
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = contact.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 15.sp
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (contact.isSpam) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = AccentCoral.copy(alpha = 0.18f)
                                                    ) {
                                                        Text(
                                                            text = "Spam",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = AccentCoral,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (contact.phoneNumber.isNotBlank()) {
                                                Text(
                                                    text = contact.phoneNumber,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextSecondarySlate,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (onToggleFavourite != null || onToggleVipContact != null) {
                                            IconButton(
                                                onClick = {
                                                    if (onToggleFavourite != null) {
                                                        onToggleFavourite(contact)
                                                    } else {
                                                        onToggleVipContact?.invoke(contact.name)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("vip_toggle_${contact.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = if (isFav) "Remove from Favourites" else "Add to Favourites",
                                                    tint = if (isFav) AccentAmber else TextSecondarySlate,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        if (onCallContact != null) {
                                            IconButton(
                                                onClick = {
                                                    onCallContact(contact)
                                                    onDismiss()
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Call,
                                                    contentDescription = "Call ${contact.name}",
                                                    tint = AccentMint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        } else if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Selected contact",
                                                tint = AccentMint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                if (onEditContact != null || onToggleSpam != null || (!contact.isDeviceContact && onDeleteContact != null)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onEditContact != null) {
                                            Surface(
                                                onClick = { editingContact = contact },
                                                shape = RoundedCornerShape(50),
                                                color = AccentBlue.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("edit_contact_${contact.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Edit ${contact.name}",
                                                        tint = AccentBlue,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Edit",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = AccentBlue
                                                    )
                                                }
                                            }
                                        }

                                        if (onToggleSpam != null) {
                                            IconButton(
                                                onClick = { onToggleSpam(contact) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Block,
                                                    contentDescription = if (contact.isSpam) "Not spam" else "Mark as spam",
                                                    tint = if (contact.isSpam) AccentCoral else TextSecondarySlate,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        if (!contact.isDeviceContact && onDeleteContact != null) {
                                            IconButton(
                                                onClick = { onDeleteContact(contact) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete contact",
                                                    tint = TextSecondarySlate,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddDialerContactDialog(
    title: String = "Add contact",
    initialName: String = "",
    initialPhone: String = "",
    initialFavourite: Boolean = true,
    onSave: (name: String, phone: String, isFavourite: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var isFavourite by remember(initialFavourite) { mutableStateOf(initialFavourite) }
    val canSave = name.isNotBlank() || phone.isNotBlank()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SheetObsidian,
            border = BorderStroke(1.dp, SlateBorderSubtle),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_contact_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = TextSecondarySlate
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = SlateBorderSubtle,
                        focusedContainerColor = SlateCardBg,
                        unfocusedContainerColor = SlateCardBg,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = AccentBlue,
                        unfocusedLabelColor = TextSecondarySlate
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_contact_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(22) },
                    label = { Text("Phone number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = SlateBorderSubtle,
                        focusedContainerColor = SlateCardBg,
                        unfocusedContainerColor = SlateCardBg,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = AccentBlue,
                        unfocusedLabelColor = TextSecondarySlate
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_contact_phone_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isFavourite = !isFavourite }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Add to Favourites",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = Color.White
                        )
                        Text(
                            text = "Pin circular avatar on Home",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondarySlate
                        )
                    }
                    Switch(
                        checked = isFavourite,
                        onCheckedChange = { isFavourite = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = InkDark,
                            checkedTrackColor = AccentMint,
                            uncheckedThumbColor = TextSecondarySlate,
                            uncheckedTrackColor = SlateCardBg
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Cancel", color = TextSecondarySlate)
                    }
                    Button(
                        onClick = { onSave(name, phone, isFavourite) },
                        enabled = canSave,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentMint,
                            contentColor = InkDark
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_contact_button")
                    ) {
                        Text("Save", color = InkDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
