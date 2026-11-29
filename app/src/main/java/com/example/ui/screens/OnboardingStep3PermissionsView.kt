package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.AppPermissionType
import com.example.core.PermissionService
import com.example.core.RuntimePermissionStatus
import com.example.core.markPermissionRequested
import com.example.core.readSmsAuthoritySnapshot
import com.example.ui.components.SmsAuthoritySettingsSheet
import com.example.ui.components.omniCardElevation
import com.example.ui.components.omniCardSurfaceColor
import com.example.ui.components.omniPressFeedback
import com.example.ui.components.rememberOmni3DBorderBrush
import com.example.ui.components.rememberOmniSpecularSheen
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun Step3PermissionsScreen(
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val themeColors = OmniVoiceThemeTokens.colors

    var summary by remember { mutableStateOf(PermissionService.readSummary(context, activity)) }
    var smsSnapshot by remember { mutableStateOf(readSmsAuthoritySnapshot(context, activity)) }
    var showSmsSheet by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        summary = PermissionService.readSummary(context, activity)
        smsSnapshot = readSmsAuthoritySnapshot(context, activity)
    }

    if (showSmsSheet) {
        SmsAuthoritySettingsSheet(
            onDismiss = {
                showSmsSheet = false
                refreshPermissions()
            }
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        refreshPermissions()
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshPermissions()
    }

    fun requestPermissionType(type: AppPermissionType) {
        PermissionService.requestOrOpenSettings(
            context = context,
            type = type,
            currentStatus = summary.statusFor(type),
            launchPermissionPrompt = { manifestPerm ->
                runCatching { singlePermLauncher.launch(manifestPerm) }
                    .onFailure { refreshPermissions() }
            }
        )
    }

    fun requestAllPendingPermissions() {
        val pendingRuntimePerms = buildList {
            if (summary.statusFor(AppPermissionType.MICROPHONE) == RuntimePermissionStatus.DENIED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (summary.statusFor(AppPermissionType.PHONE_STATE) == RuntimePermissionStatus.DENIED) {
                add(Manifest.permission.READ_PHONE_STATE)
            }
            if (summary.statusFor(AppPermissionType.NOTIFICATIONS) == RuntimePermissionStatus.DENIED &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (summary.statusFor(AppPermissionType.CONTACTS) == RuntimePermissionStatus.DENIED) {
                add(Manifest.permission.READ_CONTACTS)
            }
        }
        when {
            pendingRuntimePerms.isNotEmpty() -> {
                pendingRuntimePerms.forEach { markPermissionRequested(context, it) }
                runCatching { multiPermLauncher.launch(pendingRuntimePerms.toTypedArray()) }
                    .onFailure { refreshPermissions() }
            }
            !summary.allCoreGranted -> {
                PermissionService.openDeviceAppSettings(context)
            }
            else -> {
                showSmsSheet = true
            }
        }
    }

    val smsGranted = smsSnapshot.messageAlertsReady
    val allGranted = summary.allCoreGranted && smsGranted

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        val isCompactHeight = maxHeight < 600.dp
        val cardGap = if (isCompactHeight) 6.dp else 8.dp
        val rowPadV = if (isCompactHeight) 7.dp else 9.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 7.dp else 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_step3_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = if (isCompactHeight) 21.sp else 23.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.step3_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = OmniThemeColors.textSecondary,
                        maxLines = 2
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(cardGap)) {
                    PermissionItemCard(
                        icon = Icons.Rounded.Mic,
                        title = stringResource(R.string.perm_mic_title),
                        description = stringResource(R.string.perm_mic_desc),
                        status = summary.statusFor(AppPermissionType.MICROPHONE),
                        accent = OmniThemeColors.primaryAccent,
                        verticalPadding = rowPadV,
                        onActionClick = { requestPermissionType(AppPermissionType.MICROPHONE) },
                        testTag = "perm_card_mic"
                    )

                    PermissionItemCard(
                        icon = Icons.Rounded.Call,
                        title = stringResource(R.string.perm_phone_title),
                        description = stringResource(R.string.perm_phone_desc),
                        status = summary.statusFor(AppPermissionType.PHONE_STATE),
                        accent = OmniThemeColors.googleBlue,
                        verticalPadding = rowPadV,
                        onActionClick = { requestPermissionType(AppPermissionType.PHONE_STATE) },
                        testTag = "perm_card_phone"
                    )

                    PermissionItemCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = stringResource(R.string.perm_notifications_title),
                        description = stringResource(R.string.perm_notifications_desc),
                        status = summary.statusFor(AppPermissionType.NOTIFICATIONS),
                        accent = OmniThemeColors.warningAccent,
                        verticalPadding = rowPadV,
                        onActionClick = { requestPermissionType(AppPermissionType.NOTIFICATIONS) },
                        testTag = "perm_card_notifications"
                    )

                    PermissionItemCard(
                        icon = Icons.Rounded.Contacts,
                        title = stringResource(R.string.perm_contacts_title),
                        description = stringResource(R.string.perm_contacts_desc),
                        status = summary.statusFor(AppPermissionType.CONTACTS),
                        accent = OmniThemeColors.googleCoral,
                        verticalPadding = rowPadV,
                        onActionClick = { requestPermissionType(AppPermissionType.CONTACTS) },
                        testTag = "perm_card_contacts"
                    )

                    PermissionItemCard(
                        icon = Icons.Rounded.Sms,
                        title = stringResource(R.string.perm_sms_card_title),
                        description = stringResource(R.string.perm_sms_card_desc),
                        status = if (smsGranted) RuntimePermissionStatus.GRANTED else RuntimePermissionStatus.DENIED,
                        customActionLabel = stringResource(R.string.perm_sms_configure),
                        accent = OmniThemeColors.warningAccent,
                        verticalPadding = rowPadV,
                        onActionClick = { showSmsSheet = true },
                        onCardClick = { showSmsSheet = true },
                        testTag = "perm_card_sms_authorities"
                    )

                    PermissionItemCard(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = stringResource(R.string.perm_audio_title),
                        description = stringResource(R.string.perm_audio_desc),
                        status = if (summary.audioRoutingGranted) RuntimePermissionStatus.GRANTED else RuntimePermissionStatus.DENIED,
                        accent = OmniThemeColors.googleBlue,
                        verticalPadding = rowPadV,
                        onActionClick = { PermissionService.openDeviceAppSettings(context) },
                        testTag = "perm_card_audio"
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
            ) {
                if (!allGranted) {
                    val allowAllInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            requestAllPendingPermissions()
                        },
                        interactionSource = allowAllInteraction,
                        shape = RoundedCornerShape(50),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 1.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = themeColors.primaryAccent,
                            contentColor = themeColors.ctaInkDark
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 48.dp else 52.dp)
                            .omniPressFeedback(allowAllInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("grant_permissions_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_allow_permissions),
                            style = MaterialTheme.typography.titleMedium,
                            color = themeColors.ctaInkDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val continueInteraction = remember { MutableInteractionSource() }
                if (allGranted) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onContinue()
                        },
                        interactionSource = continueInteraction,
                        shape = RoundedCornerShape(50),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 1.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = themeColors.primaryAccent,
                            contentColor = themeColors.ctaInkDark
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 50.dp else 54.dp)
                            .omniPressFeedback(continueInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_permissions_continue")
                    ) {
                        Text(
                            text = stringResource(R.string.action_continue_languages),
                            style = MaterialTheme.typography.titleMedium,
                            color = themeColors.ctaInkDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onContinue()
                        },
                        interactionSource = continueInteraction,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, rememberOmni3DBorderBrush()),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = omniCardSurfaceColor(),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 46.dp else 48.dp)
                            .omniPressFeedback(continueInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_permissions_continue")
                    ) {
                        Text(
                            text = stringResource(R.string.action_continue_languages),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    description: String,
    status: RuntimePermissionStatus,
    accent: Color,
    verticalPadding: androidx.compose.ui.unit.Dp = 9.dp,
    customActionLabel: String? = null,
    onActionClick: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    testTag: String = ""
) {
    val themeColors = OmniVoiceThemeTokens.colors
    val isGranted = status == RuntimePermissionStatus.GRANTED
    val isPermanent = status == RuntimePermissionStatus.PERMANENTLY_DENIED
    val statusColor = when (status) {
        RuntimePermissionStatus.GRANTED -> themeColors.primaryAccent
        RuntimePermissionStatus.DENIED -> OmniThemeColors.warningAccent
        RuntimePermissionStatus.PERMANENTLY_DENIED -> OmniThemeColors.googleCoral
    }
    val statusText = when (status) {
        RuntimePermissionStatus.GRANTED -> stringResource(R.string.perm_status_granted)
        RuntimePermissionStatus.DENIED -> stringResource(R.string.perm_status_denied)
        RuntimePermissionStatus.PERMANENTLY_DENIED -> stringResource(R.string.perm_status_permanently_denied)
    }

    val cardCorner = (themeColors.cardCornerDp - 4).coerceAtLeast(14).dp
    val cardColor by animateColorAsState(
        targetValue = if (isGranted) themeColors.cardActiveTint else omniCardSurfaceColor(),
        animationSpec = tween(200),
        label = "perm_card_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = when (status) {
            RuntimePermissionStatus.GRANTED -> accent.copy(alpha = 0.72f)
            RuntimePermissionStatus.PERMANENTLY_DENIED -> themeColors.googleCoral.copy(alpha = 0.72f)
            RuntimePermissionStatus.DENIED -> themeColors.borderSubtle
        },
        animationSpec = tween(200),
        label = "perm_card_border"
    )

    val cardInteraction = remember { MutableInteractionSource() }
    val actionInteraction = remember { MutableInteractionSource() }
    val sheen = rememberOmniSpecularSheen(accent = accent, active = isGranted)

    Surface(
        shape = RoundedCornerShape(cardCorner),
        color = cardColor,
        shadowElevation = omniCardElevation(active = isGranted),
        border = BorderStroke(if (isGranted) 1.3.dp else 1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onCardClick != null) Modifier.omniPressFeedback(cardInteraction, 0.985f) else Modifier
            )
            .clip(RoundedCornerShape(cardCorner))
            .then(
                if (onCardClick != null) {
                    Modifier.clickable(
                        interactionSource = cardInteraction,
                        indication = ripple(bounded = true, color = accent),
                        onClick = onCardClick
                    )
                } else {
                    Modifier
                }
            )
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheen)
                .padding(horizontal = 11.dp, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = (if (isGranted) themeColors.primaryAccent else accent).copy(alpha = 0.18f),
                border = BorderStroke(1.dp, (if (isGranted) themeColors.primaryAccent else accent).copy(alpha = 0.35f)),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) themeColors.primaryAccent else accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Text(
                        text = "• $statusText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = statusColor,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = OmniThemeColors.textSecondary,
                    maxLines = 2
                )
            }

            if (!isGranted) {
                Button(
                    onClick = onActionClick,
                    interactionSource = actionInteraction,
                    shape = RoundedCornerShape(50),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPermanent) OmniThemeColors.googleCoral else accent,
                        contentColor = themeColors.ctaInkDark
                    ),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp, minHeight = 36.dp)
                        .omniPressFeedback(actionInteraction, 0.94f)
                        .minimumInteractiveComponentSize()
                ) {
                    if (isPermanent) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = themeColors.ctaInkDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = customActionLabel ?: stringResource(
                            if (isPermanent) R.string.perm_action_open_settings else R.string.perm_action_allow
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = themeColors.ctaInkDark,
                        maxLines = 1
                    )
                }
            } else {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = statusText,
                        tint = themeColors.primaryAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

