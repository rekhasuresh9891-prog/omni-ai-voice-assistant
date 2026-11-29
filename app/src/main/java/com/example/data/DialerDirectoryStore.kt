package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.core.DeviceContact
import com.example.model.CallSessionRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private val dialerDirectoryDataStoreCache = ConcurrentHashMap<String, DataStore<Preferences>>()

private val Context.dialerDirectoryDataStore: DataStore<Preferences>
    get() {
        val appContext = applicationContext ?: this
        val key = appContext.filesDir.absolutePath
        return dialerDirectoryDataStoreCache.computeIfAbsent(key) {
            PreferenceDataStoreFactory.create(
                produceFile = { appContext.preferencesDataStoreFile("dialer_directory_prefs") }
            )
        }
    }

enum class DialerFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    CONTACTS("Contacts"),
    NON_SPAM("Non-spam"),
    SPAM("Spam")
}

enum class CallLogDirection {
    OUTGOING,
    INCOMING,
    MISSED
}

data class DialerContact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val isFavourite: Boolean = false,
    val isSpam: Boolean = false,
    val isDeviceContact: Boolean = false
) {
    val initial: String
        get() = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
}

data class DialerRecentCall(
    val id: String,
    val contactName: String,
    val phoneNumber: String,
    val direction: CallLogDirection,
    val timestampMillis: Long,
    val timeLabel: String,
    val isSpam: Boolean = false,
    val sessionId: String? = null
) {
    val displayName: String
        get() = contactName.ifBlank { phoneNumber.ifBlank { "Unknown" } }

    val initial: String
        get() = displayName.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
}

data class DialerDirectorySnapshot(
    val savedContacts: List<DialerContact> = emptyList(),
    val recentCalls: List<DialerRecentCall> = emptyList(),
    val favouriteKeys: Set<String> = emptySet(),
    val spamKeys: Set<String> = emptySet(),
    val hiddenSessionIds: Set<String> = emptySet()
)

class DialerDirectoryStore(private val context: Context) {

    private object Keys {
        val SAVED_CONTACTS_JSON = stringPreferencesKey("saved_contacts_json")
        val RECENT_CALLS_JSON = stringPreferencesKey("recent_calls_json")
        val FAVOURITE_KEYS_JSON = stringPreferencesKey("favourite_keys_json")
        val SPAM_KEYS_JSON = stringPreferencesKey("spam_keys_json")
        val HIDDEN_SESSION_IDS_JSON = stringPreferencesKey("hidden_session_ids_json")
    }

    private val safeDataFlow = context.dialerDirectoryDataStore.data
        .catch { err ->
            if (err is CancellationException) throw err
            emit(emptyPreferences())
        }

    val snapshotFlow: Flow<DialerDirectorySnapshot> = safeDataFlow.map { prefs ->
        val favKeys = parseStringSet(prefs[Keys.FAVOURITE_KEYS_JSON])
        val spamKeys = parseStringSet(prefs[Keys.SPAM_KEYS_JSON])
        val savedContacts = parseContacts(prefs[Keys.SAVED_CONTACTS_JSON]).map { contact ->
            val key = contactMatchKey(contact.name, contact.phoneNumber)
            contact.copy(
                isFavourite = contact.isFavourite || favKeys.contains(key),
                isSpam = contact.isSpam || spamKeys.contains(key)
            )
        }
        val recents = parseRecentCalls(prefs[Keys.RECENT_CALLS_JSON]).map { recent ->
            val key = contactMatchKey(recent.contactName, recent.phoneNumber)
            recent.copy(isSpam = recent.isSpam || spamKeys.contains(key))
        }
        DialerDirectorySnapshot(
            savedContacts = savedContacts,
            recentCalls = recents,
            favouriteKeys = favKeys,
            spamKeys = spamKeys,
            hiddenSessionIds = parseStringSet(prefs[Keys.HIDDEN_SESSION_IDS_JSON])
        )
    }

    suspend fun addContact(
        name: String,
        phoneNumber: String,
        isFavourite: Boolean = false
    ): DialerContact? {
        val cleanName = name.trim().take(60)
        val cleanPhone = phoneNumber.trim().take(24)
        if (cleanName.isEmpty() && cleanPhone.isEmpty()) return null
        val finalName = cleanName.ifEmpty { cleanPhone }
        val newContact = DialerContact(
            id = "local_${UUID.randomUUID()}",
            name = finalName,
            phoneNumber = cleanPhone,
            isFavourite = isFavourite,
            isSpam = false,
            isDeviceContact = false
        )
        val key = contactMatchKey(finalName, cleanPhone)
        context.dialerDirectoryDataStore.edit { prefs ->
            val list = parseContacts(prefs[Keys.SAVED_CONTACTS_JSON]).toMutableList()
            list.add(0, newContact)
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeContacts(list)
            if (isFavourite) {
                val favs = parseStringSet(prefs[Keys.FAVOURITE_KEYS_JSON]).toMutableSet()
                favs.add(key)
                prefs[Keys.FAVOURITE_KEYS_JSON] = serializeStringSet(favs)
            }
        }
        return newContact
    }

