package com.example.core

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

enum class RealEstateTemplateType(val label: String) {
    INQUIRY_BROCHURE("Property Inquiry & Brochure"),
    SITE_VISIT_CONFIRM("Site Visit Confirm"),
    CALL_SUMMARY("Call Summary")
}

data class RealEstatePropertyModel(
    val projectName: String,
    val location: String,
    val bhkOptions: String,
    val startingPrice: String,
    val reraId: String,
    val agentName: String,
    val agentPhone: String,
    val visitDateSlot: String = "Tomorrow, 11:00 AM",
    val mapsUrl: String = "https://maps.google.com/?q=Real+Estate+Project"
)

/**
 * Generates multilingual templates (English, Tamil, Hindi) for Google Messages (SMS / RCS)
 * and builds Google RCS Business Messaging (RBM) REST payloads without hardcoded secrets.
 */
object RealEstateMessagingEngine {

    /**
     * Normalizes an input phone string into clean local 10-digit Indian display digits
     * when prefixed with +91 / 91 / 0, or keeps raw digits for editing.
     */
    fun extractLocalPhoneDigits(rawInput: String): String {
        val digits = rawInput.filter { it.isDigit() }
        return when {
            digits.length > 10 && digits.startsWith("91") -> digits.removePrefix("91").take(12)
            digits.length == 11 && digits.startsWith("0") -> digits.removePrefix("0")
            else -> digits.take(15)
        }
    }

