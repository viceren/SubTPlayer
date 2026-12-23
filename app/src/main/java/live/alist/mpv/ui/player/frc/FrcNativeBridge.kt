package live.alist.mpv.ui.player.frc

import android.graphics.SurfaceTexture
import android.util.Log
import android.view.Surface

/**
 * libmpvex_frc.so 的 JNI 桥（包名/类名/方法签名必须与原生导出符号一致：
 * Java_live_alist_mpv_ui_player_frc_FrcNativeBridge_native*）。
 * 对应原版 live.alist.mpv.ui.player.frc.FrcNativeBridge（Kotlin object，字段 a / b）。
 */
object FrcNativeBridge {

    private const val TAG = "mpvEx-FRC"

    @JvmField
    val isAvailable: Boolean = try {
        System.loadLibrary("mpvex_frc")
        true
    } catch (t: Throwable) {
        Log.e(TAG, "[JNI] 加载 libmpvex_frc.so 失败", t)
        false
    }

    external fun nativeCreate(): Long

    external fun nativeDestroy(handle: Long)

    external fun nativeStartRenderThread(handle: Long): Int

    external fun nativeStopRenderThread(handle: Long)

    external fun nativeBindSurfaceTexture(handle: Long, surfaceTexture: SurfaceTexture?)

    external fun nativeSetOutputSurface(handle: Long, surface: Surface?, width: Int, height: Int)

    external fun nativeNotifySourceFrameAvailable(
        handle: Long,
        timestampNs: Long,
        videoWidth: Int,
        videoHeight: Int
    )

    external fun nativeNotifySeekState(handle: Long, isSeeking: Boolean)

    external fun nativeOnVsyncTick(handle: Long, frameTimeNanos: Long)

    external fun nativeUpdateConfig(
        handle: Long,
        enabled: Boolean,
        passthrough: Boolean,
        targetFpsMode: Int,
        targetFps: Float,
        displayRefreshRate: Float,
        sourceFpsHint: Float,
        autoOptions: Boolean,
        qualityLevel: Int,
        animeOptimization: Boolean,
        artifactMaskLevel: Int
    )

    external fun nativeReadTelemetry(handle: Long, outFloats: FloatArray, outInts: IntArray)
}
