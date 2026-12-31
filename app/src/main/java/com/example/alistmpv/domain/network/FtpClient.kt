package com.example.alistmpv.domain.network

import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPFile
import org.apache.commons.net.ftp.FTPReply

/** FTP 客户端（M2）：列目录 / 下载 / 上传，使用 Apache Commons Net。 */
class FtpClient(private val connection: NetworkConnection) {
    private fun connect(): FTPClient = FTPClient().apply {
        controlEncoding = "UTF-8"
        connectTimeout = 15_000
        defaultTimeout = 30_000
        connect(connection.host, connection.effectivePort())
        if (!FTPReply.isPositiveCompletion(replyCode)) {
            disconnect()
            error(com.example.alistmpv.prefs.AppText.t("FTP 连接被拒绝: $replyString", "FTP connection refused: $replyString"))
        }
        if (!login(
                if (connection.isAnonymous) "anonymous" else connection.username,
                if (connection.isAnonymous) "anonymous@" else connection.password
            )
        ) {
            disconnect()
            error(com.example.alistmpv.prefs.AppText.t("FTP 登录失败: $replyString", "FTP login failed: $replyString"))
        }
        setFileType(FTP.BINARY_FILE_TYPE)
        enterLocalPassiveMode()
        if (connection.path.isNotBlank() && connection.path != "/") {
            changeWorkingDirectory(connection.path)
        }
    }

    fun list(path: String = "."): List<NetworkFile> {
        val ftp = connect()
        try {
            return ftp.listFiles(path).map { it.toNetworkFile(path) }
        } finally {
            runCatching { ftp.logout() }
            ftp.disconnect()
        }
    }

    fun download(remotePath: String, out: java.io.OutputStream, onProgress: (Long) -> Unit = {}): Boolean {
        val ftp = connect()
        return try {
            ftp.retrieveFile(remotePath, java.io.BufferedOutputStream(out).apply { flush() }).also {
                onProgress((ftp.getSize(remotePath) as? Long ?: 0L).coerceAtLeast(0L))
            }
        } finally {
            runCatching { ftp.logout() }
            ftp.disconnect()
        }
    }

    fun mkdir(path: String): Boolean {
        val ftp = connect()
        return try { ftp.makeDirectory(path) } finally { ftp.disconnect() }
    }

    private fun FTPFile.toNetworkFile(parent: String): NetworkFile = NetworkFile(
        name = name,
        path = ftpRemoteChildPath(parent, name),
        isDirectory = isDirectory,
        size = size,
        modifiedAt = timestamp?.time?.time ?: 0L,
        uri = ftpRemoteChildPath(parent, name)
    )
}

/** 拼接 FTP 子项路径：根目录 "/" 不产生 "//name"，"." 保持相对文件名。 */
internal fun ftpRemoteChildPath(parent: String, name: String): String {
    val trimmed = parent.trimEnd('/')
    return when {
        trimmed == "." -> name
        trimmed.isEmpty() -> "/$name"
        else -> "$trimmed/$name"
    }
}
