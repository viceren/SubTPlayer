package com.example.alistmpv.ui.player

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.File

/**
 * 自定义 mpv 配置存储位置（SAF 目录）：
 * mpv 运行时仍使用应用私有 configDir，本工具负责与用户所选文件夹同步
 * mpv.conf / input.conf / scripts 下的 .lua。
 */
object MpvConfigStorage {
    private val CONFIG_FILES = listOf("mpv.conf", "input.conf")
    private const val SCRIPTS_DIR = "scripts"

    fun localConfigFiles(configDir: File): List<File> {
        val out = ArrayList<File>()
        for (name in CONFIG_FILES) {
            File(configDir, name).takeIf { it.isFile }?.let { out.add(it) }
        }
        out.addAll(LuaScriptStore.list(configDir))
        return out
    }

    fun folderLabel(treeUri: Uri): String {
        val id = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return com.example.alistmpv.prefs.AppText.t("已选择文件夹", "Selected folder")
        return id.substringAfter(':', id).trim('/').ifBlank { id }
    }

    private data class Child(val docId: String, val name: String, val mime: String)

    private fun docUri(treeUri: Uri, docId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

    private fun listChildren(context: Context, treeUri: Uri, parentDocId: String): List<Child> {
        val out = ArrayList<Child>()
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    out.add(Child(id, name, c.getString(2).orEmpty()))
                }
            }
        }
        return out
    }

    private fun findChild(context: Context, treeUri: Uri, parentDocId: String, name: String): Child? =
        listChildren(context, treeUri, parentDocId).firstOrNull { it.name == name }

    private fun readChild(context: Context, treeUri: Uri, child: Child): ByteArray? = runCatching {
        context.contentResolver.openInputStream(docUri(treeUri, child.docId))?.use { it.readBytes() }
    }.getOrNull()

    private fun writeFile(context: Context, treeUri: Uri, parentDocId: String, name: String, bytes: ByteArray): Boolean =
        runCatching {
            val existing = findChild(context, treeUri, parentDocId, name)
            val target = if (existing != null && existing.mime != Document.MIME_TYPE_DIR) {
                docUri(treeUri, existing.docId)
            } else {
                DocumentsContract.createDocument(
                    context.contentResolver, docUri(treeUri, parentDocId), "application/octet-stream", name
                ) ?: return false
            }
            context.contentResolver.openOutputStream(target, "wt")?.use { it.write(bytes) } != null
        }.getOrDefault(false)

    private fun ensureDir(context: Context, treeUri: Uri, parentDocId: String, name: String): String? =
        runCatching {
            findChild(context, treeUri, parentDocId, name)?.takeIf { it.mime == Document.MIME_TYPE_DIR }?.let { return it.docId }
            val created = DocumentsContract.createDocument(
                context.contentResolver, docUri(treeUri, parentDocId), Document.MIME_TYPE_DIR, name
            ) ?: return null
            DocumentsContract.getDocumentId(created)
        }.getOrNull()

    fun exportToTree(context: Context, treeUri: Uri, configDir: File): Int {
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return 0
        var count = 0
        for (name in CONFIG_FILES) {
            val f = File(configDir, name)
            if (f.isFile && writeFile(context, treeUri, rootId, name, f.readBytes())) count++
        }
        val scripts = LuaScriptStore.list(configDir)
        if (scripts.isNotEmpty()) {
            val scriptsId = ensureDir(context, treeUri, rootId, SCRIPTS_DIR)
            if (scriptsId != null) {
                for (f in scripts) {
                    if (writeFile(context, treeUri, scriptsId, f.name, f.readBytes())) count++
                }
            }
        }
        return count
    }

    fun importFromTree(context: Context, treeUri: Uri, configDir: File): Int {
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return 0
        configDir.mkdirs()
        var count = 0
        for (name in CONFIG_FILES) {
            val child = findChild(context, treeUri, rootId, name)?.takeIf { it.mime != Document.MIME_TYPE_DIR } ?: continue
            val bytes = readChild(context, treeUri, child) ?: continue
            runCatching { File(configDir, name).writeBytes(bytes) }.onSuccess { count++ }
        }
        val scriptsChild = findChild(context, treeUri, rootId, SCRIPTS_DIR)?.takeIf { it.mime == Document.MIME_TYPE_DIR }
        if (scriptsChild != null) {
            val scriptsDir = LuaScriptStore.dirFor(configDir).apply { mkdirs() }
            for (child in listChildren(context, treeUri, scriptsChild.docId)) {
                if (child.mime == Document.MIME_TYPE_DIR || !child.name.endsWith(".lua", ignoreCase = true)) continue
                val bytes = readChild(context, treeUri, child) ?: continue
                runCatching { File(scriptsDir, LuaScriptStore.safeName(child.name)).writeBytes(bytes) }.onSuccess { count++ }
            }
        }
        return count
    }
}
