package com.example.alistmpv.music

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

/**
 * 媒体按键接收器（对应原版 musiclc.misc.receiver.MediaButtonReceiver）：
 * 把蓝牙耳机 / 实体媒体键的 KEYCODE_MEDIA_* 事件转发给当前播放的 MediaSession/Player。
 */
@UnstableApi
class MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MEDIA_BUTTON) return
        val key: KeyEvent = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT) ?: return
        if (key.action != KeyEvent.ACTION_DOWN) return
        val player = MusicService.activePlayer() ?: return
        when (key.keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK ->
                if (player.isPlaying) player.pause() else player.play()
            KeyEvent.KEYCODE_MEDIA_NEXT -> player.seekToNextMediaItem()
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> player.seekToPreviousMediaItem()
            KeyEvent.KEYCODE_MEDIA_STOP -> player.stop()
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> player.seekForward()
            KeyEvent.KEYCODE_MEDIA_REWIND -> player.seekBack()
        }
    }
}
