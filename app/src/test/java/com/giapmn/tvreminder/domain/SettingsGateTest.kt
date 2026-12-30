package com.giapmn.tvreminder.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsGateTest {
    private val gate = SettingsGate()

    private fun open(packageName: String?, isScreenOn: Boolean = true) = gate.update(packageName, isScreenOn)

    @Test
    fun `mở Cài đặt, trình gỡ ứng dụng hoặc Safety Guard thì phải hỏi PIN`() {
        for (packageName in listOf(SETTINGS, UNINSTALLER, "com.android.packageinstaller", "com.tcl.guard")) {
            open(LAUNCHER)
            assertFalse(gate.isClosed)
            open(packageName)
            assertTrue(packageName, gate.isClosed)
        }
    }

    @Test
    fun `nhập đúng PIN thì dùng được cả Cài đặt lẫn trình gỡ ứng dụng mở từ đó`() {
        open(SETTINGS)
        gate.grant()
        assertFalse(gate.isClosed)
        open(SETTINGS)
        open(UNINSTALLER)
        assertFalse(gate.isClosed)
    }

    @Test
    fun `ra khỏi Cài đặt rồi vào lại thì hỏi PIN lại`() {
        open(SETTINGS)
        gate.grant()
        open(LAUNCHER)
        open(SETTINGS)
        assertTrue(gate.isClosed)
    }

    @Test
    fun `tắt màn hình khi đang ở trong Cài đặt thì bật lại phải hỏi PIN`() {
        open(SETTINGS)
        gate.grant()
        open(SETTINGS, isScreenOn = false)
        open(SETTINGS)
        assertTrue(gate.isClosed)
    }

    @Test
    fun `trang không đọc được tên thì giữ nguyên quyết định trước đó`() {
        open(SETTINGS)
        open(null)
        assertTrue("đang hỏi PIN thì vẫn hỏi", gate.isClosed)
        gate.grant()
        open(null)
        open(SETTINGS)
        assertFalse("đã nhập PIN thì không hỏi lại", gate.isClosed)
    }

    @Test
    fun `không hỏi PIN cho ứng dụng thường`() {
        open("com.google.android.youtube.tv")
        assertFalse(gate.isClosed)
        open(null)
        assertFalse(gate.isClosed)
    }

    private companion object {
        const val SETTINGS = "com.android.tv.settings"
        const val UNINSTALLER = "com.google.android.packageinstaller"
        const val LAUNCHER = "com.google.android.apps.tv.launcherx"
    }
}
