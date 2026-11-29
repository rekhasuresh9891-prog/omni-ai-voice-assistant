package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.CallScreeningMode
import com.example.model.CallSessionRecord
import com.example.model.ContinuityItemType
import com.example.model.DialerCallDirection
import com.example.model.DialerCallRecord
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.model.LocalContinuityItem
import com.example.model.PlatformAppearanceStyle
import com.example.model.SavedContact
import com.example.model.SyncStatus
import com.example.model.TranslationResult
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private val omniVoiceDataStoreCache = ConcurrentHashMap<String, DataStore<Preferences>>()

private val Context.omniVoiceDataStore: DataStore<Preferences>
    get() {
        val appContext = applicationContext ?: this
        val key = appContext.filesDir.absolutePath
        return omniVoiceDataStoreCache.computeIfAbsent(key) {
            PreferenceDataStoreFactory.create(
                produceFile = { appContext.preferencesDataStoreFile("omnivoice_preferences") }
            )
        }
    }

enum class VoiceProfile(
    val id: String,
    val label: String,
    val personaTitle: String,
    val personaSubtitle: String,
    val genderLabel: String,
    val pitch: Float,
    val speechRate: Float
) {
    FEMALE(
        id = "female",
        label = "Seema",
        personaTitle = "Seema - Warm & Reassuring",
        personaSubtitle = "Warm, conversational delivery for natural calls",
        genderLabel = "Female",
        pitch = 1.09f,
        speechRate = 0.98f
    ),
    MALE(
        id = "male",
        label = "Aarav",
        personaTitle = "Aarav - Calm & Clear",
        personaSubtitle = "Calm, crisp articulation built for busy environments",
        genderLabel = "Male",
        pitch = 0.81f,
        speechRate = 0.95f
    );

    companion object {
        fun fromId(id: String?): VoiceProfile {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FEMALE
        }
    }
}

enum class AvatarGender(val id: String, val label: String) {
    FEMALE("female", "Female"),
    MALE("male", "Male");

    companion object {
        fun fromId(id: String?): AvatarGender {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FEMALE
        }
    }
}

enum class VoiceTone(
    val id: String,
    val titleEn: String,
    val titleTa: String,
    val subtitleEn: String,
    val subtitleTa: String,
    val pitchOffset: Float,
    val rateScale: Float
) {
    NATURAL_CALM(
        id = "natural_calm",
        titleEn = "Natural & Calm",
        titleTa = "இயல்பான & அமைதியான",
        subtitleEn = "Warm, unhurried cadence",
        subtitleTa = "இனிமையான நிதான ஒலி",
        pitchOffset = -0.01f,
        rateScale = 0.96f
    ),
    CLEAR_CRISP(
        id = "clear_crisp",
        titleEn = "Clear & Crisp",
        titleTa = "தெளிவான & துல்லியமான",
        subtitleEn = "Sharp studio articulation",
        subtitleTa = "துல்லியமான தெளிவு உச்சரிப்பு",
        pitchOffset = 0.02f,
        rateScale = 1.03f
    );

    companion object {
        fun fromId(id: String?): VoiceTone {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NATURAL_CALM
        }
    }
}

enum class TamilVoicePersona(
    val id: String,
    val gender: AvatarGender,
    val englishName: String,
    val tamilName: String,
    val tamilInitial: String,
    val subtitleEn: String,
    val subtitleTa: String,
    val basePitch: Float,
    val baseRate: Float
) {
    // 5 Modern Female Voices (distinct natural female pitch 1.05f–1.15f & unique rate per persona)
    DIYA(
        id = "diya",
        gender = AvatarGender.FEMALE,
        englishName = "Diya",
        tamilName = "தியா",
        tamilInitial = "தி",
        subtitleEn = "Warm & Natural",
        subtitleTa = "இனிமையான இயல்பான குரல்",
        basePitch = 1.09f,
        baseRate = 0.96f
    ),
    KAVYA(
        id = "kavya",
        gender = AvatarGender.FEMALE,
        englishName = "Kavya",
        tamilName = "காவ்யா",
        tamilInitial = "கா",
        subtitleEn = "Smooth & Expressive",
        subtitleTa = "மென்மையான அன்பான குரல்",
        basePitch = 1.12f,
        baseRate = 0.99f
    ),
    MEERA(
        id = "meera",
        gender = AvatarGender.FEMALE,
        englishName = "Meera",
        tamilName = "மீரா",
        tamilInitial = "மீ",
        subtitleEn = "Calm & Reassuring",
        subtitleTa = "அமைதியான சீரான குரல்",
        basePitch = 1.05f,
        baseRate = 0.94f
    ),
    RIYA(
        id = "riya",
        gender = AvatarGender.FEMALE,
        englishName = "Riya",
        tamilName = "ரியா",
        tamilInitial = "ரி",
        subtitleEn = "Bright & Crisp",
        subtitleTa = "தெளிவான ஒலிப்பு குரல்",
        basePitch = 1.15f,
        baseRate = 1.03f
    ),
    ANANYA(
        id = "ananya",
        gender = AvatarGender.FEMALE,
        englishName = "Ananya",
        tamilName = "அனன்யா",
        tamilInitial = "அ",
        subtitleEn = "Gentle & Poised",
        subtitleTa = "சாந்தமான இனிமைக் குரல்",
        basePitch = 1.07f,
        baseRate = 0.92f
    ),

    // 5 Modern Male Voices (strict male register 0.78f–0.85f pitch & ~0.95f normal rate)
    ARJUN(
        id = "arjun",
        gender = AvatarGender.MALE,
        englishName = "Arjun",
        tamilName = "அர்ஜுன்",
        tamilInitial = "அர்",
        subtitleEn = "Balanced & Warm",
        subtitleTa = "சீரான கனிவான குரல்",
        basePitch = 0.82f,
        baseRate = 0.95f
    ),
    VIKRAM(
        id = "vikram",
        gender = AvatarGender.MALE,
        englishName = "Vikram",
        tamilName = "விக்ரம்",
        tamilInitial = "வி",
        subtitleEn = "Friendly & Clear",
        subtitleTa = "நட்பான இயல்புக் குரல்",
        basePitch = 0.84f,
        baseRate = 0.96f
    ),
    SIDDHARTH(
        id = "siddharth",
        gender = AvatarGender.MALE,
        englishName = "Siddharth",
        tamilName = "சித்தார்த்",
        tamilInitial = "சி",
        subtitleEn = "Deep & Grounded",
        subtitleTa = "ஆழமான உறுதியான குரல்",
        basePitch = 0.78f,
        baseRate = 0.93f
    ),
    KARTHIK(
        id = "karthik",
        gender = AvatarGender.MALE,
        englishName = "Karthik",
        tamilName = "கார்த்திக்",
        tamilInitial = "கார்",
        subtitleEn = "Sharp & Studio",
        subtitleTa = "துல்லியமான தெளிவுக் குரல்",
        basePitch = 0.80f,
        baseRate = 0.97f
    ),
    ROHAN(
        id = "rohan",
        gender = AvatarGender.MALE,
        englishName = "Rohan",
        tamilName = "ரோஹன்",
        tamilInitial = "ரோ",
        subtitleEn = "Vibrant & Modern",
        subtitleTa = "உற்சாகமான தெளிவான குரல்",
        basePitch = 0.85f,
        baseRate = 0.95f
    );

    companion object {
        private val legacyAliasIds = mapOf(
            "kuyil" to DIYA,
            "thenmozhi" to KAVYA,
            "mullai" to MEERA,
            "yaazhini" to RIYA,
            "nila" to ANANYA,
            "kavin" to ARJUN,
            "iniyan" to VIKRAM,
            "senthil" to SIDDHARTH,
            "arivu" to KARTHIK,
            "kathir" to ROHAN
        )

        fun forGender(gender: AvatarGender): List<TamilVoicePersona> = entries.filter { it.gender == gender }

        fun defaultFor(gender: AvatarGender): TamilVoicePersona =
            if (gender == AvatarGender.FEMALE) DIYA else ARJUN

        fun fromId(id: String?, fallbackGender: AvatarGender = AvatarGender.FEMALE): TamilVoicePersona {
            val key = id?.trim()?.lowercase()
            return entries.firstOrNull { it.id == key }
                ?: legacyAliasIds[key]
                ?: defaultFor(fallbackGender)
        }
    }
}

