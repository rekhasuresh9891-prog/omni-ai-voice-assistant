package com.example.core

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppPermissionType(
    val manifestPermission: String?,
    @StringRes val shortLabelRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int
) {
    MICROPHONE(
        manifestPermission = Manifest.permission.RECORD_AUDIO,
        shortLabelRes = R.string.perm_short_mic,
        titleRes = R.string.perm_mic_title,
        descriptionRes = R.string.perm_mic_desc
    ),
    PHONE_STATE(
        manifestPermission = Manifest.permission.READ_PHONE_STATE,
        shortLabelRes = R.string.perm_short_phone,
        titleRes = R.string.perm_phone_title,
        descriptionRes = R.string.perm_phone_desc
    ),
    NOTIFICATIONS(
        manifestPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            null
        },
        shortLabelRes = R.string.perm_short_alerts,
        titleRes = R.string.perm_notifications_title,
        descriptionRes = R.string.perm_notifications_desc
    ),
    CONTACTS(
        manifestPermission = Manifest.permission.READ_CONTACTS,
        shortLabelRes = R.string.perm_short_contacts,
        titleRes = R.string.perm_contacts_title,
        descriptionRes = R.string.perm_contacts_desc
    )
}

data class PermissionEntry(
    val type: AppPermissionType,
    val status: RuntimePermissionStatus
)

data class PermissionSummary(
    val entries: List<PermissionEntry>,
    val audioRoutingGranted: Boolean
) {
    val grantedCount: Int
        get() = entries.count { it.status == RuntimePermissionStatus.GRANTED }

    val totalCount: Int
        get() = entries.size

    val allCoreGranted: Boolean
        get() = entries.isNotEmpty() && entries.all { it.status == RuntimePermissionStatus.GRANTED }

    val hasAnyPermanentlyDenied: Boolean
        get() = entries.any { it.status == RuntimePermissionStatus.PERMANENTLY_DENIED }

    fun statusFor(type: AppPermissionType): RuntimePermissionStatus {
        return entries.firstOrNull { it.type == type }?.status ?: RuntimePermissionStatus.DENIED
    }

    fun toDetailedSnapshot(): DetailedPermissionSnapshot {
        return DetailedPermissionSnapshot(
            microphoneStatus = statusFor(AppPermissionType.MICROPHONE),
            phoneStateStatus = statusFor(AppPermissionType.PHONE_STATE),
            notificationsStatus = statusFor(AppPermissionType.NOTIFICATIONS),
            contactsStatus = statusFor(AppPermissionType.CONTACTS),
            audioRoutingGranted = audioRoutingGranted
        )
    }
}

/**
 * Unified permission service resolving real-time OS statuses (`GRANTED`, `DENIED`, `PERMANENTLY_DENIED`),
 * tracking prior request prompts, and routing permanently denied permissions directly to App Settings.
 */
object PermissionService {
    private val _summaryFlow = MutableStateFlow<PermissionSummary?>(null)
    val summaryFlow: StateFlow<PermissionSummary?> = _summaryFlow.asStateFlow()

    fun readSummary(
        context: Context,
        activity: Activity? = context as? Activity
    ): PermissionSummary {
        val entries = listOf(
            PermissionEntry(
                type = AppPermissionType.MICROPHONE,
                status = resolveRuntimePermissionStatus(context, activity, Manifest.permission.RECORD_AUDIO)
            ),
            PermissionEntry(
                type = AppPermissionType.PHONE_STATE,
                status = resolveRuntimePermissionStatus(context, activity, Manifest.permission.READ_PHONE_STATE)
            ),
            PermissionEntry(
                type = AppPermissionType.NOTIFICATIONS,
                status = resolveNotificationPermissionStatus(context, activity)
            ),
            PermissionEntry(
                type = AppPermissionType.CONTACTS,
                status = resolveRuntimePermissionStatus(context, activity, Manifest.permission.READ_CONTACTS)
            )
        )
        val audioRoutingGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.MODIFY_AUDIO_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

        return PermissionSummary(
            entries = entries,
            audioRoutingGranted = audioRoutingGranted
        ).also { summary ->
            _summaryFlow.value = summary
        }
    }

    fun requestOrOpenSettings(
        context: Context,
        type: AppPermissionType,
        currentStatus: RuntimePermissionStatus,
        launchPermissionPrompt: (String) -> Unit
    ) {
        if (currentStatus == RuntimePermissionStatus.GRANTED) return
        if (currentStatus == RuntimePermissionStatus.PERMANENTLY_DENIED) {
            openAppSettings(context)
            return
        }
        val manifestPerm = type.manifestPermission
        if (manifestPerm != null) {
            markPermissionRequested(context, manifestPerm)
            launchPermissionPrompt(manifestPerm)
        } else {
            openAppSettings(context)
        }
    }

    fun openDeviceAppSettings(context: Context): Boolean = openAppSettings(context)
}
