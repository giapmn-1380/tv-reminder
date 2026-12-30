package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinGuardTest {
    private var now = ClockReading(elapsedMs = 10 * MIN, wallMs = 0, bootId = 1)

    @Test
    fun `Bon lan sai chua bi chan, lan thu nam cho 1 phut`() {
        val four = fail(PinAttempts(), 4)
        assertEquals(0, PinGuard.remainingWaitMs(four, now))
        val five = fail(four, 1)
        assertEquals(MIN, PinGuard.remainingWaitMs(five, now))
        now = now.copy(elapsedMs = now.elapsedMs + MIN)
        assertEquals(0, PinGuard.remainingWaitMs(five, now))
    }

    @Test
    fun `Moi nam lan sai tiep theo cho lau hon, toi da 15 phut`() {
        assertEquals(5 * MIN, PinGuard.remainingWaitMs(fail(PinAttempts(), 10), now))
        assertEquals(15 * MIN, PinGuard.remainingWaitMs(fail(PinAttempts(), 15), now))
        assertEquals(15 * MIN, PinGuard.remainingWaitMs(fail(PinAttempts(), 40), now))
    }

    @Test
    fun `Khoi dong lai thi phai cho lai tu dau`() {
        val blocked = fail(PinAttempts(), 5)
        val afterBoot = ClockReading(elapsedMs = 30 * SEC, wallMs = 0, bootId = 2)
        assertEquals(30 * SEC, PinGuard.remainingWaitMs(blocked, afterBoot))
        assertEquals(0, PinGuard.remainingWaitMs(blocked, afterBoot.copy(elapsedMs = MIN)))
    }

    @Test
    fun `Bam PIN co salt, chi dung PIN moi khop`() {
        val hash = PinGuard.hash("1234")
        assertTrue(PinGuard.matches("1234", hash))
        assertFalse(PinGuard.matches("1235", hash))
        assertNotEquals(hash, PinGuard.hash("1234"))
        assertFalse(hash.contains("1234"))
    }

    @Test
    fun `Du lieu PIN hong thi khong khop thay vi vang ung dung`() {
        assertFalse(PinGuard.matches("1234", ""))
        assertFalse(PinGuard.matches("1234", "khong-hop-le"))
    }

    @Test
    fun `Nhap them khi dang bi chan khong xoa duoc thoi gian cho`() {
        val blocked = fail(PinAttempts(), 5)
        val again = PinGuard.recordFailure(blocked, now.copy(elapsedMs = now.elapsedMs + SEC))
        assertEquals(MIN, PinGuard.remainingWaitMs(again, now))
    }

    /** Nhập sai liên tiếp, chờ hết thời gian chặn trước mỗi lần nhập. */
    private fun fail(start: PinAttempts, times: Int) = (1..times).fold(start) { attempts, _ ->
        now = now.copy(elapsedMs = now.elapsedMs + PinGuard.remainingWaitMs(attempts, now))
        PinGuard.recordFailure(attempts, now)
    }
}
