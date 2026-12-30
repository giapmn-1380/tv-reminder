package com.giapmn.tvreminder.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsGateTest {
    private val gate = SettingsGate(ownPackage = OWN)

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
    fun `đã nhập PIN trong ứng dụng này thì sang hộp thoại gỡ không bị hỏi lại`() {
        open(OWN)
        gate.grant()
        open(OWN)
        open(null)
        open(UNINSTALLER)
        assertFalse(gate.isClosed)
    }

    @Test
    fun `nhập PIN trong ứng dụng này rồi ra chỗ khác thì vào Cài đặt vẫn phải hỏi`() {
        open(OWN)
        gate.grant()
        open(LAUNCHER)
        open(SETTINGS)
        assertTrue(gate.isClosed)

        open(OWN)
        gate.grant()
        open(OWN, isScreenOn = false)
        open(SETTINGS)
        assertTrue(gate.isClosed)
    }

    @Test
    fun `hủy hộp thoại gỡ rồi quay về ứng dụng này thì mở Cài đặt phải hỏi PIN`() {
        open(OWN)
        gate.grant()
        open(UNINSTALLER)
        open(OWN)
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
        open(null)
        assertFalse(gate.isClosed)
        open("com.google.android.youtube.tv")
        assertFalse(gate.isClosed)
        open(null)
        assertFalse(gate.isClosed)
    }

    private companion object {
        const val SETTINGS = "com.android.tv.settings"
        const val UNINSTALLER = "com.google.android.packageinstaller"
        const val OWN = "com.giapmn.tvreminder"
        const val LAUNCHER = "com.google.android.apps.tv.launcherx"
    }
}
