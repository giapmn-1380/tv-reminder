package com.giapmn.tvreminder.service

/**
 * Nhớ xem ai đã tắt tiếng, để chỉ trả tiếng khi chính ứng dụng đã tắt. Phải lưu xuống ổ: tivi vẫn im sau khi
 * tiến trình này chết, và có thể cả sau khi khởi động lại.
 */
class MuteKeeper(
    private val speaker: Speaker,
    load: () -> Boolean,
    private val save: (Boolean) -> Unit,
) {
    interface Speaker {
        var isMuted: Boolean
    }

    private var isMutedByUs = load()

    fun mute() {
        if (speaker.isMuted) return
        remember(true)
        speaker.isMuted = true
    }

    /** Gọi bao nhiêu lần cũng được. */
    fun restore() {
        if (!isMutedByUs) return
        speaker.isMuted = false
        remember(false)
    }

    private fun remember(value: Boolean) {
        if (isMutedByUs == value) return
        isMutedByUs = value
        save(value)
    }
}
