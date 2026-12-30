package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SessionEngineParentTest {
    private val tv = SessionSimulator()

    @Test
    fun `Mo khoa bang PIN thi dem lai tu 0`() {
        lock()
        tv.state = tv.engine.unlock(tv.state)
        tv.watch(NETFLIX, 60 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(NETFLIX, SEC)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Them 15 phut tinh tu luc bam, ap dung cho ca YouTube`() {
        lock()
        tv.state = tv.engine.grantBonus(tv.state)
        tv.watch(YOUTUBE, 15 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(YOUTUBE, SEC)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Them gio khi YouTube bi khoa thi YouTube duoc dung 15 phut`() {
        tv.watch(YOUTUBE, 30 * MIN).skipAndWatch(YOUTUBE, 5 * MIN).skipAndWatch(YOUTUBE, 5 * MIN)
        tv.state = tv.engine.grantBonus(tv.state)
        tv.watch(YOUTUBE, 15 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(YOUTUBE, SEC)
        assertEquals(Prompt(1, AppCategory.YOUTUBE), tv.state.prompt)
    }

    @Test
    fun `Tam tat 1 gio thi khong nhac, het gio thi dem lai tu 0`() {
        lock()
        tv.state = tv.engine.exempt(tv.state, Exemption.Timed(tv.elapsed + 60 * MIN, tv.bootId))
        tv.watch(YOUTUBE, 60 * MIN)
        assertNull(tv.state.prompt)
        assertNull(tv.state.exemption)
        assertEquals(0, tv.state.tv.usedMs)
        tv.watch(YOUTUBE, 30 * MIN)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Tam tat den khi tat tivi thi screensaver khong lam het hieu luc`() {
        tv.state = tv.engine.exempt(tv.state, Exemption.UntilScreenOff(tv.bootId))
        tv.watch(NETFLIX, 90 * MIN).watch(ScreenStatus.Dreaming, 5 * MIN).watch(NETFLIX, 90 * MIN)
        assertNotNull(tv.state.exemption)

        tv.screenOff(MIN).watch(NETFLIX, 60 * MIN)
        assertNull(tv.state.exemption)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Tam tat den khi tat tivi het hieu luc neu dich vu chet va bo lo luc tat man hinh`() {
        tv.state = tv.engine.exempt(tv.state, Exemption.UntilScreenOff(tv.bootId))
        tv.watch(NETFLIX, 30 * MIN).passTime(600 * MIN).show(NETFLIX)
        assertNull(tv.state.exemption)
    }

    @Test
    fun `Khoi dong lai thi huy tam tat`() {
        tv.state = tv.engine.exempt(tv.state, Exemption.Timed(tv.elapsed + 120 * MIN, tv.bootId))
        tv.watch(NETFLIX, 10 * MIN).unplug(offMs = MIN).show(NETFLIX)
        assertNull(tv.state.exemption)
        tv.watch(NETFLIX, 60 * MIN)
        assertEquals(1, tv.state.prompt?.stage)
    }

    private fun lock() {
        tv.watch(NETFLIX, 60 * MIN)
            .skipAndWatch(NETFLIX, 5 * MIN)
            .skipAndWatch(NETFLIX, 5 * MIN)
        assertEquals(3, tv.state.prompt?.stage)
    }
}
