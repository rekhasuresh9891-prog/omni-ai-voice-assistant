package com.example.core

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

private const val SMS_AUTH_TAG = "SmsAuthorityManager"
private val OTP_SIX_DIGIT_REGEX = Regex("""\b(\d{6})\b""")

/**
 * Snapshot of Android SMS & Message authorities following Google Play's Permissions policy:
 * - OTP autofill uses SMS Retriever & SMS User Consent (no READ_SMS / RECEIVE_SMS needed).
 * - Incoming message alert translation uses user-consented NotificationListenerService + POST_NOTIFICATIONS.
 * - SMS forwarding uses zero-permission ACTION_SENDTO (`smsto:`) via the device's default SMS composer.
 * - Restricted direct SMS permissions (`READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`) and `ROLE_SMS` are checked
 *   safely and intentionally omitted from the Play-compliant manifest.
 */
data class SmsAuthoritySnapshot(
    val smsRetrieverAvailable: Boolean,
    val notificationsGranted: Boolean,
    val notificationsStatus: RuntimePermissionStatus =
        if (notificationsGranted) RuntimePermissionStatus.GRANTED else RuntimePermissionStatus.DENIED,
    val notificationListenerEnabled: Boolean,
    val smsComposerAvailable: Boolean,
    val isDefaultSmsHandler: Boolean,
    val readSmsDeclaredAndGranted: Boolean,
    val receiveSmsDeclaredAndGranted: Boolean,
    val sendSmsDeclaredAndGranted: Boolean
) {
    val storeSafeOtpReady: Boolean
        get() = smsRetrieverAvailable

    val messageAlertsReady: Boolean
        get() = notificationsGranted && notificationListenerEnabled
}

fun extractSixDigitOtp(smsMessage: String?): String? {
    if (smsMessage.isNullOrBlank()) return null
    return OTP_SIX_DIGIT_REGEX.find(smsMessage)?.groupValues?.getOrNull(1)
}

fun isSmsRetrieverSupported(context: Context): Boolean {
    return runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }.getOrDefault(false)
}

fun isNotificationListenerEnabled(context: Context): Boolean {
    return runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }.getOrDefault(false)
}

fun isDefaultSmsHandler(context: Context): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }
    }.getOrDefault(false)
}

fun readSmsAuthoritySnapshot(
    context: Context,
    activity: Activity? = context as? Activity
): SmsAuthoritySnapshot {
    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val notificationsStatus = resolveNotificationPermissionStatus(context, activity)
    val notificationsGranted = notificationsStatus == RuntimePermissionStatus.GRANTED

    val composerIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("sms:"))
    val composerAvailable = runCatching {
        composerIntent.resolveActivity(context.packageManager) != null
    }.getOrDefault(true)

    return SmsAuthoritySnapshot(
        smsRetrieverAvailable = isSmsRetrieverSupported(context),
        notificationsGranted = notificationsGranted,
        notificationsStatus = notificationsStatus,
        notificationListenerEnabled = isNotificationListenerEnabled(context),
        smsComposerAvailable = composerAvailable,
        isDefaultSmsHandler = isDefaultSmsHandler(context),
        readSmsDeclaredAndGranted = hasPermission(Manifest.permission.READ_SMS),
        receiveSmsDeclaredAndGranted = hasPermission(Manifest.permission.RECEIVE_SMS),
        sendSmsDeclaredAndGranted = hasPermission(Manifest.permission.SEND_SMS)
    )
}

