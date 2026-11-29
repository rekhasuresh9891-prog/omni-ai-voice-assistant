package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.OtpChannelMode
import com.example.core.RuntimePermissionStatus
import com.example.ui.components.OtpCountdownTimerRow
import com.example.ui.components.omniCardElevation
import com.example.ui.components.omniCardSurfaceColor
import com.example.ui.components.rememberOmni3DBorderBrush
import com.example.ui.components.rememberOmniSpecularSheen
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.OmniVoiceThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Isolated zero-lag Verify OTP content card + header:
 * - Countdown timer updates ONLY the leaf label in [OtpCountdownTimerRow]
 * - Explicit [FocusRequester] + [BringIntoViewRequester] keep 6-digit OTP boxes cleanly visible above keyboard
 * - [AutofillType.SmsOtpCode] autofill hook integrates cleanly with OS SMS code suggestions
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun OnboardingVerifyOtpView(
    formattedFullNumber: String,
    otpChannelMode: OtpChannelMode,
    notifStatus: RuntimePermissionStatus,
    otpInput: String,
    isSendingOtp: Boolean,
    countdownResetEpoch: Int,
    onOtpChange: (String) -> Unit,
    onChangePhoneClick: () -> Unit,
    onRequestNotificationPermission: (String) -> Unit,
    onOpenAppSettings: () -> Unit,
    onResendClick: () -> Unit,
    onVerifyClick: () -> Unit
) {
    val themeColors = OmniVoiceThemeTokens.colors
    val coroutineScope = rememberCoroutineScope()
    val otpFocusRequester = remember { FocusRequester() }
    val otpCardBringIntoView = remember { BringIntoViewRequester() }
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current
    val otpAutofillNode = remember {
        AutofillNode(
            autofillTypes = listOf(AutofillType.SmsOtpCode, AutofillType.Password),
            onFill = { filled ->
                val clean = filled.filter { it.isDigit() }.take(6)
                if (clean.isNotEmpty()) {
                    onOtpChange(clean)
                }
            }
        )
    }

    DisposableEffect(autofillTree, otpAutofillNode) {
        autofillTree += otpAutofillNode
        onDispose {
            autofill?.cancelAutofillForNode(otpAutofillNode)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.otp_verify_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.otp_code_sent_to),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = themeColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedFullNumber,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 19.sp,
                            lineHeight = 25.sp,
                            letterSpacing = 0.6.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = omniCardSurfaceColor(elevated = true),
                    border = BorderStroke(1.dp, themeColors.googleBlue.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onChangePhoneClick)
                        .testTag("edit_phone_button")
                ) {
                    Text(
                        text = stringResource(R.string.otp_change_number),
                        color = themeColors.primaryAccent,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        val isNotifMode = otpChannelMode == OtpChannelMode.DEVICE_NOTIFICATION
        val isNotifMissing = isNotifMode && notifStatus != RuntimePermissionStatus.GRANTED
        val isPermDenied = notifStatus == RuntimePermissionStatus.PERMANENTLY_DENIED
        val bannerIconTint = when {
            isNotifMissing && isPermDenied -> OmniThemeColors.googleCoral
            isNotifMissing -> OmniThemeColors.warningAccent
            else -> OmniThemeColors.primaryAccent
        }
        val bannerBorderColor = when {
            isNotifMissing && isPermDenied -> OmniThemeColors.googleCoral.copy(alpha = 0.65f)
            isNotifMissing -> OmniThemeColors.warningAccent.copy(alpha = 0.65f)
            else -> OmniThemeColors.primaryAccent.copy(alpha = 0.55f)
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = omniCardSurfaceColor(),
            shadowElevation = omniCardElevation(),
            border = BorderStroke(1.dp, bannerBorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(rememberOmniSpecularSheen(accent = bannerIconTint))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isNotifMode) Icons.Rounded.NotificationsActive else Icons.Rounded.Sms,
                        contentDescription = null,
                        tint = bannerIconTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isNotifMissing -> stringResource(R.string.otp_notif_permission_needed)
                                isNotifMode -> stringResource(R.string.otp_notif_dispatched_label)
                                else -> stringResource(R.string.otp_sms_listening_label)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                letterSpacing = 0.15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = bannerIconTint
                        )
                        Text(
                            text = stringResource(
                                if (isNotifMode) R.string.otp_notif_manual_hint else R.string.otp_sms_manual_label
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                letterSpacing = 0.15.sp
                            ),
                            color = themeColors.textSecondary
                        )
                    }
                }

                if (isNotifMissing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = bannerIconTint.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, bannerIconTint.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = stringResource(
                                    if (isPermDenied) R.string.perm_status_permanently_denied else R.string.perm_status_denied
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = bannerIconTint,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Button(
                            onClick = {
                                if (isPermDenied) {
                                    onOpenAppSettings()
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    onRequestNotificationPermission(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPermDenied) {
                                    OmniThemeColors.googleCoral
                                } else {
                                    OmniThemeColors.primaryAccent
                                },
                                contentColor = OmniThemeColors.ctaInkDark
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("otp_notification_permission_action")
                        ) {
                            Text(
                                text = stringResource(
                                    if (isPermDenied) R.string.perm_action_open_settings else R.string.perm_action_allow
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = OmniThemeColors.ctaInkDark
                            )
                        }
                    }
                }
            }
        }

        // 6-Digit Frosted OTP Boxes + isolated timer
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = omniCardSurfaceColor(elevated = true),
            shadowElevation = omniCardElevation(active = true),
            border = BorderStroke(1.1.dp, rememberOmni3DBorderBrush(accent = themeColors.primaryAccent, active = true)),
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(otpCardBringIntoView)
        ) {
            Column(
                modifier = Modifier
                    .background(rememberOmniSpecularSheen(accent = themeColors.googleBlue))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicTextField(
                    value = otpInput,
                    onValueChange = { raw ->
                        onOtpChange(raw.filter { it.isDigit() }.take(6))
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.Transparent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onVerifyClick() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(otpFocusRequester)
                        .onGloballyPositioned { coords ->
                            otpAutofillNode.boundingBox = coords.boundsInWindow()
                        }
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                autofill?.requestAutofillForNode(otpAutofillNode)
                                coroutineScope.launch {
                                    delay(160L)
                                    otpCardBringIntoView.bringIntoView()
                                }
                            } else {
                                autofill?.cancelAutofillForNode(otpAutofillNode)
                            }
                        }
                        .testTag("onboarding_otp_input"),
                    decorationBox = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { otpFocusRequester.requestFocus() },
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (idx in 0 until 6) {
                                val char = otpInput.getOrNull(idx)?.toString() ?: ""
                                val focused = otpInput.length == idx
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = themeColors.background,
                                    border = BorderStroke(
                                        width = if (focused || char.isNotEmpty()) 1.5.dp else 1.dp,
                                        color = when {
                                            char.isNotEmpty() -> themeColors.primaryAccent.copy(alpha = 0.85f)
                                            focused -> themeColors.warningAccent
                                            else -> themeColors.borderSubtle
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clickable { otpFocusRequester.requestFocus() }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = char.ifEmpty { "•" },
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = if (char.isNotEmpty()) Color.White else themeColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                )

                OtpCountdownTimerRow(
                    initialSeconds = 30,
                    resetTrigger = countdownResetEpoch,
                    isSendingOtp = isSendingOtp,
                    onResendClick = onResendClick
                )
            }
        }
    }
}
