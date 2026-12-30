package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardConfigTest {
    private var config = GuardConfig().withPin("1234")
    private var now = ClockReading(elapsedMs = 10 * MIN, wallMs = 0, bootId = 1)

    private fun enter(pin: String): PinResult {
        val (next, result) = config.checkPin(pin, now)
        config = next
        return result
    }

    @Test
    fun `chưa đặt PIN thì chưa hoạt động`() {
        assertFalse(GuardConfig().isActive)
        assertTrue(config.isActive)
    }

    @Test
    fun `chưa đặt PIN thì không PIN nào được coi là đúng`() {
        val (_, result) = GuardConfig().checkPin("0000", now)
        assertTrue(result is PinResult.Wrong)
    }

    @Test
    fun `nhập sai thì báo số lần còn lại, sai lần thứ năm thì phải chờ`() {
        assertEquals(listOf(4, 3, 2, 1).map(PinResult::Wrong), List(4) { enter("0000") })
        assertEquals(PinResult.Blocked(MIN), enter("0000"))
    }

    @Test
    fun `đang phải chờ thì PIN đúng cũng không vào được`() {
        repeat(5) { enter("0000") }
        now = now.copy(elapsedMs = now.elapsedMs + 20 * SEC)
        assertEquals(PinResult.Blocked(40 * SEC), enter("1234"))
        now = now.copy(elapsedMs = now.elapsedMs + 40 * SEC)
        assertEquals(PinResult.Ok, enter("1234"))
    }

    @Test
    fun `nhập đúng thì xóa các lần sai trước đó`() {
        repeat(4) { enter("0000") }
        assertEquals(PinResult.Ok, enter("1234"))
        assertEquals(PinResult.Wrong(4), enter("0000"))
    }

    @Test
    fun `đổi PIN thì PIN cũ hết hiệu lực`() {
        config = config.withPin("9999")
        assertTrue(enter("1234") is PinResult.Wrong)
        assertEquals(PinResult.Ok, enter("9999"))
    }

    @Test
    fun `chọn lại đúng nhóm mặc định thì không lưu thừa`() {
        val youtube = "com.google.android.youtube.tv"
        val changed = config.withCategory(youtube, AppCategory.IGNORED)
        assertEquals(mapOf(youtube to AppCategory.IGNORED), changed.appCategories)
        assertEquals(emptyMap<String, AppCategory>(), changed.withCategory(youtube, AppCategory.YOUTUBE).appCategories)
    }
}
