package com.giapmn.tvreminder.ui

import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.MIN
import com.giapmn.tvreminder.domain.NETFLIX
import com.giapmn.tvreminder.domain.SEC
import com.giapmn.tvreminder.domain.ScreenStatus
import com.giapmn.tvreminder.domain.SessionSimulator
import com.giapmn.tvreminder.domain.YOUTUBE
import com.giapmn.tvreminder.ui.overlay.OverlayContent
import com.giapmn.tvreminder.ui.overlay.formatCountdown
import com.giapmn.tvreminder.ui.overlay.overlayContentOf
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayContentTest {
    private val config = LimitConfig()
    private val tv = SessionSimulator(config)

    private fun content(screen: ScreenStatus) = overlayContentOf(tv.state, screen, tv.engine, config)

    @Test
    fun `chưa đến giờ thì không hiện gì`() {
        tv.watch(NETFLIX, 20 * MIN)
        assertEquals(OverlayContent.None, content(NETFLIX))
    }

    @Test
    fun `còn 5 phút thì báo nhỏ ở góc`() {
        tv.watch(YOUTUBE, 25 * MIN)
        assertEquals(OverlayContent.Warning(AppCategory.YOUTUBE, 5 * MIN), content(YOUTUBE))
    }

    @Test
    fun `lần 1 và 2 là lời nhắc, lần 3 là khóa`() {
        tv.watch(YOUTUBE, 30 * MIN)
        assertEquals(
            OverlayContent.Reminder(1, AppCategory.YOUTUBE, watchedMs = 30 * MIN, restLeftMs = 30 * MIN),
            content(YOUTUBE),
        )
        tv.skipAndWatch(YOUTUBE, 5 * MIN)
        assertEquals(2, (content(YOUTUBE) as OverlayContent.Reminder).stage)
        tv.skipAndWatch(YOUTUBE, 5 * MIN)
        assertEquals(OverlayContent.Lock(AppCategory.YOUTUBE, restLeftMs = 30 * MIN), content(YOUTUBE))
    }

    @Test
    fun `lời nhắc YouTube chỉ nói số phút xem YouTube và đếm ngược giờ nghỉ`() {
        tv.watch(NETFLIX, 10 * MIN).watch(YOUTUBE, 30 * MIN)
        tv.watch(YOUTUBE, 7 * SEC)
        assertEquals(
            OverlayContent.Reminder(1, AppCategory.YOUTUBE, watchedMs = 30 * MIN, restLeftMs = 30 * MIN - 7 * SEC),
            content(YOUTUBE),
        )
    }

    @Test
    fun `đang khóa thì đếm ngược thời gian nghỉ, mở ứng dụng nào cũng vẫn khóa`() {
        tv.watch(YOUTUBE, 30 * MIN).skipAndWatch(YOUTUBE, 5 * MIN).skipAndWatch(YOUTUBE, 5 * MIN)
        tv.watch(NETFLIX, 10 * MIN)
        assertEquals(OverlayContent.Lock(AppCategory.YOUTUBE, restLeftMs = 20 * MIN), content(NETFLIX))
    }

    @Test
    fun `đồng hồ đếm ngược làm tròn lên để không đứng ở 0`() {
        assertEquals("30:00", formatCountdown(30 * MIN))
        assertEquals("1:05", formatCountdown(65 * SEC))
        assertEquals("0:01", formatCountdown(1))
        assertEquals("0:00", formatCountdown(0))
    }
}
