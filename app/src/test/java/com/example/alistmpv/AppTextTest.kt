package com.example.alistmpv

import com.example.alistmpv.prefs.AppText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppTextTest {
    @Test
    fun coreTranslationsLookupForDeJaFrEs() {
        assertEquals("Schließen", AppText.lookup("GERMAN", "关闭"))
        assertEquals("閉じる", AppText.lookup("JAPANESE", "关闭"))
        assertEquals("Fermer", AppText.lookup("FRENCH", "关闭"))
        assertEquals("Cerrar", AppText.lookup("SPANISH", "关闭"))
        assertEquals("Live-ASR", AppText.lookup("GERMAN", "实时 ASR"))
        assertEquals("Live-ASR: Aus", AppText.lookup("GERMAN", "实时 ASR：关"))
        assertEquals(
            "Bitte zuerst ein Offline-ASR-Modell in \"KI-Untertitel & Übersetzung\" herunterladen",
            AppText.lookup("GERMAN", "请先在「AI 字幕与翻译」中下载离线 ASR 模型")
        )
        assertEquals(
            "まず「AI字幕と翻訳」でオフラインASRモデルをダウンロードしてください",
            AppText.lookup("JAPANESE", "请先在「AI 字幕与翻译」中下载离线 ASR 模型")
        )
        assertEquals(
            "Téléchargez d'abord un modèle ASR hors ligne dans \"Sous-titres IA et traduction\"",
            AppText.lookup("FRENCH", "请先在「AI 字幕与翻译」中下载离线 ASR 模型")
        )
        assertEquals(
            "Descarga primero un modelo ASR sin conexión en \"Subtítulos IA y traducción\"",
            AppText.lookup("SPANISH", "请先在「AI 字幕与翻译」中下载离线 ASR 模型")
        )
        assertNull(AppText.lookup("ENGLISH", "关闭"))
        assertNull(AppText.lookup("GERMAN", "不存在的文案"))
    }

    @Test
    fun everySupportedCoreLanguageCoversEverySourceKey() {
        val scripts = listOf(
            "GERMAN", "JAPANESE", "FRENCH", "SPANISH",
            "RUSSIAN", "PORTUGUESE", "ITALIAN", "KOREAN",
            "ARABIC", "BENGALI", "DANISH", "HINDI", "HUNGARIAN",
            "INDONESIAN", "DUTCH", "POLISH", "ROMANIAN", "SWEDISH",
            "THAI", "TURKISH", "UKRAINIAN", "VIETNAMESE"
        )
        scripts.forEach { script ->
            AppText.CORE_SOURCE_KEYS.forEach { key ->
                assert(
                    !AppText.lookup(script, key).isNullOrBlank()
                ) { "Missing $script translation for $key" }
            }
        }
        assertEquals(84, AppText.CORE_SOURCE_KEYS.size)
    }

    @Test
    fun addedCoreLanguagesLookupAndFallback() {
        assertEquals("Закрыть", AppText.lookup("RUSSIAN", "关闭"))
        assertEquals("Configurações", AppText.lookup("PORTUGUESE", "设置"))
        assertEquals("Chiudi", AppText.lookup("ITALIAN", "关闭"))
        assertEquals("재생", AppText.lookup("KOREAN", "播放"))
        assertEquals("Настройки", AppText.lookup("RUSSIAN", "设置"))
        assertEquals("Impostazioni", AppText.lookup("ITALIAN", "设置"))
        assertEquals("설정", AppText.lookup("KOREAN", "设置"))
        assertEquals("الإعدادات", AppText.lookup("ARABIC", "设置"))
        assertEquals("সেটিংস", AppText.lookup("BENGALI", "设置"))
        assertEquals("Indstillinger", AppText.lookup("DANISH", "设置"))
        assertEquals("सेटिंग्स", AppText.lookup("HINDI", "设置"))
        assertEquals("Beállítások", AppText.lookup("HUNGARIAN", "设置"))
        assertEquals("Pengaturan", AppText.lookup("INDONESIAN", "设置"))
        assertEquals("Instellingen", AppText.lookup("DUTCH", "设置"))
        assertEquals("Ustawienia", AppText.lookup("POLISH", "设置"))
        assertEquals("Setări", AppText.lookup("ROMANIAN", "设置"))
        assertEquals("Inställningar", AppText.lookup("SWEDISH", "设置"))
        assertEquals("การตั้งค่า", AppText.lookup("THAI", "设置"))
        assertEquals("Ayarlar", AppText.lookup("TURKISH", "设置"))
        assertEquals("Налаштування", AppText.lookup("UKRAINIAN", "设置"))
        assertEquals("Cài đặt", AppText.lookup("VIETNAMESE", "设置"))
    }

    @Test
    fun tUsesCoreTablePerLanguageAndFallsBackToEnglish() {
        try {
            AppText.update("de-DE")
            assertEquals("Schließen", AppText.t("关闭", "Close"))
            assertEquals("Fallback", AppText.t("不存在的文案", "Fallback"))

            AppText.update("ja-JP")
            assertEquals("再生", AppText.t("播放", "Play"))

            AppText.update("fr-FR")
            assertEquals("Paramètres", AppText.t("设置", "Settings"))

            AppText.update("es-ES")
            assertEquals("Ajustes", AppText.t("设置", "Settings"))

            AppText.update("ru-RU")
            assertEquals("Настройки", AppText.t("设置", "Settings"))

            AppText.update("pt-BR")
            assertEquals("Configurações", AppText.t("设置", "Settings"))

            AppText.update("it-IT")
            assertEquals("Impostazioni", AppText.t("设置", "Settings"))

            AppText.update("ko-KR")
            assertEquals("설정", AppText.t("设置", "Settings"))

            val added = mapOf(
                "ar" to "الإعدادات",
                "bn" to "সেটিংস",
                "da" to "Indstillinger",
                "hi" to "सेटिंग्स",
                "hu" to "Beállítások",
                "id" to "Pengaturan",
                "nl" to "Instellingen",
                "pl" to "Ustawienia",
                "ro" to "Setări",
                "sv" to "Inställningar",
                "th" to "การตั้งค่า",
                "tr" to "Ayarlar",
                "uk" to "Налаштування",
                "vi" to "Cài đặt"
            )
            added.forEach { (tag, expected) ->
                AppText.update(tag)
                assertEquals(expected, AppText.t("设置", "Settings"))
            }

            AppText.update("zh-CN")
            assertEquals("关闭", AppText.t("关闭", "Close"))

            AppText.update("xx")
            assertEquals("Close", AppText.t("关闭", "Close"))
        } finally {
            AppText.update("")
        }
    }
}
