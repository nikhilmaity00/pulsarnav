package com.pulsarnav.app.data

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Manages PulsarNav's per-app display language using AndroidX AppCompat locales
 * (Android 13+ system per-app language integration + Android 8-12 automatic persistence).
 */
object AppLanguageManager {

    const val LANG_SYSTEM = "system"
    const val LANG_EN = "en"
    const val LANG_PT_BR = "pt-BR"

    fun normalizeLanguageTag(raw: String?): String {
        val cleaned = raw?.trim().orEmpty().replace('_', '-')
        if (cleaned.isEmpty()) return LANG_SYSTEM
        val lower = cleaned.lowercase(Locale.US)
        return when {
            lower == LANG_SYSTEM || lower == "auto" || lower == "default" -> LANG_SYSTEM
            lower == "pt" || lower.startsWith("pt-") -> LANG_PT_BR
            lower == "en" || lower.startsWith("en-") -> LANG_EN
            else -> LANG_SYSTEM
        }
    }

    fun toLocaleListCompat(languageTag: String): LocaleListCompat {
        return when (normalizeLanguageTag(languageTag)) {
            LANG_EN -> LocaleListCompat.forLanguageTags(LANG_EN)
            LANG_PT_BR -> LocaleListCompat.forLanguageTags(LANG_PT_BR)
            else -> LocaleListCompat.getEmptyLocaleList()
        }
    }

    fun getAppliedLanguageTag(): String {
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.isEmpty) return LANG_SYSTEM
        val firstTag = current.get(0)?.toLanguageTag() ?: current.toLanguageTags()
        return normalizeLanguageTag(firstTag)
    }

    /**
     * Synchronizes AppCompat's active per-app locale with AppSettings at launch.
     * - If the user picked a language in Android 13+ system settings, mirrors it into AppSettings.
     * - If AppSettings has a restored language (e.g. from Data Vault backup) while AppCompat is empty,
     *   applies it automatically.
     */
    fun syncOnAppStart(appSettings: AppSettings) {
        val activeLocales = AppCompatDelegate.getApplicationLocales()
        if (!activeLocales.isEmpty) {
            val activeTag = getAppliedLanguageTag()
            if (appSettings.appLanguage != activeTag) {
                appSettings.appLanguage = activeTag
            }
        } else {
            val savedTag = normalizeLanguageTag(appSettings.appLanguage)
            if (savedTag != LANG_SYSTEM) {
                AppCompatDelegate.setApplicationLocales(toLocaleListCompat(savedTag))
            }
        }
    }

    /**
     * Persists and applies the requested app language.
     * Returns true if the effective language changed (which triggers Activity recreation).
     */
    fun applyLanguage(appSettings: AppSettings, languageTag: String): Boolean {
        val normalized = normalizeLanguageTag(languageTag)
        val current = getAppliedLanguageTag()
        appSettings.appLanguage = normalized
        if (current == normalized) {
            return false
        }
        AppCompatDelegate.setApplicationLocales(toLocaleListCompat(normalized))
        return true
    }
}
