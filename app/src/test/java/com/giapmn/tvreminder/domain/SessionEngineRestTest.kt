package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SessionEngineRestTest {
    private val tv = SessionSimulator()

    @Test
    fun `Nghi 29 phut van dem tiep, 30 phut thi ve 0`() {
        tv.watch(NETFLIX, 40 * MIN).screenOff(29 * MIN)
        assertEquals(40 * MIN, tv.state.tv.usedMs)

        tv.watch(NETFLIX, 5 * MIN).screenOff(30 * MIN)
        assertEquals(0, tv.state.tv.usedMs)
    }

    @Test
    fun `Nghi ngat quang khong duoc cong don`() {
        tv.watch(NETFLIX, 40 * MIN).screenOff(20 * MIN).watch(NETFLIX, MIN).screenOff(20 * MIN)
        assertEquals(41 * MIN, tv.state.tv.usedMs)
    }

    @Test
    fun `Screensaver tinh la nghi`() {
        tv.watch(NETFLIX, 40 * MIN).watch(ScreenStatus.Dreaming, 30 * MIN)
        assertEquals(0, tv.state.tv.usedMs)
    }

    @Test
    fun `Khoa tu mo sau dung 30 phut va dem lai tu 0`() {
        lock()
        tv.watch(NETFLIX, 30 * MIN - SEC)
        assertEquals(3, tv.state.prompt?.stage)
        assertEquals(SEC, tv.engine.remainingRestMs(tv.state))
        tv.watch(NETFLIX, SEC)
        assertNull(tv.state.prompt)
        assertEquals(0, tv.state.tv.usedMs)
    }

    @Test
    fun `Tat man hinh luc dang khoa van tinh la nghi`() {
        lock()
        tv.watch(NETFLIX, 10 * MIN).screenOff(15 * MIN)
        assertEquals(3, tv.state.prompt?.stage)
        assertEquals(5 * MIN, tv.engine.remainingRestMs(tv.state))
    }

    @Test
    fun `De man hinh nhac 30 phut khong bam gi thi coi nhu da nghi`() {
        tv.watch(YOUTUBE, 30 * MIN)
        assertNotNull(tv.state.prompt)
        tv.watch(YOUTUBE, 30 * MIN)
        assertNull(tv.state.prompt)
        assertEquals(0, tv.state.youtube.usedMs)
    }

    @Test
    fun `Rut dien roi cam lai ngay thi van khoa phan con thieu`() {
        lock()
        tv.watch(NETFLIX, 10 * MIN).unplug(offMs = 2 * MIN).show(NETFLIX)
        assertEquals(3, tv.state.prompt?.stage)
        assertEquals(18 * MIN, tv.engine.remainingRestMs(tv.state))
    }

    @Test
    fun `Rut dien du 30 phut thi duoc xem lai`() {
        lock()
        tv.unplug(offMs = 30 * MIN).show(NETFLIX)
        assertNull(tv.state.prompt)
    }

    @Test
    fun `Rut dien khi dang xem khong lam mat so phut da xem`() {
        tv.watch(NETFLIX, 50 * MIN).unplug(offMs = MIN).watch(NETFLIX, 10 * MIN)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Dong ho sai sau khi mat dien thi cho dong bo roi moi tinh nghi`() {
        lock()
        val error = -5 * 365 * 24 * 60 * MIN
        tv.unplug(offMs = 45 * MIN, clockErrorMs = error).watch(NETFLIX, MIN)
        assertEquals(3, tv.state.prompt?.stage)

        tv.wall -= error
        tv.show(NETFLIX)
        assertNull(tv.state.prompt)
    }

    @Test
    fun `Dong bo dong ho muon khong duoc cong nghi vao lan khoa sau khi bat may`() {
        tv.watch(NETFLIX, 60 * MIN).skipAndWatch(NETFLIX, 5 * MIN).skipAndWatch(NETFLIX, 4 * MIN)
        val error = -60 * MIN
        tv.unplug(offMs = 10 * MIN, clockErrorMs = error).watch(NETFLIX, 2 * MIN)
        assertEquals(3, tv.state.prompt?.stage)
        val before = tv.engine.remainingRestMs(tv.state)

        tv.wall -= error
        tv.show(NETFLIX)
        assertEquals(before, tv.engine.remainingRestMs(tv.state))
    }

    @Test
    fun `Chinh dong ho trong cung lan khoi dong khong mo duoc khoa`() {
        lock()
        tv.wall += 24 * 60 * MIN
        tv.watch(NETFLIX, MIN)
        assertEquals(29 * MIN, tv.engine.remainingRestMs(tv.state))
    }

    @Test
    fun `Chinh dong ho nhieu gio sau khi bat may khong duoc tinh la nghi`() {
        tv.watch(NETFLIX, 20 * MIN).unplug(offMs = MIN).watch(NETFLIX, 40 * MIN)
        tv.wall += 24 * 60 * MIN
        tv.show(NETFLIX)
        assertEquals(60 * MIN, tv.state.tv.usedMs)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Dich vu chet khi man hinh bat thi khoang trong khong tinh vao dau`() {
        tv.watch(NETFLIX, 40 * MIN).passTime(45 * MIN).show(NETFLIX)
        assertEquals(40 * MIN, tv.state.tv.usedMs)
        assertNull(tv.state.prompt)
    }

    @Test
    fun `Dich vu chet khi dang khoa thi khoang trong khong tinh la nghi`() {
        lock()
        tv.passTime(45 * MIN).show(NETFLIX)
        assertEquals(3, tv.state.prompt?.stage)
    }

    @Test
    fun `Rut dien hai lan khi dong ho sai khong mo duoc khoa`() {
        lock()
        val error = -5 * 365 * 24 * 60 * MIN
        tv.unplug(offMs = MIN, clockErrorMs = error).watch(NETFLIX, MIN).unplug(offMs = MIN)
        tv.wall -= error
        tv.show(NETFLIX)
        assertEquals(3, tv.state.prompt?.stage)
        // Nghỉ thật: 1 phút tắt + 40 giây khởi động + 1 phút bị khóa + 1 phút tắt.
        assertEquals(30 * MIN - (3 * MIN + 40 * SEC), tv.engine.remainingRestMs(tv.state))
    }

    @Test
    fun `Mat dien ca dem, bat man hinh muon van duoc tinh la da nghi`() {
        tv.watch(NETFLIX, 55 * MIN).unplug(offMs = 600 * MIN, bootMs = 15 * MIN).watch(NETFLIX, 6 * MIN)
        assertNull(tv.state.prompt)
        assertEquals(6 * MIN, tv.state.tv.usedMs)
    }

    @Test
    fun `Tat gio tu dong roi chinh ngay ngay sau khi bat may khong duoc tinh la nghi`() {
        tv.watch(NETFLIX, 55 * MIN).unplug(offMs = MIN).watch(NETFLIX, MIN)
        tv.isAutoTime = false
        tv.wall += 24 * 60 * MIN
        tv.watch(NETFLIX, MIN)
        assertEquals(57 * MIN, tv.state.tv.usedMs)
    }

    private fun lock() {
        tv.watch(NETFLIX, 60 * MIN)
            .skipAndWatch(NETFLIX, 5 * MIN)
            .skipAndWatch(NETFLIX, 5 * MIN)
        assertEquals(3, tv.state.prompt?.stage)
    }
}
