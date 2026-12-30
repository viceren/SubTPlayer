package com.example.alistmpv.music

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.ui.player.NotificationStyle
import com.example.alistmpv.ui.player.StyledMediaNotificationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext

/**
 * 本地音乐播放服务（对应原版 musiclc.service.MusicService / ExampleLibraryPlaybackService）。
 * 基于 Media3 MediaSessionService + ExoPlayer，支持 MediaController / 系统媒体控制。
 */
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val style = runCatching {
            runBlocking { GlobalContext.get().get<AdvancedPreferences>().notificationStyle.first() }
        }.getOrDefault("media_controls")
        setMediaNotificationProvider(StyledMediaNotificationProvider(this, NotificationStyle.fromPref(style)))
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        mediaSession = MediaSession.Builder(this, player).build()
        active = this
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = MusicWidgetProvider.updateAll(this@MusicService)
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                MusicWidgetProvider.updateAll(this@MusicService)
            }
            override fun onPlaybackStateChanged(playbackState: Int) = MusicWidgetProvider.updateAll(this@MusicService)
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        if (active === this) active = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var active: MusicService? = null

        @JvmStatic
        fun activePlayer(): androidx.media3.common.Player? = active?.mediaSession?.player

        /** 从任意页面直接让音乐服务播放一组 URI（MediaController 连接后下发）。 */
        fun playUris(context: android.content.Context, titles: ArrayList<String>, uris: ArrayList<String>, index: Int) {
            if (uris.isEmpty()) return
            val token = androidx.media3.session.SessionToken(
                context, android.content.ComponentName(context, MusicService::class.java)
            )
            androidx.media3.session.MediaController.Builder(context, token).buildAsync().apply {
                addListener({
                    runCatching {
                        val controller = get()
                        val items = uris.mapIndexed { i, u ->
                            androidx.media3.common.MediaItem.Builder()
                                .setUri(u)
                                .setMediaId(uris.hashCode().toString() + i)
                                .setMediaMetadata(
                                    androidx.media3.common.MediaMetadata.Builder()
                                        .setTitle(titles.getOrNull(i).orEmpty())
                                        .build()
                                )
                                .build()
                        }
                        controller.setMediaItems(items, index.coerceIn(0, items.lastIndex), 0L)
                        controller.prepare()
                        controller.play()
                    }
                }, { it.run() })
            }
        }
    }
}
