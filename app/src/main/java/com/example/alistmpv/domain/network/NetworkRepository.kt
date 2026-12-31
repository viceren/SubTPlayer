package com.example.alistmpv.domain.network

import com.example.alistmpv.database.NetworkConnectionDao
import com.example.alistmpv.database.NetworkConnectionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/**
 * 统一网络存储仓储（M2）：把 FTP / SMB / WebDAV 的访问封装成同一接口。
 */
class NetworkRepository(
    private val connectionDao: NetworkConnectionDao,
    private val okHttpClient: OkHttpClient
) {
    fun connections(): Flow<List<NetworkConnectionEntity>> = connectionDao.all()

    suspend fun save(entity: NetworkConnectionEntity): Long = connectionDao.upsert(entity)
    suspend fun delete(entity: NetworkConnectionEntity) = connectionDao.delete(entity)

    fun toConnection(e: NetworkConnectionEntity): NetworkConnection = NetworkConnection(
        id = e.id,
        name = e.name,
        protocol = runCatching { NetworkProtocol.valueOf(e.protocol) }.getOrDefault(NetworkProtocol.WEBDAV),
        host = e.host,
        port = e.port,
        path = e.path,
        username = e.username,
        password = e.password,
        isAnonymous = e.isAnonymous,
        useHttps = e.useHttps,
        trustSelfSignedCert = e.trustSelfSignedCert,
        displayOrder = e.displayOrder
    )

    /** 列出目录；SMB 需要 share 名，通过 path 的第一段传入（/shareName/rest）。 */
    suspend fun list(entity: NetworkConnectionEntity, path: String? = null): Result<List<NetworkFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = toConnection(entity)
                when (conn.protocol) {
                    NetworkProtocol.FTP -> FtpClient(conn).list(path ?: conn.path)
                    NetworkProtocol.WEBDAV -> WebDavClient(okHttpClient, conn).list(path ?: conn.path)
                    NetworkProtocol.SMB -> {
                        val full = (path ?: conn.path).trim('/')
                        require(full.isNotBlank()) {
                            com.example.alistmpv.prefs.AppText.t(
                                "SMB 路径需包含共享名（如 /共享名 或 /共享名/目录），当前为：${path ?: conn.path}",
                                "SMB path must include a share name (e.g. /share or /share/dir); got: ${path ?: conn.path}"
                            )
                        }
                        val share = full.substringBefore('/')
                        val sub = full.substringAfter('/', "")
                        SmbClient(conn).list(share, sub)
                    }
                }
            }
        }

    /** 构造播放器可直接打开的 URL（FTP/WebDAV 用本地代理或原生协议）。 */
    fun streamUrl(entity: NetworkConnectionEntity, file: NetworkFile): String {
        val conn = toConnection(entity)
        return when (conn.protocol) {
            NetworkProtocol.SMB -> file.uri
            NetworkProtocol.FTP -> {
                val userInfo = if (!conn.isAnonymous && conn.username.isNotBlank()) {
                    val u = java.net.URLEncoder.encode(conn.username, "UTF-8")
                    val p = java.net.URLEncoder.encode(conn.password, "UTF-8")
                    "$u:$p@"
                } else ""
                "ftp://$userInfo${conn.host}:${conn.effectivePort()}/${file.path.trimStart('/')}"
            }
            NetworkProtocol.WEBDAV -> {
                val scheme = if (conn.useHttps) "https" else "http"
                val userInfo = if (!conn.isAnonymous && conn.username.isNotBlank()) {
                    val u = java.net.URLEncoder.encode(conn.username, "UTF-8")
                    val p = java.net.URLEncoder.encode(conn.password, "UTF-8")
                    "$u:$p@"
                } else ""
                "$scheme://$userInfo${conn.host}:${conn.effectivePort()}${file.path}"
            }
        }
    }
}
