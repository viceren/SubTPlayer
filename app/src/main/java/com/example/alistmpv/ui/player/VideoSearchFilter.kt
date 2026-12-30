package com.example.alistmpv.ui.player

/** 首页视频搜索的纯过滤逻辑（对齐原版高级搜索过滤）。 */
object VideoSearchFilter {
    enum class Field(val label: String) {
        ALL("全部"), NAME("文件名"), FOLDER("文件夹"), PATH("路径")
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