    suspend fun updateContact(
        contactId: String,
        name: String,
        phoneNumber: String,
        isFavourite: Boolean
    ): DialerContact? {
        val cleanName = name.trim().take(60)
        val cleanPhone = phoneNumber.trim().take(24)
        if (cleanName.isEmpty() && cleanPhone.isEmpty()) return null
        val finalName = cleanName.ifEmpty { cleanPhone }
        val newKey = contactMatchKey(finalName, cleanPhone)
        var resultContact: DialerContact? = null

        context.dialerDirectoryDataStore.edit { prefs ->
            val list = parseContacts(prefs[Keys.SAVED_CONTACTS_JSON]).toMutableList()
            val favs = parseStringSet(prefs[Keys.FAVOURITE_KEYS_JSON]).toMutableSet()
            val existingIdx = list.indexOfFirst { it.id == contactId }

            if (existingIdx >= 0) {
                val existing = list[existingIdx]
                val oldKey = contactMatchKey(existing.name, existing.phoneNumber)
                if (oldKey.isNotEmpty() && oldKey != newKey) {
                    favs.remove(oldKey)
                }
                val updated = existing.copy(
                    name = finalName,
                    phoneNumber = cleanPhone,
                    isFavourite = isFavourite
                )
                list[existingIdx] = updated
                resultContact = updated
            } else {
                val created = DialerContact(
                    id = "local_${UUID.randomUUID()}",
                    name = finalName,
                    phoneNumber = cleanPhone,
                    isFavourite = isFavourite,
                    isSpam = false,
                    isDeviceContact = false
                )
                list.add(0, created)
                resultContact = created
            }

            if (newKey.isNotEmpty()) {
                if (isFavourite) favs.add(newKey) else favs.remove(newKey)
            }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeContacts(list)
            prefs[Keys.FAVOURITE_KEYS_JSON] = serializeStringSet(favs)
        }
        return resultContact
    }

    suspend fun deleteSavedContact(contactId: String) {
        context.dialerDirectoryDataStore.edit { prefs ->
            val list = parseContacts(prefs[Keys.SAVED_CONTACTS_JSON])
                .filterNot { it.id == contactId }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeContacts(list)
        }
    }

    suspend fun toggleFavourite(name: String, phoneNumber: String) {
        val key = contactMatchKey(name, phoneNumber)
        if (key.isEmpty()) return
        context.dialerDirectoryDataStore.edit { prefs ->
            val favs = parseStringSet(prefs[Keys.FAVOURITE_KEYS_JSON]).toMutableSet()
            val added = if (favs.contains(key)) {
                favs.remove(key)
                false
            } else {
                favs.add(key)
                true
            }
            prefs[Keys.FAVOURITE_KEYS_JSON] = serializeStringSet(favs)

            val contacts = parseContacts(prefs[Keys.SAVED_CONTACTS_JSON]).map { contact ->
                if (contactMatchKey(contact.name, contact.phoneNumber) == key) {
                    contact.copy(isFavourite = added)
                } else {
                    contact
                }
            }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeContacts(contacts)
        }
    }

    suspend fun toggleSpam(name: String, phoneNumber: String) {
        val key = contactMatchKey(name, phoneNumber)
        if (key.isEmpty()) return
        context.dialerDirectoryDataStore.edit { prefs ->
            val spams = parseStringSet(prefs[Keys.SPAM_KEYS_JSON]).toMutableSet()
            val marked = if (spams.contains(key)) {
                spams.remove(key)
                false
            } else {
                spams.add(key)
                true
            }
            prefs[Keys.SPAM_KEYS_JSON] = serializeStringSet(spams)

            val contacts = parseContacts(prefs[Keys.SAVED_CONTACTS_JSON]).map { contact ->
                if (contactMatchKey(contact.name, contact.phoneNumber) == key) {
                    contact.copy(isSpam = marked)
                } else {
                    contact
                }
            }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeContacts(contacts)
        }
    }

