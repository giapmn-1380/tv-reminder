package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LimitFieldTest {
    private val limits = LimitConfig()

    @Test
    fun `mỗi lần bấm đổi đúng một nấc và chỉ đổi mục đang chọn`() {
        assertEquals(limits.copy(tvLimitMs = 65 * MIN), LimitField.TV.step(limits, +1))
        assertEquals(limits.copy(youtubeLimitMs = 25 * MIN), LimitField.YOUTUBE.step(limits, -1))
        assertEquals(limits.copy(reminderIntervalMs = 6 * MIN), LimitField.INTERVAL.step(limits, +1))
        assertEquals(limits.copy(restMs = 35 * MIN), LimitField.REST.step(limits, +1))
    }

    @Test
    fun `không vượt quá khoảng cho phép`() {
        for (field in LimitField.entries) {
            val lowest = (1..100).fold(limits) { current, _ -> field.step(current, -1) }
            val highest = (1..100).fold(limits) { current, _ -> field.step(current, +1) }
            assertEquals(field.minutes.first, field.minutesOf(lowest))
            assertEquals(field.minutes.last, field.minutesOf(highest))
        }
    }
}