fun openNotificationListenerSettings(context: Context): Boolean {
    return runCatching {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrElse { err ->
        Log.w(SMS_AUTH_TAG, "Unable to open notification listener settings", err)
        false
    }
}

enum class ShareActionOutcome {
    LAUNCHED,
    COPIED_FALLBACK,
    FAILED
}

fun buildSmsComposerUri(
    recipientPhone: String?,
    messageBody: String
): Uri {
    val normalizedPhone = recipientPhone.orEmpty()
        .trim()
        .filter { it.isDigit() || it == '+' }
    val encodedBody = Uri.encode(messageBody)
    return if (normalizedPhone.isNotEmpty()) {
        Uri.parse("sms:${Uri.encode(normalizedPhone, "+")}?body=$encodedBody")
    } else {
        Uri.parse("sms:?body=$encodedBody")
    }
}

fun buildWhatsAppShareUri(
    messageBody: String,
    recipientPhone: String? = null
): Uri {
    val digitsOnly = recipientPhone.orEmpty().filter { it.isDigit() }
    val encodedText = Uri.encode(messageBody)
    return if (digitsOnly.length >= 7) {
        Uri.parse("https://wa.me/$digitsOnly?text=$encodedText")
    } else {
        Uri.parse("https://wa.me/?text=$encodedText")
    }
}

fun buildWhatsAppDeepLinkUri(
    messageBody: String,
    recipientPhone: String? = null
): Uri {
    val digitsOnly = recipientPhone.orEmpty().filter { it.isDigit() }
    val encodedText = Uri.encode(messageBody)
    return if (digitsOnly.length >= 7) {
        Uri.parse("whatsapp://send?phone=$digitsOnly&text=$encodedText")
    } else {
        Uri.parse("whatsapp://send?text=$encodedText")
    }
}

fun copyTextToClipboardFallback(
    context: Context,
    label: String,
    text: String
): Boolean {
    return runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    }.getOrDefault(false)
}

/**
 * Opens the native SMS / Google Messages composer via a properly encoded `sms:` URI,
 * falling back to clipboard copy when no SMS handler is available.
 */
fun launchMessagesShare(
    context: Context,
    messageBody: String,
    recipientPhone: String? = null
): ShareActionOutcome {
    val cleanMessage = messageBody.trim()
    val smsUri = buildSmsComposerUri(recipientPhone = recipientPhone, messageBody = cleanMessage)
    val sendToIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
        putExtra("sms_body", cleanMessage)
        putExtra(Intent.EXTRA_TEXT, cleanMessage)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(sendToIntent); true }.getOrDefault(false)) {
        return ShareActionOutcome.LAUNCHED
    }

    val normalizedPhone = recipientPhone.orEmpty().trim().filter { it.isDigit() || it == '+' }
    val smsToUri = if (normalizedPhone.isNotEmpty()) {
        Uri.parse("smsto:${Uri.encode(normalizedPhone)}")
    } else {
        Uri.parse("smsto:")
    }
    val smsToIntent = Intent(Intent.ACTION_SENDTO, smsToUri).apply {
        putExtra("sms_body", cleanMessage)
        putExtra(Intent.EXTRA_TEXT, cleanMessage)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(smsToIntent); true }.getOrDefault(false)) {
        return ShareActionOutcome.LAUNCHED
    }

    val viewIntent = Intent(Intent.ACTION_VIEW, smsUri).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(viewIntent); true }.getOrDefault(false)) {
        return ShareActionOutcome.LAUNCHED
    }

    return if (copyTextToClipboardFallback(context, "Message", cleanMessage)) {
        ShareActionOutcome.COPIED_FALLBACK
    } else {
        ShareActionOutcome.FAILED
    }
}

/**
 * Opens real WhatsApp sharing using `whatsapp://` when resolved on device or a properly encoded
 * `https://wa.me/?text=` link (with optional phone number), falling back to clipboard copy if unavailable.
 */
