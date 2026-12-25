package com.example.alistmpv.domain.network

import com.example.alistmpv.domain.download.LocalStreamProxy
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import okhttp3.OkHttpClient
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * 网络流式访问（对应原版 LocalStreamProxy + NetworkStreamingProvider）：
 * 把 SMB / FTP / WebDAV 的远程文件映射为 http://127.0.0.1:<port>/... 本地地址供播放器或缩略图读取。
 * 带鉴权的 WebDAV/FTP 也可直接走内嵌 user:pass URL；SMB 则必须经本代理。
 */
object NetworkStreamResolver {

    private val active = ConcurrentHashMap<String, Any>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    /** 将文件转为播放器可直接打开的地址；SMB 开启本地代理，其余返回带凭据的 URL。 */
    fun streamUrlForFile(repo: NetworkRepository, entity: com.example.alistmpv.database.NetworkConnectionEntity, file: NetworkFile): String {
        val conn = repo.toConnection(entity)
        if (conn.protocol == NetworkProtocol.WEBDAV || conn.protocol == NetworkProtocol.FTP) {
            return repo.streamUrl(entity, file)
        }
        // SMB：开启本地代理，通过 OkHttp 包装（或直接 TCP 流）
        return smbLocalUrl(conn, file.path)
    }

    /** SMB 文件本地代理：非 OkHttp 协议，直接读 smbj 流并支持 Range。 */
    fun smbLocalUrl(conn: NetworkConnection, remotePath: String): String {
        val key = "${conn.host}:${conn.port}${conn.username}:${conn.password}#${remotePath}"
        active[key]?.let { p -> if (p is SmbLocalProxy && p.port > 0) return p.localUrl }
        val proxy = SmbLocalProxy(conn, remotePath, client)
        proxy.start()
        active[key] = proxy
        return proxy.localUrl
    }

    fun closeAll() {
        active.values.forEach { p -> if (p is SmbLocalProxy) runCatching { p.stop() } }
        active.clear()
    }
}
