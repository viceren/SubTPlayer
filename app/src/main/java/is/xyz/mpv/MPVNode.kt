package `is`.xyz.mpv

/**
 * mpv 节点值（对应原版 is.xyz.mpv.MPVNode）。
 * 类名/内部类名/字段名(value) 必须与 libplayer.so 的 JNI 查找保持一致。
 */
open class MPVNode {
    open fun asArray(): Array<MPVNode>? = (this as? ArrayNode)?.value
    open fun asBoolean(): Boolean? = (this as? BooleanNode)?.value
    open fun asByteArray(): ByteArray? = (this as? ByteArrayNode)?.value
    open fun asDouble(): Double? = (this as? DoubleNode)?.value
    open fun asInt(): Long? = (this as? IntNode)?.value
    open fun asMap(): Map<String, MPVNode>? = (this as? MapNode)?.value
    open fun asString(): String? = (this as? StringNode)?.value

    fun get(index: Int): MPVNode? = asArray()?.getOrNull(index)
    fun get(key: String): MPVNode? = asMap()?.get(key)
    fun keys(): Set<String> = asMap()?.keys ?: emptySet()
    fun size(): Int = asArray()?.size ?: asMap()?.size ?: 0
    fun isEmpty(): Boolean = size() == 0

    fun toJson(): String = when (this) {
        is None -> "null"
        is BooleanNode -> value.toString()
        is IntNode -> value.toString()
        is DoubleNode -> value.toString()
        is StringNode -> "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        is ByteArrayNode -> "\"<${value.size} bytes>\""
        is ArrayNode -> value.joinToString(prefix = "[", postfix = "]", separator = ",") { it.toJson() }
        is MapNode -> value.entries.joinToString(prefix = "{", postfix = "}", separator = ",") {
            "\"" + it.key + "\":" + it.value.toJson()
        }
        else -> "null"
    }

    data class ArrayNode(val value: Array<MPVNode>) : MPVNode()
    data class BooleanNode(val value: Boolean) : MPVNode()
    data class ByteArrayNode(val value: ByteArray) : MPVNode()
    data class DoubleNode(val value: Double) : MPVNode()
    data class IntNode(val value: Long) : MPVNode()
    data class MapNode(val value: Map<String, MPVNode>) : MPVNode()
    object None : MPVNode()
    data class StringNode(val value: String) : MPVNode()
}