    /**
     * Formats recipient phone for Google Messages `sms:+91<number>` intent.
     */
    fun formatIndiaRecipientForSms(localOrFullInput: String): String? {
        val trimmed = localOrFullInput.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("+") && !trimmed.startsWith("+91")) {
            val cleaned = trimmed.filter { it.isDigit() || it == '+' }
            return cleaned.takeIf { it.length > 1 }
        }
        val localDigits = extractLocalPhoneDigits(trimmed)
        return if (localDigits.isNotEmpty()) "+91$localDigits" else null
    }

    fun generateMessageText(
        property: RealEstatePropertyModel,
        templateType: RealEstateTemplateType,
        languageCode: String,
        callSummaryText: String = ""
    ): String {
        return when (languageCode.lowercase()) {
            "ta" -> generateTamilText(property, templateType, callSummaryText)
            "hi" -> generateHindiText(property, templateType, callSummaryText)
            else -> generateEnglishText(property, templateType, callSummaryText)
        }
    }

    private fun generateEnglishText(
        p: RealEstatePropertyModel,
        t: RealEstateTemplateType,
        callSummaryText: String
    ): String {
        return when (t) {
            RealEstateTemplateType.INQUIRY_BROCHURE -> buildString {
                appendLine("${p.projectName}")
                appendLine("Location: ${p.location}")
                appendLine("Configurations: ${p.bhkOptions}")
                appendLine("Starting Price: ${p.startingPrice}")
                appendLine("RERA ID: ${p.reraId}")
                appendLine()
                appendLine("Reply to schedule a site visit or request the official floor plan & brochure.")
            }.trim()

            RealEstateTemplateType.SITE_VISIT_CONFIRM -> buildString {
                appendLine("Site Visit Confirmed - ${p.projectName}")
                appendLine("Agent: ${p.agentName} (${p.agentPhone})")
                appendLine("Time Slot: ${p.visitDateSlot}")
                appendLine("Google Maps Pin: ${p.mapsUrl}")
                appendLine()
                appendLine("We look forward to hosting your visit!")
            }.trim()

            RealEstateTemplateType.CALL_SUMMARY -> {
                val customSummary = callSummaryText.trim()
                if (customSummary.isNotEmpty()) {
                    buildString {
                        appendLine("Call Summary - ${BrandConfig.APP_NAME}")
                        appendLine(customSummary)
                        appendLine()
                        appendLine("Advisor: ${p.agentName} (${p.agentPhone})")
                    }.trim()
                } else {
                    buildString {
                        appendLine("Call Summary - ${p.projectName}")
                        appendLine("Shortlisted units, flexible payment plan & EMI highlights are ready.")
                        appendLine("Advisor: ${p.agentName} (${p.agentPhone})")
                        appendLine()
                        appendLine("Reply here if you would like a quick callback.")
                    }.trim()
                }
            }
        }
    }

    private fun generateTamilText(
        p: RealEstatePropertyModel,
        t: RealEstateTemplateType,
        callSummaryText: String
    ): String {
        return when (t) {
            RealEstateTemplateType.INQUIRY_BROCHURE -> buildString {
                appendLine("${p.projectName}")
                appendLine("இடம்: ${p.location}")
                appendLine("அமைப்பு: ${p.bhkOptions}")
                appendLine("தொடக்க விலை: ${p.startingPrice}")
                appendLine("RERA எண்: ${p.reraId}")
                appendLine()
                appendLine("நேரில் பார்வையிட அல்லது விளக்கப் புத்தகத்தைப் பெற பதிலளிக்கவும்.")
            }.trim()

            RealEstateTemplateType.SITE_VISIT_CONFIRM -> buildString {
                appendLine("களப் பார்வை உறுதிப்படுத்தப்பட்டது - ${p.projectName}")
                appendLine("முகவர்: ${p.agentName} (${p.agentPhone})")
                appendLine("நேரம்: ${p.visitDateSlot}")
                appendLine("Google Maps: ${p.mapsUrl}")
            }.trim()

            RealEstateTemplateType.CALL_SUMMARY -> buildString {
                appendLine("அழைப்புச் சுருக்கம் - ${p.projectName}")
                if (callSummaryText.isNotBlank()) {
                    appendLine(callSummaryText.trim())
                } else {
                    appendLine("தேர்ந்தெடுக்கப்பட்ட வீடுகள் மற்றும் EMI தவணை விவரங்கள் தயாராக உள்ளன.")
                }
                appendLine("முகவர்: ${p.agentName} (${p.agentPhone})")
            }.trim()
        }
    }

    private fun generateHindiText(
        p: RealEstatePropertyModel,
        t: RealEstateTemplateType,
        callSummaryText: String
    ): String {
        return when (t) {
            RealEstateTemplateType.INQUIRY_BROCHURE -> buildString {
                appendLine("${p.projectName}")
                appendLine("स्थान: ${p.location}")
                appendLine("कॉन्फ़िगरेशन: ${p.bhkOptions}")
                appendLine("शुरुआती कीमत: ${p.startingPrice}")
                appendLine("RERA आईडी: ${p.reraId}")
                appendLine()
                appendLine("साइट विजिट बुक करने या आधिकारिक ब्रोशर मंगाने के लिए उत्तर दें।")
            }.trim()

            RealEstateTemplateType.SITE_VISIT_CONFIRM -> buildString {
                appendLine("साइट विजिट कन्फर्म - ${p.projectName}")
                appendLine("एजेंट: ${p.agentName} (${p.agentPhone})")
                appendLine("समय: ${p.visitDateSlot}")
                appendLine("Google Maps: ${p.mapsUrl}")
            }.trim()

            RealEstateTemplateType.CALL_SUMMARY -> buildString {
                appendLine("कॉल सारांश - ${p.projectName}")
                if (callSummaryText.isNotBlank()) {
                    appendLine(callSummaryText.trim())
                } else {
                    appendLine("शॉर्टलिस्ट किए गए यूनिट और आसान ईएमआई विकल्प तैयार हैं।")
                }
                appendLine("एजेंट: ${p.agentName} (${p.agentPhone})")
            }.trim()
        }
    }

    /**
     * Builds Google RCS Business Messaging (RBM) REST API JSON payload structure
     * with rich card content and suggested actions ("Schedule Site Visit", "Request Floor Plan", "Call Agent").
     */
    fun buildRbmJsonPayload(
        recipientPhone: String,
        property: RealEstatePropertyModel,
        templateType: RealEstateTemplateType,
        languageCode: String = "en"
    ): String {
        val messageText = generateMessageText(property, templateType, languageCode)
        val root = JSONObject().apply {
            put("channel", "rcs_business_messaging")
            put("recipientId", recipientPhone)
            put("contentMessage", JSONObject().apply {
                put("text", messageText)
                put("richCard", JSONObject().apply {
                    put("standaloneCard", JSONObject().apply {
                        put("cardOrientation", "VERTICAL")
                        put("cardContent", JSONObject().apply {
                            put("title", property.projectName)
                            put("description", "${property.location} • ${property.startingPrice} • RERA: ${property.reraId}")
                        })
                    })
                })
                put("suggestions", JSONArray().apply {
                    put(JSONObject().apply {
                        put("reply", JSONObject().apply {
                            put("text", "Schedule Site Visit")
                            put("postbackData", "action_site_visit_${property.projectName}")
                        })
                    })
                    put(JSONObject().apply {
                        put("reply", JSONObject().apply {
                            put("text", "Request Floor Plan")
                            put("postbackData", "action_floor_plan_${property.projectName}")
                        })
                    })
                    put(JSONObject().apply {
                        put("action", JSONObject().apply {
                            put("text", "Call Agent (${property.agentName})")
                            put("postbackData", "action_call_agent")
                            put("dialAction", JSONObject().apply {
                                put("phoneNumber", property.agentPhone)
                            })
                        })
                    })
                })
            })
        }
        return root.toString(2)
    }

    fun launchRealEstateSms(
        context: Context,
        recipientPhone: String,
        messageBody: String
    ): ShareActionOutcome {
        val formattedRecipient = formatIndiaRecipientForSms(recipientPhone)
        return launchMessagesShare(
            context = context,
            messageBody = messageBody,
            recipientPhone = formattedRecipient
        )
    }
}
