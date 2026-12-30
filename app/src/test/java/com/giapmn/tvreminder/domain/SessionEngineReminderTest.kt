package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionEngineReminderTest {
    private val tv = SessionSimulator()

    @Test
    fun `YouTube nhac o phut 30, 35 va khoa o phut 40`() {
        tv.watch(YOUTUBE, 30 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(YOUTUBE, SEC)
        assertEquals(Prompt(1, AppCategory.YOUTUBE), tv.state.prompt)

        tv.skipAndWatch(YOUTUBE, 5 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(YOUTUBE, SEC)
        assertEquals(Prompt(2, AppCategory.YOUTUBE), tv.state.prompt)

        tv.skipAndWatch(YOUTUBE, 5 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(YOUTUBE, SEC)
        assertEquals(Prompt(3, AppCategory.YOUTUBE), tv.state.prompt)
        assertTrue(tv.state.prompt!!.isLock)
        assertEquals(40 * MIN, tv.state.youtube.usedMs)
    }

    @Test
    fun `Ung dung khac nhac o phut 60, 65 va khoa o phut 70`() {
        tv.watch(NETFLIX, 60 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(NETFLIX, SEC)
        assertEquals(Prompt(1, AppCategory.TV), tv.state.prompt)
        tv.skipAndWatch(NETFLIX, 5 * MIN)
        assertEquals(Prompt(2, AppCategory.TV), tv.state.prompt)
        assertEquals(65 * MIN, tv.state.tv.usedMs)
        tv.skipAndWatch(NETFLIX, 5 * MIN)
        assertEquals(Prompt(3, AppCategory.TV), tv.state.prompt)
        assertEquals(70 * MIN, tv.state.tv.usedMs)
    }

    @Test
    fun `Khong bo qua duoc lan thu ba`() {
        lockByYoutube()
        tv.skip()
        assertEquals(3, tv.state.prompt?.stage)
    }

    @Test
    fun `Khoa do YouTube van khoa khi chuyen sang ung dung khac`() {
        lockByYoutube()
        tv.watch(NETFLIX, MIN)
        assertEquals(3, tv.state.prompt?.stage)
    }

    @Test
    fun `YouTube tinh ca vao gio tivi`() {
        tv.watch(NETFLIX, 40 * MIN).watch(YOUTUBE, 20 * MIN)
        assertEquals(Prompt(1, AppCategory.TV), tv.state.prompt)
    }

    @Test
    fun `Doi ung dung thi bo dem YouTube tam dung va giu nguyen`() {
        tv.watch(YOUTUBE, 20 * MIN).watch(NETFLIX, 10 * MIN)
        assertEquals(20 * MIN, tv.state.youtube.usedMs)
        assertEquals(30 * MIN, tv.state.tv.usedMs)
        tv.watch(YOUTUBE, 10 * MIN)
        assertEquals(Prompt(1, AppCategory.YOUTUBE), tv.state.prompt)
    }

    @Test
    fun `Hai bo dem den han cung luc chi hien mot man hinh va bo qua mot lan`() {
        tv.watch(NETFLIX, 30 * MIN).watch(YOUTUBE, 30 * MIN)
        assertEquals(1, tv.state.prompt?.stage)
        tv.skipAndWatch(YOUTUBE, 5 * MIN - SEC)
        assertNull(tv.state.prompt)
        tv.watch(YOUTUBE, SEC)
        assertEquals(2, tv.state.prompt?.stage)
    }

    @Test
    fun `Cung den han nhung khac muc thi hien muc cao hon`() {
        tv.watch(NETFLIX, 25 * MIN).watch(YOUTUBE, 30 * MIN)
        tv.skipAndWatch(YOUTUBE, 5 * MIN)
        assertEquals(Prompt(2, AppCategory.YOUTUBE), tv.state.prompt)
        tv.skipAndWatch(NETFLIX, 4 * MIN)
        assertNull(tv.state.prompt)
        tv.watch(NETFLIX, MIN)
        assertEquals(Prompt(2, AppCategory.TV), tv.state.prompt)
    }

    @Test
    fun `Ung dung khong tinh gio khong lam tang hay xoa bo dem`() {
        tv.watch(NETFLIX, 50 * MIN).watch(MUSIC, 90 * MIN)
        assertNull(tv.state.prompt)
        assertEquals(50 * MIN, tv.state.tv.usedMs)
        tv.watch(NETFLIX, 10 * MIN)
        assertEquals(1, tv.state.prompt?.stage)
    }

    @Test
    fun `Bao truoc trong 10 giay khi con 5 phut, moi phien mot lan`() {
        tv.watch(YOUTUBE, 25 * MIN - SEC)
        assertNull(tv.engine.upcomingLimit(tv.state, YOUTUBE))
        tv.watch(YOUTUBE, SEC)
        assertEquals(AppCategory.YOUTUBE, tv.engine.upcomingLimit(tv.state, YOUTUBE))
        tv.watch(YOUTUBE, 10 * SEC)
        assertNull(tv.engine.upcomingLimit(tv.state, YOUTUBE))
    }

    @Test
    fun `Khong bao truoc khi gioi han ngan hon thoi gian bao truoc`() {
        val short = SessionSimulator(LimitConfig(youtubeLimitMs = 5 * MIN)).watch(YOUTUBE, SEC)
        assertNull(short.engine.upcomingLimit(short.state, YOUTUBE))
    }

    @Test
    fun `Khong bao gio khoa khi chua nhac du hai lan`() {
        // Phiên đang dở lưu từ trước vượt xa giới hạn hiện tại.
        tv.state = SessionState(tv = UsageMeter(usedMs = 300 * MIN))
        tv.show(NETFLIX)
        assertEquals(1, tv.state.prompt?.stage)
        assertFalse(tv.state.prompt!!.isLock)
        tv.skip().show(NETFLIX)
        assertEquals(2, tv.state.prompt?.stage)
        tv.skip().show(NETFLIX)
        assertEquals(3, tv.state.prompt?.stage)
    }

    private fun lockByYoutube() {
        tv.watch(YOUTUBE, 30 * MIN)
            .skipAndWatch(YOUTUBE, 5 * MIN)
            .skipAndWatch(YOUTUBE, 5 * MIN)
        assertEquals(3, tv.state.prompt?.stage)
    }
}
