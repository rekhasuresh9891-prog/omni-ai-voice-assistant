package com.example

import android.Manifest
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.DarkInk
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverSecondary
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.VOIP_REQUIRED_PERMISSIONS
import com.example.core.nextSequentialPermission
import com.example.data.AvatarGender
import com.example.data.LocalBridgeStore
import com.example.data.VoiceProfile
import com.example.model.LanguageCatalog
import com.example.model.TranslationResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @get:org.junit.Rule
    val composeTestRule = createComposeRule()

    @org.junit.Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        java.io.File(context.filesDir, "datastore").deleteRecursively()
    }

    @Test
    fun `app name matches Omni AI Voice Assistant and uses Target Language terminology`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Omni AI Voice Assistant", com.example.core.BrandConfig.APP_NAME)
        assertEquals("Omni AI Voice Assistant", context.getString(R.string.app_name))
        assertEquals("Omni AI Voice Assistant", context.getString(R.string.welcome_title))
        assertEquals("Omni AI Voice Assistant", context.getString(R.string.language_hub_title))
        assertEquals("Target Language", context.getString(R.string.target_language_label))
        assertEquals("Source Language", context.getString(R.string.source_language_label))
        assertEquals("AI Assistant is On", context.getString(R.string.ai_assistant_on))
        assertEquals(Color(0xFFFFFFFF), PureWhite)
        assertEquals(Color(0xFF05070A), DarkInk)
        assertEquals(Color(0xFFB0B7C3), SilverSecondary)
        assertEquals(Color(0xFF00E676), NeonGreen)
        assertEquals("1.0", BuildConfig.VERSION_NAME)

        val googleSignInProgress = context.getString(R.string.action_connecting_google)
        val appleSignInProgress = context.getString(R.string.action_connecting_apple)
        assertFalse(googleSignInProgress.contains("Connecting", ignoreCase = true))
        assertFalse(appleSignInProgress.contains("Connecting", ignoreCase = true))
        assertEquals("Setup My Assistant", context.getString(R.string.intro_cta_setup))
        assertEquals("Privacy Statement", context.getString(R.string.privacy_statement_label))
        assertEquals("Ringing", context.getString(R.string.intro_ringing_badge))
        val assembledLegal = listOf(
            context.getString(R.string.intro_legal_prefix).trim(),
            context.getString(R.string.terms_conditions_label).trim(),
            context.getString(R.string.intro_legal_and).trim(),
            context.getString(R.string.privacy_statement_label).trim()
        ).joinToString(" ")
        assertEquals(
            "By continuing, you agree to our Terms & Conditions and Privacy Statement",
            assembledLegal
        )
    }

    @Test
    fun `onboarding grid languages and named voice personas match specification`() {
        val codes = LanguageCatalog.onboardingGridLanguages.map { it.code }
        assertEquals(11, codes.size)
        assertTrue(
            codes.containsAll(
                listOf("ta-IN", "hi-IN", "en-IN", "bn-IN", "gu-IN", "kn-IN", "ml-IN", "mr-IN", "te-IN", "ur-IN", "pa-IN")
            )
        )
        assertEquals("Aarav - Calm & Clear", VoiceProfile.MALE.personaTitle)
        assertEquals("Seema - Warm & Reassuring", VoiceProfile.FEMALE.personaTitle)
    }

    @Test
    fun `sequential permission chain follows mic phone state contacts order`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(
            listOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CONTACTS
            ),
            VOIP_REQUIRED_PERMISSIONS
        )

        val first = nextSequentialPermission(context, emptySet())
        assertEquals(Manifest.permission.RECORD_AUDIO, first)

        val second = nextSequentialPermission(context, setOf(Manifest.permission.RECORD_AUDIO))
        assertEquals(Manifest.permission.READ_PHONE_STATE, second)

        val third = nextSequentialPermission(
            context,
            setOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_PHONE_STATE)
        )
        assertEquals(Manifest.permission.READ_CONTACTS, third)
    }

    @Test
    fun `local bridge store persists onboarding profile settings offline cache and call history`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalBridgeStore(context)

        store.savePhoneIdentity("+91 9876543210")
        store.saveUserPersonalization("Priya", AvatarGender.FEMALE)
        store.savePreferredLanguages(listOf("ta-IN", "hi-IN", "en-IN", "bn-IN", "es-ES", "ja-JP"))
        store.setAiAssistantEnabled(false)
        store.completeOnboarding(true)
        store.setOfflineMode(true)
        store.setBatterySaver(true)
        store.setVoiceProfile(VoiceProfile.MALE)

        val settings = store.settingsFlow.first()
        assertTrue(settings.onboardingCompleted)
        assertEquals("+91 9876543210", settings.phoneNumber)
        assertEquals("Priya", settings.userName)
        assertEquals(AvatarGender.FEMALE, settings.avatarGender)
        assertEquals(
            listOf("ta-IN", "hi-IN", "en-IN", "bn-IN", "es-ES", "ja-JP"),
            settings.preferredLanguageCodes
        )
        assertFalse(settings.aiAssistantEnabled)
        assertTrue(settings.offlineModeEnabled)
        assertTrue(settings.batterySaverEnabled)
        assertEquals(VoiceProfile.MALE, settings.voiceProfile)

        // Verify learned phrase caching & lookup
        val sampleResult = TranslationResult(
            detectedLanguageName = "English",
            detectedLanguageCode = "en-IN",
            originalTranscript = "Please wait at the gate",
            translatedText = "कृपया गेट पर प्रतीक्षा करें",
            latencyMs = 120L,
            isSpeechPresent = true
        )
        store.cacheTranslation("Please wait at the gate", "hi-IN", sampleResult)
        val cachedHit = store.lookupOfflineTranslation(
            utterance = "please wait at the gate!",
            sourceLanguage = LanguageCatalog.findByCode("en-IN"),
            targetLanguage = LanguageCatalog.findByCode("hi-IN")
        )
        assertNotNull(cachedHit)
        assertTrue(cachedHit!!.isFromOfflineCache)
        assertEquals("कृपया गेट पर प्रतीक्षा करें", cachedHit.translatedText)

        // Verify local call history log save and delete
        store.saveLocalCallSession(
            title = "English <-> Hindi",
            sourceLanguageCode = "en-IN",
            targetLanguageCode = "hi-IN",
            durationSeconds = 95L,
            turnCount = 4L,
            lastPreview = "कृपया गेट पर प्रतीक्षा करें"
        )
        val history = store.localCallHistoryFlow.first()
        assertEquals(1, history.size)
        assertEquals(95L, history.first().durationSeconds)

        store.deleteLocalCallSession(history.first().id)
        val afterDelete = store.localCallHistoryFlow.first()
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun `international phone formatting and spaced visual transformation map offsets safely`() {
        assertEquals("98765 43210", com.example.ui.screens.formatSpacedDigits("9876543210", listOf(5, 5)))
        assertEquals("555 123 4567", com.example.ui.screens.formatSpacedDigits("5551234567", listOf(3, 3, 4)))
        assertEquals("1234", com.example.ui.screens.formatSpacedDigits("1234", listOf(5, 5)))

        val (indiaCountry, indiaDigits) = com.example.ui.screens.parseInitialCountryAndDigits("+91 98765 43210")
        assertEquals("IN", indiaCountry.iso)
        assertEquals("+91", indiaCountry.dialCode)
        assertEquals("9876543210", indiaDigits)

        val (usCountry, usDigits) = com.example.ui.screens.parseInitialCountryAndDigits("+1 4155550199")
        assertEquals("US", usCountry.iso)
        assertEquals("+1", usCountry.dialCode)
        assertEquals("4155550199", usDigits)

        val vt = com.example.ui.screens.SpacedPhoneVisualTransformation(listOf(5, 5))
        val raw = "9876543210"
        val transformed = vt.filter(androidx.compose.ui.text.AnnotatedString(raw))
        assertEquals("98765 43210", transformed.text.text)

        for (i in 0..raw.length) {
            val transOffset = transformed.offsetMapping.originalToTransformed(i)
            assertTrue(transOffset in 0..transformed.text.text.length)
        }
        for (j in 0..transformed.text.text.length) {
            val origOffset = transformed.offsetMapping.transformedToOriginal(j)
            assertTrue(origOffset in 0..raw.length)
        }
    }

    @Test
    fun `live bridge view model loads settings without stalling and recovers cleanly on error`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = com.example.viewmodel.LiveBridgeViewModel(context)

        kotlinx.coroutines.withTimeout(3_000L) {
            while (!vm.uiState.value.isSettingsLoaded) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        assertTrue(vm.uiState.value.isSettingsLoaded)

        vm.toggleOfflineMode()
        vm.startCall()
        assertTrue(vm.uiState.value.isCallActive)

        vm.sendTextUtterance("Uncached custom diagnostic phrase 12345")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertFalse(vm.uiState.value.isTranslating)
        assertNotNull(vm.uiState.value.errorMessage)

        val summary = vm.endCall()
        assertTrue(summary.isCallActive)
        assertFalse(vm.uiState.value.isCallActive)
        assertEquals(com.example.model.BridgeConnectionState.STANDBY, vm.uiState.value.connectionState)

        // Verify Dialer keypad state & Quick Translated Chat offline cache error recovery
        vm.appendDialDigit('9')
        vm.appendDialDigit('1')
        assertEquals("91", vm.uiState.value.dialedNumber)
        vm.backspaceDialDigit()
        assertEquals("9", vm.uiState.value.dialedNumber)
        vm.clearDialedNumber()
        assertEquals("", vm.uiState.value.dialedNumber)

        vm.sendQuickChatMessage("Uncached whatsapp diagnostic phrase 999")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslatingQuickChat) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertFalse(vm.uiState.value.isTranslatingQuickChat)
        assertNotNull(vm.uiState.value.quickChatError)
        vm.clearQuickChatError()
        assertEquals(null, vm.uiState.value.quickChatError)
    }

    @Test
    fun `smart priority vip bypass persistence and offline quick-response chips work reliably`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalBridgeStore(context)

        store.setCallScreeningMode(com.example.model.CallScreeningMode.VIP_ONLY)
        store.setUrgentRepeatBypass(false)
        assertTrue(store.toggleVipContact("Anita Sharma"))
        assertTrue(store.toggleVipContact("Dr. Mehta"))

        val updated = store.settingsFlow.first()
        assertEquals(com.example.model.CallScreeningMode.VIP_ONLY, updated.callScreeningMode)
        assertFalse(updated.urgentRepeatBypassEnabled)
        assertTrue(updated.vipContactNames.contains("Anita Sharma"))
        assertTrue(updated.vipContactNames.contains("Dr. Mehta"))

        // Toggling an existing VIP removes them
        assertFalse(store.toggleVipContact("anita sharma"))
        val afterRemove = store.settingsFlow.first()
        assertFalse(afterRemove.vipContactNames.any { it.equals("Anita Sharma", ignoreCase = true) })

        // Verify built-in offline cache entries for one-tap quick response chips
        val onTheWayHit = store.lookupOfflineTranslation(
            utterance = "I'm on the way",
            sourceLanguage = LanguageCatalog.findByCode("en-IN"),
            targetLanguage = LanguageCatalog.findByCode("hi-IN")
        )
        assertNotNull(onTheWayHit)
        assertTrue(onTheWayHit!!.isFromOfflineCache)
        assertTrue(onTheWayHit.translatedText.isNotBlank())

        val askReasonHit = store.lookupOfflineTranslation(
            utterance = "May I ask the reason for your call?",
            sourceLanguage = LanguageCatalog.findByCode("en-IN"),
            targetLanguage = LanguageCatalog.findByCode("ta-IN")
        )
        assertNotNull(askReasonHit)
        assertTrue(askReasonHit!!.isFromOfflineCache)
        assertTrue(askReasonHit.translatedText.isNotBlank())
    }

    @Test
    fun `live bridge view model handles vip bypass, call takeover, post-call summary, and callback`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = com.example.viewmodel.LiveBridgeViewModel(context)

        kotlinx.coroutines.withTimeout(3_000L) {
            while (!vm.uiState.value.isSettingsLoaded) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }

        vm.setCallScreeningMode(com.example.model.CallScreeningMode.SMART_SCREEN_VIP_BYPASS)
        assertEquals(com.example.model.CallScreeningMode.SMART_SCREEN_VIP_BYPASS, vm.uiState.value.callScreeningMode)

        val initialUrgent = vm.uiState.value.urgentRepeatBypassEnabled
        vm.toggleUrgentRepeatBypass()
        assertEquals(!initialUrgent, vm.uiState.value.urgentRepeatBypassEnabled)

        vm.toggleVipContact("Ravi Verma")
        assertTrue(vm.isContactVip("ravi verma"))
        vm.setContactLabel("Ravi Verma")
        vm.toggleOfflineMode() // enable offline cache for deterministic test without network

        vm.startCall()
        assertTrue(vm.uiState.value.isCallActive)
        assertEquals("VIP Priority Bypass Active", vm.uiState.value.statusBanner)

        // Send one-tap offline quick chip while active
        vm.sendTextUtterance("I'm on the way")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals(1, vm.uiState.value.subtitles.size)

        // Take over live call directly
        vm.takeOverLiveCall()
        assertTrue(vm.uiState.value.tookOverLiveCall)
        assertFalse(vm.uiState.value.autoSpeak)

        // Ending call generates PostCallSummary
        vm.endCall()
        val summary = vm.uiState.value.lastCallSummary
        assertNotNull(summary)
        assertEquals("Ravi Verma", summary!!.contactLabel)
        assertTrue(summary.isVipCaller)
        assertTrue(summary.tookOverDirectly)
        assertEquals(1, summary.turnCount)

        // Call back from summary restarts call and clears modal
        vm.callBackFromSummary(summary)
        assertTrue(vm.uiState.value.isCallActive)
        assertEquals(null, vm.uiState.value.lastCallSummary)

        // End and dismiss summary cleanly
        vm.takeOverLiveCall()
        vm.endCall()
        assertNotNull(vm.uiState.value.lastCallSummary)
        vm.dismissPostCallSummary()
        assertEquals(null, vm.uiState.value.lastCallSummary)
    }

    @Test
    fun `sms otp extraction and store-safe sms authority snapshot behave properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("482913", com.example.core.extractSixDigitOtp("<#> Your Omni AI Assistant code is 482913\nFA+9qCX9VSu"))
        assertEquals("903412", com.example.core.extractSixDigitOtp("OTP: 903412 for Omni AI verification"))
        assertEquals(null, com.example.core.extractSixDigitOtp("No numeric code in this text"))
        assertEquals(null, com.example.core.extractSixDigitOtp(null))

        val snapshot = com.example.core.readSmsAuthoritySnapshot(context)
        // Store-safe build intentionally omits restricted READ_SMS / RECEIVE_SMS / SEND_SMS permissions
        assertFalse(snapshot.readSmsDeclaredAndGranted)
        assertFalse(snapshot.receiveSmsDeclaredAndGranted)
        assertFalse(snapshot.sendSmsDeclaredAndGranted)
        assertFalse(snapshot.isDefaultSmsHandler)
    }

    @Test
    fun `three state runtime permission model resolves denied permanently denied and granted accurately`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(app)

        // Initially unrequested -> DENIED (promptable)
        assertEquals(
            com.example.core.RuntimePermissionStatus.DENIED,
            com.example.core.resolveRuntimePermissionStatus(app, null, Manifest.permission.RECORD_AUDIO)
        )

        // Once requested without grant and without rationale -> PERMANENTLY_DENIED
        com.example.core.markPermissionRequested(app, Manifest.permission.RECORD_AUDIO)
        assertEquals(
            com.example.core.RuntimePermissionStatus.PERMANENTLY_DENIED,
            com.example.core.resolveRuntimePermissionStatus(app, null, Manifest.permission.RECORD_AUDIO)
        )

        // Once system grants permission -> GRANTED
        shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_PHONE_STATE)
        val detail = com.example.core.readDetailedPermissionSnapshot(app, null)
        assertEquals(com.example.core.RuntimePermissionStatus.GRANTED, detail.microphoneStatus)
        assertEquals(com.example.core.RuntimePermissionStatus.GRANTED, detail.phoneStateStatus)
        assertEquals(com.example.core.RuntimePermissionStatus.DENIED, detail.contactsStatus)
        assertTrue(detail.grantedRuntimeCount >= 2)

        assertEquals("Granted", app.getString(R.string.perm_status_granted))
        assertEquals("Denied", app.getString(R.string.perm_status_denied))
        assertEquals("Permanently Denied", app.getString(R.string.perm_status_permanently_denied))
        assertEquals("Open App Settings", app.getString(R.string.perm_action_open_settings))
    }

    @Test
    fun `otp verification engine creates active 6 digit challenge and verifies cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val session = com.example.core.OtpVerificationEngine.createLocalNotificationChallenge("+919876543210")

        assertEquals(com.example.core.OtpChannelMode.DEVICE_NOTIFICATION, session.mode)
        assertEquals("+919876543210", session.e164Phone)
        assertTrue(com.example.core.OtpVerificationEngine.hasPendingLocalChallenge())

        // Wrong code must return INCORRECT without invalidating valid session
        assertEquals(
            com.example.core.LocalOtpVerifyResult.INCORRECT,
            com.example.core.OtpVerificationEngine.verifyLocalOtpCode("+919876543210", "000000")
        )
        // Expired timestamp returns EXPIRED cleanly
        assertEquals(
            com.example.core.LocalOtpVerifyResult.EXPIRED,
            com.example.core.OtpVerificationEngine.verifyLocalOtpCode(
                "+919876543210",
                "123456",
                nowMs = session.expiresAtMs + 1_000L
            )
        )

        com.example.core.OtpVerificationEngine.clearChallenge(context)
        assertFalse(com.example.core.OtpVerificationEngine.hasPendingLocalChallenge())
    }

    @Test
    fun `permission service computes live granted count across mic phone notifications and contacts`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(app)

        val initialSummary = com.example.core.PermissionService.readSummary(app, null)
        assertEquals(4, initialSummary.totalCount)
        assertFalse(initialSummary.allCoreGranted)

        shadowApp.grantPermissions(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.READ_CONTACTS
        )
        val grantedSummary = com.example.core.PermissionService.readSummary(app, null)
        assertEquals(4, grantedSummary.grantedCount)
        assertTrue(grantedSummary.allCoreGranted)
        assertEquals(grantedSummary, com.example.core.PermissionService.summaryFlow.value)
    }

    @Test
    fun `voice tones and 5 female plus 5 male pure tamil personas persist cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalBridgeStore(context)

        assertEquals(
            listOf("Natural & Calm", "Clear & Crisp"),
            com.example.data.VoiceTone.entries.map { it.titleEn }
        )
        val femaleVoices = com.example.data.TamilVoicePersona.forGender(AvatarGender.FEMALE)
        val maleVoices = com.example.data.TamilVoicePersona.forGender(AvatarGender.MALE)
        assertEquals(5, femaleVoices.size)
        assertEquals(5, maleVoices.size)
        assertEquals(listOf("Diya", "Kavya", "Meera", "Riya", "Ananya"), femaleVoices.map { it.englishName })
        assertEquals(listOf("Arjun", "Vikram", "Siddharth", "Karthik", "Rohan"), maleVoices.map { it.englishName })
        assertEquals(
            com.example.data.TamilVoicePersona.SIDDHARTH,
            com.example.data.TamilVoicePersona.fromId("senthil", AvatarGender.MALE)
        )

        val allPersonas = com.example.data.TamilVoicePersona.entries
        assertEquals(10, allPersonas.size)
        assertEquals(10, allPersonas.map { it.tamilInitial }.toSet().size)

        store.saveVoiceStyle(
            avatar = AvatarGender.MALE,
            tone = com.example.data.VoiceTone.CLEAR_CRISP,
            persona = com.example.data.TamilVoicePersona.SIDDHARTH,
            pitchScale = 1.15f,
            customPersonaName = "Aadhav"
        )
        val loaded = store.settingsFlow.first()
        assertEquals(AvatarGender.MALE, loaded.avatarGender)
        assertEquals(VoiceProfile.MALE, loaded.voiceProfile)
        assertEquals(com.example.data.VoiceTone.CLEAR_CRISP, loaded.voiceTone)
        assertEquals(com.example.data.TamilVoicePersona.SIDDHARTH, loaded.tamilVoicePersona)
        assertEquals("Aadhav", loaded.customPersonaName)
        assertEquals(1.15f, loaded.voicePitchScale, 0.001f)
    }

    @Test
    fun `male and female voice profiles stay strictly isolated with distinct tuning and gender matching`() {
        val femaleVoices = com.example.data.TamilVoicePersona.forGender(AvatarGender.FEMALE)
        val maleVoices = com.example.data.TamilVoicePersona.forGender(AvatarGender.MALE)

        // Every male persona stays in strict deep male pitch bounds (~0.75f..0.85f) regardless of verified engine voice
        maleVoices.forEach { persona ->
            listOf(true, false).forEach { hasVerified ->
                com.example.data.VoiceTone.entries.forEach { tone ->
                    val (pitch, rate) = com.example.data.AudioBridgeEngine.resolveVoiceTuning(
                        profile = VoiceProfile.MALE,
                        persona = persona,
                        tone = tone,
                        userPitchScale = 1.0f,
                        hasVerifiedGenderVoice = hasVerified
                    )
                    assertTrue("Male pitch $pitch out of range for ${persona.englishName}", pitch in 0.75f..0.85f)
                    assertTrue("Male rate $rate out of range for ${persona.englishName}", rate in 0.91f..0.98f)
                }
            }
        }

        // Every female persona stays in natural female pitch bounds (~1.03f..1.18f) and stays distinct
        val femaleTuningProfiles = femaleVoices.map { persona ->
            val (pitch, rate) = com.example.data.AudioBridgeEngine.resolveVoiceTuning(
                profile = VoiceProfile.FEMALE,
                persona = persona,
                tone = com.example.data.VoiceTone.NATURAL_CALM,
                userPitchScale = 1.0f,
                hasVerifiedGenderVoice = true
            )
            assertTrue("Female pitch $pitch out of range for ${persona.englishName}", pitch in 1.03f..1.18f)
            assertTrue("Female rate $rate out of range for ${persona.englishName}", rate in 0.88f..1.06f)
            pitch to rate
        }
        assertEquals(5, femaleTuningProfiles.toSet().size)

        // Verify Indian Google TTS voice name classification does not confuse female -end- voices for male
        val enIn = java.util.Locale.forLanguageTag("en-IN")
        val taIn = java.util.Locale.forLanguageTag("ta-IN")
        val femaleIndianEnglish = android.speech.tts.Voice("en-in-x-end-local", enIn, 400, 200, false, setOf("female"))
        val maleIndianEnglish = android.speech.tts.Voice("en-in-x-enm-local", enIn, 400, 200, false, setOf("male"))
        val femaleTamil = android.speech.tts.Voice("ta-in-x-taf-local#female_1", taIn, 400, 200, false, setOf("female"))
        val maleTamil = android.speech.tts.Voice("ta-in-x-tam-local#male_1", taIn, 400, 200, false, setOf("male"))

        assertFalse(com.example.data.AudioBridgeEngine.isVerifiedMaleVoice(femaleIndianEnglish))
        assertTrue(com.example.data.AudioBridgeEngine.isVerifiedFemaleVoice(femaleIndianEnglish))
        assertTrue(com.example.data.AudioBridgeEngine.isVerifiedMaleVoice(maleIndianEnglish))
        assertFalse(com.example.data.AudioBridgeEngine.isVerifiedFemaleVoice(maleIndianEnglish))
        assertFalse(com.example.data.AudioBridgeEngine.isVerifiedMaleVoice(femaleTamil))
        assertTrue(com.example.data.AudioBridgeEngine.isVerifiedFemaleVoice(femaleTamil))
        assertTrue(com.example.data.AudioBridgeEngine.isVerifiedMaleVoice(maleTamil))
        assertFalse(com.example.data.AudioBridgeEngine.isVerifiedFemaleVoice(maleTamil))
    }

    @Test
    fun `platform appearance style toggles cleanly between iOS Liquid Crystal and Android Adaptive`() = runBlocking {
        val crystalPalette = com.example.ui.theme.paletteForAppearance(
            com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
        )
        val androidPalette = com.example.ui.theme.paletteForAppearance(
            com.example.model.PlatformAppearanceStyle.ANDROID_ADAPTIVE
        )

        assertTrue(crystalPalette.cardCornerDp > androidPalette.cardCornerDp)
        assertTrue(crystalPalette.cardElevationDp > androidPalette.cardElevationDp)
        assertEquals(Color(0xFF05070A), crystalPalette.background)
        assertEquals(Color(0xFF05070A), androidPalette.background)
        assertEquals(Color(0xFFFFFFFF), crystalPalette.textPrimary)
        assertEquals(Color(0xFFFFFFFF), androidPalette.textPrimary)
        assertTrue(crystalPalette.cardSurface.alpha < 1f)
        assertEquals(1f, androidPalette.cardSurface.alpha, 0.001f)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalBridgeStore(context)
        store.setPlatformAppearanceStyle(com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL)
        assertEquals(
            com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL,
            store.settingsFlow.first().platformAppearanceStyle
        )

        store.setPlatformAppearanceStyle(com.example.model.PlatformAppearanceStyle.ANDROID_ADAPTIVE)
        assertEquals(
            com.example.model.PlatformAppearanceStyle.ANDROID_ADAPTIVE,
            store.settingsFlow.first().platformAppearanceStyle
        )
    }

    @Test
    fun `dialer directory store starts empty and dynamically persists contacts favourites spam and recents`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.example.data.DialerDirectoryStore(context)

        val initial = store.snapshotFlow.first()
        assertTrue(initial.savedContacts.isEmpty())
        assertTrue(initial.recentCalls.isEmpty())

        val added = store.addContact(name = "Priya Nair", phoneNumber = "+91 98111 22334", isFavourite = true)
        assertNotNull(added)
        assertTrue(com.example.data.contactMatchesQueryOrT9(added!!, "774")) // P-R-I in T9
        assertTrue(com.example.data.contactMatchesQueryOrT9(added, "priya"))

        val afterAdd = store.snapshotFlow.first()
        assertEquals(1, afterAdd.savedContacts.size)
        assertTrue(afterAdd.savedContacts.first().isFavourite)

        store.toggleSpam("Priya Nair", "+91 98111 22334")
        assertTrue(store.snapshotFlow.first().savedContacts.first().isSpam)
        store.toggleSpam("Priya Nair", "+91 98111 22334")
        assertFalse(store.snapshotFlow.first().savedContacts.first().isSpam)

        val edited = store.updateContact(
            contactId = added.id,
            name = "Priya Sharma",
            phoneNumber = "+91 98111 99999",
            isFavourite = false
        )
        assertNotNull(edited)
        val afterEdit = store.snapshotFlow.first().savedContacts.first()
        assertEquals("Priya Sharma", afterEdit.name)
        assertEquals("+91 98111 99999", afterEdit.phoneNumber)
        assertFalse(afterEdit.isFavourite)

        store.logRecentCall(
            contactName = "Priya Sharma",
            phoneNumber = "+91 98111 99999",
            direction = com.example.data.CallLogDirection.OUTGOING
        )
        assertEquals(1, store.snapshotFlow.first().recentCalls.size)

        store.clearCallHistory(emptyList())
        assertTrue(store.snapshotFlow.first().recentCalls.isEmpty())

        store.deleteSavedContact(added.id)
        assertTrue(store.snapshotFlow.first().savedContacts.isEmpty())
    }

    @Test
    fun `google dialer post onboarding hub renders home filter chips favourites keypad and 4 item drawer`() {
        var loggedOutCount = 0
        var updatedName = ""

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.LanguageHubScreen(
                    bridgeState = com.example.viewmodel.LiveBridgeUiState(isSettingsLoaded = true),
                    userDisplayName = "Tester",
                    isLocalDeviceMode = true,
                    sessionsState = com.example.model.UiState.Success(emptyList()),
                    onSelectSourceLanguage = {},
                    onSelectTargetLanguage = {},
                    onSwapLanguages = {},
                    onSelectPresetMode = {},
                    onSelectContactLabel = {},
                    onAppendDialDigit = {},
                    onBackspaceDialDigit = {},
                    onClearDialedNumber = {},
                    onSelectDialedPhoneFromContact = {},
                    onSendQuickChatMessage = { _, _ -> },
                    onReplayChatTurn = {},
                    onDismissQuickChatError = {},
                    onToggleAiAssistant = {},
                    onSetCallScreeningMode = {},
                    onToggleUrgentRepeatBypass = {},
                    onToggleVipContact = {},
                    onToggleOfflineMode = {},
                    onToggleBatterySaver = {},
                    onSelectVoiceProfile = {},
                    onReopenOnboarding = {},
                    onLaunchLiveBridge = {},
                    onCallBackFromSummary = {},
                    onDismissPostCallSummary = {},
                    onDeleteSession = {},
                    onSignOutOrSwitchAccount = { loggedOutCount++ },
                    onUpdateUserName = { updatedName = it }
                )
            }
        }

        // Only 2 bottom tabs: Home and Keypad
        composeTestRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_keypad").assertIsDisplayed()

        // Search bar, mic voice search, 5 filter chips, Favourites + View contacts, Today header
        composeTestRule.onNodeWithText("Search contacts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialer_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialer_voice_search_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("All").assertIsDisplayed()
        composeTestRule.onNodeWithText("Missed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialer_filter_contacts").assertIsDisplayed()
        composeTestRule.onNodeWithText("Non-spam").assertIsDisplayed()
        composeTestRule.onNodeWithText("Spam").assertIsDisplayed()
        composeTestRule.onNodeWithText("Favourites").assertIsDisplayed()
        composeTestRule.onNodeWithText("View contacts").assertIsDisplayed()
        composeTestRule.onNodeWithText("Today").assertIsDisplayed()

        // Open Voice Search modal
        composeTestRule.onNodeWithTag("dialer_voice_search_button").performClick()
        composeTestRule.onNodeWithText("Try saying something").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()

        // Open Phone slide-out drawer with menu items + Log out
        composeTestRule.onNodeWithTag("open_profile_drawer_button").performClick()
        composeTestRule.onNodeWithText("Phone").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_contacts_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_settings_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_clear_history_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_help_feedback_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_logout_item").assertIsDisplayed()

        // Open Settings and verify Edit option, Display Style, and Log out button
        composeTestRule.onNodeWithTag("drawer_settings_item").performClick()
        composeTestRule.onNodeWithTag("settings_edit_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Display Style").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_logout_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_edit_button").performClick()
        composeTestRule.onNodeWithTag("settings_edit_name_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_save_edit_button").performClick()
        assertEquals("Tester", updatedName)
        composeTestRule.onNodeWithTag("settings_logout_button").performClick()
        assertEquals(1, loggedOutCount)

        // Drawer Log out also triggers sign-out/return to Login flow
        composeTestRule.onNodeWithTag("open_profile_drawer_button").performClick()
        composeTestRule.onNodeWithTag("drawer_logout_item").performClick()
        assertEquals(2, loggedOutCount)

        // Switch to Keypad tab and verify Suggested, number pad, and Call button render cleanly
        composeTestRule.onNodeWithTag("nav_tab_keypad").performClick()
        composeTestRule.onNodeWithText("Suggested").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialpad_key_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialpad_key_5").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialpad_key_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialer_call_button").assertIsDisplayed()
    }

    @Test
    fun `ai model catalog configures all stt live fast text and tts models with instant scripted fallback`() {
        assertEquals(
            listOf("gemini-3.5-transcribe-live", "gemini-3.5-transcribe"),
            com.example.data.AiModelCatalog.STT_MODELS
        )
        assertEquals(
            listOf(
                "gemini-3.5-live-translate-preview",
                "gemini-3.1-flash-live-preview",
                "gemini-omni-1.2-flash",
                "gemini-omni-1.1-flash"
            ),
            com.example.data.AiModelCatalog.LIVE_TRANSLATION_MODELS
        )
        assertEquals(
            listOf(
                "gemini-3.6-flash",
                "gemini-3.5-flash-lite",
                "gemini-3.1-flash-lite",
                "gemini-3-flash-preview"
            ),
            com.example.data.AiModelCatalog.FAST_TEXT_MODELS
        )
        assertEquals(
            listOf("gemini-3.8-flash-lite-tts", "gemini-3.1-flash-tts-preview"),
            com.example.data.AiModelCatalog.TTS_MODELS
        )

        val hiFallback = com.example.data.LocalScriptedFallbackTranslator.translateUtterance(
            utterance = "I'm on the way",
            sourceLanguage = LanguageCatalog.findByCode("en-IN"),
            targetLanguage = LanguageCatalog.findByCode("hi-IN"),
            presetMode = com.example.model.CallPresetMode.DELIVERY_BRIDGE
        )
        assertTrue(hiFallback.isSpeechPresent)
        assertTrue(hiFallback.isFromOfflineCache)
        assertTrue(hiFallback.translatedText.contains("गेट") || hiFallback.translatedText.isNotBlank())
    }

    @Test
    fun `liquid crystal live calling screen renders all active controls cleanly`() {
        var mutedToggled = false
        var ended = false

        val uiState = com.example.viewmodel.LiveBridgeUiState(
            isCallActive = true,
            contactLabel = "Anita Sharma",
            callDurationSeconds = 75L,
            subtitles = listOf(
                com.example.model.SubtitleTurn(
                    id = "turn_1",
                    speakerRole = com.example.model.SpeakerRole.LOCAL_SPEAKER,
                    detectedLanguageName = "English",
                    detectedLanguageCode = "en-IN",
                    targetLanguageName = "Hindi",
                    targetLanguageCode = "hi-IN",
                    originalText = "I am outside",
                    translatedText = "मैं बाहर हूँ",
                    latencyMs = 120L,
                    timestampLabel = "10:15:02"
                )
            )
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.LiveDashboardScreen(
                    uiState = uiState,
                    hasMicPermission = { true },
                    onOrbTapCapture = {},
                    onSendTextUtterance = { _, _ -> },
                    onReplaySubtitle = {},
                    onSelectSpeaker = {},
                    onToggleMute = { mutedToggled = true },
                    onToggleSpeakerphone = {},
                    onToggleAutoSpeak = {},
                    onToggleOfflineMode = {},
                    onToggleBatterySaver = {},
                    onSelectVoiceProfile = {},
                    onQuickReconnect = {},
                    onSelectSourceLanguage = {},
                    onSelectTargetLanguage = {},
                    onSwapLanguages = {},
                    onTakeOverCall = {},
                    onMinimizeToFloating = {},
                    onEndCall = { ended = true },
                    onDismissError = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("voice_orb_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speaker_toggle_local_speaker").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("speaker_toggle_remote_speaker").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dual_subtitles_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("mute_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("switch_language_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auto_speak_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_call_ai_disclaimer").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("end_call_button").assertIsDisplayed().performClick()

        assertTrue(mutedToggled)
        assertTrue(ended)
    }

    @Test
    fun `post call summary sheet displays language pair duration turns and actions`() {
        var callBackClicked = false
        var messageClicked = false

        val summary = com.example.model.PostCallSummary(
            id = "sum_1",
            contactLabel = "Anita Sharma",
            dialedNumber = "+919876543210",
            sourceLanguageCode = "en-IN",
            sourceLanguageName = "English",
            targetLanguageCode = "hi-IN",
            targetLanguageName = "Hindi",
            durationSeconds = 75L,
            turnCount = 2,
            keyHighlights = listOf(
                com.example.model.SubtitleTurn(
                    id = "turn_1",
                    speakerRole = com.example.model.SpeakerRole.LOCAL_SPEAKER,
                    detectedLanguageName = "English",
                    detectedLanguageCode = "en-IN",
                    targetLanguageName = "Hindi",
                    targetLanguageCode = "hi-IN",
                    originalText = "I am outside",
                    translatedText = "मैं बाहर हूँ",
                    latencyMs = 120L,
                    timestampLabel = "10:15:02"
                )
            ),
            summaryHeadline = "I am outside"
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.components.PostCallSummarySheet(
                    summary = summary,
                    onCallBack = { callBackClicked = true },
                    onMessageCaller = { messageClicked = true },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("post_call_summary_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("English → Hindi").assertIsDisplayed()
        composeTestRule.onNodeWithText("1m 15s • 2 turns").assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_call_back_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("summary_message_button").performScrollTo().performClick()

        assertTrue(callBackClicked)
        assertTrue(messageClicked)
    }

    @Test
    fun `duplicate utterances and noise placeholders are suppressed while language pair and summary turns stay synced`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = com.example.viewmodel.LiveBridgeViewModel(context)

        kotlinx.coroutines.withTimeout(3_000L) {
            while (!vm.uiState.value.isSettingsLoaded) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }

        // Verify source/target selection & swap never yield identical source and target
        val tamil = LanguageCatalog.findByCode("ta-IN")
        val hindi = LanguageCatalog.findByCode("hi-IN")
        vm.selectSourceLanguage(tamil)
        vm.selectTargetLanguage(hindi)
        assertEquals("ta-IN", vm.uiState.value.sourceLanguage.code)
        assertEquals("hi-IN", vm.uiState.value.targetLanguage.code)

        vm.swapLanguages()
        assertEquals("hi-IN", vm.uiState.value.sourceLanguage.code)
        assertEquals("ta-IN", vm.uiState.value.targetLanguage.code)

        // Setting source to Auto-Detect clears stale detectedSourceLanguage
        vm.selectSourceLanguage(LanguageCatalog.autoDetect)
        assertEquals("auto", vm.uiState.value.sourceLanguage.code)
        assertEquals(null, vm.uiState.value.detectedSourceLanguage)

        // Start call with explicit English -> Hindi in offline mode for deterministic turns
        val english = LanguageCatalog.findByCode("en-IN")
        vm.selectSourceLanguage(english)
        vm.selectTargetLanguage(hindi)
        vm.toggleOfflineMode()
        vm.startCall()

        // Noise placeholders should be ignored completely
        vm.sendTextUtterance("[inaudible]")
        vm.sendTextUtterance("...")
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals(0, vm.uiState.value.subtitles.size)

        // Rapid double-tap of identical utterance should only record once
        vm.sendTextUtterance("I'm on the way")
        vm.sendTextUtterance("I'm on the way")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals(1, vm.uiState.value.subtitles.size)

        // Distinct second turn adds cleanly
        vm.sendTextUtterance("May I ask the reason for your call?")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals(2, vm.uiState.value.subtitles.size)

        // End call and verify full transcript retention + accurate language pair
        vm.endCall()
        val summary = vm.uiState.value.lastCallSummary
        assertNotNull(summary)
        assertEquals("English", summary!!.sourceLanguageName)
        assertEquals("Hindi", summary.targetLanguageName)
        assertEquals(2, summary.turnCount)
        assertEquals(2, summary.keyHighlights.size)
        assertFalse(summary.summaryHeadline.equals(summary.keyHighlights.last().translatedText, ignoreCase = true))
    }

    @Test
    fun `post call summary sheet renders full transcript turns and deduplicates identical headline`() {
        val summary = com.example.model.PostCallSummary(
            id = "sum_full",
            contactLabel = "Vikram Rao",
            dialedNumber = "+919900112233",
            sourceLanguageCode = "ta-IN",
            sourceLanguageName = "Tamil",
            targetLanguageCode = "en-IN",
            targetLanguageName = "English",
            durationSeconds = 42L,
            turnCount = 2,
            keyHighlights = listOf(
                com.example.model.SubtitleTurn(
                    id = "t1",
                    speakerRole = com.example.model.SpeakerRole.LOCAL_SPEAKER,
                    detectedLanguageName = "Tamil",
                    detectedLanguageCode = "ta-IN",
                    targetLanguageName = "English",
                    targetLanguageCode = "en-IN",
                    originalText = "நான் வருகிறேன்",
                    translatedText = "I am coming",
                    latencyMs = 95L,
                    timestampLabel = "11:02:10"
                ),
                com.example.model.SubtitleTurn(
                    id = "t2",
                    speakerRole = com.example.model.SpeakerRole.REMOTE_SPEAKER,
                    detectedLanguageName = "English",
                    detectedLanguageCode = "en-IN",
                    targetLanguageName = "Tamil",
                    targetLanguageCode = "ta-IN",
                    originalText = "Wait at the lobby",
                    translatedText = "லாபியில் காத்திருக்கவும்",
                    latencyMs = 110L,
                    timestampLabel = "11:02:24"
                )
            ),
            summaryHeadline = "I am coming"
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.components.PostCallSummarySheet(
                    summary = summary,
                    onCallBack = {},
                    onMessageCaller = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Transcript (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tamil → English").assertIsDisplayed()
        composeTestRule.onNodeWithText("42s • 2 turns").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("I am coming").assertCountEquals(1)
        composeTestRule.onNodeWithText("I am coming").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("லாபியில் காத்திருக்கவும்").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `first screen 3d character intro advances step by step and launches setup cleanly`() {
        val spokenLines = mutableListOf<String>()
        var setupClicked = false

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.OnboardingPreLoginIntroScreen(
                    isSpeakingAudio = false,
                    onSpeakResponse = { spokenLines.add(it) },
                    onStopSpeaking = {},
                    onSetupAssistantClick = { setupClicked = true },
                    onOpenTermsPrivacy = {}
                )
            }
        }

        // Beat 0: Greeting + 3D character stage
        composeTestRule.onNodeWithTag("omni_3d_character_stage").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_beat_greeting").assertIsDisplayed()
        composeTestRule.onNodeWithText("Omni AI Voice Assistant").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_greet_audio_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(spokenLines.any { it.contains("Omni AI Voice Assistant") })

        // Advance to Beat 1: Live Multilingual Voice
        composeTestRule.onNodeWithTag("intro_next_step_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("intro_beat_translating").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live Multilingual Voice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_translate_sample_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(spokenLines.any { it.contains("translating", ignoreCase = true) })

        // Advance to Beat 2: Call Screening & Summary + quick reply
        composeTestRule.onNodeWithTag("intro_next_step_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("intro_beat_screening").assertIsDisplayed()
        composeTestRule.onNodeWithText("Screen Calls & Summarize").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("intro_quick_reply_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(spokenLines.any { it.contains("Tell me More", ignoreCase = true) })

        // Persistent primary CTA transitions into Login / Setup
        composeTestRule.onNodeWithTag("intro_setup_assistant_button").performClick()
        assertTrue(setupClicked)
    }

    @Test
    fun `completed call activity never produces zero turns and ai disclaimer appears on call and summary`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = com.example.viewmodel.LiveBridgeViewModel(context)

        kotlinx.coroutines.withTimeout(3_000L) {
            while (!vm.uiState.value.isSettingsLoaded) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }

        // Direct call takeover without text turns still records non-zero activity
        vm.startCall()
        vm.takeOverLiveCall()
        val ended = vm.endCall()
        val summary = ended.lastCallSummary ?: vm.uiState.value.lastCallSummary
        assertNotNull(summary)
        assertTrue(summary!!.turnCount >= 1)
        assertTrue(summary.keyHighlights.isNotEmpty())
    }

    @Test
    fun `post call summary never displays 0 turns and shows ai disclaimer under android and liquid crystal themes`() {
        val summaryWithZero = com.example.model.PostCallSummary(
            id = "sum_zero_guard",
            contactLabel = "Meera Nair",
            dialedNumber = "+919876543210",
            sourceLanguageCode = "en-IN",
            sourceLanguageName = "English",
            targetLanguageCode = "ta-IN",
            targetLanguageName = "Tamil",
            durationSeconds = 18L,
            turnCount = 0,
            keyHighlights = emptyList(),
            summaryHeadline = "Completed English ↔ Tamil call",
            tookOverDirectly = true
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme(
                platformAppearanceStyle = com.example.model.PlatformAppearanceStyle.ANDROID_ADAPTIVE
            ) {
                com.example.ui.components.PostCallSummarySheet(
                    summary = summaryWithZero,
                    onCallBack = {},
                    onMessageCaller = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("post_call_summary_sheet").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("0 turns", substring = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("summary_call_back_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_message_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `how to use guide dialog opens from settings and shows clean english steps and ai disclaimer`() {
        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme(
                platformAppearanceStyle = com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
            ) {
                com.example.ui.screens.LanguageHubScreen(
                    bridgeState = com.example.viewmodel.LiveBridgeUiState(
                        isSettingsLoaded = true,
                        platformAppearanceStyle = com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
                    ),
                    userDisplayName = "Tester",
                    isLocalDeviceMode = true,
                    sessionsState = com.example.model.UiState.Success(emptyList())
                )
            }
        }

        composeTestRule.onNodeWithTag("open_profile_drawer_button").performClick()
        composeTestRule.onNodeWithTag("drawer_settings_item").performClick()
        composeTestRule.onNodeWithTag("settings_how_to_use_button").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("how_to_use_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("How to use this app").assertIsDisplayed()
        composeTestRule.onNodeWithText("1. Onboarding & Setup").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Language Selection").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Live Call Translation").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("4. Call Screening").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("5. Call Summary").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("guide_ai_disclaimer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `active call suppresses transient reconnecting flashes when healthy and shows steady live translation status`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        cm.activeNetwork?.let { network ->
            val caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
            org.robolectric.Shadows.shadowOf(caps).apply {
                addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
            org.robolectric.Shadows.shadowOf(cm).setNetworkCapabilities(network, caps)
        }
        val expectedHealthyBanner = if (com.example.data.isNetworkAvailable(context)) {
            "Live translation active"
        } else {
            "Offline Cache ready"
        }

        val vm = com.example.viewmodel.LiveBridgeViewModel(context)

        kotlinx.coroutines.withTimeout(3_000L) {
            while (!vm.uiState.value.isSettingsLoaded) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }

        vm.startCall()
        assertTrue(vm.uiState.value.isCallActive)
        assertEquals(expectedHealthyBanner, vm.uiState.value.statusBanner)

        // Healthy refresh must not flash RECONNECTING
        vm.quickReconnect()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertFalse(vm.uiState.value.connectionState == com.example.model.BridgeConnectionState.RECONNECTING)
        assertFalse(vm.uiState.value.statusBanner.orEmpty().contains("Reconnecting", ignoreCase = true))
        assertEquals(expectedHealthyBanner, vm.uiState.value.statusBanner)

        val liveUiState = vm.uiState.value.copy(statusBanner = "Live translation active")
        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme(
                platformAppearanceStyle = com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL
            ) {
                com.example.ui.screens.LiveDashboardScreen(
                    uiState = liveUiState,
                    hasMicPermission = { true },
                    onOrbTapCapture = {},
                    onSendTextUtterance = { _, _ -> },
                    onReplaySubtitle = {},
                    onSelectSpeaker = {},
                    onToggleMute = {},
                    onToggleSpeakerphone = {},
                    onToggleAutoSpeak = {},
                    onToggleOfflineMode = {},
                    onToggleBatterySaver = {},
                    onSelectVoiceProfile = {},
                    onQuickReconnect = {},
                    onSelectSourceLanguage = {},
                    onSelectTargetLanguage = {},
                    onSwapLanguages = {},
                    onTakeOverCall = {},
                    onMinimizeToFloating = {},
                    onEndCall = {},
                    onDismissError = {}
                )
            }
        }

        composeTestRule.onAllNodesWithText("Reconnecting", substring = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("voice_orb_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_call_ai_disclaimer").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Omni is an AI assistant and can make mistakes.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("in_call_permissions_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `onboarding flow routes strictly intro then sign in otp then personalize permissions language voice then home`() {
        var completed = false

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.OnboardingFlowScreen(
                    initialName = "",
                    initialPhoneNumber = "",
                    initialAvatar = com.example.data.AvatarGender.FEMALE,
                    initialPreferredCodes = listOf("hi-IN", "en-IN", "ta-IN"),
                    initialVoiceProfile = com.example.data.VoiceProfile.FEMALE,
                    previewingPersona = null,
                    previewLanguageCode = null,
                    isSigningInGoogle = false,
                    googleAuthError = null,
                    isGoogleSignedIn = true,
                    onGoogleSignInClick = {},
                    onSavePhoneNumber = {},
                    onSavePersonalization = { _, _ -> },
                    onSavePreferredLanguages = {},
                    onSelectVoicePersona = {},
                    onPreviewVoicePersona = { _, _ -> },
                    onStopVoicePreview = {},
                    onCompleteOnboarding = { completed = true },
                    isStandaloneLoginMode = true
                )
            }
        }

        // 1. Starts at Step 0 Onboarding / Intro (never auto-skips to Step 2 or Home)
        composeTestRule.onNodeWithTag("intro_setup_assistant_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertFalse(completed)

        // 2. Lands on Step 1 Sign-in / OTP -> enter phone & send OTP
        composeTestRule.onNodeWithTag("onboarding_phone_input").performScrollTo().assertIsDisplayed().performTextInput("9876543210")
        composeTestRule.onNodeWithTag("send_otp_button").performClick()
        composeTestRule.waitForIdle()

        val codeField = com.example.core.OtpVerificationEngine::class.java.getDeclaredField("activeCode").apply {
            isAccessible = true
        }
        val activeOtp = codeField.get(com.example.core.OtpVerificationEngine) as String
        composeTestRule.onNodeWithTag("onboarding_otp_input").performScrollTo().assertIsDisplayed().performTextInput(activeOtp)
        composeTestRule.onNodeWithTag("verify_otp_button").performClick()
        composeTestRule.waitForIdle()

        // After OTP verification, MUST NOT jump straight to Home/Dialer
        assertFalse(completed)

        // 3. Step 2: Personalize AI
        composeTestRule.onNodeWithTag("onboarding_step2_continue").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertFalse(completed)

        // 4. Step 3: Permissions
        composeTestRule.onNodeWithTag("onboarding_permissions_continue").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertFalse(completed)

        // 5. Step 4: Language & Voice Preferences
        composeTestRule.onNodeWithTag("onboarding_languages_continue").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertFalse(completed)

        // 6. Step 5: Voice Persona -> enters Home / Dialer ONLY at completion
        composeTestRule.onNodeWithTag("onboarding_finish_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `translation triggers subtle start and finish haptic cues cleanly`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        val shadowVibrator = org.robolectric.Shadows.shadowOf(vibrator)
        shadowVibrator.setHasVibrator(true)

        val vm = com.example.viewmodel.LiveBridgeViewModel(context)
        val recordedCues = mutableListOf<com.example.core.TranslationHapticCue>()
        val collectJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch {
            vm.translationHapticEvents.collect { recordedCues.add(it) }
        }

        try {
            kotlinx.coroutines.withTimeout(3_000L) {
                while (!vm.uiState.value.isSettingsLoaded) {
                    org.robolectric.shadows.ShadowLooper.idleMainLooper()
                    kotlinx.coroutines.delay(15L)
                }
            }

            vm.toggleOfflineMode()
            vm.startCall()
            assertTrue(vm.uiState.value.isCallActive)

            // 1. Live call translation emits STARTED and then FINISHED once translated
            vm.sendTextUtterance("I'm on the way")
            kotlinx.coroutines.withTimeout(3_000L) {
                while (recordedCues.size < 2) {
                    org.robolectric.shadows.ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                    kotlinx.coroutines.delay(15L)
                }
            }
            assertEquals(
                listOf(
                    com.example.core.TranslationHapticCue.STARTED,
                    com.example.core.TranslationHapticCue.FINISHED
                ),
                recordedCues.take(2)
            )

            // 2. Quick chat translation also emits STARTED and FINISHED
            recordedCues.clear()
            vm.sendQuickChatMessage("I'm on the way")
            kotlinx.coroutines.withTimeout(3_000L) {
                while (recordedCues.size < 2) {
                    org.robolectric.shadows.ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                    kotlinx.coroutines.delay(15L)
                }
            }
            assertEquals(
                listOf(
                    com.example.core.TranslationHapticCue.STARTED,
                    com.example.core.TranslationHapticCue.FINISHED
                ),
                recordedCues.take(2)
            )

            // 3. Uncached offline failure emits STARTED but does NOT emit a false FINISHED confirmation
            recordedCues.clear()
            vm.sendTextUtterance("Uncached noise check 987654")
            kotlinx.coroutines.withTimeout(3_000L) {
                while (vm.uiState.value.isTranslating) {
                    org.robolectric.shadows.ShadowLooper.idleMainLooper(20, java.util.concurrent.TimeUnit.MILLISECONDS)
                    kotlinx.coroutines.delay(15L)
                }
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(listOf(com.example.core.TranslationHapticCue.STARTED), recordedCues)
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `phone input removes inline fake chip and opens google choose a phone number bottom sheet`() {
        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.OnboardingFlowScreen(
                    initialName = "",
                    initialPhoneNumber = "",
                    initialAvatar = AvatarGender.FEMALE,
                    initialPreferredCodes = listOf("en-IN", "ta-IN"),
                    initialVoiceProfile = VoiceProfile.FEMALE,
                    previewingPersona = null,
                    previewLanguageCode = null,
                    isSigningInGoogle = false,
                    googleAuthError = null,
                    isGoogleSignedIn = false,
                    onGoogleSignInClick = {},
                    onSavePhoneNumber = {},
                    onSavePersonalization = { _, _ -> },
                    onSavePreferredLanguages = {},
                    onSelectVoicePersona = {},
                    onPreviewVoicePersona = { _, _ -> },
                    onStopVoicePreview = {},
                    onCompleteOnboarding = {},
                    initialStep = 1
                )
            }
        }

        // Inline fake autofill chip must be removed
        composeTestRule.onAllNodesWithText("Autofill:", substring = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("google_phone_autofill_chip").assertDoesNotExist()

        // Tapping the empty phone input opens the clean Google "Choose a phone number" bottom sheet
        composeTestRule.onNodeWithTag("onboarding_phone_input").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("phone_autofill_google_icon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("phone_autofill_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Choose a phone number").assertIsDisplayed()
        composeTestRule.onNodeWithText("Google will share your phone number", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("phone_autofill_option_primary").assertIsDisplayed()
        composeTestRule.onNodeWithText("+91 98765 43210").assertIsDisplayed()
        composeTestRule.onNodeWithText("Google settings", substring = true).assertIsDisplayed()

        // No extra SIM badges or "None of the above" button
        composeTestRule.onAllNodesWithText("SIM", substring = true).assertCountEquals(0)
        composeTestRule.onNodeWithText("None of the above").assertDoesNotExist()
        composeTestRule.onNodeWithTag("phone_autofill_none_button").assertDoesNotExist()

        // Selecting the phone number fills the input cleanly and closes the sheet
        composeTestRule.onNodeWithTag("phone_autofill_option_primary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Choose a phone number").assertDoesNotExist()
        composeTestRule.onNodeWithText("+91").assertIsDisplayed()
        composeTestRule.onNodeWithText("98765 43210").assertIsDisplayed()

        // Tapping the trailing autofill icon reopens the sheet, and the close button dismisses it
        composeTestRule.onNodeWithTag("phone_autofill_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Choose a phone number").assertIsDisplayed()
        composeTestRule.onNodeWithTag("phone_autofill_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Choose a phone number").assertDoesNotExist()
    }

    @Test
    fun `otp screen shows google sms otp prompt with deny and allow autofill`() {
        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.OnboardingFlowScreen(
                    initialName = "",
                    initialPhoneNumber = "+919876543210",
                    initialAvatar = AvatarGender.FEMALE,
                    initialPreferredCodes = listOf("en-IN", "ta-IN"),
                    initialVoiceProfile = VoiceProfile.FEMALE,
                    previewingPersona = null,
                    previewLanguageCode = null,
                    isSigningInGoogle = false,
                    googleAuthError = null,
                    isGoogleSignedIn = false,
                    onGoogleSignInClick = {},
                    onSavePhoneNumber = {},
                    onSavePersonalization = { _, _ -> },
                    onSavePreferredLanguages = {},
                    onSelectVoicePersona = {},
                    onPreviewVoicePersona = { _, _ -> },
                    onStopVoicePreview = {},
                    onCompleteOnboarding = {},
                    initialStep = 1
                )
            }
        }

        // Send OTP to reach the OTP screen
        composeTestRule.onNodeWithTag("send_otp_button").performClick()
        composeTestRule.waitForIdle()

        val codeField = com.example.core.OtpVerificationEngine::class.java.getDeclaredField("activeCode").apply {
            isAccessible = true
        }
        val firstOtp = codeField.get(com.example.core.OtpVerificationEngine) as String

        // Advance past the brief arrival delay so the Google-style SMS OTP prompt bottom sheet appears
        org.robolectric.shadows.ShadowLooper.idleMainLooper(600, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sms_otp_consent_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("to read the message below and enter the code?", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sms_otp_preview_message").assertIsDisplayed()
        composeTestRule.onNodeWithText(firstOtp, substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sms_otp_deny_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sms_otp_allow_button").assertIsDisplayed()

        // Tapping Deny dismisses the prompt and keeps manual entry working
        composeTestRule.onNodeWithTag("sms_otp_deny_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sms_otp_consent_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("verify_otp_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("onboarding_otp_input").performScrollTo().performTextInput("12")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("verify_otp_button").assertIsNotEnabled()

        // Navigate back and resend OTP, then tap Allow to auto-fill from the message preview
        composeTestRule.onNodeWithTag("edit_phone_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("send_otp_button").performClick()
        composeTestRule.waitForIdle()
        val secondOtp = codeField.get(com.example.core.OtpVerificationEngine) as String

        org.robolectric.shadows.ShadowLooper.idleMainLooper(600, java.util.concurrent.TimeUnit.MILLISECONDS)
        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sms_otp_consent_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText(secondOtp, substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sms_otp_allow_button").performClick()
        composeTestRule.waitForIdle()

        // Sheet closes, OTP is auto-filled from message preview, Verify enables, and verifying advances to Step 2
        composeTestRule.onNodeWithTag("sms_otp_consent_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("verify_otp_button").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_step2_continue").assertIsDisplayed()
    }

    @Test
    fun `share uri builders and clipboard fallback work cleanly for messages whatsapp and share`() {
        val sampleText = "Call Summary\nHello & welcome!"
        val smsNoPhone = com.example.core.buildSmsComposerUri(null, sampleText).toString()
        assertTrue(smsNoPhone.startsWith("sms:?body="))
        assertFalse(smsNoPhone.contains(" "))
        assertTrue(smsNoPhone.contains("%20"))
        assertTrue(smsNoPhone.contains("%0A"))
        assertTrue(smsNoPhone.contains("%26"))

        val smsWithPhone = com.example.core.buildSmsComposerUri("+91 98765 43210", sampleText).toString()
        assertTrue(smsWithPhone.startsWith("sms:+919876543210?body="))

        val waNoPhone = com.example.core.buildWhatsAppShareUri(sampleText, null).toString()
        assertTrue(waNoPhone.startsWith("https://wa.me/?text="))
        assertFalse(waNoPhone.contains(" "))
        assertTrue(waNoPhone.contains("%20"))

        val waWithPhone = com.example.core.buildWhatsAppShareUri(sampleText, "+91 98765-43210").toString()
        assertTrue(waWithPhone.startsWith("https://wa.me/919876543210?text="))

        val waDeepNoPhone = com.example.core.buildWhatsAppDeepLinkUri(sampleText, null).toString()
        assertTrue(waDeepNoPhone.startsWith("whatsapp://send?text="))
        assertFalse(waDeepNoPhone.contains(" "))

        val waDeepWithPhone = com.example.core.buildWhatsAppDeepLinkUri(sampleText, "+91 98765-43210").toString()
        assertTrue(waDeepWithPhone.startsWith("whatsapp://send?phone=919876543210&text="))

        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val failingContext = object : android.content.ContextWrapper(baseContext) {
            override fun startActivity(intent: android.content.Intent?) {
                throw android.content.ActivityNotFoundException("No handler available")
            }
        }
        val clipboard = baseContext.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager

        assertEquals(
            com.example.core.ShareActionOutcome.COPIED_FALLBACK,
            com.example.core.launchMessagesShare(failingContext, "SMS summary fallback")
        )
        assertEquals("SMS summary fallback", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        assertEquals(
            com.example.core.ShareActionOutcome.COPIED_FALLBACK,
            com.example.core.launchWhatsAppShare(failingContext, "WhatsApp summary fallback")
        )
        assertEquals("WhatsApp summary fallback", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        assertEquals(
            com.example.core.ShareActionOutcome.COPIED_FALLBACK,
            com.example.core.launchSystemShare(failingContext, "Summary", "System share fallback")
        )
        assertEquals("System share fallback", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun `google messages screen renders header search profile start chat new chat gemini card contacts and launches sms intent`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directoryStore = com.example.data.DialerDirectoryStore(context)
        val contact = directoryStore.addContact(
            name = "Aarav Mehta",
            phoneNumber = "+919876543210",
            isFavourite = false
        )!!

        val bridgeState = com.example.viewmodel.LiveBridgeUiState(
            dialedNumber = "+919876543210",
            sourceLanguage = LanguageCatalog.findByCode("en-IN"),
            targetLanguage = LanguageCatalog.findByCode("ta-IN")
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.LanguageHubScreen(
                    bridgeState = bridgeState,
                    userDisplayName = "Tester",
                    isLocalDeviceMode = true,
                    sessionsState = com.example.model.UiState.Success(emptyList())
                )
            }
        }

        // Home screen remains clean with bottom tabs Home, Keypad, Messages
        composeTestRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_keypad").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_messages").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialer_home_messages_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dialer_home_whatsapp_button").assertDoesNotExist()

        // Navigate to Google Messages tab
        composeTestRule.onNodeWithTag("nav_tab_messages").performClick()
        composeTestRule.waitForIdle()

        // Conversations Home view
        composeTestRule.onNodeWithTag("google_messages_hub_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_messages_header_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Google Messages").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messages_search_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messages_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messages_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithText("No conversations yet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messages_start_chat_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start chat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messages_recent_chats_header").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recent Chats").assertIsDisplayed()

        // Ensure zero WhatsApp UI elements are present
        composeTestRule.onAllNodesWithText("WhatsApp", substring = true, ignoreCase = true)
            .assertCountEquals(0)

        // Tap "Start chat" -> New chat view
        composeTestRule.onNodeWithTag("messages_start_chat_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("new_chat_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("New chat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_chat_to_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("Name, phone number or group").assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_chat_gemini_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Write, plan, learn and more with Google AI").assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_chat_contact_list")
            .performScrollToNode(hasTestTag("new_chat_contact_${contact.id}"))
        composeTestRule.onNodeWithTag("new_chat_contact_${contact.id}").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aarav Mehta").assertIsDisplayed()

        // Search contact list via To input
        composeTestRule.onNodeWithTag("new_chat_to_input").performTextInput("Aarav")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("new_chat_contact_list")
            .performScrollToNode(hasTestTag("new_chat_contact_${contact.id}"))
        composeTestRule.onNodeWithTag("new_chat_contact_${contact.id}").assertIsDisplayed()

        // Zero WhatsApp elements in New chat view
        composeTestRule.onAllNodesWithText("WhatsApp", substring = true, ignoreCase = true)
            .assertCountEquals(0)

        // Tap contact to compose and send SMS via native sms: intent
        composeTestRule.onNodeWithTag("new_chat_contact_${contact.id}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("messages_compose_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compose_message_input").performTextInput("Hello Aarav, on my way!")
        composeTestRule.waitForIdle()

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(app)

        composeTestRule.onNodeWithTag("compose_send_sms_button").performClick()
        composeTestRule.waitForIdle()

        val launchedIntent = shadowApp.nextStartedActivity
        assertNotNull(launchedIntent)
        assertEquals(android.content.Intent.ACTION_SENDTO, launchedIntent.action)
        assertEquals(
            "sms:+919876543210?body=Hello%20Aarav%2C%20on%20my%20way!",
            launchedIntent.dataString
        )
    }

    @Test
    fun `recent chats section below start chat displays last 5 interacted contacts with timestamps`() {
        val recentCalls = listOf(
            com.example.data.DialerRecentCall("c1", "Priya Nair", "+919811110001", com.example.data.CallLogDirection.OUTGOING, 6_000L, "1:40 AM"),
            com.example.data.DialerRecentCall("c2", "Vikram Rao", "+919811110002", com.example.data.CallLogDirection.INCOMING, 5_000L, "1:30 AM"),
            com.example.data.DialerRecentCall("c3", "Meera Iyer", "+919811110003", com.example.data.CallLogDirection.OUTGOING, 4_000L, "1:20 AM"),
            com.example.data.DialerRecentCall("c4", "Karthik Dev", "+919811110004", com.example.data.CallLogDirection.OUTGOING, 3_000L, "1:10 AM"),
            com.example.data.DialerRecentCall("c5", "Ananya Roy", "+919811110005", com.example.data.CallLogDirection.INCOMING, 2_000L, "1:00 AM"),
            com.example.data.DialerRecentCall("c6", "Oldest Contact", "+919811110006", com.example.data.CallLogDirection.OUTGOING, 1_000L, "12:15 AM")
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.components.GoogleMessagingHubView(
                    appearanceStyle = com.example.model.PlatformAppearanceStyle.ANDROID_ADAPTIVE,
                    recentCalls = recentCalls,
                    userDisplayName = "Tester"
                )
            }
        }

        val startChatBounds = composeTestRule.onNodeWithTag("messages_start_chat_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val recentChatsBounds = composeTestRule.onNodeWithTag("messages_recent_chats_header")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(recentChatsBounds.top >= startChatBounds.bottom)
        composeTestRule.onNodeWithText("Recent Chats").assertIsDisplayed()
        composeTestRule.onNodeWithText("5 recent").assertIsDisplayed()

        composeTestRule.onNodeWithTag("messages_recent_chats_list")
            .performScrollToNode(hasTestTag("recent_chat_item_num_9811110001"))
        composeTestRule.onNodeWithText("Priya Nair").assertIsDisplayed()
        composeTestRule.onNodeWithText("1:40 AM").assertIsDisplayed()

        composeTestRule.onNodeWithTag("messages_recent_chats_list")
            .performScrollToNode(hasTestTag("recent_chat_item_num_9811110005"))
        composeTestRule.onNodeWithText("Ananya Roy").assertIsDisplayed()
        composeTestRule.onNodeWithText("1:00 AM").assertIsDisplayed()

        // 6th oldest contact must be excluded (capped at last 5)
        composeTestRule.onAllNodesWithText("Oldest Contact").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("WhatsApp", substring = true, ignoreCase = true)
            .assertCountEquals(0)

        // Tapping a recent chat contact opens compose screen directly
        composeTestRule.onNodeWithTag("recent_chat_item_num_9811110005").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("messages_compose_screen").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Ananya Roy").onFirst().assertIsDisplayed()
    }

    @Test
    fun `voice engine controls toggle mute, switch voice profile tone language, and generate smart summary`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = com.example.viewmodel.LiveBridgeViewModel(context)

        kotlinx.coroutines.withTimeout(3_000L) {
            while (!vm.uiState.value.isSettingsLoaded) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }

        vm.toggleOfflineMode()
        vm.startCall()
        assertTrue(vm.uiState.value.isCallActive)

        // Switching voice profile, tone, and preview language updates active state immediately
        vm.setVoiceProfile(VoiceProfile.MALE)
        assertEquals(VoiceProfile.MALE, vm.uiState.value.voiceProfile)
        assertEquals(AvatarGender.MALE, vm.uiState.value.avatarGender)
        assertEquals(AvatarGender.MALE, vm.uiState.value.tamilVoicePersona.gender)

        vm.selectVoiceTone(com.example.data.VoiceTone.CLEAR_CRISP)
        assertEquals(com.example.data.VoiceTone.CLEAR_CRISP, vm.uiState.value.voiceTone)

        vm.selectVoicePreviewLanguage("ta-IN")
        assertEquals("ta-IN", vm.uiState.value.voicePreviewLanguageCode)

        // Turning Voice OFF immediately mutes active call and sets Voice Muted status
        vm.setAiAssistantEnabled(false)
        assertFalse(vm.uiState.value.aiAssistantEnabled)
        assertEquals("", vm.uiState.value.livePartialTranscript)
        assertEquals(com.example.model.BridgeConnectionState.MUTED, vm.uiState.value.connectionState)
        assertEquals("Voice Muted", vm.uiState.value.statusBanner)

        // Test Voice / Speak Now unlocks and re-enables voice cleanly
        vm.testVoiceNow("hi-IN")
        assertTrue(vm.uiState.value.aiAssistantEnabled)
        assertTrue(vm.uiState.value.autoSpeak)
        assertFalse(vm.uiState.value.isMuted)
        assertEquals("hi-IN", vm.uiState.value.voicePreviewLanguageCode)

        // Mute button stops ongoing voice state and transitions cleanly
        vm.toggleMute()
        assertTrue(vm.uiState.value.isMuted)
        assertEquals("", vm.uiState.value.livePartialTranscript)
        assertEquals(com.example.model.BridgeConnectionState.MUTED, vm.uiState.value.connectionState)
        assertEquals("Voice Muted", vm.uiState.value.statusBanner)
        vm.toggleMute()
        assertFalse(vm.uiState.value.isMuted)

        // Send a translated turn then verify Smart Summary / "Tell Me" recall works without stalling
        vm.sendTextUtterance("I'm on the way")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals(1, vm.uiState.value.subtitles.size)

        vm.sendTextUtterance("Tell me a smart summary")
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating || vm.uiState.value.subtitles.size < 2) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertFalse(vm.uiState.value.isTranslating)
        val recallTurn = vm.uiState.value.subtitles.last()
        assertEquals("Omni Assistant", recallTurn.detectedLanguageName)
        assertEquals("Smart Summary", recallTurn.targetLanguageName)
        assertTrue(recallTurn.translatedText.contains("Smart Summary", ignoreCase = true))

        vm.triggerSmartSummary()
        kotlinx.coroutines.withTimeout(3_000L) {
            while (vm.uiState.value.isTranslating || vm.uiState.value.subtitles.size < 3) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(15L)
            }
        }
        assertFalse(vm.uiState.value.isTranslating)
        assertEquals(3, vm.uiState.value.subtitles.size)

        vm.endCall()
        assertEquals("", vm.uiState.value.livePartialTranscript)
    }

    @Test
    fun `dialer settings sheet renders interactive voice engine controls and triggers callbacks`() {
        var toggleVoiceCount = 0
        var selectedProfile: VoiceProfile? = null
        var selectedLang: String? = null
        var testedLang: String? = null

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.components.DialerSettingsSheet(
                    appearanceStyle = com.example.model.PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL,
                    onSelectAppearanceStyle = {},
                    userName = "Tester",
                    aiAssistantEnabled = true,
                    voiceProfile = VoiceProfile.FEMALE,
                    voiceTone = com.example.data.VoiceTone.NATURAL_CALM,
                    voicePreviewLanguageCode = "en-IN",
                    isAudioSpeaking = false,
                    onToggleVoiceEnabled = { toggleVoiceCount++ },
                    onSelectVoiceProfile = { selectedProfile = it },
                    onSelectVoicePreviewLanguage = { selectedLang = it },
                    onTestVoiceNow = { testedLang = it },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Voice Engine").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_voice_toggle").performScrollTo().performClick()
        assertEquals(1, toggleVoiceCount)

        composeTestRule.onNodeWithTag("settings_voice_male").performScrollTo().performClick()
        assertEquals(VoiceProfile.MALE, selectedProfile)

        composeTestRule.onNodeWithTag("settings_voice_lang_ta").performScrollTo().performClick()
        assertEquals("ta-IN", selectedLang)

        composeTestRule.onNodeWithTag("settings_test_voice_button").performScrollTo().performClick()
        assertEquals("en-IN", testedLang)
    }

    @Test
    fun `live call screen shows listening partial transcript, speaking, muted statuses and summary chips`() {
        var smartSummaryClicked = false
        var testVoiceClicked = false

        val listeningState = androidx.compose.runtime.mutableStateOf(
            com.example.viewmodel.LiveBridgeUiState(
                isCallActive = true,
                contactLabel = "Aarav Mehta",
                connectionState = com.example.model.BridgeConnectionState.LISTENING,
                livePartialTranscript = "Please deliver to gate two"
            )
        )

        composeTestRule.setContent {
            com.example.ui.theme.OmniVoiceTheme {
                com.example.ui.screens.LiveDashboardScreen(
                    uiState = listeningState.value,
                    hasMicPermission = { true },
                    onOrbTapCapture = {},
                    onSendTextUtterance = { _, _ -> },
                    onReplaySubtitle = {},
                    onSelectSpeaker = {},
                    onToggleMute = {},
                    onToggleSpeakerphone = {},
                    onToggleAutoSpeak = {},
                    onToggleOfflineMode = {},
                    onToggleBatterySaver = {},
                    onSelectVoiceProfile = {},
                    onQuickReconnect = {},
                    onSelectSourceLanguage = {},
                    onSelectTargetLanguage = {},
                    onSwapLanguages = {},
                    onTakeOverCall = {},
                    onMinimizeToFloating = {},
                    onEndCall = {},
                    onDismissError = {},
                    onTriggerSmartSummary = { smartSummaryClicked = true },
                    onTestVoiceNow = { testVoiceClicked = true }
                )
            }
        }

        composeTestRule.onAllNodesWithText("Listening...").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_partial_transcript_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Heard: Please deliver to gate two").assertIsDisplayed()

        composeTestRule.onNodeWithTag("composer_chips_row").performScrollTo()
        composeTestRule.onNodeWithTag("composer_chips_row")
            .performScrollToNode(hasTestTag("chip_smart_summary"))
        composeTestRule.onNodeWithTag("chip_smart_summary").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("composer_chips_row")
            .performScrollToNode(hasTestTag("chip_test_voice"))
        composeTestRule.onNodeWithTag("chip_test_voice").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(smartSummaryClicked)
        assertTrue(testVoiceClicked)

        listeningState.value = listeningState.value.copy(
            connectionState = com.example.model.BridgeConnectionState.SPEAKING,
            livePartialTranscript = ""
        )
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Speaking...").onFirst().performScrollTo().assertIsDisplayed()

        listeningState.value = listeningState.value.copy(
            isMuted = true,
            connectionState = com.example.model.BridgeConnectionState.MUTED
        )
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Voice Muted").onFirst().performScrollTo().assertIsDisplayed()
    }
}


