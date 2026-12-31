package com.example.alistmpv.ui.player

/** 首页视频搜索的纯过滤逻辑（对齐原版高级搜索过滤）。 */
object VideoSearchFilter {
    enum class Field(val labelZh: String, val labelEn: String) {
        ALL("全部", "All"), NAME("文件名", "File name"), FOLDER("文件夹", "Folder"), PATH("路径", "Path");

        val label: String get() = com.example.alistmpv.prefs.AppText.t(labelZh, labelEn)
    }

    data class VideoFields(val name: String, val folderName: String, val path: String)

    fun matches(video: VideoFields, query: String, field: Field): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return when (field) {
            Field.ALL -> video.name.contains(q, true) || video.folderName.contains(q, true) || video.path.contains(q, true)
            Field.NAME -> video.name.contains(q, true)
            Field.FOLDER -> video.folderName.contains(q, true)
            Field.PATH -> video.path.contains(q, true)
        }
    }

    fun recordHistory(history: List<String>, query: String, maxItems: Int = 8): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return history
        val out = ArrayList<String>()
        out.add(q)
        for (item in history) {
            if (item.equals(q, true)) continue
            out.add(item)
            if (out.size >= maxItems) break
        }
        return out
    }
}
