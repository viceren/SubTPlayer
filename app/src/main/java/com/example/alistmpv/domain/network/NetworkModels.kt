package com.example.alistmpv.domain.network

/** 网络协议枚举（对应原版 NetworkProtocol：FTP / SMB / WEBDAV，含 displayName 与 defaultPort 字段）。 */
enum class NetworkProtocol(val displayName: String, val defaultPort: Int) {
    FTP("FTP", 21),
    SMB("SMB", 445),
    WEBDAV("WebDAV", 80)
}

/** 网络连接（对应原版 NetworkConnection data class 的 16 个字段）。 */
data class NetworkConnection(
    val id: Long = 0,
    val name: String = "",
    val protocol: NetworkProtocol = NetworkProtocol.WEBDAV,
    val host: String = "",
    val port: Int = 0,
    val path: String = "/",
    val username: String = "",
    val password: String = "",
    val isAnonymous: Boolean = false,
    val lastConnected: Long = 0L,
    val autoConnect: Boolean = false,
    val isProtected: Boolean = false,
    val useHttps: Boolean = false,
    val customUserAgent: String = "",
    val trustSelfSignedCert: Boolean = false,
    val displayOrder: Int = 0
) {
    fun effectivePort(): Int = if (port > 0) port else protocol.defaultPort

    fun baseUrl(): String {
        val scheme = when {
            protocol == NetworkProtocol.WEBDAV && useHttps -> "https"
            protocol == NetworkProtocol.WEBDAV -> "http"
            else -> protocol.name.lowercase()
        }
        return "$scheme://$host:${effectivePort()}$path"
    }
}

data class NetworkFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long = 0L,
    val modifiedAt: Long = 0L,
    val uri: String = ""
)

/** 下载来源常量（对应原版 DownloadSources：emby / link / network）。 */
object DownloadSources {
    const val EMBY = "emby"
    const val LINK = "link"
    const val NETWORK = "network"
}
