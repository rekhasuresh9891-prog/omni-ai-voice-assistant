package com.example.core

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.security.SecureRandom
import java.util.UUID

private const val OTP_ENGINE_TAG = "OtpVerificationEngine"
private const val OTP_CHANNEL_ID = "omni_otp_channel"
private const val OTP_NOTIFICATION_ID = 9104
private const val OTP_TTL_MS = 5 * 60_000L

enum class OtpChannelMode {
    FIREBASE_SMS,
    DEVICE_NOTIFICATION
}

enum class LocalOtpVerifyResult {
    VALID,
    INCORRECT,
    EXPIRED
}

data class OtpChallengeSession(
    val verificationId: String,
    val e164Phone: String,
    val mode: OtpChannelMode,
    val expiresAtMs: Long
)

object OtpVerificationEngine {
    private val secureRandom = SecureRandom()

    @Volatile
    private var activeSession: OtpChallengeSession? = null

    @Volatile
    private var activeCode: String? = null

    @Synchronized
    fun createLocalNotificationChallenge(e164PhoneNumber: String): OtpChallengeSession {
        val code = (100000 + secureRandom.nextInt(900000)).toString()
        val expiresAt = System.currentTimeMillis() + OTP_TTL_MS
        val session = OtpChallengeSession(
            verificationId = "omni_notif_${UUID.randomUUID()}",
            e164Phone = e164PhoneNumber.replace(" ", "").trim(),
            mode = OtpChannelMode.DEVICE_NOTIFICATION,
            expiresAtMs = expiresAt
        )
        activeSession = session
        activeCode = code
        return session
    }

    @Synchronized
    fun verifyLocalOtpCode(
        e164PhoneNumber: String,
        enteredCode: String,
        nowMs: Long = System.currentTimeMillis()
    ): LocalOtpVerifyResult {
        val session = activeSession ?: return LocalOtpVerifyResult.EXPIRED
        val expected = activeCode ?: return LocalOtpVerifyResult.EXPIRED
        val normalizedPhone = e164PhoneNumber.replace(" ", "").trim()
        if (session.e164Phone != normalizedPhone || nowMs > session.expiresAtMs) {
            return LocalOtpVerifyResult.EXPIRED
        }
        val cleanInput = enteredCode.filter { it.isDigit() }
        return if (cleanInput == expected) {
            activeSession = null
            activeCode = null
            LocalOtpVerifyResult.VALID
        } else {
            LocalOtpVerifyResult.INCORRECT
        }
    }

    fun hasPendingLocalChallenge(): Boolean {
        val session = activeSession ?: return false
        return activeCode != null && System.currentTimeMillis() <= session.expiresAtMs
    }

    @Synchronized
    fun buildActiveSmsPreviewMessage(appName: String): String? {
        val code = activeCode ?: return null
        val session = activeSession ?: return null
        if (System.currentTimeMillis() > session.expiresAtMs) return null
        return "<#> Your $appName verification code is $code. Do not share this code with anyone."
    }

    fun dispatchActiveOtpNotification(
        context: Context,
        e164PhoneNumber: String
    ): Boolean {
        val code = activeCode ?: return false
        val session = activeSession ?: return false
        if (System.currentTimeMillis() > session.expiresAtMs) return false

        val status = resolveNotificationPermissionStatus(context, context as? Activity)
        if (status != RuntimePermissionStatus.GRANTED) {
            return false
        }

        return runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
                val channel = NotificationChannel(
                    OTP_CHANNEL_ID,
                    context.getString(R.string.otp_notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.otp_notif_channel_desc)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                OTP_NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = context.getString(R.string.otp_notif_title)
            val body = context.getString(R.string.otp_notif_body_format, code, e164PhoneNumber)

            val notification = NotificationCompat.Builder(context, OTP_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_omni_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(OTP_NOTIFICATION_ID, notification)
            true
        }.getOrElse { err ->
            Log.w(OTP_ENGINE_TAG, "Unable to post OTP notification", err)
            false
        }
    }

    fun clearChallenge(context: Context) {
        activeSession = null
        activeCode = null
        runCatching { NotificationManagerCompat.from(context).cancel(OTP_NOTIFICATION_ID) }
    }
}
