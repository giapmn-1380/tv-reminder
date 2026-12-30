package com.giapmn.tvreminder.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrontAppResolverTest {
    private val resolver = FrontAppResolver()

    @Test
    fun `đọc được tên thì dùng tên đó`() {
        assertEquals("youtube", resolver.resolve(windowId = 1, packageName = "youtube"))
    }

    @Test
    fun `cùng cửa sổ mà tạm thời không đọc được thì giữ tên cũ`() {
        resolver.resolve(1, "youtube")
        repeat(20) { assertEquals("youtube", resolver.resolve(1, null)) }
    }

    @Test
    fun `không có cửa sổ nào thì giữ tên cũ`() {
        resolver.resolve(1, "youtube")
        repeat(20) { assertEquals("youtube", resolver.resolve(null, null)) }
    }

    @Test
    fun `cửa sổ khác không đọc được thì chờ vài nhịp rồi coi là không rõ`() {
        resolver.resolve(1, "youtube")
        repeat(3) { assertEquals("youtube", resolver.resolve(2, null)) }
        assertNull(resolver.resolve(2, null))
        assertNull(resolver.resolve(2, null))
    }

    @Test
    fun `quay lại ứng dụng đọc được thì nhận ra ngay`() {
        resolver.resolve(1, "youtube")
        repeat(5) { resolver.resolve(2, null) }
        assertEquals("youtube", resolver.resolve(1, "youtube"))
        assertEquals("youtube", resolver.resolve(3, null))
    }
}