data class GeminiVoiceOption(
    val name: String,
    val trait: String,
    val gender: AvatarGender,
    val persona: TamilVoicePersona,
    val tone: VoiceTone,
    val pitch: Float,
    val rate: Float,
    val sampleText: String
)

val GeminiVoiceCatalog = listOf(
    GeminiVoiceOption(
        name = "Dipper",
        trait = "Warm & Grounded",
        gender = AvatarGender.MALE,
        persona = TamilVoicePersona.ARJUN,
        tone = VoiceTone.NATURAL_CALM,
        pitch = 0.88f,
        rate = 0.96f,
        sampleText = "Hi, I am Dipper. Speak naturally, and I will translate your words live for the caller."
    ),
    GeminiVoiceOption(
        name = "Flare",
        trait = "Bright & Dynamic",
        gender = AvatarGender.FEMALE,
        persona = TamilVoicePersona.RIYA,
        tone = VoiceTone.CLEAR_CRISP,
        pitch = 1.24f,
        rate = 1.07f,
        sampleText = "Caller translated: Hello, I have arrived outside your gate with your express delivery."
    ),
    GeminiVoiceOption(
        name = "Polaris",
        trait = "Deep & Resonant",
        gender = AvatarGender.MALE,
        persona = TamilVoicePersona.SIDDHARTH,
        tone = VoiceTone.NATURAL_CALM,
        pitch = 0.76f,
        rate = 0.90f,
        sampleText = "Speaking for you on call: Thank you, please leave the package at the reception desk."
    ),
    GeminiVoiceOption(
        name = "Glow",
        trait = "Gentle & Clear",
        gender = AvatarGender.FEMALE,
        persona = TamilVoicePersona.DIYA,
        tone = VoiceTone.NATURAL_CALM,
        pitch = 1.08f,
        rate = 0.96f,
        sampleText = "Hi, I am Glow. I keep every incoming and outgoing call calm and crystal clear."
    ),
    GeminiVoiceOption(
        name = "Koda",
        trait = "Crisp & Focused",
        gender = AvatarGender.MALE,
        persona = TamilVoicePersona.KARTHIK,
        tone = VoiceTone.CLEAR_CRISP,
        pitch = 0.94f,
        rate = 1.03f,
        sampleText = "Caller says: Could you confirm the four-digit verification code for today's pickup?"
    ),
    GeminiVoiceOption(
        name = "Equinox",
        trait = "Natural & Balanced",
        gender = AvatarGender.MALE,
        persona = TamilVoicePersona.VIKRAM,
        tone = VoiceTone.NATURAL_CALM,
        pitch = 0.83f,
        rate = 0.99f,
        sampleText = "Translated for your caller: I am five minutes away, please stay on the line."
    ),
    GeminiVoiceOption(
        name = "Horizon",
        trait = "Smooth & Expansive",
        gender = AvatarGender.FEMALE,
        persona = TamilVoicePersona.MEERA,
        tone = VoiceTone.NATURAL_CALM,
        pitch = 0.96f,
        rate = 0.92f,
        sampleText = "Caller translated: Good morning, calling to confirm your appointment for three PM."
    ),
    GeminiVoiceOption(
        name = "Axis",
        trait = "Modern Precision",
        gender = AvatarGender.MALE,
        persona = TamilVoicePersona.ROHAN,
        tone = VoiceTone.CLEAR_CRISP,
        pitch = 1.02f,
        rate = 1.08f,
        sampleText = "Live translation ready. Both sides of your call stay clear with fast response."
    ),
    GeminiVoiceOption(
        name = "Solstice",
        trait = "Expressive & Vibrant",
        gender = AvatarGender.FEMALE,
        persona = TamilVoicePersona.KAVYA,
        tone = VoiceTone.CLEAR_CRISP,
        pitch = 1.16f,
        rate = 1.02f,
        sampleText = "Speaking in target language: Please repeat the street landmark once so I can find you."
    )
)

data class AppLocalSettings(
    val offlineModeEnabled: Boolean = false,
    val batterySaverEnabled: Boolean = false,
    val voiceProfile: VoiceProfile = VoiceProfile.FEMALE,
    val onboardingCompleted: Boolean = false,
    val phoneNumber: String = "",
    val userName: String = "",
    val avatarGender: AvatarGender = AvatarGender.FEMALE,
    val voiceTone: VoiceTone = VoiceTone.NATURAL_CALM,
    val tamilVoicePersona: TamilVoicePersona = TamilVoicePersona.DIYA,
    val customPersonaName: String = "",
    val voicePitchScale: Float = 1.0f,
    val preferredLanguageCodes: List<String> = listOf("hi-IN", "en-IN", "ta-IN"),
    val aiAssistantEnabled: Boolean = true,
    val callScreeningMode: CallScreeningMode = CallScreeningMode.SMART_SCREEN_VIP_BYPASS,
    val urgentRepeatBypassEnabled: Boolean = true,
    val vipContactNames: Set<String> = emptySet(),
    val platformAppearanceStyle: PlatformAppearanceStyle = PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
)

fun isNetworkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    return try {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (_: Exception) {
        true
    }
}