    suspend fun logRecentCall(
        contactName: String,
        phoneNumber: String,
        direction: CallLogDirection = CallLogDirection.OUTGOING
    ) {
        val cleanName = contactName.trim().take(60)
        val cleanPhone = phoneNumber.trim().take(24)
        if (cleanName.isEmpty() && cleanPhone.isEmpty()) return
        val now = System.currentTimeMillis()
        val recent = DialerRecentCall(
            id = "call_${UUID.randomUUID()}",
            contactName = cleanName,
            phoneNumber = cleanPhone,
            direction = direction,
            timestampMillis = now,
            timeLabel = formatDialerTime(now),
            isSpam = false
        )
        context.dialerDirectoryDataStore.edit { prefs ->
            val list = parseRecentCalls(prefs[Keys.RECENT_CALLS_JSON]).toMutableList()
            list.add(0, recent)
            prefs[Keys.RECENT_CALLS_JSON] = serializeRecentCalls(list.take(60))
        }
    }

    suspend fun deleteRecentCall(callId: String, sessionId: String? = null) {
        context.dialerDirectoryDataStore.edit { prefs ->
            val list = parseRecentCalls(prefs[Keys.RECENT_CALLS_JSON]).filterNot { it.id == callId }
            prefs[Keys.RECENT_CALLS_JSON] = serializeRecentCalls(list)
            if (!sessionId.isNullOrBlank()) {
                val hidden = parseStringSet(prefs[Keys.HIDDEN_SESSION_IDS_JSON]).toMutableSet()
                hidden.add(sessionId)
                prefs[Keys.HIDDEN_SESSION_IDS_JSON] = serializeStringSet(hidden)
            }
        }
    }

    suspend fun clearCallHistory(activeSessionIds: List<String>) {
        context.dialerDirectoryDataStore.edit { prefs ->
            prefs[Keys.RECENT_CALLS_JSON] = "[]"
            val hidden = parseStringSet(prefs[Keys.HIDDEN_SESSION_IDS_JSON]).toMutableSet()
            hidden.addAll(activeSessionIds.filter { it.isNotBlank() })
            prefs[Keys.HIDDEN_SESSION_IDS_JSON] = serializeStringSet(hidden)
        }
    }

