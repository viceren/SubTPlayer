package com.example.alistmpv.ui.player

import android.app.Notification
import android.content.Context
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.collect.ImmutableList

/** 通知样式：对应原版 Media Controls / Progress with Chapters。 */
enum class NotificationStyle(val label: String, val pref: String) {
    MEDIA_CONTROLS("Media Controls", "media_controls"),
    PROGRESS_WITH_CHAPTERS("Progress with Chapters", "progress_with_chapters");

    companion object {
        fun fromPref(value: String): NotificationStyle =
            entries.firstOrNull { it.pref == value } ?: MEDIA_CONTROLS
    }
}

/** 根据当前播放位置与时长生成通知副标题（进度/章节信息）。 */
object NotificationStyleHelper {
    fun formatProgressSubtitle(positionMs: Long, durationMs: Long, chapterCount: Long = 0): String {
        val pos = (positionMs / 1000).coerceAtLeast(0L)
        val dur = (durationMs / 1000).coerceAtLeast(0L)
        val progress = if (dur > 0) "${formatClock(pos)} / ${formatClock(dur)}" else formatClock(pos)
        val chapter = if (chapterCount > 0 && dur > 0) {
            val current = (pos * chapterCount / dur).coerceIn(0, chapterCount - 1) + 1
            com.example.alistmpv.prefs.AppText.t(" · 章节 $current/$chapterCount", " · Chapter $current/$chapterCount")
        } else ""
        return progress + chapter
    }

    private fun formatClock(totalSeconds: Long): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
}

/**
 * 自定义 Media3 通知提供者：
 * - Media Controls：保持默认媒体控制按钮。
 * - Progress with Chapters：在默认通知上叠加当前进度/章节文本（兼容 API 24+）。
 */
class StyledMediaNotificationProvider(
    private val context: Context,
    private val style: NotificationStyle
) : MediaNotification.Provider {
    private val delegate = DefaultMediaNotificationProvider(context)

    override fun createNotification(
        session: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        callback: MediaNotification.Provider.Callback
    ): MediaNotification {
        val mediaNotification = delegate.createNotification(session, customLayout, actionFactory, callback)
        if (style != NotificationStyle.PROGRESS_WITH_CHAPTERS) return mediaNotification
        val player = session.player
        val subtitle = NotificationStyleHelper.formatProgressSubtitle(
            player.currentPosition,
            player.duration.takeIf { it != androidx.media3.common.C.TIME_UNSET } ?: 0L
        )
        val title = player.mediaMetadata.title?.toString() ?: com.example.alistmpv.prefs.AppText.t("AlistMpv 复刻", "AlistMpv Replica")
        val base = mediaNotification.notification
        val builder = androidx.core.app.NotificationCompat.Builder(
            context, base.channelId ?: DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID
        )
        builder.apply {
            setSmallIcon(android.R.drawable.ic_media_play)
            setContentTitle(title)
            setContentText(subtitle)
            setOngoing(false)
            setOnlyAlertOnce(true)
            setChannelId(base.channelId ?: DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)
            setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
            setPriority(Notification.PRIORITY_LOW)
        }
        // 保留 Media3 已生成的通知动作与 extras（媒体会话 token）
        val updated = builder.build()
        updated.actions = base.actions
        updated.extras = base.extras
        return MediaNotification(mediaNotification.notificationId, updated)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: android.os.Bundle
    ): Boolean = delegate.handleCustomCommand(session, action, extras)

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        delegate.notificationChannelInfo
}
