package com.example.core

import com.example.BuildConfig

/**
 * Centralized brand configuration for the application.
 * Edit [APP_NAME] here (keeping strings.xml and metadata.json aligned) to rebrand cleanly.
 */
object BrandConfig {
    const val APP_NAME: String = "Omni AI Voice Assistant"
    const val TAGLINE: String = "Universal Real-Time Voice & AI Ecosystem"
    val VERSION_STAMP: String
        get() = "$APP_NAME • v${BuildConfig.VERSION_NAME}"
}