    private fun parseContacts(raw: String?): List<DialerContact> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val name = obj.optString("name", "").trim()
                val phone = obj.optString("phoneNumber", "").trim()
                if (name.isEmpty() && phone.isEmpty()) return@mapNotNull null
                DialerContact(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = name.ifEmpty { phone },
                    phoneNumber = phone,
                    isFavourite = obj.optBoolean("isFavourite", false),
                    isSpam = obj.optBoolean("isSpam", false),
                    isDeviceContact = false
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeContacts(contacts: List<DialerContact>): String {
        val arr = JSONArray()
        contacts.forEach { contact ->
            arr.put(
                JSONObject().apply {
                    put("id", contact.id)
                    put("name", contact.name)
                    put("phoneNumber", contact.phoneNumber)
                    put("isFavourite", contact.isFavourite)
                    put("isSpam", contact.isSpam)
                }
            )
        }
        return arr.toString()
    }

    private fun parseRecentCalls(raw: String?): List<DialerRecentCall> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val ts = obj.optLong("timestampMillis", System.currentTimeMillis())
                val dirName = obj.optString("direction", CallLogDirection.OUTGOING.name)
                val direction = runCatching { CallLogDirection.valueOf(dirName) }
                    .getOrDefault(CallLogDirection.OUTGOING)
                DialerRecentCall(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    contactName = obj.optString("contactName", ""),
                    phoneNumber = obj.optString("phoneNumber", ""),
                    direction = direction,
                    timestampMillis = ts,
                    timeLabel = formatDialerTime(ts),
                    isSpam = obj.optBoolean("isSpam", false)
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeRecentCalls(calls: List<DialerRecentCall>): String {
        val arr = JSONArray()
        calls.forEach { call ->
            arr.put(
                JSONObject().apply {
                    put("id", call.id)
                    put("contactName", call.contactName)
                    put("phoneNumber", call.phoneNumber)
                    put("direction", call.direction.name)
                    put("timestampMillis", call.timestampMillis)
                    put("isSpam", call.isSpam)
                }
            )
        }
        return arr.toString()
    }

    private fun parseStringSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrElse { emptySet() }
    }

    private fun serializeStringSet(values: Set<String>): String {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        return arr.toString()
    }
}

fun contactMatchKey(name: String, phoneNumber: String): String {
    val digits = phoneNumber.filter { it.isDigit() }
    return if (digits.length >= 6) {
        "num_${digits.takeLast(10)}"
    } else {
        val clean = name.trim().lowercase()
        if (clean.isNotEmpty()) "name_$clean" else ""
    }
}

fun mergeContactsWithDevice(
    snapshot: DialerDirectorySnapshot,
    deviceContacts: List<DeviceContact>
): List<DialerContact> {
    val combined = LinkedHashMap<String, DialerContact>()
    snapshot.savedContacts.forEach { saved ->
        val key = contactMatchKey(saved.name, saved.phoneNumber).ifEmpty { saved.id }
        combined[key] = saved
    }
    deviceContacts.forEach { dev ->
        val key = contactMatchKey(dev.name, dev.phoneLabel).ifEmpty { dev.id }
        if (!combined.containsKey(key)) {
            combined[key] = DialerContact(
                id = "dev_${dev.id}",
                name = dev.name,
                phoneNumber = dev.phoneLabel,
                isFavourite = snapshot.favouriteKeys.contains(key),
                isSpam = snapshot.spamKeys.contains(key),
                isDeviceContact = true
            )
        }
    }
    return combined.values.sortedWith(
        compareByDescending<DialerContact> { it.isFavourite }
            .thenBy { it.name.lowercase(Locale.getDefault()) }
    )
}

fun mergeRecentCallsWithSessions(
    snapshot: DialerDirectorySnapshot,
    sessions: List<CallSessionRecord>,
    contacts: List<DialerContact>
): List<DialerRecentCall> {
    val merged = mutableListOf<DialerRecentCall>()
    merged.addAll(snapshot.recentCalls)

    sessions.filterNot { snapshot.hiddenSessionIds.contains(it.id) }.forEach { rec ->
        val ts = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val parsedName = rec.title.substringBefore("•").trim().ifEmpty { rec.title }
        val matchedContact = contacts.firstOrNull {
            it.name.equals(parsedName, ignoreCase = true) ||
                (it.phoneNumber.isNotBlank() && rec.title.contains(it.phoneNumber))
        }
        val direction = if (rec.durationSeconds == 0L && rec.turnCount == 0L) {
            CallLogDirection.MISSED
        } else {
            CallLogDirection.OUTGOING
        }
        val contactName = matchedContact?.name ?: parsedName
        val phone = matchedContact?.phoneNumber.orEmpty()
        val matchKey = contactMatchKey(contactName, phone)
        val duplicateCloseInTime = merged.any { existing ->
            kotlin.math.abs(existing.timestampMillis - ts) < 60_000L &&
                (existing.contactName.equals(contactName, ignoreCase = true) ||
                    (phone.isNotBlank() && existing.phoneNumber == phone))
        }
        if (!duplicateCloseInTime) {
            merged.add(
                DialerRecentCall(
                    id = "session_${rec.id}",
                    contactName = contactName,
                    phoneNumber = phone,
                    direction = direction,
                    timestampMillis = ts,
                    timeLabel = formatDialerTime(ts),
                    isSpam = snapshot.spamKeys.contains(matchKey),
                    sessionId = rec.id
                )
            )
        }
    }

    return merged.sortedByDescending { it.timestampMillis }
}

fun contactMatchesQueryOrT9(contact: DialerContact, rawQuery: String): Boolean {
    val q = rawQuery.trim().lowercase(Locale.getDefault())
    if (q.isEmpty()) return true
    val digitsOnly = q.filter { it.isDigit() }
    val phoneDigits = contact.phoneNumber.filter { it.isDigit() }
    if (contact.name.lowercase(Locale.getDefault()).contains(q)) return true
    if (contact.phoneNumber.lowercase(Locale.getDefault()).contains(q)) return true
    if (digitsOnly.isNotEmpty() && phoneDigits.contains(digitsOnly)) return true
    if (digitsOnly.isNotEmpty() && q.all { it.isDigit() }) {
        val t9 = toT9Digits(contact.name)
        if (t9.contains(digitsOnly)) return true
    }
    return false
}

private fun toT9Digits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input.lowercase(Locale.getDefault())) {
        val mapped = when (ch) {
            'a', 'b', 'c' -> '2'
            'd', 'e', 'f' -> '3'
            'g', 'h', 'i' -> '4'
            'j', 'k', 'l' -> '5'
            'm', 'n', 'o' -> '6'
            'p', 'q', 'r', 's' -> '7'
            't', 'u', 'v' -> '8'
            'w', 'x', 'y', 'z' -> '9'
            in '0'..'9' -> ch
            else -> null
        }
        if (mapped != null) sb.append(mapped)
    }
    return sb.toString()
}

fun formatDialerTime(timestampMillis: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - timestampMillis).coerceAtLeast(0L)
    if (diff < 60_000L) return "Just now"
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestampMillis))
}
