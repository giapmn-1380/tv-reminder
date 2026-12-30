package com.giapmn.tvreminder.service

import org.junit.Assert.assertEquals
import org.junit.Test

class AccessibilityListTest {
    private val own = "com.giapmn.tvreminder/com.giapmn.tvreminder.service.TvGuardService"
    private val shortOwn = "com.giapmn.tvreminder/.service.TvGuardService"
    private val other = "com.other/.Service"

    @Test
    fun `thêm vào danh sách mà không đụng tới dịch vụ khác`() {
        assertEquals(own, AccessibilityList(null).plus(own).toString())
        assertEquals(own, AccessibilityList("").plus(own).toString())
        assertEquals("$other:$own", AccessibilityList(other).plus(own).toString())
    }

    @Test
    fun `đã có rồi thì không thêm lần nữa, kể cả khi hệ thống ghi tên rút gọn`() {
        assertEquals("$own:$other", AccessibilityList("$own:$other").plus(own).toString())
        assertEquals("$shortOwn:$other", AccessibilityList("$shortOwn:$other").plus(own).toString())
    }

    @Test
    fun `gỡ ra thì chỉ gỡ đúng dịch vụ này`() {
        assertEquals("$other:com.giapmn.tvreminder2/.A", AccessibilityList("$other:$shortOwn:com.giapmn.tvreminder2/.A").minus(own).toString())
        assertEquals("", AccessibilityList(own).minus(own).toString())
    }
}
