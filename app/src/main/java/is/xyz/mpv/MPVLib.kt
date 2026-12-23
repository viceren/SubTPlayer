package `is`.xyz.mpv

import android.content.Context
import android.graphics.Bitmap
import android.view.Surface
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * libmpv JNI 封装（对应原版 is.xyz.mpv.MPVLib）。
 * 原生库：libplayer.so -> libmpv.so / libffmpeg.so / libc++_shared.so（位于 jniLibs/arm64-v8a）。
 * 类名、方法名与描述符必须与 libplayer.so 中的 Java_is_xyz_mpv_MPVLib_* 符号及回调查找一致。
 */
object MPVLib {
    /** 自定义流回调（对应原版 MPVLib$Stream；支持 media3iso 等场景时使用）。 */
    interface Stream {
        fun read(buffer: ByteBuffer): Int
        fun seek(offset: Long): Long
        fun size(): Long
        fun close()
        fun cancel()
    }

    interface EventObserver {
        fun event(eventId: Int)
    }

    interface LogObserver {
        fun log(prefix: String, level: Int, text: String)
    }

    /** 供 Java/Kotlin 调用方接收 mpv 回调的简化监听器。 */
    interface Listener {
        fun onProperty(name: String, value: Any?)
        fun onEvent(eventId: Int, node: MPVNode?)
        fun onEndFile(reason: Int, error: Int, name: String?)
        fun onLog(prefix: String, level: Int, text: String)
    }

    @Volatile
    var listener: Listener? = null

    private val loadResult: Throwable? by lazy {
        runCatching { System.loadLibrary("player") }.exceptionOrNull()
    }

    val isAvailable: Boolean get() = loadResult == null

    fun ensureLoaded(): Boolean = isAvailable

    private val streams = ConcurrentHashMap<String, Stream>()
    private val observers = CopyOnWriteArrayList<EventObserver>()
    private val logObservers = CopyOnWriteArrayList<LogObserver>()

    // ---------------- native methods ----------------
    external fun create(context: Context)
    external fun init()
    external fun destroy()
    external fun destroyNative(): Int
    external fun command(args: Array<String>)
    external fun commandResult(args: Array<String>): Int
    external fun commandNode(args: Array<String>): MPVNode?
    external fun enqueueCommand(requestId: Long, args: Array<String>): Int
    external fun enqueueCommandLongResult(requestId: Long, name: String, args: Array<String>): Int
    external fun setOptionString(name: String, value: String): Int
    external fun getPropertyInt(name: String): Int?
    external fun getPropertyDouble(name: String): Double?
    external fun getPropertyBoolean(name: String): Boolean?
    external fun getPropertyString(name: String): String?
    external fun getPropertyByteArray(name: String): ByteArray?
    external fun getPropertyNode(name: String): MPVNode?
    external fun setPropertyInt(name: String, value: Int): Int
    external fun setPropertyDouble(name: String, value: Double): Int
    external fun setPropertyBoolean(name: String, value: Boolean): Int
    external fun setPropertyString(name: String, value: String)
    external fun setPropertyNode(name: String, value: MPVNode?)
    external fun observeProperty(name: String, id: Int): Int
    external fun attachSurface(surface: Surface)
    external fun replaceSurface(surface: Surface)
    external fun detachSurface()
    external fun attachOsdSurface(surface: Surface)
    external fun replaceOsdSurface(surface: Surface)
    external fun detachOsdSurface()
    external fun grabThumbnail(width: Int): Bitmap?
    external fun grabThumbnailFast(path: String, position: Double, width: Int, precise: Boolean): Bitmap?
    external fun setThumbnailJavaVM(context: Context)
    external fun clearThumbnailCache()

    // ---------------- wrappers ----------------
    fun getPropertyLong(name: String): Long? = getPropertyDouble(name)?.toLong()
    fun getPropertyFloat(name: String): Float? = getPropertyDouble(name)?.toFloat()
    fun setPropertyLong(name: String, value: Long): Int = setPropertyDouble(name, value.toDouble())
    fun setPropertyFloat(name: String, value: Float): Int = setPropertyDouble(name, value.toDouble())

    fun addObserver(observer: EventObserver) { observers.add(observer) }
    fun removeObserver(observer: EventObserver) { observers.remove(observer) }
    fun addLogObserver(observer: LogObserver) { logObservers.add(observer) }
    fun removeLogObserver(observer: LogObserver) { logObservers.remove(observer) }

    @JvmStatic
    fun openStream(uri: String): Stream? = streams[uri]
    fun registerStream(uri: String, stream: Stream) { streams[uri] = stream }
    fun unregisterStream(uri: String) { streams.remove(uri) }
    fun clearManagedState() { streams.clear() }

    // ---------------- callbacks from native ----------------
    @JvmStatic
    fun eventProperty(property: String) {
        listener?.onProperty(property, null)
    }

    @JvmStatic
    fun eventProperty(property: String, value: Double) {
        listener?.onProperty(property, value)
    }

    @JvmStatic
    fun eventProperty(property: String, value: Long) {
        listener?.onProperty(property, value)
    }

    @JvmStatic
    fun eventProperty(property: String, value: MPVNode?) {
        listener?.onProperty(property, value)
    }

    @JvmStatic
    fun eventProperty(property: String, value: String?) {
        listener?.onProperty(property, value)
    }

    @JvmStatic
    fun eventProperty(property: String, value: Boolean) {
        listener?.onProperty(property, value)
    }

    @JvmStatic
    fun eventCommandReply(requestId: Long, result: Int) {
    }

    @JvmStatic
    fun eventCommandReply(requestId: Long, result: Int, resultLong: Long) {
    }

    @JvmStatic
    fun eventEndFile(reason: Int, error: Int, name: String?) {
        listener?.onEndFile(reason, error, name)
    }

    @JvmStatic
    fun event(eventId: Int, node: MPVNode?) {
        listener?.onEvent(eventId, node)
    }

    @JvmStatic
    fun logMessage(prefix: String, level: Int, text: String) {
        listener?.onLog(prefix, level, text)
    }
}
