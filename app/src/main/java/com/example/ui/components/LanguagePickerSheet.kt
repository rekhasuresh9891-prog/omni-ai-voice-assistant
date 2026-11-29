package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.model.LanguageRegion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    title: String,
    includeAutoDetect: Boolean,
    selectedCode: String,
    onLanguageSelected: (LanguageOption) -> Unit,
    onDismiss: () -> Unit,
    multiSelect: Boolean = false,
    selectedCodes: Set<String> = emptySet(),
    onDone: (() -> Unit)? = null
) {
    val tokens = rememberCallSurfaceTokens()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf<LanguageRegion?>(null) }

    val baseList = remember(includeAutoDetect) {
        if (includeAutoDetect) LanguageCatalog.allSourceOptions else LanguageCatalog.allTargetOptions
    }

    val filtered = remember(baseList, searchQuery, selectedRegion) {
        baseList.filter { option ->
            val matchesRegion = selectedRegion == null ||
                option.region == selectedRegion ||
                (option.region == LanguageRegion.AUTO && selectedRegion == LanguageRegion.INDIAN)
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                option.name.lowercase().contains(q) ||
                option.nativeName.lowercase().contains(q) ||
                option.code.lowercase().contains(q) ||
                option.shortCode.lowercase().contains(q)
            matchesRegion && matchesQuery
        }
    }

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
        modifier = Modifier.testTag("language_picker_sheet")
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    if (multiSelect) {
                        Text(
                            text = "Select any languages freely (${selectedCodes.size} selected)",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.crystalMint
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close language picker",
                        tint = tokens.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text("Search Indian or global language", color = tokens.textMuted)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = tokens.crystalBlue
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(tokens.innerBubbleRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.crystalBlue,
                    unfocusedBorderColor = tokens.hairlineBorder,
                    focusedContainerColor = tokens.surfaceElevated,
                    unfocusedContainerColor = tokens.surfacePrimary,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                    cursorColor = tokens.crystalBlue
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("language_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RegionFilterChip(
                    label = "All (${baseList.size})",
                    selected = selectedRegion == null,
                    accent = tokens.textPrimary,
                    tokens = tokens,
                    onClick = { selectedRegion = null }
                )
                RegionFilterChip(
                    label = "Indian (${LanguageCatalog.indianLanguages.size})",
                    selected = selectedRegion == LanguageRegion.INDIAN,
                    accent = tokens.textPrimary,
                    tokens = tokens,
                    onClick = { selectedRegion = LanguageRegion.INDIAN }
                )
                RegionFilterChip(
                    label = "Global (${LanguageCatalog.globalLanguages.size})",
                    selected = selectedRegion == LanguageRegion.GLOBAL,
                    accent = tokens.textPrimary,
                    tokens = tokens,
                    onClick = { selectedRegion = LanguageRegion.GLOBAL }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (multiSelect) 360.dp else 410.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filtered, key = { it.code }) { option ->
                    val isSelected = if (multiSelect) {
                        selectedCodes.any { it.equals(option.code, ignoreCase = true) }
                    } else {
                        option.code.equals(selectedCode, ignoreCase = true)
                    }
                    val isAuto = option.region == LanguageRegion.AUTO
                    val itemAccent = if (isSelected) tokens.textPrimary else tokens.textSecondary
                    val interaction = remember(option.code) { MutableInteractionSource() }
                    val itemCorner = tokens.innerBubbleRadius

                    Surface(
                        shape = RoundedCornerShape(itemCorner),
                        color = if (isSelected) tokens.surfaceElevated else tokens.surfacePrimary,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) tokens.textPrimary else tokens.hairlineBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .omniPressFeedback(interaction, 0.98f)
                            .clip(RoundedCornerShape(itemCorner))
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = itemAccent)
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLanguageSelected(option)
                                if (!multiSelect) {
                                    onDismiss()
                                }
                            }
                            .testTag("lang_option_${option.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.glassTopSheen)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isAuto) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) tokens.textPrimary else tokens.surfaceElevated,
                                        border = BorderStroke(1.dp, tokens.hairlineBorderStrong),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (isSelected) tokens.inkOnBright else tokens.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (isSelected) tokens.textPrimary else tokens.surfaceElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) tokens.textPrimary else tokens.hairlineBorder
                                        ),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = option.scriptGlyph,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                color = if (isSelected) tokens.inkOnBright else tokens.textPrimary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

                                Column {
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${option.nativeName} · ${option.shortCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = tokens.crystalBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else if (multiSelect) {
                                Icon(
                                    imageVector = Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Not selected",
                                    tint = tokens.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (multiSelect) {
                Spacer(modifier = Modifier.height(10.dp))
                val doneInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDone?.invoke() ?: onDismiss()
                    },
                    enabled = selectedCodes.isNotEmpty(),
                    interactionSource = doneInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.textPrimary,
                        contentColor = tokens.inkOnBright,
                        disabledContainerColor = tokens.surfaceElevated,
                        disabledContentColor = tokens.textMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .omniPressFeedback(doneInteraction)
                        .minimumInteractiveComponentSize()
                        .testTag("language_picker_done_btn")
                ) {
                    Text(
                        text = if (selectedCodes.isEmpty()) {
                            "Select at least 1 language"
                        } else {
                            "Done (${selectedCodes.size} selected)"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selectedCodes.isNotEmpty()) tokens.inkOnBright else tokens.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tokens: CallSurfaceTokens,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) tokens.inkOnBright else tokens.textSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent,
            selectedLabelColor = tokens.inkOnBright,
            containerColor = tokens.surfacePrimary,
            labelColor = tokens.textSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = tokens.hairlineBorder,
            selectedBorderColor = accent
        )
    )
}
