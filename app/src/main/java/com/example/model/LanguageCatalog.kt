package com.example.model

enum class LanguageRegion {
    AUTO,
    INDIAN,
    GLOBAL
}

data class LanguageOption(
    val code: String,
    val name: String,
    val nativeName: String,
    val shortCode: String,
    val region: LanguageRegion,
    val sampleGreeting: String,
    val scriptGlyph: String = shortCode
)

object LanguageCatalog {
    val autoDetect = LanguageOption(
        code = "auto",
        name = "Auto-Detect",
        nativeName = "Automatic",
        shortCode = "AUTO",
        region = LanguageRegion.AUTO,
        sampleGreeting = "Speak in any supported language",
        scriptGlyph = "✦"
    )

    val indianLanguages: List<LanguageOption> = listOf(
        LanguageOption("hi-IN", "Hindi", "हिन्दी", "HI", LanguageRegion.INDIAN, "नमस्ते, मैं लोकेशन पर पहुँच गया हूँ।", "अ"),
        LanguageOption("en-IN", "English", "English", "EN", LanguageRegion.INDIAN, "Hello, I am waiting at the main gate.", "Aa"),
        LanguageOption("ta-IN", "Tamil", "தமிழ்", "TA", LanguageRegion.INDIAN, "வணக்கம், நான் நுழைவாயிலில் காத்திருக்கிறேன்.", "த"),
        LanguageOption("te-IN", "Telugu", "తెలుగు", "TE", LanguageRegion.INDIAN, "నమస్కారం, మీ పార్సెల్ తీసుకువచ్చాను.", "తె"),
        LanguageOption("bn-IN", "Bengali", "বাংলা", "BN", LanguageRegion.INDIAN, "নমস্কার, আমি গেটের সামনে আছি।", "অ"),
        LanguageOption("mr-IN", "Marathi", "मराठी", "MR", LanguageRegion.INDIAN, "नमस्कार, मी मुख्य गेटवर पोहोचलो आहे.", "म"),
        LanguageOption("kn-IN", "Kannada", "ಕನ್ನಡ", "KN", LanguageRegion.INDIAN, "ನಮಸ್ಕಾರ, ನಾನು ಗೇಟ್ ಹತ್ತಿರ ಇದ್ದೇನೆ.", "ಕ"),
        LanguageOption("ml-IN", "Malayalam", "മലയാളം", "ML", LanguageRegion.INDIAN, "നമസ്കാരം, ഞാൻ പ്രധാന ഗേറ്റിൽ എത്തി.", "അ"),
        LanguageOption("gu-IN", "Gujarati", "ગુજરાતી", "GU", LanguageRegion.INDIAN, "નમસ્તે, હું મુખ્ય ગેટ પાસે ઊભો છું.", "અ"),
        LanguageOption("pa-IN", "Punjabi", "ਪੰਜਾਬੀ", "PA", LanguageRegion.INDIAN, "ਸਤ ਸ੍ਰੀ ਅਕਾਲ, ਮੈਂ ਗੇਟ 'ਤੇ ਪਹੁੰਚ ਗਿਆ ਹਾਂ।", "ਪ"),
        LanguageOption("or-IN", "Odia", "ଓଡ଼ିଆ", "OR", LanguageRegion.INDIAN, "ନମସ୍କାର, ମୁଁ ମୁଖ୍ୟ ଗେଟ୍ ପାଖରେ ଅଛି।", "ଅ"),
        LanguageOption("ur-IN", "Urdu", "اردو", "UR", LanguageRegion.INDIAN, "السلام علیکم، میں گیٹ پر پہنچ گیا ہوں۔", "ا"),
        LanguageOption("as-IN", "Assamese", "অসমীয়া", "AS", LanguageRegion.INDIAN, "নমস্কাৰ, মই গেটৰ ওচৰত আছো।", "অ")
    )

