package com.pulsarnav.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageManagerTest {

    @Test
    fun normalizeLanguageTag_mapsPortugueseVariantsToPtBr() {
        assertEquals(AppLanguageManager.LANG_PT_BR, AppLanguageManager.normalizeLanguageTag("pt-BR"))
        assertEquals(AppLanguageManager.LANG_PT_BR, AppLanguageManager.normalizeLanguageTag("pt_BR"))
        assertEquals(AppLanguageManager.LANG_PT_BR, AppLanguageManager.normalizeLanguageTag("pt-br"))
        assertEquals(AppLanguageManager.LANG_PT_BR, AppLanguageManager.normalizeLanguageTag("pt"))
        assertEquals(AppLanguageManager.LANG_PT_BR, AppLanguageManager.normalizeLanguageTag("PT-PT"))
    }

    @Test
    fun normalizeLanguageTag_mapsEnglishAndSystemFallbacks() {
        assertEquals(AppLanguageManager.LANG_EN, AppLanguageManager.normalizeLanguageTag("en"))
        assertEquals(AppLanguageManager.LANG_EN, AppLanguageManager.normalizeLanguageTag("en-US"))
        assertEquals(AppLanguageManager.LANG_EN, AppLanguageManager.normalizeLanguageTag("en_GB"))
        assertEquals(AppLanguageManager.LANG_SYSTEM, AppLanguageManager.normalizeLanguageTag(null))
        assertEquals(AppLanguageManager.LANG_SYSTEM, AppLanguageManager.normalizeLanguageTag(""))
        assertEquals(AppLanguageManager.LANG_SYSTEM, AppLanguageManager.normalizeLanguageTag("system"))
        assertEquals(AppLanguageManager.LANG_SYSTEM, AppLanguageManager.normalizeLanguageTag("auto"))
        assertEquals(AppLanguageManager.LANG_SYSTEM, AppLanguageManager.normalizeLanguageTag("fr-FR"))
    }
}
