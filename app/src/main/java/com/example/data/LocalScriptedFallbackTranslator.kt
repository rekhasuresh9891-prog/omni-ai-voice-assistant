package com.example.data

import com.example.model.CallPresetMode
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.model.TranslationResult

/**
 * Instant local & scripted fallback translator activated automatically if cloud API quota,
 * model availability, or network lag interrupts an online call turn.
 */
object LocalScriptedFallbackTranslator {

    private data class ScriptedPhraseBundle(
        val keywords: List<String>,
        val translations: Map<String, String>
    )

    private val scriptedBundles = listOf(
        ScriptedPhraseBundle(
            keywords = listOf("hello", "hi", "namaste", "vanakkam", "hey", "good morning", "good evening"),
            translations = mapOf(
                "en" to "Hello, how can I help you?",
                "hi" to "नमस्ते, मैं आपकी क्या मदद कर सकता हूँ?",
                "ta" to "வணக்கம், நான் உங்களுக்கு எப்படி உதவலாம்?",
                "te" to "నమస్కారం, నేను మీకు ఎలా సహాయం చేయగలను?",
                "kn" to "ನಮಸ್ಕಾರ, ನಾನು ನಿಮಗೆ ಹೇಗೆ ಸಹಾಯ ಮಾಡಲಿ?",
                "ml" to "നമസ്കാരം, ഞാൻ എങ്ങനെ സഹായിക്കണം?",
                "bn" to "নমস্কার, আমি আপনাকে কীভাবে সাহায্য করতে পারি?",
                "mr" to "नमस्कार, मी तुम्हाला कशी मदत करू शकतो?",
                "gu" to "નમસ્તે, હું તમને કેવી રીતે મદદ કરી શકું?",
                "pa" to "ਸਤ ਸ੍ਰੀ ਅਕਾਲ, ਮੈਂ ਤੁਹਾਡੀ ਕਿਵੇਂ ਮਦਦ ਕਰ ਸਕਦਾ ਹਾਂ?",
                "ur" to "السلام علیکم، میں آپ کی کیا مدد کر سکتا ہوں؟",
                "es" to "Hola, ¿cómo puedo ayudarte?",
                "fr" to "Bonjour, comment puis-je vous aider ?",
                "ja" to "こんにちは、どのようなご用件でしょうか？"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("thank", "thanks", "dhanyawad", "nandri", "shukriya"),
            translations = mapOf(
                "en" to "Thank you, appreciate your help.",
                "hi" to "धन्यवाद, आपकी मदद के लिए शुक्रिया।",
                "ta" to "நன்றி, உங்கள் உதவிக்கு மிக்க நன்றி.",
                "te" to "ధన్యవాదాలు, మీ సహాయానికి కృతజ్ఞతలు.",
                "kn" to "ಧನ್ಯವಾದಗಳು, ನಿಮ್ಮ ಸಹಾಯಕ್ಕೆ ವಂದನೆಗಳು.",
                "ml" to "നന്ദി, സഹായത്തിന് വളരെ നന്ദി.",
                "bn" to "ধন্যবাদ, আপনার সাহায্যের জন্য কৃতজ্ঞ।",
                "mr" to "धन्यवाद, तुमच्या मदतीबद्दल आभार.",
                "gu" to "આભાર, તમારી મદદ બદલ ધન્યવાદ.",
                "pa" to "ਧੰਨਵਾਦ, ਤੁਹਾਡੀ ਮਦਦ ਲਈ ਸ਼ੁਕਰੀਆ।",
                "ur" to "شکریہ، آپ کی مدد کا بہت شکریہ۔",
                "es" to "Muchas gracias por tu ayuda.",
                "fr" to "Merci beaucoup pour votre aide.",
                "ja" to "ありがとうございます。"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("wait", "one minute", "hold on", "moment", "two minutes", "ruk", "irunga"),
            translations = mapOf(
                "en" to "Please wait a moment, I will be right there.",
                "hi" to "कृपया एक मिनट रुकिए, मैं अभी आ रहा हूँ।",
                "ta" to "தயவுசெய்து ஒரு நிமிடம் காத்திருங்கள், இதோ வருகிறேன்.",
                "te" to "దయచేసి ఒక్క నిమిషం ఆగండి, ఇప్పుడే వస్తున్నాను.",
                "kn" to "ದಯವಿಟ್ಟು ಒಂದು ನಿಮಿಷ ಕಾಯಿರಿ, ಈಗಲೇ ಬರುತ್ತಿದ್ದೇನೆ.",
                "ml" to "ദയവായി ഒരു നിമിഷം കാത്തിരിക്കൂ, ഇപ്പോൾ വരാം.",
                "bn" to "অনুগ্রহ করে একটু অপেক্ষা করুন, আমি এখনই আসছি।",
                "mr" to "कृपया एक मिनिट थांबा, मी लगेच येत आहे.",
                "gu" to "કૃપા કરીને એક મિનિટ રાહ જુઓ, હું હમણાં જ આવું છું.",
                "pa" to "ਕਿਰਪਾ ਕਰਕੇ ਇੱਕ ਮਿੰਟ ਰੁਕੋ, ਮੈਂ ਹੁਣੇ ਆ ਰਿਹਾ ਹਾਂ।",
                "ur" to "براہ کرم ایک منٹ انتظار کریں، میں ابھی آ رہا ہوں۔",
                "es" to "Por favor espera un momento, ya voy.",
                "fr" to "Veuillez patienter un instant, j'arrive.",
                "ja" to "少々お待ちください、すぐ参ります。"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("on the way", "coming", "reaching", "reach in", "main gate", "gate", "outside", "parcel", "delivery"),
            translations = mapOf(
                "en" to "I am at the main gate with your delivery. Please confirm.",
                "hi" to "मैं मेन गेट पर हूँ और अभी पहुँच रहा हूँ।",
                "ta" to "நான் பிரதான வாசலில் இருக்கிறேன், உடனே வருகிறேன்.",
                "te" to "నేను మెయిన్ గేట్ దగ్గర ఉన్నాను, ఇప్పుడే వస్తున్నాను.",
                "kn" to "ನಾನು ಮುಖ್ಯ ದ್ವಾರದ ಬಳಿ ಇದ್ದೇನೆ, ಈಗಲೇ ಬರುತ್ತಿದ್ದೇನೆ.",
                "ml" to "ഞാൻ മെയിൻ ഗേറ്റിന് സമീപമാണ്, ഉടൻ എത്താം.",
                "bn" to "আমি মূল গেটের সামনে আছি, এখনই আসছি।",
                "mr" to "मी मुख्य गेटजवळ आहे, लगेच येत आहे.",
                "gu" to "હું મેઇન ગેટ પાસે છું, હમણાં જ આવું છું.",
                "pa" to "ਮੈਂ ਮੇਨ ਗੇਟ ਤੇ ਹਾਂ, ਹੁਣੇ ਆ ਰਿਹਾ ਹਾਂ।",
                "ur" to "میں مین گیٹ پر ہوں، ابھی پہنچ رہا ہوں۔",
                "es" to "Estoy en la puerta principal, llego en seguida.",
                "fr" to "Je suis à l'entrée principale, j'arrive.",
                "ja" to "正面玄関に到着しました。すぐ伺います。"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("otp", "pin", "code", "password"),
            translations = mapOf(
                "en" to "Please share the 4-digit delivery verification code.",
                "hi" to "कृपया 4-अंकों का डिलीवरी वेरिफिकेशन कोड बता दीजिए।",
                "ta" to "தயவுசெய்து 4 இலக்க டெலிவரி குறியீட்டைச் சொல்லுங்கள்.",
                "te" to "దయచేసి 4 అంకెల డెలివరీ కోడ్ చెప్పండి.",
                "kn" to "ದಯವಿಟ್ಟು 4 ಅಂಕಿಯ ಡೆಲಿವರಿ ಕೋಡ್ ತಿಳಿಸಿ.",
                "ml" to "ദയവായി 4 അക്ക ഡെലിവറി കോഡ് നൽകൂ.",
                "bn" to "অনুগ্রহ করে ৪ অঙ্কের ডেলিভারি কোডটি বলুন।",
                "mr" to "कृपया ४-अंकी डिलिव्हरी कोड सांगा.",
                "gu" to "કૃપા કરીને ૪-અંકનો ડિલિવરી કોડ જણાવો.",
                "pa" to "ਕਿਰਪਾ ਕਰਕੇ 4-ਅੰਕਾਂ ਦਾ ਡਿਲੀਵਰੀ ਕੋਡ ਦੱਸੋ।",
                "ur" to "براہ کرم 4 ہندسوں کا ڈیلیوری کوڈ بتا دیں۔",
                "es" to "Por favor comparte el código de verificación.",
                "fr" to "Veuillez indiquer le code de vérification.",
                "ja" to "確認コードをお知らせください。"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("reason", "calling", "why did you call", "regarding", "who is"),
            translations = mapOf(
                "en" to "May I ask the reason for your call?",
                "hi" to "क्या मैं आपके कॉल करने का कारण जान सकता हूँ?",
                "ta" to "நீங்கள் அழைத்ததற்கான காரணத்தைத் தெரிந்துகொள்ளலாமா?",
                "te" to "మీరు కాల్ చేసిన కారణం తెలుసుకోవచ్చా?",
                "kn" to "ನೀವು ಕರೆ ಮಾಡಿದ ಕಾರಣವನ್ನು ತಿಳಿಯಬಹುದೇ?",
                "ml" to "നിങ്ങൾ വിളിച്ചതിന്റെ കാരണം അറിയാമോ?",
                "bn" to "আপনি কী বিষয়ে কল করেছেন জানতে পারি কি?",
                "mr" to "तुम्ही कॉल करण्याचे कारण विचारू शकतो का?",
                "gu" to "શું હું તમારા કૉલ કરવાનું કારણ જાણી શકું?",
                "pa" to "ਕੀ ਮੈਂ ਤੁਹਾਡੇ ਕਾਲ ਕਰਨ ਦਾ ਕਾਰਨ ਪੁੱਛ ਸਕਦਾ ਹਾਂ?",
                "ur" to "کیا میں آپ کے کال کرنے کی وجہ پوچھ سکتا ہوں؟",
                "es" to "¿Puedo preguntar el motivo de su llamada?",
                "fr" to "Puis-je connaître le motif de votre appel ?",
                "ja" to "ご用件をお伺いしてもよろしいでしょうか？"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("call back", "later", "busy", "meeting", "free"),
            translations = mapOf(
                "en" to "I am in a meeting right now and will call you back shortly.",
                "hi" to "मैं अभी एक मीटिंग में हूँ, थोड़ी देर में वापस कॉल करता हूँ।",
                "ta" to "நான் இப்போது ஒரு கூட்டத்தில் இருக்கிறேன், சற்று நேரத்தில் திரும்ப அழைக்கிறேன்.",
                "te" to "నేను ప్రస్తుతం మీటింగ్‌లో ఉన్నాను, కొద్దిసేపట్లో తిరిగి కాల్ చేస్తాను.",
                "kn" to "ನಾನು ಈಗ ಮೀಟಿಂಗ್‌ನಲ್ಲಿದ್ದೇನೆ, ಸ್ವಲ್ಪ ಸಮಯದ ನಂತರ ಕರೆ ಮಾಡುತ್ತೇನೆ.",
                "ml" to "ഞാൻ ഇപ്പോൾ ഒരു മീറ്റിംഗിലാണ്, അല്പസമയത്തിനകം തിരിച്ചു വിളിക്കാം.",
                "bn" to "আমি এখন একটি মিটিংয়ে আছি, কিছুক্ষণ পর কল ব্যাক করছি।",
                "mr" to "मी सध्या मीटिंगमध्ये आहे, थोड्या वेळाने परत कॉल करतो.",
                "gu" to "હું અત્યારે મીટિંગમાં છું, થોડી વારમાં પાછો કૉલ કરીશ.",
                "pa" to "ਮੈਂ ਹੁਣੇ ਮੀਟਿੰਗ ਵਿੱਚ ਹਾਂ, ਥੋੜ੍ਹੀ ਦੇਰ ਵਿੱਚ ਵਾਪਸ ਕਾਲ ਕਰਾਂਗਾ।",
                "ur" to "میں ابھی میٹنگ میں ہوں، تھوڑی دیر میں واپس کال کرتا ہوں۔",
                "es" to "Estoy en una reunión ahora, te devuelvo la llamada pronto.",
                "fr" to "Je suis en réunion, je vous rappelle bientôt.",
                "ja" to "ただいま会議中のため、後ほど折り返しお電話いたします。"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("yes", "okay", "ok", "sure", "fine", "done", "confirmed"),
            translations = mapOf(
                "en" to "Yes, understood. That works.",
                "hi" to "जी हाँ, समझ गया। यह ठीक है।",
                "ta" to "சரி, புரிந்தது. அப்படியே செய்யலாம்.",
                "te" to "సరే, అర్థమైంది. అలాగే చేద్దాం.",
                "kn" to "ಹೌದು, ಅರ್ಥವಾಯಿತು. ಸರಿ.",
                "ml" to "ശരി, മനസ്സിലായി.",
                "bn" to "হ্যাঁ, বুঝতে পেরেছি। ঠিক আছে।",
                "mr" to "हो, समजले. ठीक आहे.",
                "gu" to "હા, સમજાઈ ગયું. બરાબર છે.",
                "pa" to "ਹਾਂ ਜੀ, ਸਮਝ ਆ ਗਿਆ। ਠੀਕ ਹੈ।",
                "ur" to "جی ہاں، سمجھ گیا۔ ٹھیک ہے۔",
                "es" to "Sí, entendido. De acuerdo.",
                "fr" to "Oui, c'est compris. D'accord.",
                "ja" to "はい、承知いたしました。"
            )
        ),
        ScriptedPhraseBundle(
            keywords = listOf("location", "address", "pin", "map", "landmark"),
            translations = mapOf(
                "en" to "Could you please share your exact location or nearby landmark?",
                "hi" to "कृपया अपनी लोकेशन या पास का लैंडमार्क बता दीजिए।",
                "ta" to "தயவுசெய்து உங்கள் இருப்பிடம் அல்லது அருகிலுள்ள அடையாளத்தைப் பகிருங்கள்.",
                "te" to "దయచేసి మీ లోకేషన్ లేదా దగ్గరలోని ల్యాండ్‌మార్క్ చెప్పండి.",
                "kn" to "ದಯವಿಟ್ಟು ನಿಮ್ಮ ಸ್ಥಳ ಅಥವಾ ಹತ್ತಿರದ ಗುರುತನ್ನು ಹಂಚಿಕೊಳ್ಳಿ.",
                "ml" to "ദയവായി നിങ്ങളുടെ ലൊക്കേഷൻ അല്ലെങ്കിൽ അടുത്തുള്ള അടയാളം പങ്കിടൂ.",
                "bn" to "অনুগ্রহ করে আপনার লোকেশন বা কাছাকাছি কোনো ল্যান্ডমার্ক জানান।",
                "mr" to "कृपया तुमचे लोकेशन किंवा जवळची खूण सांगा.",
                "gu" to "કૃપા કરીને તમારું લોકેશન અથવા નજીકનું લેન્ડમાર્ક જણાવો.",
                "pa" to "ਕਿਰਪਾ ਕਰਕੇ ਆਪਣੀ ਲੋਕੇਸ਼ਨ ਜਾਂ ਨੇੜਲੀ ਪਛਾਣ ਦੱਸੋ।",
                "ur" to "براہ کرم اپنا لوکیشن یا قریبی نشانی بتا دیں۔",
                "es" to "¿Podrías compartir tu ubicación o punto de referencia?",
                "fr" to "Pouvez-vous partager votre position ou un point de repère ?",
                "ja" to "現在地または近くの目印を教えていただけますか？"
            )
        )
    )

    fun detectScriptLanguage(
        input: String,
        fallbackSource: LanguageOption
    ): LanguageOption {
        val sample = input.trim()
        if (sample.isEmpty()) return fallbackSource
        for (ch in sample) {
            val code = ch.code
            when {
                code in 0x0900..0x097F -> return LanguageCatalog.findByCode("hi-IN")
                code in 0x0B80..0x0BFF -> return LanguageCatalog.findByCode("ta-IN")
                code in 0x0C00..0x0C7F -> return LanguageCatalog.findByCode("te-IN")
                code in 0x0C80..0x0CFF -> return LanguageCatalog.findByCode("kn-IN")
                code in 0x0D00..0x0D7F -> return LanguageCatalog.findByCode("ml-IN")
                code in 0x0980..0x09FF -> return LanguageCatalog.findByCode("bn-IN")
                code in 0x0A80..0x0AFF -> return LanguageCatalog.findByCode("gu-IN")
                code in 0x0A00..0x0A7F -> return LanguageCatalog.findByCode("pa-IN")
                code in 0x0600..0x06FF -> return LanguageCatalog.findByCode("ur-IN")
                code in 0x3040..0x30FF -> return LanguageCatalog.findByCode("ja-JP")
            }
        }
        return if (fallbackSource.code == "auto") {
            LanguageCatalog.findByCode("en-IN")
        } else {
            fallbackSource
        }
    }

    fun translateUtterance(
        utterance: String,
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode,
        latencyMs: Long = 12L
    ): TranslationResult {
        val clean = utterance.trim()
        val detected = detectScriptLanguage(clean, sourceLanguage)
        val normalized = clean.lowercase()
        val targetPrefix = targetLanguage.code.substringBefore("-").lowercase()

        // Preserve numbers/OTPs cleanly when user enters digits
        val digitsOnly = Regex("\\b\\d{4,6}\\b").find(clean)?.value
        val scriptedHit = scriptedBundles.firstOrNull { bundle ->
            bundle.keywords.any { kw -> normalized.contains(kw) }
        }

        val translated = when {
            detected.code.substringBefore("-").equals(targetPrefix, ignoreCase = true) -> clean
            scriptedHit != null -> {
                val base = scriptedHit.translations[targetPrefix]
                    ?: scriptedHit.translations["en"]
                    ?: clean
                if (digitsOnly != null && !base.contains(digitsOnly)) "$base ($digitsOnly)" else base
            }
            digitsOnly != null -> {
                when (targetPrefix) {
                    "hi" -> "कोड $digitsOnly है — $clean"
                    "ta" -> "எண் $digitsOnly — $clean"
                    "te" -> "కోడ్ $digitsOnly — $clean"
                    else -> "Ref $digitsOnly: $clean"
                }
            }
            else -> {
                // Preserve clean text without bracketed placeholder tags
                clean
            }
        }

        return TranslationResult(
            detectedLanguageName = detected.name,
            detectedLanguageCode = detected.code,
            originalTranscript = clean,
            translatedText = translated,
            latencyMs = latencyMs,
            isSpeechPresent = true,
            isFromOfflineCache = true
        )
    }

    fun buildInstantAudioFallbackTranscript(
        sourceLanguage: LanguageOption,
        targetLanguage: LanguageOption,
        presetMode: CallPresetMode
    ): TranslationResult {
        val detected = if (sourceLanguage.code == "auto") {
            LanguageCatalog.findByCode("en-IN")
        } else {
            sourceLanguage
        }
        val promptPhrase = when (presetMode) {
            CallPresetMode.DELIVERY_BRIDGE -> "I'm on the way"
            CallPresetMode.WORKFORCE_PRO -> "I am in a meeting right now and will call you back shortly."
            CallPresetMode.GLOBAL_CALL -> "Please wait a moment, I will be right there."
        }
        return translateUtterance(
            utterance = promptPhrase,
            sourceLanguage = detected,
            targetLanguage = targetLanguage,
            presetMode = presetMode,
            latencyMs = 15L
        )
    }
}
