package com.example.alistmpv.openlist

/**
 * 内嵌 OpenList/Alist 服务的 Kotlin 门面。
 * 真正的 JNI 绑定在 `openlistlib.Openlistlib`（gomobile 生成，见 app/src/main/java/openlistlib/），
 * 需要 `go.Seq` / `go.Universe`（gomobile 运行时）与 `libgojni.so` 一起工作。
 */
object Openlistlib {
    const val DEFAULT_ADDRESS = "http://127.0.0.1:5244"

    private val loaded: Boolean by lazy {
        runCatching {
            openlistlib.Openlistlib.touch()
            true
        }.getOrDefault(false)
    }

    val isAvailable: Boolean get() = loaded

    fun setConfigData(path: String) = openlistlib.Openlistlib.setConfigData(path)
    fun setConfigLogStd(enabled: Boolean) = openlistlib.Openlistlib.setConfigLogStd(enabled)
    fun init(event: openlistlib.Event?, logCallback: openlistlib.LogCallback?) =
        openlistlib.Openlistlib.init(event, logCallback)
    fun start() = openlistlib.Openlistlib.start()
    fun shutdown(timeoutMs: Long) = openlistlib.Openlistlib.shutdown(timeoutMs)
    fun isRunning(kind: String): Boolean = openlistlib.Openlistlib.isRunning(kind)
    fun setAdminPassword(password: String) = openlistlib.Openlistlib.setAdminPassword(password)
    fun getOutboundIPString(): String? = openlistlib.Openlistlib.getOutboundIPString()
    fun forceDBSync() = openlistlib.Openlistlib.forceDBSync()

    /** 对应原版 uq.c()：任一监听模式在跑即视为运行中。 */
    fun isRunningAny(): Boolean = runCatching {
        isRunning("http") || isRunning("https") || isRunning("unix")
    }.getOrDefault(false)
}
