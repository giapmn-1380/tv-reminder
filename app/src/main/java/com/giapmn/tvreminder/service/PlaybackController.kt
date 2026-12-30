package com.giapmn.tvreminder.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.view.KeyEvent
import androidx.core.content.edit

/** Làm im tivi khi lớp phủ hiện lên. Mỗi ứng dụng nghe theo một cách nên dùng cả ba: pause, audio focus, mute. */
class PlaybackController(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)

    private val speaker = object : MuteKeeper.Speaker {
        override var isMuted: Boolean
            get() = audio.isStreamMute(AudioManager.STREAM_MUSIC)
            set(value) {
                val direction = if (value) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            }
    }
    private val muteKeeper = MuteKeeper(
        speaker,
        load = { prefs.getBoolean(KEY_MUTED_BY_US, false) },
        save = { prefs.edit { putBoolean(KEY_MUTED_BY_US, it) } },
    )

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                .build(),
        )
        .setOnAudioFocusChangeListener { }
        .build()
    private var hasFocus = false

    fun silence() {
        pressPause()
        hasFocus = audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        muteKeeper.mute()
    }

    /**
     * Gọi đều đặn khi lớp phủ còn hiện: phím âm lượng không đi qua bộ lọc phím nên trẻ bấm là có tiếng lại.
     * Có ứng dụng phát lại (trợ lý giọng nói mở lên chẳng hạn) thì dừng tiếp.
     */
    fun keepSilent() {
        if (audio.isMusicActive) pressPause()
        muteKeeper.mute()
    }

    /** Gọi bao nhiêu lần cũng được. */
    fun restore() {
        muteKeeper.restore()
        if (hasFocus) audio.abandonAudioFocusRequest(focusRequest)
        hasFocus = false
    }

    fun describe(): String = "musicActive=${audio.isMusicActive} muted=${speaker.isMuted}"

    private fun pressPause() {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
    }

    private companion object {
        const val KEY_MUTED_BY_US = "muted_by_us"
    }
}
