package com.giapmn.tvreminder.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuteKeeperTest {
    private val speaker = object : MuteKeeper.Speaker {
        override var isMuted = false
    }
    private var remembered = false

    /** Tạo mới tương đương tiến trình chết rồi chạy lại: chỉ còn những gì đã lưu. */
    private fun keeper() = MuteKeeper(speaker, load = { remembered }, save = { remembered = it })

    @Test
    fun `tắt tiếng rồi trả lại tiếng`() {
        val keeper = keeper()
        keeper.mute()
        assertTrue(speaker.isMuted)
        keeper.restore()
        assertFalse(speaker.isMuted)
    }

    @Test
    fun `người xem đã tự tắt tiếng từ trước thì không mở ra`() {
        speaker.isMuted = true
        val keeper = keeper()
        keeper.mute()
        keeper.restore()
        assertTrue(speaker.isMuted)
    }

    @Test
    fun `trẻ bấm tăng âm lượng thì tắt lại, xong vẫn trả tiếng`() {
        val keeper = keeper()
        keeper.mute()
        speaker.isMuted = false
        keeper.mute()
        assertTrue(speaker.isMuted)
        keeper.restore()
        assertFalse(speaker.isMuted)
    }

    @Test
    fun `tiến trình chết giữa lúc khóa thì lần chạy sau vẫn trả tiếng`() {
        keeper().mute()
        val next = keeper()
        next.mute()
        next.restore()
        assertFalse(speaker.isMuted)
    }

    @Test
    fun `đã trả tiếng thì không đụng vào nút tắt tiếng của người xem nữa`() {
        val keeper = keeper()
        keeper.mute()
        keeper.restore()
        speaker.isMuted = true
        keeper.restore()
        keeper().restore()
        assertTrue(speaker.isMuted)
    }
}
