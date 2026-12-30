package com.giapmn.tvreminder.service

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.delay

/**
 * Lối thoát khi quên PIN: Android hay tự tắt gỡ lỗi Wi-Fi sau khi khởi động lại, mà Cài đặt thì đang hỏi PIN.
 * Trẻ bấm vào cũng không làm được gì, vì chỉ máy tính đã ghép nối từ trước mới kết nối được.
 */
object AdbWifi {
    private const val SETTING = "adb_wifi_enabled"
    private const val SETTLE_MS = 1_000L

    /** Trả về false nếu chưa được cấp quyền, hoặc hệ thống tự tắt lại vì tivi chưa nối Wi-Fi. */
    suspend fun turnOn(context: Context): Boolean {
        if (!ServiceSwitch(context).canChange) return false
        Settings.Global.putInt(context.contentResolver, SETTING, 1)
        delay(SETTLE_MS)
        return Settings.Global.getInt(context.contentResolver, SETTING, 0) == 1
    }
}
