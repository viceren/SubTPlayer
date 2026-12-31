package com.example.alistmpv.domain.anime4k

import android.content.Context
import java.io.File

/**
 * Anime4K 超分着色器管理（M9）：对应原版 live.alist.mpv.domain.anime4k.Anime4KManager。
 * 从 assets/shaders/anime4k 复制内置 glsl 到 filesDir/shaders/anime4k，
 * 按 Mode（OFF/A/B/C/A_PLUS/B_PLUS/C_PLUS/ARTCNN）与 Quality 生成 mpv glsl-shaders 链。
 */
class Anime4KManager(private val context: Context) {

    enum class Mode(val labelZh: String, val labelEn: String) {
        OFF("关闭", "Off"), A("A", "A"), B("B", "B"), C("C", "C"),
        A_PLUS("A+", "A+"), B_PLUS("B+", "B+"), C_PLUS("C+", "C+"), ARTCNN("ArtCNN", "ArtCNN");

        val label: String get() = com.example.alistmpv.prefs.AppText.t(labelZh, labelEn)
    }

    enum class Quality(val labelZh: String, val labelEn: String) {
        FAST("快速", "Fast"), BALANCED("均衡", "Balanced"), HIGH("高质量", "High quality");

        val label: String get() = com.example.alistmpv.prefs.AppText.t(labelZh, labelEn)
    }

    private val assetDir = "shaders/anime4k"
    private val installDir: File get() = File(context.filesDir, assetDir)

    fun isInitialized(): Boolean {
        val required = listOf("Anime4K_Clamp_Highlights.glsl", "Anime4K_Restore_CNN_S.glsl")
        return required.all { File(installDir, it).exists() }
    }

    /** 从 assets 复制全部 shader 到私有目录。 */
    fun initialize(): Boolean = runCatching {
        installDir.mkdirs()
        val names = context.assets.list(assetDir) ?: return false
        for (name in names) {
            val target = File(installDir, name)
            if (!target.exists()) {
                context.assets.open("$assetDir/$name").use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                }
            }
        }
        isInitialized()
    }.getOrDefault(false)

    fun getShaderFile(name: String): File = File(installDir, name)

    /** 返回 mpv `glsl-shaders` 需要的路径列表（path-list 在 Android/Linux 下用 ":" 分隔）。 */
    fun getShaderChain(mode: Mode, quality: Quality, darken: Boolean = false, thin: Boolean = false, deblur: Boolean = false): String {
        if (mode == Mode.OFF) return ""
        val q = when (quality) {
            Quality.FAST -> "VeryFast"
            Quality.BALANCED -> "Fast"
            Quality.HIGH -> "HQ"
        }
        val chain = ArrayList<String>()
        chain.add(File(installDir, "Anime4K_Clamp_Highlights.glsl").path)
        if (darken) chain.add(File(installDir, "Anime4K_Darken_$q.glsl").path)
        if (thin) chain.add(File(installDir, "Anime4K_Thin_$q.glsl").path)
        if (deblur) chain.add(File(installDir, "Anime4K_Deblur_DoG.glsl").path)
        when (mode) {
            Mode.A -> chain.add(File(installDir, "Anime4K_Upscale_Denoise_CNN_x2_S.glsl").path)
            Mode.B -> chain.add(File(installDir, "Anime4K_Upscale_Denoise_CNN_x2_M.glsl").path)
            Mode.C -> chain.add(File(installDir, "Anime4K_Upscale_Denoise_CNN_x2_L.glsl").path)
            Mode.A_PLUS -> {
                chain.add(File(installDir, "Anime4K_Restore_CNN_S.glsl").path)
                chain.add(File(installDir, "Anime4K_Upscale_CNN_x2_S.glsl").path)
                chain.add(File(installDir, "Anime4K_AutoDownscalePre_x2.glsl").path)
            }
            Mode.B_PLUS -> {
                chain.add(File(installDir, "Anime4K_Restore_CNN_M.glsl").path)
                chain.add(File(installDir, "Anime4K_Upscale_CNN_x2_M.glsl").path)
                chain.add(File(installDir, "Anime4K_AutoDownscalePre_x2.glsl").path)
            }
            Mode.C_PLUS -> {
                chain.add(File(installDir, "Anime4K_Restore_CNN_L.glsl").path)
                chain.add(File(installDir, "Anime4K_Upscale_CNN_x2_L.glsl").path)
                chain.add(File(installDir, "Anime4K_AutoDownscalePre_x2.glsl").path)
            }
            Mode.ARTCNN -> chain.add(File(installDir, "Ani4Kv2_ArtCNN_C4F32_i2_CMP.glsl").path)
            Mode.OFF -> {}
        }
        return chain.filter { File(it).exists() }.joinToString(":")
    }
}
