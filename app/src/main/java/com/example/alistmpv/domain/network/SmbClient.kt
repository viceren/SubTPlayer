package com.example.alistmpv.domain.network

import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import java.util.EnumSet
import java.util.concurrent.TimeUnit

/**
 * SMB 客户端（M2）：使用 smbj 列目录 / 下载文件。
 * 注意：smbj 0.15 不直接暴露 "list shares" API，本实现要求调用方给出 share 名
 * （例如 smb://host/共享名）。对应复刻文档 NetworkProtocol.SMB（默认 445）。
 */
class SmbClient(private val connection: NetworkConnection) {
    private val client = SMBClient(
        SmbConfig.builder()
            .withSoTimeout(30_000)
            .withTimeout(15_000, TimeUnit.MILLISECONDS)
            .build()
    )

    private fun auth(): AuthenticationContext = if (connection.isAnonymous) {
        AuthenticationContext.anonymous()
    } else {
        val domain = connection.username.substringBefore('\\').takeIf { it != connection.username }
        val user = connection.username.substringAfter('\\')
        AuthenticationContext(user, connection.password.toCharArray(), domain)
    }

    /** 列出指定 share/path 下的目录项。 */
    fun list(shareName: String, path: String = ""): List<NetworkFile> =
        client.connect(connection.host, connection.effectivePort()).use { conn ->
            val session = conn.authenticate(auth())
            val disk = session.connectShare(shareName) as? DiskShare ?: return emptyList()
            val cleanShare = shareName.trim('/')
            val base = path.trim('/')
            val full = if (base.isBlank()) "" else "$base/"
            val portSuffix = if (connection.port > 0 && connection.port != connection.protocol.defaultPort) ":${connection.port}" else ""
            return disk.list(full).map { info ->
                NetworkFile(
                    name = info.getFileName(),
                    // path 统一为带共享名的完整路径（/share/sub/file），与 NetworkRepository.list 的入参约定一致，
                    // 避免下游（本地代理 / 文件选择器）把子目录名误当成共享名。
                    path = "/$cleanShare/$full${info.getFileName()}",
                    isDirectory = (info.getFileAttributes() and 0x10L) != 0L,
                    size = info.getEndOfFile(),
                    modifiedAt = info.getLastWriteTime().toEpochMillis(),
                    uri = "smb://${connection.host}$portSuffix/$cleanShare/$full${info.getFileName()}"
                )
            }
        }

    /** 下载文件到 OutputStream，返回是否成功。 */
    fun download(shareName: String, remotePath: String, out: java.io.OutputStream): Boolean =
        try {
            client.connect(connection.host, connection.effectivePort()).use { conn ->
                val session = conn.authenticate(auth())
                val disk = session.connectShare(shareName) as? DiskShare ?: return false
                disk.openFile(
                    remotePath,
                    EnumSet.of(AccessMask.GENERIC_READ),
                    EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL),
                    SMB2ShareAccess.ALL,
                    SMB2CreateDisposition.FILE_OPEN,
                    EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)
                ).use { f -> f.read(out) }
                true
            }
        } catch (t: Throwable) {
            false
        }

    fun close() { client.close() }
}
