package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SpeakerRole(val label: String) {
    LOCAL_SPEAKER("You"),
    REMOTE_SPEAKER("Caller")
}

enum class CallScreeningMode(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String
) {
    SMART_SCREEN_VIP_BYPASS(
        id = "smart_vip",
        title = "Smart Screen + VIP Bypass",
        shortLabel = "VIP Bypass",
        description = "VIP contacts & urgent repeat callers ring straight through; unknown/promo calls get AI screening"
    ),
    RING_ALL_DIRECT(
        id = "direct",
        title = "Direct Bridge",
        shortLabel = "Direct",
        description = "All incoming calls connect straight to live voice translation"
    ),
    VIP_ONLY(
        id = "vip_only",
        title = "VIP Priority Only",
        shortLabel = "VIP Only",
        description = "Only starred VIP & urgent calls ring; AI Assistant screens all other callers"
    );

    companion object {
        fun fromId(id: String?): CallScreeningMode {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SMART_SCREEN_VIP_BYPASS
        }
    }
}

enum class CallPresetMode(
    val title: String,
    val subtitle: String,
    val aiContextHint: String,
    val quickPhrasesA: List<String>,
    val quickPhrasesB: List<String>
) {
    DELIVERY_BRIDGE(
        title = "Delivery",
        subtitle = "Address & handoff",
        aiContextHint = "Last-mile delivery call in India. Preserve landmarks, OTP digits, apartment/gate numbers clearly.",
        quickPhrasesA = listOf(
            "भैया मैं मेन गेट पर हूँ, आपका पार्सल आया है।",
            "कृपया डिलीवरी का 4-अंकों का OTP बता दीजिए।",
            "पार्सल रिसेप्शन डेस्क पर रख दिया है।"
        ),
        quickPhrasesB = listOf(
            "Please leave the package at the security desk in Tower B.",
            "My delivery PIN is 4829, thank you!",
            "Take the left turn after the metro pillar."
        )
    ),
    WORKFORCE_PRO(
        title = "Office",
        subtitle = "Meetings & work",
        aiContextHint = "Office and workplace call. Keep schedules, project updates, and professional tone clear.",
        quickPhrasesA = listOf(
            "सर, मीटिंग 10 मिनट में शुरू हो रही है।",
            "क्या आप अपडेटेड रिपोर्ट भेज सकते हैं?",
            "मैं अभी ऑफिस पहुँच रहा हूँ।"
        ),
        quickPhrasesB = listOf(
            "The team meeting starts in ten minutes.",
            "Could you share the updated schedule today?",
            "Everything is ready for the review."
        )
    ),
    GLOBAL_CALL(
        title = "Personal",
        subtitle = "Everyday calls",
        aiContextHint = "Personal and everyday conversation. Maintain warm, natural, conversational phrasing.",
        quickPhrasesA = listOf(
            "नमस्ते, आप कैसे हैं?",
            "मैं बस 15 मिनट में घर पहुँच रहा हूँ।",
            "कृपया मुझे लोकेशन भेज दीजिए।"
        ),
        quickPhrasesB = listOf(
            "Hi! How are you doing today?",
            "I will reach in about fifteen minutes.",
            "Could you send me the location pin?"
        )
    )
}

enum class BridgeConnectionState {
    STANDBY,
    CONNECTING,
    LIVE,
    LISTENING,
    TRANSLATING,
    SPEAKING,
    RECONNECTING,
    MUTED
}

enum class CallDisplayMode {
    FULL_SCREEN,
    FLOATING
}

data class SubtitleTurn(
    val id: String,
    val speakerRole: SpeakerRole,
    val detectedLanguageName: String,
    val detectedLanguageCode: String,
    val targetLanguageName: String,
    val targetLanguageCode: String,
    val originalText: String,
    val translatedText: String,
    val latencyMs: Long,
    val timestampLabel: String,
    val isFromOfflineCache: Boolean = false
)

data class PostCallSummary(
    val id: String,
    val contactLabel: String?,
    val dialedNumber: String?,
    val sourceLanguageCode: String,
    val sourceLanguageName: String,
    val targetLanguageCode: String,
    val targetLanguageName: String,
    val durationSeconds: Long,
    val turnCount: Int,
    val keyHighlights: List<SubtitleTurn>,
    val summaryHeadline: String,
    val isVipCaller: Boolean = false,
    val tookOverDirectly: Boolean = false
)

data class TranslationResult(
    val detectedLanguageName: String,
    val detectedLanguageCode: String,
    val originalTranscript: String,
    val translatedText: String,
    val latencyMs: Long,
    val isSpeechPresent: Boolean = true,
    val isFromOfflineCache: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredSourceCode: String = "auto",
    val preferredTargetCode: String = "en-IN",
    val autoSpeak: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSessionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceLanguageCode: String = "auto",
    val targetLanguageCode: String = "en-IN",
    val durationSeconds: Long = 0L,
    val turnCount: Long = 0L,
    val lastPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/**
 * Platform Appearance Style: iOS Liquid Crystal (default) vs Android Adaptive.
 */
enum class PlatformAppearanceStyle(
    val id: String,
    val title: String,
    val description: String
) {
    IOS_LIQUID_CRYSTAL(
        id = "ios_liquid_crystal",
        title = "iOS Liquid Crystal",
        description = "Frosted specular highlights, subtle glass borders, deep obsidian contrast."
    ),
    ANDROID_ADAPTIVE(
        id = "android_adaptive",
        title = "Android Adaptive",
        description = "Material You dynamic surfaces, clean tonal separation, crisp edge borders."
    );

    companion object {
        fun fromId(id: String?): PlatformAppearanceStyle {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: IOS_LIQUID_CRYSTAL
        }
    }
}

enum class DialerCallDirection(val id: String, val label: String) {
    INCOMING("incoming", "Incoming"),
    OUTGOING("outgoing", "Outgoing"),
    MISSED("missed", "Missed");

    companion object {
        fun fromId(id: String?): DialerCallDirection {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OUTGOING
        }
    }
}

enum class HomeFilterChip(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    CONTACTS("Contacts"),
    NON_SPAM("Non-spam"),
    SPAM("Spam")
}

data class SavedContact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val label: String = "Mobile",
    val isFavourite: Boolean = false,
    val isSpam: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class DialerCallRecord(
    val id: String,
    val contactId: String? = null,
    val contactName: String = "",
    val phoneNumber: String,
    val label: String = "Mobile",
    val direction: DialerCallDirection = DialerCallDirection.OUTGOING,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSpam: Boolean = false,
    val durationSeconds: Long = 0L
)

enum class ContinuityItemType(val id: String, val label: String) {
    CALL_SUMMARY("call_summary", "Call Summary"),
    VOICE_NOTE("voice_note", "Voice Note"),
    MESSAGE_DRAFT("message_draft", "Message Draft");

    companion object {
        fun fromId(id: String?): ContinuityItemType {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: VOICE_NOTE
        }
    }
}

enum class SyncStatus(val id: String, val label: String) {
    PENDING_SYNC("pending_sync", "Sync Ready"),
    SYNCED("synced", "Synced");

    companion object {
        fun fromId(id: String?): SyncStatus {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PENDING_SYNC
        }
    }
}

data class LocalContinuityItem(
    val id: String,
    val type: ContinuityItemType,
    val title: String,
    val body: String,
    val recipientName: String = "",
    val recipientPhone: String = "",
    val languageCode: String = "en-IN",
    val durationSeconds: Long = 0L,
    val turnCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)


