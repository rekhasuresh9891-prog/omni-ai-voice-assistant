package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.RuntimePermissionStatus
import com.example.core.launchSmsForwardComposer
import com.example.core.markPermissionRequested
import com.example.core.openAppSettings
import com.example.core.openNotificationListenerSettings
import com.example.core.readSmsAuthoritySnapshot
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoolGraySecondary
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintInk
import com.example.ui.theme.DarkSlateSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhitePrimary
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.SlateBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsAuthoritySettingsSheet(
    sampleForwardText: String = "",
    recipientPhone: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var snapshot by remember { mutableStateOf(readSmsAuthoritySnapshot(context, activity)) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        snapshot = readSmsAuthoritySnapshot(context, activity)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                snapshot = readSmsAuthoritySnapshot(context, activity)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBg,
        contentColor = OffWhitePrimary,
        modifier = Modifier.testTag("sms_authority_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sms,
                        contentDescription = null,
                        tint = CyberMint,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.sms_authorities_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 20.sp,
                                lineHeight = 27.sp,
                                letterSpacing = 0.1.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = OffWhitePrimary
                        )
                        Text(
                            text = stringResource(R.string.sms_authorities_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                letterSpacing = 0.15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = CoolGraySecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = OffWhitePrimary
                    )
                }
            }

            HorizontalDivider(color = SlateBorder)

            AuthorityDetailCard(
                icon = Icons.Rounded.VerifiedUser,
                title = stringResource(R.string.sms_auth_otp_title),
                body = stringResource(R.string.sms_auth_otp_body),
                statusLabel = stringResource(
                    if (snapshot.storeSafeOtpReady) R.string.sms_status_active else R.string.sms_status_store_safe
                ),
                statusAccent = CyberMint
            )

            val notifPermLabel = when (snapshot.notificationsStatus) {
                RuntimePermissionStatus.GRANTED ->
                    if (snapshot.notificationListenerEnabled) stringResource(R.string.perm_status_granted) else stringResource(R.string.sms_status_optional)
                RuntimePermissionStatus.DENIED -> stringResource(R.string.perm_status_denied)
                RuntimePermissionStatus.PERMANENTLY_DENIED -> stringResource(R.string.perm_status_permanently_denied)
            }
            val notifAccent = when {
                snapshot.messageAlertsReady -> CyberMint
                snapshot.notificationsStatus == RuntimePermissionStatus.PERMANENTLY_DENIED -> OmniThemeColors.permanentErrorAccent
                else -> ChampagneGold
            }
            AuthorityDetailCard(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.sms_auth_alerts_title),
                body = stringResource(R.string.sms_auth_alerts_body),
                statusLabel = notifPermLabel,
                statusAccent = notifAccent,
                primaryActionLabel = if (!snapshot.notificationListenerEnabled) {
                    stringResource(R.string.sms_action_enable_alerts)
                } else null,
                onPrimaryAction = {
                    openNotificationListenerSettings(context)
                },
                secondaryActionLabel = when {
                    snapshot.notificationsStatus == RuntimePermissionStatus.PERMANENTLY_DENIED ->
                        stringResource(R.string.perm_action_open_settings)
                    !snapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        stringResource(R.string.sms_action_allow_notifications)
                    else -> null
                },
                onSecondaryAction = {
                    if (snapshot.notificationsStatus == RuntimePermissionStatus.PERMANENTLY_DENIED) {
                        openAppSettings(context)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        markPermissionRequested(context, Manifest.permission.POST_NOTIFICATIONS)
                        runCatching { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
            )

            AuthorityDetailCard(
                icon = Icons.Rounded.Sms,
                title = stringResource(R.string.sms_auth_forward_title),
                body = stringResource(R.string.sms_auth_forward_body),
                statusLabel = stringResource(R.string.sms_status_store_safe),
                statusAccent = CyberMint,
                primaryActionLabel = if (snapshot.smsComposerAvailable) {
                    stringResource(R.string.sms_action_test_forward)
                } else null,
                onPrimaryAction = {
                    launchSmsForwardComposer(
                        context = context,
                        recipientPhone = recipientPhone,
                        messageBody = sampleForwardText.ifBlank { "Hello from Omni AI Voice Assistant" }
                    )
                }
            )

            AuthorityDetailCard(
                icon = Icons.Rounded.Security,
                title = stringResource(R.string.sms_auth_policy_title),
                body = stringResource(R.string.sms_auth_policy_body),
                statusLabel = if (snapshot.isDefaultSmsHandler) "Default SMS" else stringResource(R.string.sms_status_store_safe),
                statusAccent = if (snapshot.readSmsDeclaredAndGranted || snapshot.sendSmsDeclaredAndGranted) {
                    ChampagneGold
                } else {
                    CyberMint
                }
            )

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun AuthorityDetailCard(
    icon: ImageVector,
    title: String,
    body: String,
    statusLabel: String,
    statusAccent: Color,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkSlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = statusAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            letterSpacing = 0.15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OffWhitePrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = statusAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.5.sp,
                    lineHeight = 23.sp,
                    letterSpacing = 0.25.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = CoolGraySecondary
            )

            if (primaryActionLabel != null || secondaryActionLabel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (primaryActionLabel != null && onPrimaryAction != null) {
                        Button(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberMint,
                                contentColor = CyberMintInk
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = primaryActionLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CyberMintInk
                            )
                        }
                    }
                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ObsidianBg,
                                contentColor = CyberMint
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = secondaryActionLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = CyberMint
                            )
                        }
                    }
                }
            }
        }
    }
}
