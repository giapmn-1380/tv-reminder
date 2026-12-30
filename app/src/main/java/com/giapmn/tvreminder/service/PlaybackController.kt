package com.giapmn.tvreminder.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.view.KeyEvent

/** Làm im tivi khi lớp phủ hiện lên. Mỗi ứng dụng nghe theo một cách nên dùng cả ba: pause, audio focus, mute. */
class PlaybackController(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                .build(),
        )
        .setOnAudioFocusChangeListener { }
        .build()

    private var mutedByUs = false

    fun silence(): String {
        pressPause()
        val focus = audio.requestAudioFocus(focusRequest)
        mute()
        return "focusGranted=${focus == AudioManager.AUDIOFOCUS_REQUEST_GRANTED} ${describe()}"
    }

    /**
     * Gọi đều đặn khi lớp phủ còn hiện: phím âm lượng không đi qua bộ lọc phím nên trẻ bấm là có tiếng lại.
     * Trả về true nếu vừa phải tắt tiếng lại.
     */
    fun keepSilent(): Boolean {
        if (audio.isMusicActive) pressPause()
        return mute()
    }

    private fun mute(): Boolean {
        if (audio.isStreamMute(AudioManager.STREAM_MUSIC)) return false
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
        mutedByUs = true
        return true
    }

    fun restore() {
        if (mutedByUs) audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
        mutedByUs = false
        audio.abandonAudioFocusRequest(focusRequest)
    }

    fun describe(): String =
        "musicActive=${audio.isMusicActive} muted=${audio.isStreamMute(AudioManager.STREAM_MUSIC)} " +
            "volumeFixed=${audio.isVolumeFixed}"

    private fun pressPause() {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
    }
}
