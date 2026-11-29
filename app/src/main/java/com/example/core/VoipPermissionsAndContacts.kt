package com.example.core

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

private const val VOIP_TAG = "VoipPermissions"
private const val PERM_PREFS_NAME = "omni_permission_prefs"
private const val KEY_REQUESTED_PERMS = "requested_permissions"

enum class RuntimePermissionStatus {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED
}

val VOIP_REQUIRED_PERMISSIONS: List<String> = listOf(
    Manifest.permission.RECORD_AUDIO,
    Manifest.permission.READ_PHONE_STATE,
    Manifest.permission.READ_CONTACTS
)

val ONBOARDING_PERMISSION_LIST: List<String> = buildList {
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.READ_PHONE_STATE)
    add(Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}

data class VoipPermissionState(
    val micGranted: Boolean,
    val phoneStateGranted: Boolean,
    val contactsGranted: Boolean,
    val notificationsGranted: Boolean = true
) {
    val allGranted: Boolean
        get() = micGranted && phoneStateGranted && contactsGranted && notificationsGranted
}

data class DetailedPermissionSnapshot(
    val microphoneStatus: RuntimePermissionStatus,
    val phoneStateStatus: RuntimePermissionStatus,
    val notificationsStatus: RuntimePermissionStatus,
    val contactsStatus: RuntimePermissionStatus,
    val audioRoutingGranted: Boolean
) {
    val grantedRuntimeCount: Int
        get() = listOf(
            microphoneStatus,
            phoneStateStatus,
            notificationsStatus,
            contactsStatus
        ).count { it == RuntimePermissionStatus.GRANTED }

    val totalRuntimeCount: Int = 4

    val allCoreGranted: Boolean
        get() = microphoneStatus == RuntimePermissionStatus.GRANTED &&
            phoneStateStatus == RuntimePermissionStatus.GRANTED &&
            notificationsStatus == RuntimePermissionStatus.GRANTED &&
            contactsStatus == RuntimePermissionStatus.GRANTED
}

fun markPermissionRequested(context: Context, permission: String) {
    val prefs = context.getSharedPreferences(PERM_PREFS_NAME, Context.MODE_PRIVATE)
    val existing = prefs.getStringSet(KEY_REQUESTED_PERMS, emptySet())?.toMutableSet() ?: mutableSetOf()
    if (existing.add(permission)) {
        prefs.edit().putStringSet(KEY_REQUESTED_PERMS, existing).apply()
    }
}

fun wasPermissionRequested(context: Context, permission: String): Boolean {
    val prefs = context.getSharedPreferences(PERM_PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getStringSet(KEY_REQUESTED_PERMS, emptySet())?.contains(permission) == true
}

fun resolveRuntimePermissionStatus(
    context: Context,
    activity: Activity?,
    permission: String
): RuntimePermissionStatus {
    val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    if (granted) return RuntimePermissionStatus.GRANTED

    val previouslyRequested = wasPermissionRequested(context, permission)
    if (!previouslyRequested) {
        return RuntimePermissionStatus.DENIED
    }
    val canShowRationale = activity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    return if (canShowRationale) {
        RuntimePermissionStatus.DENIED
    } else {
        RuntimePermissionStatus.PERMANENTLY_DENIED
    }
}

fun resolveNotificationPermissionStatus(
    context: Context,
    activity: Activity?
): RuntimePermissionStatus {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        resolveRuntimePermissionStatus(context, activity, Manifest.permission.POST_NOTIFICATIONS)
    } else {
        val enabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        if (enabled) RuntimePermissionStatus.GRANTED else RuntimePermissionStatus.PERMANENTLY_DENIED
    }
}

fun openAppSettings(context: Context): Boolean {
    return runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrElse { err ->
        Log.w(VOIP_TAG, "Unable to open App Settings", err)
        false
    }
}