class ConnectivityObserver(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val connectivityManager = runCatching {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

    private val _isOnline = MutableStateFlow(isNetworkAvailable(appContext))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    @Volatile
    private var manualOverride: Boolean? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (manualOverride == null) {
                _isOnline.value = true
            }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            if (manualOverride == null) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                val validated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                _isOnline.value = hasInternet && validated
            }
        }

        override fun onLost(network: Network) {
            if (manualOverride == null) {
                _isOnline.value = isNetworkAvailable(appContext)
            }
        }

        override fun onUnavailable() {
            if (manualOverride == null) {
                _isOnline.value = false
            }
        }
    }

    init {
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        }
    }

    fun setOverride(online: Boolean?) {
        manualOverride = online
        _isOnline.value = online ?: isNetworkAvailable(appContext)
    }

    fun refreshNow(): Boolean {
        val value = manualOverride ?: isNetworkAvailable(appContext)
        _isOnline.value = value
        return value
    }

    fun release() {
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
    }
}

class LocalBridgeStore(private val context: Context) {

    private object Keys {
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode_enabled")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver_enabled")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile_id")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PHONE_NUMBER = stringPreferencesKey("user_phone_number")
        val USER_NAME = stringPreferencesKey("user_display_name")
        val AVATAR_GENDER = stringPreferencesKey("user_avatar_gender")
        val VOICE_TONE = stringPreferencesKey("voice_tone_id")
        val TAMIL_VOICE_PERSONA = stringPreferencesKey("tamil_voice_persona_id")
        val CUSTOM_PERSONA_NAME = stringPreferencesKey("custom_persona_name")
        val VOICE_PITCH_SCALE = floatPreferencesKey("voice_pitch_scale")
        val PREFERRED_LANGUAGES = stringPreferencesKey("preferred_language_codes")
        val AI_ASSISTANT_ENABLED = booleanPreferencesKey("ai_assistant_enabled")
        val CALL_SCREENING_MODE = stringPreferencesKey("call_screening_mode")
        val URGENT_REPEAT_BYPASS = booleanPreferencesKey("urgent_repeat_bypass")
        val VIP_CONTACT_NAMES = stringPreferencesKey("vip_contact_names_json")
        val PLATFORM_APPEARANCE_STYLE = stringPreferencesKey("platform_appearance_style")
        val PHRASE_CACHE_JSON = stringPreferencesKey("offline_phrase_cache_json")
        val LOCAL_CALL_HISTORY_JSON = stringPreferencesKey("local_call_history_json")
        val SAVED_CONTACTS_JSON = stringPreferencesKey("user_saved_contacts_json")
        val DIALER_CALL_HISTORY_JSON = stringPreferencesKey("user_dialer_call_history_json")
        val LOCAL_CONTINUITY_QUEUE_JSON = stringPreferencesKey("local_continuity_queue_json")
    }

    private val safePrefsFlow = context.omniVoiceDataStore.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }

    val settingsFlow: Flow<AppLocalSettings> = safePrefsFlow.map { prefs ->
        val rawLangs = prefs[Keys.PREFERRED_LANGUAGES].orEmpty()
        val parsedLangs = rawLangs
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { listOf("hi-IN", "en-IN", "ta-IN") }

        val avatarGender = AvatarGender.fromId(prefs[Keys.AVATAR_GENDER])
        AppLocalSettings(
            offlineModeEnabled = prefs[Keys.OFFLINE_MODE] ?: false,
            batterySaverEnabled = prefs[Keys.BATTERY_SAVER] ?: false,
            voiceProfile = VoiceProfile.fromId(prefs[Keys.VOICE_PROFILE]),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            phoneNumber = prefs[Keys.PHONE_NUMBER].orEmpty(),
            userName = prefs[Keys.USER_NAME].orEmpty(),
            avatarGender = avatarGender,
            voiceTone = VoiceTone.fromId(prefs[Keys.VOICE_TONE]),
            tamilVoicePersona = TamilVoicePersona.fromId(prefs[Keys.TAMIL_VOICE_PERSONA], avatarGender),
            customPersonaName = prefs[Keys.CUSTOM_PERSONA_NAME].orEmpty(),
            voicePitchScale = (prefs[Keys.VOICE_PITCH_SCALE] ?: 1.0f).coerceIn(0.75f, 1.25f),
            preferredLanguageCodes = parsedLangs,
            aiAssistantEnabled = prefs[Keys.AI_ASSISTANT_ENABLED] ?: true,
            callScreeningMode = CallScreeningMode.fromId(prefs[Keys.CALL_SCREENING_MODE]),
            urgentRepeatBypassEnabled = prefs[Keys.URGENT_REPEAT_BYPASS] ?: true,
            vipContactNames = parseVipContactsJson(prefs[Keys.VIP_CONTACT_NAMES]),
            platformAppearanceStyle = PlatformAppearanceStyle.fromId(prefs[Keys.PLATFORM_APPEARANCE_STYLE])
        )
    }

    val localCallHistoryFlow: Flow<List<CallSessionRecord>> = safePrefsFlow.map { prefs ->
        parseCallHistoryJson(prefs[Keys.LOCAL_CALL_HISTORY_JSON])
    }

    val savedContactsFlow: Flow<List<SavedContact>> = safePrefsFlow.map { prefs ->
        parseSavedContactsJson(prefs[Keys.SAVED_CONTACTS_JSON])
    }

    val dialerCallHistoryFlow: Flow<List<DialerCallRecord>> = safePrefsFlow.map { prefs ->
        parseDialerCallHistoryJson(prefs[Keys.DIALER_CALL_HISTORY_JSON])
    }

    val continuityItemsFlow: Flow<List<LocalContinuityItem>> = safePrefsFlow.map { prefs ->
        parseContinuityItemsJson(prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON])
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.omniVoiceDataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setBatterySaver(enabled: Boolean) {
        context.omniVoiceDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun setVoiceProfile(profile: VoiceProfile) {
        context.omniVoiceDataStore.edit { it[Keys.VOICE_PROFILE] = profile.id }
    }

    suspend fun setPlatformAppearanceStyle(style: PlatformAppearanceStyle) {
        context.omniVoiceDataStore.edit { it[Keys.PLATFORM_APPEARANCE_STYLE] = style.id }
    }

    suspend fun savePhoneIdentity(phoneNumber: String) {
        val cleaned = phoneNumber.trim()
        context.omniVoiceDataStore.edit { it[Keys.PHONE_NUMBER] = cleaned }
    }

    suspend fun saveUserPersonalization(name: String, avatar: AvatarGender) {
        val cleanName = name.trim().take(40)
        context.omniVoiceDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleanName
            prefs[Keys.AVATAR_GENDER] = avatar.id
        }
    }

    suspend fun saveVoiceStyle(
        avatar: AvatarGender,
        tone: VoiceTone,
        persona: TamilVoicePersona,
        pitchScale: Float = 1.0f,
        customPersonaName: String = ""
    ) {
        val clampedPitch = pitchScale.coerceIn(0.75f, 1.25f)
        val cleanCustomName = customPersonaName.trim().take(32)
        context.omniVoiceDataStore.edit { prefs ->
            prefs[Keys.AVATAR_GENDER] = avatar.id
            prefs[Keys.VOICE_PROFILE] = if (avatar == AvatarGender.FEMALE) VoiceProfile.FEMALE.id else VoiceProfile.MALE.id
            prefs[Keys.VOICE_TONE] = tone.id
            prefs[Keys.TAMIL_VOICE_PERSONA] = persona.id
            prefs[Keys.VOICE_PITCH_SCALE] = clampedPitch
            prefs[Keys.CUSTOM_PERSONA_NAME] = cleanCustomName
        }
    }

    suspend fun savePreferredLanguages(codes: List<String>) {
        val normalized = codes.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (normalized.isEmpty()) return
        context.omniVoiceDataStore.edit {
            it[Keys.PREFERRED_LANGUAGES] = normalized.joinToString(",")
        }
    }

    suspend fun setAiAssistantEnabled(enabled: Boolean) {
        context.omniVoiceDataStore.edit { it[Keys.AI_ASSISTANT_ENABLED] = enabled }
    }

    suspend fun setCallScreeningMode(mode: CallScreeningMode) {
        context.omniVoiceDataStore.edit { it[Keys.CALL_SCREENING_MODE] = mode.id }
    }

    suspend fun setUrgentRepeatBypass(enabled: Boolean) {
        context.omniVoiceDataStore.edit { it[Keys.URGENT_REPEAT_BYPASS] = enabled }
    }

    suspend fun toggleVipContact(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        var added = false
        context.omniVoiceDataStore.edit { prefs ->
            val current = parseVipContactsJson(prefs[Keys.VIP_CONTACT_NAMES]).toMutableSet()
            val existingMatch = current.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (existingMatch != null) {
                current.remove(existingMatch)
                added = false
            } else {
                current.add(clean)
                added = true
            }
            prefs[Keys.VIP_CONTACT_NAMES] = JSONArray(current.toList()).toString()
        }
        return added
    }

    suspend fun completeOnboarding(completed: Boolean = true) {
        context.omniVoiceDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveLocalCallSession(
        title: String,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        durationSeconds: Long,
        turnCount: Long,
        lastPreview: String
    ) {
        context.omniVoiceDataStore.edit { prefs ->
            val current = parseCallHistoryJson(prefs[Keys.LOCAL_CALL_HISTORY_JSON]).toMutableList()
            val nowTs = Timestamp(Date())
            val record = CallSessionRecord(
                id = UUID.randomUUID().toString(),
                userId = "local_device",
                title = title.trim().ifEmpty { "Voice Call" }.take(120),
                sourceLanguageCode = sourceLanguageCode.ifEmpty { "auto" },
                targetLanguageCode = targetLanguageCode.ifEmpty { "en-IN" },
                durationSeconds = durationSeconds.coerceIn(0L, 86400L),
                turnCount = turnCount.coerceIn(0L, 500L),
                lastPreview = lastPreview.trim().take(300),
                createdAt = nowTs,
                updatedAt = nowTs
            )
            current.add(0, record)
            val trimmed = current.take(30)
            prefs[Keys.LOCAL_CALL_HISTORY_JSON] = serializeCallHistoryJson(trimmed)
        }
    }

    suspend fun deleteLocalCallSession(sessionId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val current = parseCallHistoryJson(prefs[Keys.LOCAL_CALL_HISTORY_JSON])
                .filterNot { it.id == sessionId }
            prefs[Keys.LOCAL_CALL_HISTORY_JSON] = serializeCallHistoryJson(current)
        }
    }

    suspend fun addOrUpdateContact(
        name: String,
        phoneNumber: String,
        isFavourite: Boolean = false,
        label: String = "Mobile"
    ): SavedContact? {
        val cleanName = name.trim().take(60)
        val cleanPhone = phoneNumber.trim().take(24)
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return null
        val targetDigits = cleanPhone.filter { it.isDigit() }
        var createdOrUpdated: SavedContact? = null
        context.omniVoiceDataStore.edit { prefs ->
            val current = parseSavedContactsJson(prefs[Keys.SAVED_CONTACTS_JSON]).toMutableList()
            val existingIndex = current.indexOfFirst { existing ->
                val existingDigits = existing.phoneNumber.filter { it.isDigit() }
                (targetDigits.isNotEmpty() && existingDigits == targetDigits) ||
                    existing.name.equals(cleanName, ignoreCase = true)
            }
            val contact = if (existingIndex >= 0) {
                current[existingIndex].copy(
                    name = cleanName,
                    phoneNumber = cleanPhone,
                    label = label.ifBlank { "Mobile" },
                    isFavourite = isFavourite || current[existingIndex].isFavourite
                ).also { updated -> current[existingIndex] = updated }
            } else {
                SavedContact(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    phoneNumber = cleanPhone,
                    label = label.ifBlank { "Mobile" },
                    isFavourite = isFavourite,
                    isSpam = false,
                    createdAtMillis = System.currentTimeMillis()
                ).also { added -> current.add(0, added) }
            }
            createdOrUpdated = contact
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeSavedContactsJson(current)
        }
        return createdOrUpdated
    }

    suspend fun toggleContactFavourite(contactId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val updated = parseSavedContactsJson(prefs[Keys.SAVED_CONTACTS_JSON]).map { contact ->
                if (contact.id == contactId) contact.copy(isFavourite = !contact.isFavourite) else contact
            }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeSavedContactsJson(updated)
        }
    }

    suspend fun toggleContactSpam(contactId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val updated = parseSavedContactsJson(prefs[Keys.SAVED_CONTACTS_JSON]).map { contact ->
                if (contact.id == contactId) contact.copy(isSpam = !contact.isSpam) else contact
            }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeSavedContactsJson(updated)
        }
    }

    suspend fun deleteContact(contactId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val updated = parseSavedContactsJson(prefs[Keys.SAVED_CONTACTS_JSON])
                .filterNot { it.id == contactId }
            prefs[Keys.SAVED_CONTACTS_JSON] = serializeSavedContactsJson(updated)
        }
    }

    suspend fun logDialerCall(
        phoneNumber: String,
        contactName: String? = null,
        direction: DialerCallDirection = DialerCallDirection.OUTGOING,
        isSpam: Boolean = false,
        label: String = "Mobile",
        durationSeconds: Long = 0L
    ) {
        val cleanPhone = phoneNumber.trim()
        val cleanName = contactName?.trim().orEmpty()
        if (cleanPhone.isEmpty() && cleanName.isEmpty()) return
        val digits = cleanPhone.filter { it.isDigit() }
        context.omniVoiceDataStore.edit { prefs ->
            val contacts = parseSavedContactsJson(prefs[Keys.SAVED_CONTACTS_JSON])
            val matchedContact = contacts.firstOrNull { contact ->
                val cDigits = contact.phoneNumber.filter { it.isDigit() }
                (digits.isNotEmpty() && cDigits == digits) ||
                    (cleanName.isNotEmpty() && contact.name.equals(cleanName, ignoreCase = true))
            }
            val record = DialerCallRecord(
                id = UUID.randomUUID().toString(),
                contactId = matchedContact?.id,
                contactName = matchedContact?.name ?: cleanName,
                phoneNumber = cleanPhone.ifEmpty { matchedContact?.phoneNumber.orEmpty() },
                label = matchedContact?.label ?: label.ifBlank { "Mobile" },
                direction = direction,
                timestampMillis = System.currentTimeMillis(),
                isSpam = isSpam || (matchedContact?.isSpam == true),
                durationSeconds = durationSeconds
            )
            val history = parseDialerCallHistoryJson(prefs[Keys.DIALER_CALL_HISTORY_JSON]).toMutableList()
            history.add(0, record)
            prefs[Keys.DIALER_CALL_HISTORY_JSON] = serializeDialerCallHistoryJson(history.take(80))
        }
    }

    suspend fun toggleCallRecordSpam(recordId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val history = parseDialerCallHistoryJson(prefs[Keys.DIALER_CALL_HISTORY_JSON]).map { record ->
                if (record.id == recordId) record.copy(isSpam = !record.isSpam) else record
            }
            prefs[Keys.DIALER_CALL_HISTORY_JSON] = serializeDialerCallHistoryJson(history)
        }
    }

    suspend fun clearDialerCallHistory() {
        context.omniVoiceDataStore.edit { prefs ->
            prefs[Keys.DIALER_CALL_HISTORY_JSON] = "[]"
            prefs[Keys.LOCAL_CALL_HISTORY_JSON] = "[]"
        }
    }

    suspend fun enqueueCallSummary(
        title: String,
        body: String,
        languageCode: String = "en-IN",
        durationSeconds: Long = 0L,
        turnCount: Int = 1,
        syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
    ): LocalContinuityItem {
        val item = LocalContinuityItem(
            id = UUID.randomUUID().toString(),
            type = ContinuityItemType.CALL_SUMMARY,
            title = title.trim().ifEmpty { "Call Summary" }.take(120),
            body = body.trim().ifEmpty { "Voice call completed." }.take(600),
            languageCode = languageCode.ifBlank { "en-IN" },
            durationSeconds = durationSeconds.coerceAtLeast(0L),
            turnCount = turnCount.coerceAtLeast(0),
            createdAtMillis = System.currentTimeMillis(),
            syncStatus = syncStatus
        )
        upsertContinuityItem(item)
        return item
    }

    suspend fun saveVoiceNote(
        title: String,
        body: String,
        languageCode: String = "en-IN",
        syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
    ): LocalContinuityItem {
        val cleanBody = body.trim().take(800)
        val cleanTitle = title.trim().ifEmpty {
            cleanBody.lineSequence().firstOrNull()?.take(48) ?: "Voice Note"
        }.take(100)
        val item = LocalContinuityItem(
            id = UUID.randomUUID().toString(),
            type = ContinuityItemType.VOICE_NOTE,
            title = cleanTitle,
            body = cleanBody,
            languageCode = languageCode.ifBlank { "en-IN" },
            createdAtMillis = System.currentTimeMillis(),
            syncStatus = syncStatus
        )
        if (cleanBody.isNotEmpty()) {
            upsertContinuityItem(item)
        }
        return item
    }

    suspend fun queueOutgoingMessageDraft(
        recipientName: String,
        recipientPhone: String,
        body: String,
        languageCode: String = "en-IN"
    ): LocalContinuityItem {
        val cleanName = recipientName.trim().ifBlank { recipientPhone.trim().ifBlank { "Message Draft" } }
        val cleanBody = body.trim().take(800)
        val item = LocalContinuityItem(
            id = UUID.randomUUID().toString(),
            type = ContinuityItemType.MESSAGE_DRAFT,
            title = cleanName.take(80),
            body = cleanBody,
            recipientName = cleanName.take(80),
            recipientPhone = recipientPhone.trim().take(30),
            languageCode = languageCode.ifBlank { "en-IN" },
            createdAtMillis = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_SYNC
        )
        if (cleanBody.isNotEmpty()) {
            upsertContinuityItem(item)
        }
        return item
    }

    suspend fun markContinuityItemSynced(itemId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val updated = parseContinuityItemsJson(prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON]).map { item ->
                if (item.id == itemId) item.copy(syncStatus = SyncStatus.SYNCED) else item
            }
            prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON] = serializeContinuityItemsJson(updated)
        }
    }

    suspend fun markAllPendingSynced(types: Set<ContinuityItemType> = ContinuityItemType.entries.toSet()) {
        context.omniVoiceDataStore.edit { prefs ->
            val updated = parseContinuityItemsJson(prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON]).map { item ->
                if (item.syncStatus == SyncStatus.PENDING_SYNC && item.type in types) {
                    item.copy(syncStatus = SyncStatus.SYNCED)
                } else {
                    item
                }
            }
            prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON] = serializeContinuityItemsJson(updated)
        }
    }

    suspend fun deleteContinuityItem(itemId: String) {
        context.omniVoiceDataStore.edit { prefs ->
            val updated = parseContinuityItemsJson(prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON])
                .filterNot { it.id == itemId }
            prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON] = serializeContinuityItemsJson(updated)
        }
    }

    private suspend fun upsertContinuityItem(item: LocalContinuityItem) {
        context.omniVoiceDataStore.edit { prefs ->
            val current = parseContinuityItemsJson(prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON]).toMutableList()
            current.removeAll { it.id == item.id }
            current.add(0, item)
            prefs[Keys.LOCAL_CONTINUITY_QUEUE_JSON] = serializeContinuityItemsJson(current.take(60))
        }
    }

    suspend fun cacheTranslation(
        sourceText: String,
        targetLanguageCode: String,
        result: TranslationResult
    ) {
        val norm = normalizePhrase(sourceText)
        if (norm.isEmpty() || !result.isSpeechPresent || result.translatedText.isBlank()) return
        val cacheKey = "${norm}|${targetLanguageCode.lowercase()}"
        context.omniVoiceDataStore.edit { prefs ->
            val json = runCatching {
                JSONObject(prefs[Keys.PHRASE_CACHE_JSON] ?: "{}")
            }.getOrElse { JSONObject() }

            val entry = JSONObject().apply {
                put("detectedName", result.detectedLanguageName)
                put("detectedCode", result.detectedLanguageCode)
                put("original", result.originalTranscript)
                put("translated", result.translatedText)
            }
            json.put(cacheKey, entry)

            // Keep cache bounded to most recent 150 phrases
            val keys = json.keys().asSequence().toList()
            if (keys.size > 150) {
                keys.take(keys.size - 150).forEach { json.remove(it) }
            }
            prefs[Keys.PHRASE_CACHE_JSON] = json.toString()
        }
    }

    suspend fun lookupOfflineTranslation(
        utterance: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption
    ): TranslationResult? {
        val clean = utterance.trim()
        val norm = normalizePhrase(clean)
        if (norm.isEmpty()) return null

        val targetKey = targetLanguage.code.lowercase()
        val targetBase = targetLanguage.code.substringBefore("-").lowercase()

        // 1. Check user's persisted DataStore phrase cache
        val rawCache = runCatching { safePrefsFlow.first()[Keys.PHRASE_CACHE_JSON] }.getOrNull()
        if (!rawCache.isNullOrBlank()) {
            val json = runCatching { JSONObject(rawCache) }.getOrNull()
            val entry = json?.optJSONObject("$norm|$targetKey")
                ?: json?.optJSONObject("$norm|$targetBase")
            if (entry != null) {
                val translated = entry.optString("translated", "").trim()
                if (translated.isNotEmpty()) {
                    return TranslationResult(
                        detectedLanguageName = entry.optString("detectedName", sourceLanguage.name).ifBlank { sourceLanguage.name },
                        detectedLanguageCode = entry.optString("detectedCode", sourceLanguage.code).ifBlank { sourceLanguage.code },
                        originalTranscript = clean,
                        translatedText = translated,
                        latencyMs = 4L,
                        isSpeechPresent = true,
                        isFromOfflineCache = true
                    )
                }
            }
        }

        // 2. Check built-in Smart Cache critical multilingual phrase bank
        return lookupBuiltInCriticalPhrase(clean, norm, sourceLanguage, targetLanguage)
    }

    private fun lookupBuiltInCriticalPhrase(
        rawInput: String,
        normInput: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption
    ): TranslationResult? {
        val targetLangPrefix = targetLanguage.code.substringBefore("-").lowercase()
        for (bundle in BUILTIN_CRITICAL_PHRASES) {
            val matchedSourceLang = bundle.entries.firstOrNull { (_, text) ->
                normalizePhrase(text) == normInput
            }?.key
            if (matchedSourceLang != null) {
                val translated = bundle[targetLangPrefix] ?: bundle["en"] ?: continue
                val detectedOption = LanguageCatalog.allTargetOptions.firstOrNull {
                    it.code.substringBefore("-").equals(matchedSourceLang, ignoreCase = true)
                } ?: sourceLanguage
                return TranslationResult(
                    detectedLanguageName = detectedOption.name,
                    detectedLanguageCode = detectedOption.code,
                    originalTranscript = rawInput,
                    translatedText = translated,
                    latencyMs = 2L,
                    isSpeechPresent = true,
                    isFromOfflineCache = true
                )
            }
        }
        return null
    }

    private fun parseCallHistoryJson(raw: String?): List<CallSessionRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val tsMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                val ts = Timestamp(Date(tsMillis))
                CallSessionRecord(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    userId = obj.optString("userId", "local_device"),
                    title = obj.optString("title", "Voice Call"),
                    sourceLanguageCode = obj.optString("sourceLanguageCode", "auto"),
                    targetLanguageCode = obj.optString("targetLanguageCode", "en-IN"),
                    durationSeconds = obj.optLong("durationSeconds", 0L),
                    turnCount = obj.optLong("turnCount", 0L),
                    lastPreview = obj.optString("lastPreview", ""),
                    createdAt = ts,
                    updatedAt = ts
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeCallHistoryJson(records: List<CallSessionRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("userId", rec.userId)
                    put("title", rec.title)
                    put("sourceLanguageCode", rec.sourceLanguageCode)
                    put("targetLanguageCode", rec.targetLanguageCode)
                    put("durationSeconds", rec.durationSeconds)
                    put("turnCount", rec.turnCount)
                    put("lastPreview", rec.lastPreview)
                    put("createdAtMillis", rec.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                }
            )
        }
        return arr.toString()
    }

    private fun parseVipContactsJson(raw: String?): Set<String> {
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

    private fun parseSavedContactsJson(raw: String?): List<SavedContact> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.getJSONObject(idx)
                val name = obj.optString("name", "").trim()
                val phone = obj.optString("phoneNumber", "").trim()
                if (name.isEmpty() || phone.isEmpty()) null
                else SavedContact(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = name,
                    phoneNumber = phone,
                    label = obj.optString("label", "Mobile").ifBlank { "Mobile" },
                    isFavourite = obj.optBoolean("isFavourite", false),
                    isSpam = obj.optBoolean("isSpam", false),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeSavedContactsJson(contacts: List<SavedContact>): String {
        val arr = JSONArray()
        contacts.forEach { contact ->
            arr.put(
                JSONObject().apply {
                    put("id", contact.id)
                    put("name", contact.name)
                    put("phoneNumber", contact.phoneNumber)
                    put("label", contact.label)
                    put("isFavourite", contact.isFavourite)
                    put("isSpam", contact.isSpam)
                    put("createdAtMillis", contact.createdAtMillis)
                }
            )
        }
        return arr.toString()
    }

    private fun parseDialerCallHistoryJson(raw: String?): List<DialerCallRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                DialerCallRecord(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    contactId = obj.optString("contactId", "").takeIf { it.isNotBlank() },
                    contactName = obj.optString("contactName", ""),
                    phoneNumber = obj.optString("phoneNumber", ""),
                    label = obj.optString("label", "Mobile").ifBlank { "Mobile" },
                    direction = DialerCallDirection.fromId(obj.optString("direction", "outgoing")),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                    isSpam = obj.optBoolean("isSpam", false),
                    durationSeconds = obj.optLong("durationSeconds", 0L)
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeDialerCallHistoryJson(records: List<DialerCallRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("contactId", rec.contactId.orEmpty())
                    put("contactName", rec.contactName)
                    put("phoneNumber", rec.phoneNumber)
                    put("label", rec.label)
                    put("direction", rec.direction.id)
                    put("timestampMillis", rec.timestampMillis)
                    put("isSpam", rec.isSpam)
                    put("durationSeconds", rec.durationSeconds)
                }
            )
        }
        return arr.toString()
    }

    private fun parseContinuityItemsJson(raw: String?): List<LocalContinuityItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.getJSONObject(idx)
                val body = obj.optString("body", "").trim()
                if (body.isEmpty()) null
                else LocalContinuityItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    type = ContinuityItemType.fromId(obj.optString("type", "voice_note")),
                    title = obj.optString("title", "Saved Note"),
                    body = body,
                    recipientName = obj.optString("recipientName", ""),
                    recipientPhone = obj.optString("recipientPhone", ""),
                    languageCode = obj.optString("languageCode", "en-IN").ifBlank { "en-IN" },
                    durationSeconds = obj.optLong("durationSeconds", 0L),
                    turnCount = obj.optInt("turnCount", 0),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    syncStatus = SyncStatus.fromId(obj.optString("syncStatus", "pending_sync"))
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeContinuityItemsJson(items: List<LocalContinuityItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.id)
                    put("title", item.title)
                    put("body", item.body)
                    put("recipientName", item.recipientName)
                    put("recipientPhone", item.recipientPhone)
                    put("languageCode", item.languageCode)
                    put("durationSeconds", item.durationSeconds)
                    put("turnCount", item.turnCount)
                    put("createdAtMillis", item.createdAtMillis)
                    put("syncStatus", item.syncStatus.id)
                }
            )
        }
        return arr.toString()
    }

    private fun normalizePhrase(text: String): String {
        return text.trim()
            .lowercase()
            .replace(Regex("[।.!?,'\"“”]+"), "")
            .replace(Regex("\\s+"), " ")
    }

    private companion object {
        // Essential low-connectivity phrase bundles keyed by ISO-639 base language code
        val BUILTIN_CRITICAL_PHRASES: List<Map<String, String>> = listOf(
            // Delivery #1
            mapOf(
                "hi" to "भैया मैं मेन गेट पर हूँ, आपका पार्सल आया है।",
                "en" to "I am at the main gate with your parcel.",
                "ta" to "நான் பிரதான வாயிலில் உங்கள் பார்சலுடன் காத்திருக்கிறேன்.",
                "te" to "నేను మెయిన్ గేట్ దగ్గర మీ పార్శిల్‌తో ఉన్నాను.",
                "bn" to "আমি মেইন গেটের সামনে আপনার পার্সেল নিয়ে দাঁড়িয়ে আছি।",
                "mr" to "मी मुख्य गेटवर तुमचे पार्सल घेऊन आलो आहे.",
                "kn" to "ನಾನು ಮುಖ್ಯ ದ್ವಾರದ ಬಳಿ ನಿಮ್ಮ ಪಾರ್ಸೆಲ್‌ನೊಂದಿಗೆ ಇದ್ದೇನೆ.",
                "ml" to "ഞാൻ പ്രധാന ഗേറ്റിൽ നിങ്ങളുടെ പാർസലുമായി എത്തിയിട്ടുണ്ട്.",
                "gu" to "હું મુખ્ય ગેટ પર તમારું પાર્સલ લઈને આવ્યો છું.",
                "pa" to "ਮੈਂ ਮੇਨ ਗੇਟ ਤੇ ਤੁਹਾਡਾ ਪਾਰਸਲ ਲੈ ਕੇ ਆਇਆ ਹਾਂ।",
                "es" to "Estoy en la puerta principal con su paquete.",
                "fr" to "Je suis à l'entrée principale avec votre colis.",
                "de" to "Ich stehe am Haupteingang mit Ihrem Paket."
            ),
            // Delivery #2
            mapOf(
                "hi" to "कृपया डिलीवरी का 4-अंकों का OTP बता दीजिए।",
                "en" to "Please share your 4-digit delivery PIN.",
                "ta" to "தயவுசெய்து 4 இலக்க டெலிவரி பின் எண்ணைச் சொல்லுங்கள்.",
                "te" to "దయచేసి 4 అంకెల డెలివరీ OTP చెప్పండి.",
                "bn" to "দয়া করে ডেলিভারির ৪-সংখ্যার ওটিপি বলুন।",
                "mr" to "कृपया डिलिव्हरीचा ४-अंकी ओटीपी सांगा.",
                "kn" to "ದಯವಿಟ್ಟು 4 ಅಂಕಿಯ ಡೆಲಿವರಿ ಪಿನ್ ತಿಳಿಸಿ.",
                "ml" to "ദയവായി 4 അക്ക ഡെലിവറി പിൻ പങ്കിടുക.",
                "gu" to "કૃપા કરીને 4-અંકનો ડિલિવરી PIN જણાવો.",
                "pa" to "ਕਿਰਪਾ ਕਰਕੇ 4-ਅੰਕਾਂ ਦਾ ਡਿਲੀਵਰੀ OTP ਦੱਸੋ।",
                "es" to "Por favor, indíqueme su código PIN de entrega de 4 dígitos.",
                "fr" to "Veuillez me communiquer votre code de livraison à 4 chiffres."
            ),
            // Delivery #3
            mapOf(
                "hi" to "पार्सल रिसेप्शन डेस्क पर रख दिया है।",
                "en" to "I have left the parcel at the reception desk.",
                "ta" to "பார்சலை வரவேற்பு மேசையில் வைத்துவிட்டேன்.",
                "te" to "పార్శిల్‌ను రిసెప్షన్ డెస్క్ వద్ద ఉంచాను.",
                "bn" to "পার্সেলটি রিসেপশন ডেস্কে রেখে দিয়েছি।",
                "mr" to "मी पार्सल रिसेप्शन डेस्कवर ठेवले आहे.",
                "kn" to "ಪಾರ್ಸೆಲ್ ಅನ್ನು ರಿಸೆಪ್ಷನ್ ಡೆಸ್ಕ್‌ನಲ್ಲಿ ಇಟ್ಟಿದ್ದೇನೆ.",
                "es" to "He dejado el paquete en la recepción."
            ),
            // Caller delivery response #1
            mapOf(
                "en" to "Please leave the package at the security desk in Tower B.",
                "hi" to "कृपया पैकेज टावर बी के सिक्योरिटी डेस्क पर रख दीजिए।",
                "ta" to "தயவுசெய்து டவர் பி பாதுகாப்பு மேசையில் பார்சலை வைத்துவிடுங்கள்.",
                "te" to "దయచేసి ప్యాకేజీని టవర్ బి సెక్యూరిటీ డెస్క్ వద్ద ఉంచండి.",
                "bn" to "দয়া করে প্যাকেজটি টাওয়ার বি-এর সিকিউরিটি ডেস্কে রেখে দিন।",
                "mr" to "कृपया पॅकेज टॉवर बी मधील सिक्युरिटी डेस्कवर ठेवा.",
                "kn" to "ದಯವಿಟ್ಟು ಪ್ಯಾಕೇಜ್ ಅನ್ನು ಟವರ್ ಬಿ ಸೆಕ್ಯುರಿಟಿ ಡೆಸ್ಕ್‌ನಲ್ಲಿ ಇಡಿ."
            ),
            // Caller delivery response #2
            mapOf(
                "en" to "My delivery PIN is 4829, thank you!",
                "hi" to "मेरा डिलीवरी पिन 4829 है, धन्यवाद!",
                "ta" to "என் டெலிவரி பின் 4829, நன்றி!",
                "te" to "నా డెలివరీ పిన్ 4829, ధన్యవాదాలు!",
                "bn" to "আমার ডেলিভারি পিন 4829, ধন্যবাদ!",
                "mr" to "माझा डिलिव्हरी पिन 4829 आहे, धन्यवाद!"
            ),
            // Office #1
            mapOf(
                "hi" to "सर, मीटिंग 10 मिनट में शुरू हो रही है।",
                "en" to "The meeting starts in 10 minutes.",
                "ta" to "கூட்டம் 10 நிமிடங்களில் தொடங்குகிறது.",
                "te" to "సమావేశం 10 నిమిషాల్లో ప్రారంభమవుతుంది.",
                "bn" to "মিটিং ১০ মিনিটের মধ্যে শুরু হচ্ছে।",
                "mr" to "मीटिंग १० मिनिटांत सुरू होत आहे.",
                "es" to "La reunión comienza en 10 minutos.",
                "fr" to "La réunion commence dans 10 minutes."
            ),
            // Office #2
            mapOf(
                "en" to "The team meeting starts in ten minutes.",
                "hi" to "टीम मीटिंग दस मिनट में शुरू हो रही है।",
                "ta" to "குழு கூட்டம் பத்து நிமிடங்களில் தொடங்குகிறது.",
                "te" to "టీమ్ మీటింగ్ పది నిమిషాల్లో ప్రారంభమవుతుంది.",
                "es" to "La reunión del equipo comienza en diez minutos."
            ),
            // Office #3
            mapOf(
                "hi" to "क्या आप अपडेटेड रिपोर्ट भेज सकते हैं?",
                "en" to "Could you share the updated report?",
                "ta" to "புதுப்பிக்கப்பட்ட அறிக்கையை அனுப்ப முடியுமா?",
                "te" to "దయచేసి అప్‌డేట్ చేసిన రిపోర్ట్ పంపగలరా?",
                "mr" to "तुम्ही अपडेटेड रिपोर्ट पाठवू शकता का?"
            ),
            // Personal #1
            mapOf(
                "hi" to "नमस्ते, आप कैसे हैं?",
                "en" to "Hello, how are you doing?",
                "ta" to "வணக்கம், நீங்கள் எப்படி இருக்கிறீர்கள்?",
                "te" to "నమస్కారం, మీరు ఎలా ఉన్నారు?",
                "bn" to "নমস্কার, আপনি কেমন আছেন?",
                "mr" to "नमस्कार, तुम्ही कसे आहात?",
                "kn" to "ನಮಸ್ಕಾರ, ನೀವು ಹೇಗಿದ್ದೀರಿ?",
                "es" to "Hola, ¿cómo estás?",
                "fr" to "Bonjour, comment allez-vous ?",
                "ja" to "こんにちは、お元気ですか？"
            ),
            // Personal #2
            mapOf(
                "hi" to "मैं बस 15 मिनट में घर पहुँच रहा हूँ।",
                "en" to "I will reach home in 15 minutes.",
                "ta" to "நான் 15 நிமிடங்களில் வீட்டிற்கு வந்துவிடுவேன்.",
                "te" to "నేను 15 నిమిషాల్లో ఇంటికి చేరుకుంటాను.",
                "mr" to "मी १५ मिनिटांत घरी पोहोचत आहे."
            ),
            // Personal #3
            mapOf(
                "en" to "Hi! How are you doing today?",
                "hi" to "नमस्ते! आज आप कैसे हैं?",
                "ta" to "வணக்கம்! இன்று நீங்கள் எப்படி இருக்கிறீர்கள்?",
                "te" to "నమస్కారం! ఈరోజు మీరు ఎలా ఉన్నారు?",
                "es" to "¡Hola! ¿Cómo estás hoy?"
            ),
            // Language greetings
            mapOf(
                "hi" to "नमस्ते, मैं लोकेशन पर पहुँच गया हूँ।",
                "en" to "Hello, I have arrived at the location.",
                "ta" to "வணக்கம், நான் இடத்திற்கு வந்துவிட்டேன்.",
                "te" to "నమస్కారం, నేను లొకేషన్‌కు చేరుకున్నాను.",
                "bn" to "নমস্কার, আমি লোকেশনে পৌঁছে গেছি।",
                "mr" to "नमस्कार, मी लोकेशनवर पोहोचलो आहे."
            ),
            mapOf(
                "en" to "Hello, I am waiting at the main gate.",
                "hi" to "नमस्ते, मैं मुख्य गेट पर इंतज़ार कर रहा हूँ।",
                "ta" to "வணக்கம், நான் பிரதான வாயிலில் காத்திருக்கிறேன்.",
                "te" to "నమస్కారం, నేను మెయిన్ గేట్ వద్ద వేచి ఉన్నాను.",
                "mr" to "नमस्कार, मी मुख्य गेटवर वाट पाहत आहे."
            ),
            // Quick-response one-tap chips
            mapOf(
                "en" to "I'm on the way",
                "hi" to "मैं बस रास्ते में हूँ, आ रहा हूँ।",
                "ta" to "நான் வந்து கொண்டிருக்கிறேன்.",
                "te" to "నేను వస్తున్నాను, దారిలో ఉన్నాను.",
                "bn" to "আমি আসছি, পথে আছি।",
                "mr" to "मी रस्त्यात आहे, येत आहे.",
                "kn" to "ನಾನು ದಾರಿಯಲ್ಲಿದ್ದೇನೆ, ಬರುತ್ತಿದ್ದೇನೆ.",
                "ml" to "ഞാൻ വരുന്ന വഴിയിലാണ്.",
                "gu" to "હું રસ્તામાં જ છું, આવું છું.",
                "pa" to "ਮੈਂ ਰਸਤੇ ਵਿੱਚ ਹਾਂ, ਆ ਰਿਹਾ ਹਾਂ।",
                "es" to "Estoy en camino.",
                "fr" to "Je suis en route."
            ),
            mapOf(
                "en" to "May I ask the reason for your call?",
                "hi" to "क्या मैं जान सकता हूँ कि आपने किस विषय में कॉल किया है?",
                "ta" to "நீங்கள் அழைத்த காரணத்தை தெரிந்துகொள்ளலாமா?",
                "te" to "మీరు కాల్ చేసిన కారణం చెప్పగలరా?",
                "bn" to "দয়া করে জানাবেন আপনি কী কারণে কল করেছেন?",
                "mr" to "तुम्ही कोणत्या कामासाठी कॉल केला आहे ते सांगाल का?",
                "kn" to "ನೀವು ಕರೆ ಮಾಡಿದ ಕಾರಣವನ್ನು ತಿಳಿಸಬಹುದೇ?",
                "es" to "¿Podría indicarme el motivo de su llamada?",
                "fr" to "Puis-je connaître le motif de votre appel ?"
            )
        )
    }
}