fun launchWhatsAppShare(
    context: Context,
    messageBody: String,
    recipientPhone: String? = null
): ShareActionOutcome {
    val cleanMessage = messageBody.trim()
    val deepLinkIntent = Intent(
        Intent.ACTION_VIEW,
        buildWhatsAppDeepLinkUri(messageBody = cleanMessage, recipientPhone = recipientPhone)
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val hasNativeWhatsApp = runCatching {
        deepLinkIntent.resolveActivity(context.packageManager) != null
    }.getOrDefault(false)
    if (hasNativeWhatsApp && runCatching { context.startActivity(deepLinkIntent); true }.getOrDefault(false)) {
        return ShareActionOutcome.LAUNCHED
    }

    val waUri = buildWhatsAppShareUri(messageBody = cleanMessage, recipientPhone = recipientPhone)
    val intent = Intent(Intent.ACTION_VIEW, waUri).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
        return ShareActionOutcome.LAUNCHED
    }
    return if (copyTextToClipboardFallback(context, "WhatsApp Message", cleanMessage)) {
        ShareActionOutcome.COPIED_FALLBACK
    } else {
        ShareActionOutcome.FAILED
    }
}

/**
 * Triggers the real system Share sheet (`ACTION_SEND`), falling back cleanly to clipboard copy
 * if sharing is unavailable on the device.
 */
fun launchSystemShare(
    context: Context,
    subject: String,
    messageBody: String,
    chooserTitle: String = "Share"
): ShareActionOutcome {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, messageBody)
    }
    val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(chooser); true }.getOrDefault(false)) {
        return ShareActionOutcome.LAUNCHED
    }
    return if (copyTextToClipboardFallback(context, subject, messageBody)) {
        ShareActionOutcome.COPIED_FALLBACK
    } else {
        ShareActionOutcome.FAILED
    }
}

/**
 * Launches the system SMS app pre-filled with [messageBody] via encoded `sms:` URI,
 * requiring zero SEND_SMS restricted permission.
 */
fun launchSmsForwardComposer(
    context: Context,
    recipientPhone: String?,
    messageBody: String
): Boolean {
    return launchMessagesShare(
        context = context,
        messageBody = messageBody,
        recipientPhone = recipientPhone
    ) == ShareActionOutcome.LAUNCHED
}

/**
 * Starts Google Play Services SMS Retriever & SMS User Consent APIs ONLY while the user is
 * actively verifying an OTP, extracting the 6-digit code with zero READ_SMS/RECEIVE_SMS permissions.
 */
@Composable
fun SmsOtpConsentEffect(
    enabled: Boolean,
    onOtpExtracted: (String) -> Unit
) {
    val context = LocalContext.current
    val latestOnOtp by rememberUpdatedState(onOtpExtracted)

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val message = result.data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)
            extractSixDigitOtp(message)?.let { code ->
                latestOnOtp(code)
            }
        }
    }

    DisposableEffect(enabled, context) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }

        val client = runCatching { SmsRetriever.getClient(context) }.getOrNull()
        runCatching { client?.startSmsRetriever() }
        runCatching { client?.startSmsUserConsent(null) }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
                val extras = intent.extras ?: return
                @Suppress("DEPRECATION")
                val status = extras.getParcelable<Status>(SmsRetriever.EXTRA_STATUS) ?: return
                when (status.statusCode) {
                    CommonStatusCodes.SUCCESS -> {
                        val directSms = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE)
                        val directCode = extractSixDigitOtp(directSms)
                        if (directCode != null) {
                            latestOnOtp(directCode)
                        } else {
                            @Suppress("DEPRECATION")
                            val consentIntent = extras.getParcelable<Intent>(SmsRetriever.EXTRA_CONSENT_INTENT)
                            if (consentIntent != null) {
                                runCatching { consentLauncher.launch(consentIntent) }
                            }
                        }
                    }

                    CommonStatusCodes.TIMEOUT -> {
                        Log.d(SMS_AUTH_TAG, "SMS Retriever / Consent window timed out")
                    }
                }
            }
        }

        val filter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                SmsRetriever.SEND_PERMISSION,
                null,
                ContextCompat.RECEIVER_EXPORTED
            )
            true
        }.getOrElse { err ->
            Log.w(SMS_AUTH_TAG, "Unable to register SMS Retriever receiver", err)
            false
        }

        onDispose {
            if (registered) {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }
}
