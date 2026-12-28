package com.example.alistmpv.domain.hdr

import android.content.Context
import `is`.xyz.mpv.MPVLib
import java.io.File

/**
 * HDR Toys 管理器（M9）：对应原版 live.alist.mpv.domain.hdr.HdrToysManager。
 * 从 assets/shaders/hdr-toys 递归复制到私有目录，按 profile 设置 mpv glsl-shaders。
 */
class HdrToysManager(private val context: Context) {

    /**
     * supported 标记按真机（Honor 平板 Adreno + 内置 libmpv）逐项实测：
     * ST2094_10 依赖新版 mpv 的 BUFFER METERED hook 语法；ST2094_40(33 参)/ASTRA(34 参)
     * 超出内置 libmpv 的 32 个 shader 参数上限。
     */
    enum class ToneMapping(val file: String, val supported: Boolean = true) {
        NONE(""), BT2390("bt2390"), BT2446A("bt2446a"), BT2446B("bt2446b"),
        BT2446C("bt2446c"), REINHARD("reinhard"), ST2094_10("st2094-10", supported = false),
        ST2094_40("st2094-40", supported = false), ST2094_50("st2094-50"), ASTRA("astra", supported = false)
    }

    /** BOTTOSSON / TORU 为 compute shader，真机派发时报 OpenGL INVALID_OPERATION。 */
    enum class GamutMapping(val file: String, val supported: Boolean = true) {
        CLIP("clip"), BOTTOSSON("bottosson", supported = false), JEDYPOD("jedypod"),
        TORU("toru", supported = false)
    }

    data class Profile(val tone: ToneMapping = ToneMapping.BT2390, val gamut: GamutMapping = GamutMapping.JEDYPOD)

    private val assetDir = "shaders/hdr-toys"
    private val installDir: File get() = File(context.filesDir, assetDir)
    private val versionStamp: File get() = File(installDir, ".asset_version")

    fun requiredShadersExist(): Boolean =
        File(installDir, "tone-mapping/${ToneMapping.BT2390.file}.glsl").exists() &&
            File(installDir, "gamut-mapping/${GamutMapping.JEDYPOD.file}.glsl").exists()

    fun initialize(): Boolean = runCatching {
        if (requiredShadersExist() && versionStamp.takeIf { it.exists() }?.readText() == ASSET_VERSION) return true
        copyDir(assetDir, installDir)
        versionStamp.writeText(ASSET_VERSION)
        requiredShadersExist()
    }.getOrDefault(false)

    private fun copyDir(src: String, dst: File) {
        dst.mkdirs()
        val names = context.assets.list(src) ?: return
        for (name in names) {
            val child = "$src/$name"
            val target = File(dst, name)
            val sub = context.assets.list(child)
            if (sub.isNullOrEmpty()) {
                context.assets.open(child).use { input -> target.outputStream().use { input.copyTo(it) } }
            } else {
                copyDir(child, target)
            }
        }
    }

    /** 应用 HDR Toys profile，返回是否成功。 */
    fun apply(profile: Profile): Boolean {
        if (!MPVLib.isAvailable) return false
        val chain = shaderChain(profile)
        if (chain.isEmpty()) return false
        runCatching { MPVLib.setPropertyString("glsl-shaders", chain) }
            .getOrElse { return false }
        return true
    }

    /** 生成 mpv glsl-shaders 链字符串（供初始化 options 或运行时 setPropertyString 使用）。 */
    fun shaderChain(profile: Profile): String {
        if (!initialize()) return ""
        val tone = resolveTone(profile.tone.name)
        val gamut = resolveGamut(profile.gamut.name)
        val shaders = ArrayList<String>()
        val tm = File(installDir, "tone-mapping/${tone.file}.glsl")
        val gm = File(installDir, "gamut-mapping/${gamut.file}.glsl")
        if (tone.file.isNotBlank() && tm.exists()) shaders.add(tm.path)
        if (gamut.file.isNotBlank() && gm.exists()) shaders.add(gm.path)
        return shaders.joinToString(":")
    }

    fun clear() {
        if (MPVLib.isAvailable) {
            runCatching { MPVLib.setPropertyString("glsl-shaders", "") }
        }
    }

    companion object {
        // 资产内容变更（如 bt2446c.glsl 严格 GLSL 修补）时递增，已安装旧副本会被覆盖
        private const val ASSET_VERSION = "2"

        fun supportedTones(): List<ToneMapping> = ToneMapping.entries.filter { it.supported }

        fun supportedGamuts(): List<GamutMapping> = GamutMapping.entries.filter { it.supported }

        fun resolveTone(name: String): ToneMapping =
            runCatching { ToneMapping.valueOf(name) }.getOrNull()?.takeIf { it.supported } ?: ToneMapping.BT2390

        fun resolveGamut(name: String): GamutMapping =
            runCatching { GamutMapping.valueOf(name) }.getOrNull()?.takeIf { it.supported } ?: GamutMapping.JEDYPOD

        /** HDR Toys / Anime4K 着色器在真机仅验证于 vo=gpu；gpu-next（libplacebo）与 mediacodec_embed 不支持。 */
        fun supportsShaders(vo: String): Boolean = vo == "gpu"
    }
}