    val globalLanguages: List<LanguageOption> = listOf(
        LanguageOption("en-US", "English (Global)", "English (US)", "EN-US", LanguageRegion.GLOBAL, "Hi, could you please share the gate PIN?", "En"),
        LanguageOption("es-ES", "Spanish", "Español", "ES", LanguageRegion.GLOBAL, "Hola, acabo de llegar a la entrada principal.", "Ñ"),
        LanguageOption("fr-FR", "French", "Français", "FR", LanguageRegion.GLOBAL, "Bonjour, je suis devant l'entrée principale.", "Fr"),
        LanguageOption("de-DE", "German", "Deutsch", "DE", LanguageRegion.GLOBAL, "Hallo, ich stehe am Haupteingang.", "De"),
        LanguageOption("ja-JP", "Japanese", "日本語", "JA", LanguageRegion.GLOBAL, "こんにちは、正面玄関に到着しました。", "あ"),
        LanguageOption("ko-KR", "Korean", "한국어", "KO", LanguageRegion.GLOBAL, "안녕하세요, 정문 앞에 도착했습니다.", "가"),
        LanguageOption("ar-SA", "Arabic", "العربية", "AR", LanguageRegion.GLOBAL, "مرحباً، لقد وصلت إلى البوابة الرئيسية.", "ع"),
        LanguageOption("zh-CN", "Mandarin", "中文", "ZH", LanguageRegion.GLOBAL, "你好，我已经到达大门了。", "中"),
        LanguageOption("pt-BR", "Portuguese", "Português", "PT", LanguageRegion.GLOBAL, "Olá, cheguei ao portão principal.", "Pt"),
        LanguageOption("ru-RU", "Russian", "Русский", "RU", LanguageRegion.GLOBAL, "Здравствуйте, я подошел к главному входу.", "Я"),
        LanguageOption("it-IT", "Italian", "Italiano", "IT", LanguageRegion.GLOBAL, "Ciao, sono arrivato all'ingresso principale.", "It"),
        LanguageOption("nl-NL", "Dutch", "Nederlands", "NL", LanguageRegion.GLOBAL, "Hallo, ik sta bij de hoofdingang.", "Nl"),
        LanguageOption("tr-TR", "Turkish", "Türkçe", "TR", LanguageRegion.GLOBAL, "Merhaba, ana kapıya geldim.", "Tr"),
        LanguageOption("id-ID", "Indonesian", "Bahasa Indonesia", "ID", LanguageRegion.GLOBAL, "Halo, saya sudah sampai di gerbang utama.", "Id"),
        LanguageOption("vi-VN", "Vietnamese", "Tiếng Việt", "VI", LanguageRegion.GLOBAL, "Xin chào, tôi đã đến cổng chính.", "Vi"),
        LanguageOption("th-TH", "Thai", "ไทย", "TH", LanguageRegion.GLOBAL, "สวัสดีครับ ผมมาถึงประตูหลักแล้ว", "ท"),
        LanguageOption("ms-MY", "Malay", "Bahasa Melayu", "MS", LanguageRegion.GLOBAL, "Helo, saya sudah tiba di pintu utama.", "Ms"),
        LanguageOption("sw-KE", "Swahili", "Kiswahili", "SW", LanguageRegion.GLOBAL, "Habari, nimefika kwenye lango kuu.", "Sw"),
        LanguageOption("ne-NP", "Nepali", "नेपाली", "NE", LanguageRegion.GLOBAL, "नमस्ते, म मुख्य गेटमा आइपुगें।", "ने"),
        LanguageOption("si-LK", "Sinhala", "සිංහල", "SI", LanguageRegion.GLOBAL, "ආයුබෝවන්, මම ප්‍රධාන දොරටුව ළඟ ඉන්නවා.", "සි")
    )

    val allSourceOptions: List<LanguageOption> = listOf(autoDetect) + indianLanguages + globalLanguages
    val allTargetOptions: List<LanguageOption> = indianLanguages + globalLanguages

    val onboardingGridLanguages: List<LanguageOption> = listOf(
        "ta-IN", "hi-IN", "en-IN", "bn-IN", "gu-IN", "kn-IN",
        "ml-IN", "mr-IN", "te-IN", "ur-IN", "pa-IN"
    ).map { code -> findByCode(code) }

    fun findByCode(code: String): LanguageOption {
        return allSourceOptions.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: indianLanguages.first()
    }
}
