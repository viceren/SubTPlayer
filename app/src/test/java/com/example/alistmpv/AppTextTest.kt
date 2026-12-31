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

            AppText.update("zh-CN")
            assertEquals("关闭", AppText.t("关闭", "Close"))

            AppText.update("ru")
            assertEquals("Close", AppText.t("关闭", "Close"))
        } finally {
            AppText.update("")
        }
    }
}
