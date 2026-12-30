package com.giapmn.tvreminder.service

import com.giapmn.tvreminder.domain.Activity
import com.giapmn.tvreminder.domain.ClockReading
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.MIN
import com.giapmn.tvreminder.domain.NETFLIX
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.SEC
import com.giapmn.tvreminder.domain.ScreenStatus
import com.giapmn.tvreminder.domain.SessionState
import com.giapmn.tvreminder.domain.UsageMeter
import com.giapmn.tvreminder.domain.YOUTUBE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionControllerTest {
    private var elapsed = 100 * SEC
    private val saved = mutableListOf<SessionState>()

    private fun controller(initial: SessionState = SessionState()) = SessionController(
        limits = LimitConfig(),
        initial = initial,
        clock = { ClockReading(elapsed, 1_800_000_000_000 + elapsed, bootId = 1) },
        save = { saved += it },
    )

    private fun SessionController.watch(screen: ScreenStatus, durationMs: Long) = repeat((durationMs / SEC).toInt()) {
        elapsed += SEC
        update(screen)
    }

    @Test
    fun `đang xem đều thì cứ 30 giây lưu một lần`() {
        val controller = controller()
        controller.update(NETFLIX)
        saved.clear()
        controller.watch(NETFLIX, 5 * MIN)
        assertEquals(10, saved.size)
    }

    @Test
    fun `hiện màn hình nhắc thì lưu ngay`() {
        val controller = controller()
        controller.update(YOUTUBE)
        controller.watch(YOUTUBE, 30 * MIN - SEC)
        saved.clear()
        controller.watch(YOUTUBE, SEC)
        assertNotNull(saved.single().prompt)
    }

    @Test
    fun `tắt màn hình thì lưu ngay để rút điện sau đó vẫn tính là nghỉ`() {
        val controller = controller()
        controller.update(NETFLIX)
        controller.watch(NETFLIX, 10 * SEC)
        saved.clear()
        elapsed += SEC
        controller.update(ScreenStatus.Off)
        assertEquals(1, saved.size)
    }

    @Test
    fun `bỏ qua thì lưu ngay, rút điện không làm hiện lại lời nhắc cũ`() {
        val controller = controller()
        controller.update(YOUTUBE)
        controller.watch(YOUTUBE, 30 * MIN)
        saved.clear()
        controller.skip()
        assertNull(controller.state.value.prompt)
        assertNull(saved.single().prompt)
        assertEquals(1, saved.single().youtube.acknowledgedStage)
    }

    @Test
    fun `đang khóa cũng chỉ 30 giây lưu một lần`() {
        val controller = controller()
        controller.update(YOUTUBE)
        controller.watch(YOUTUBE, 30 * MIN)
        saved.clear()
        controller.watch(YOUTUBE, 5 * MIN)
        assertEquals(10, saved.size)
    }

    @Test
    fun `khởi động lại máy thì lưu ngay dù đồng hồ máy chạy lại từ đầu`() {
        val beforeReboot = SessionState(
            lastReading = ClockReading(elapsedMs = 500 * MIN, wallMs = 1_800_000_000_000, bootId = 0),
            lastActivity = Activity.WATCHING_TV,
            tv = UsageMeter(usedMs = 20 * MIN),
        )
        val controller = controller(beforeReboot)
        controller.update(NETFLIX)
        assertEquals(1, saved.single().lastReading?.bootId)
    }

    @Test
    fun `tiến trình chết rồi chạy lại thì đếm tiếp`() {
        val first = controller()
        first.update(YOUTUBE)
        first.watch(YOUTUBE, 20 * MIN)
        val second = controller(saved.last())
        second.update(YOUTUBE)
        second.watch(YOUTUBE, 9 * MIN)
        assertNull(second.state.value.prompt)
        second.watch(YOUTUBE, MIN)
        assertNotNull(second.state.value.prompt)
    }

    @Test
    fun `phụ huynh mở khóa thì về phiên mới và lưu ngay`() {
        val controller = lockedController()
        controller.perform(ParentAction.UNLOCK)
        assertNull(controller.state.value.prompt)
        assertEquals(0, controller.state.value.youtube.usedMs)
        assertTrue(saved.isNotEmpty())
    }

    @Test
    fun `phụ huynh cho thêm 15 phút thì sau 15 phút nhắc lại từ lần 1`() {
        val controller = lockedController()
        controller.perform(ParentAction.BONUS)
        controller.update(YOUTUBE)
        controller.watch(YOUTUBE, 15 * MIN - SEC)
        assertNull(controller.state.value.prompt)
        controller.watch(YOUTUBE, SEC)
        assertEquals(1, controller.state.value.prompt?.stage)
    }

    @Test
    fun `phụ huynh tạm tắt 1 giờ và 2 giờ thì đúng chừng đó thời gian không nhắc`() {
        for ((action, durationMs) in listOf(ParentAction.PAUSE_1H to 60 * MIN, ParentAction.PAUSE_2H to 120 * MIN)) {
            val controller = lockedController()
            controller.perform(action)
            controller.watch(YOUTUBE, durationMs - SEC)
            assertNotNull(controller.state.value.exemption)
            assertNull(controller.state.value.prompt)
            controller.watch(YOUTUBE, SEC)
            assertNull(controller.state.value.exemption)
        }
    }

    @Test
    fun `phụ huynh tạm tắt đến khi tắt tivi`() {
        val controller = lockedController()
        controller.perform(ParentAction.PAUSE_UNTIL_OFF)
        controller.watch(YOUTUBE, 180 * MIN)
        assertNotNull(controller.state.value.exemption)
        elapsed += SEC
        controller.update(ScreenStatus.Off)
        assertNull(controller.state.value.exemption)
    }

    @Test
    fun `đổi giới hạn thì mở phiên mới theo giới hạn mới`() {
        val controller = lockedController()
        controller.changeLimits(LimitConfig(youtubeLimitMs = 10 * MIN))
        assertNull(controller.state.value.prompt)
        assertEquals(0, controller.state.value.youtube.usedMs)
        controller.update(YOUTUBE)
        controller.watch(YOUTUBE, 10 * MIN - SEC)
        assertNull(controller.state.value.prompt)
        controller.watch(YOUTUBE, SEC)
        assertEquals(1, controller.state.value.prompt?.stage)
    }

    @Test
    fun `đang xem dở mà đếm lại hoặc đổi giới hạn thì lưu ngay, rút điện không lấy lại số cũ`() {
        val resets = listOf<SessionController.() -> Unit>(
            { perform(ParentAction.UNLOCK) },
            { changeLimits(LimitConfig(tvLimitMs = 90 * MIN)) },
        )
        for (reset in resets) {
            val controller = controller()
            controller.update(NETFLIX)
            controller.watch(NETFLIX, 20 * MIN)
            saved.clear()
            controller.reset()
            assertEquals(listOf(0L), saved.map { it.tv.usedMs })
        }
    }

    private fun lockedController() = controller().apply {
        repeat(3) {
            skip()
            update(YOUTUBE)
            watch(YOUTUBE, if (it == 0) 30 * MIN else 5 * MIN)
        }
        assertTrue(state.value.prompt?.isLock == true)
        saved.clear()
    }
}
