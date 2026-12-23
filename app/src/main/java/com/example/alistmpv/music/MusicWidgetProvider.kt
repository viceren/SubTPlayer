package com.example.alistmpv.music

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.widget.RemoteViews
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.example.alistmpv.R


/**
 * 16 种尺寸的本地音乐桌面小组件（对应原版 musiclc.ui.widget.* 的 Big/Medium/.../Immersive）。
 * 共用 Provider，按 appWidgetIds 分别更新；控制按钮经 MediaButtonReceiver 转发给 MusicService。
 */
@UnstableApi
open class MusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id, null)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?
    ) {
        updateOne(context, appWidgetManager, appWidgetId, newOptions)
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    companion object {
        @JvmStatic
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            for (provider in ALL_PROVIDERS) {
                val ids = runCatching { mgr.getAppWidgetIds(ComponentName(context, provider)) }.getOrNull() ?: continue
                for (id in ids) updateOne(context, mgr, id, null)
            }
        }

        private fun updateOne(context: Context, mgr: AppWidgetManager, id: Int, options: Bundle?) {
            val info = runCatching { mgr.getAppWidgetInfo(id) }.getOrNull()
            val layout = layoutFor(info?.initialLayout?.toString()?.substringAfterLast('/') ?: "")
            val views = RemoteViews(context.packageName, layout)
            val player = MusicService.activePlayer()
            val title = player?.currentMediaItem?.mediaMetadata?.title?.toString()
                ?: player?.currentMediaItem?.localConfiguration?.uri?.lastPathSegment
                ?: context.getString(R.string.widget_placeholder)
            val artist = player?.currentMediaItem?.mediaMetadata?.artist?.toString().orEmpty()
            val playing = player?.isPlaying == true
            views.setTextViewText(R.id.widget_title, title)
            runCatching { views.setTextViewText(R.id.widget_artist, artist) }
            runCatching {
                views.setProgressBar(R.id.widget_progress, 100,
                    if (player != null && player.duration > 0)
                        (player.currentPosition * 100 / player.duration).toInt().coerceIn(0, 100)
                    else 0, false)
            }
            runCatching {
                views.setImageViewResource(
                    R.id.btn_play,
                    if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
                )
            }
            views.setOnClickPendingIntent(R.id.btn_play, keyIntent(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
            runCatching { views.setOnClickPendingIntent(R.id.btn_prev, keyIntent(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)) }
            runCatching { views.setOnClickPendingIntent(R.id.btn_next, keyIntent(context, KeyEvent.KEYCODE_MEDIA_NEXT)) }
            runCatching {
                views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(
                    context, 0, Intent(context, com.example.alistmpv.MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                ))
            }
            mgr.updateAppWidget(id, views)
        }

        private fun keyIntent(context: Context, keyCode: Int): PendingIntent {
            val intent = Intent(context, MediaButtonReceiver::class.java).apply {
                action = Intent.ACTION_MEDIA_BUTTON
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            }
            return PendingIntent.getBroadcast(
                context, keyCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        private fun layoutFor(name: String): Int = when (name) {
            "widget_big.xml" -> R.layout.widget_big
            "widget_medium.xml" -> R.layout.widget_medium
            "widget_small.xml" -> R.layout.widget_small
            "widget_tiny.xml" -> R.layout.widget_tiny
            "widget_text.xml" -> R.layout.widget_text
            "widget_circle.xml" -> R.layout.widget_circle
            "widget_poster.xml" -> R.layout.widget_poster
            "widget_vinyl.xml" -> R.layout.widget_vinyl
            else -> R.layout.widget_medium
        }

        /** 16 个独立 Provider 类（AppWidgetProvider 类名即 appwidget-provider 的 android:name 参数）。 */
        val ALL_PROVIDERS: List<Class<out MusicWidgetProvider>> = listOf(
            Big::class.java, Medium::class.java, Small::class.java, Tiny::class.java,
            Compact::class.java, Md3::class.java, Card::class.java, Text::class.java,
            Circle::class.java, Classic::class.java, RetroBig::class.java, RetroSmall::class.java,
            Dial::class.java, Poster::class.java, Vinyl::class.java, Immersive::class.java
        )
    }

    class Big : MusicWidgetProvider()
    class Medium : MusicWidgetProvider()
    class Small : MusicWidgetProvider()
    class Tiny : MusicWidgetProvider()
    class Compact : MusicWidgetProvider()
    class Md3 : MusicWidgetProvider()
    class Card : MusicWidgetProvider()
    class Text : MusicWidgetProvider()
    class Circle : MusicWidgetProvider()
    class Classic : MusicWidgetProvider()
    class RetroBig : MusicWidgetProvider()
    class RetroSmall : MusicWidgetProvider()
    class Dial : MusicWidgetProvider()
    class Poster : MusicWidgetProvider()
    class Vinyl : MusicWidgetProvider()
    class Immersive : MusicWidgetProvider()
}