fun readDetailedPermissionSnapshot(
    context: Context,
    activity: Activity? = context as? Activity
): DetailedPermissionSnapshot {
    return DetailedPermissionSnapshot(
        microphoneStatus = resolveRuntimePermissionStatus(context, activity, Manifest.permission.RECORD_AUDIO),
        phoneStateStatus = resolveRuntimePermissionStatus(context, activity, Manifest.permission.READ_PHONE_STATE),
        notificationsStatus = resolveNotificationPermissionStatus(context, activity),
        contactsStatus = resolveRuntimePermissionStatus(context, activity, Manifest.permission.READ_CONTACTS),
        audioRoutingGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.MODIFY_AUDIO_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    )
}

fun readVoipPermissionState(context: Context): VoipPermissionState {
    fun has(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val notificationsOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        has(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        true
    }

    return VoipPermissionState(
        micGranted = has(Manifest.permission.RECORD_AUDIO),
        phoneStateGranted = has(Manifest.permission.READ_PHONE_STATE),
        contactsGranted = has(Manifest.permission.READ_CONTACTS),
        notificationsGranted = notificationsOk
    )
}

fun nextSequentialPermission(
    context: Context,
    attemptedInPass: Set<String>,
    permissions: List<String> = VOIP_REQUIRED_PERMISSIONS
): String? {
    return permissions.firstOrNull { permission ->
        ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED &&
            !attemptedInPass.contains(permission)
    }
}

data class DeviceContact(
    val id: String,
    val name: String,
    val phoneLabel: String
)

suspend fun loadDeviceContacts(context: Context): List<DeviceContact> = withContext(Dispatchers.IO) {
    val hasContactsPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasContactsPermission) return@withContext emptyList()

    val results = LinkedHashMap<String, DeviceContact>()
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )

    try {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && results.size < 120) {
                val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val number = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                if (name.isNotEmpty() && !results.containsKey(id.ifEmpty { name })) {
                    val key = id.ifEmpty { name }
                    results[key] = DeviceContact(
                        id = key,
                        name = name,
                        phoneLabel = number
                    )
                }
            }
        }
    } catch (se: SecurityException) {
        Log.w(VOIP_TAG, "Contacts permission unavailable during query", se)
    } catch (e: Exception) {
        Log.w(VOIP_TAG, "Failed loading contacts", e)
    }

    results.values.toList()
}

class SystemCallObserver(context: Context) {
    private val appContext = context.applicationContext
    private val telephonyManager = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _isSystemCallOngoing = MutableStateFlow(false)
    val isSystemCallOngoing: StateFlow<Boolean> = _isSystemCallOngoing.asStateFlow()

    private var registered = false
    private var api31Callback: Any? = null

    @Suppress("DEPRECATION")
    private var legacyListener: PhoneStateListener? = null

    fun startObserving() {
        if (registered) return
        val tm = telephonyManager ?: return
        val hasPhoneState = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhoneState) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        _isSystemCallOngoing.value = state != TelephonyManager.CALL_STATE_IDLE
                    }
                }
                tm.registerTelephonyCallback(ContextCompat.getMainExecutor(appContext), callback)
                api31Callback = callback
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                        _isSystemCallOngoing.value = state != TelephonyManager.CALL_STATE_IDLE
                    }
                }
                @Suppress("DEPRECATION")
                tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                legacyListener = listener
            }
            registered = true
        } catch (se: SecurityException) {
            Log.w(VOIP_TAG, "READ_PHONE_STATE denied; call state listener skipped", se)
        } catch (e: Exception) {
            Log.w(VOIP_TAG, "Unable to register telephony state observer", e)
        }
    }

    fun stopObserving() {
        if (!registered) return
        val tm = telephonyManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val cb = api31Callback as? TelephonyCallback
                if (cb != null) {
                    tm.unregisterTelephonyCallback(cb)
                }
                api31Callback = null
            } else {
                @Suppress("DEPRECATION")
                val listener = legacyListener
                if (listener != null) {
                    @Suppress("DEPRECATION")
                    tm.listen(listener, PhoneStateListener.LISTEN_NONE)
                }
                legacyListener = null
            }
        } catch (e: Exception) {
            Log.w(VOIP_TAG, "Error unregistering telephony observer", e)
        } finally {
            registered = false
            _isSystemCallOngoing.value = false
        }
    }
}
