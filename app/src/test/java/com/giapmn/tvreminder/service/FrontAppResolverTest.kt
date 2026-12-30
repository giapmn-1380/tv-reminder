package com.giapmn.tvreminder.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrontAppResolverTest {
    private val resolver = FrontAppResolver()
    private var now = 0L

    private fun resolve(windowId: Int?, packageName: String?, afterMs: Long = 1_000): String? {
        now += afterMs
        return resolver.resolve(windowId, packageName, now)
    }

    @Test
    fun `đọc được tên thì dùng tên đó`() {
        assertEquals("youtube", resolve(windowId = 1, packageName = "youtube"))
    }

    @Test
    fun `cùng cửa sổ mà tạm thời không đọc được thì giữ tên cũ`() {
        resolve(1, "youtube")
        repeat(20) { assertEquals("youtube", resolve(1, null)) }
    }

    @Test
    fun `không có cửa sổ nào thì giữ tên cũ`() {
        resolve(1, "youtube")
        repeat(20) { assertEquals("youtube", resolve(null, null)) }
    }

    @Test
    fun `cửa sổ khác không đọc được thì chờ 3 giây rồi coi là không rõ`() {
        resolve(1, "youtube")
        repeat(3) { assertEquals("youtube", resolve(2, null)) }
        assertNull(resolve(2, null))
        assertNull(resolve(2, null))
    }

    @Test
    fun `đọc dồn dập trong chốc lát không làm hết hạn chờ`() {
        resolve(1, "youtube")
        repeat(50) { assertEquals("youtube", resolve(2, null, afterMs = 10)) }
    }

    @Test
    fun `quay lại ứng dụng đọc được thì nhận ra ngay`() {
        resolve(1, "youtube")
        repeat(5) { resolve(2, null) }
        assertEquals("youtube", resolve(1, "youtube"))
        assertEquals("youtube", resolve(3, null))
    }

    @Test
    fun `cửa sổ không đọc được mà sự kiện đã báo tên thì dùng tên đó ngay`() {
        resolve(1, "launcher")
        resolver.learn(windowId = 2, packageName = "settings")
        assertEquals("settings", resolve(2, null))
        assertEquals("chỉ áp dụng cho đúng cửa sổ đó", "settings", resolve(3, null))
        repeat(5) { resolve(3, null) }
        assertNull(resolve(3, null))
    }

    @Test
    fun `nhớ nhiều cửa sổ quá thì quên cửa sổ cũ nhất, không quên cửa sổ vừa mở`() {
        for (id in 1..40) resolver.learn(windowId = id, packageName = "app$id")
        assertEquals("app40", resolve(40, null))
        assertEquals("cửa sổ số 1 đã bị quên nên giữ tên trước đó", "app40", resolve(1, null))
    }

    @Test
    fun `sự kiện đến trễ không đổi được tên đang đọc thấy`() {
        resolver.learn(windowId = 1, packageName = "settings")
        assertEquals("launcher", resolve(1, "launcher"))
        assertEquals("launcher", resolve(5, "launcher"))
    }
}
