package com.giapmn.tvreminder.service

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import kotlinx.coroutines.delay

/** Bật dịch vụ trợ năng mà không cần vào Cài đặt, nhờ quyền `setup-tv.sh` đã cấp. */
class ServiceSwitch(private val context: Context) {
    private val service = ComponentName(context, TvGuardService::class.java).flattenToString()

    private var enabled: AccessibilityList
        get() = AccessibilityList(Settings.Secure.getString(context.contentResolver, ENABLED_SERVICES))
        set(value) {
            Settings.Secure.putString(context.contentResolver, ENABLED_SERVICES, value.toString())
        }

    val canChange: Boolean
        get() = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    val isOn: Boolean get() = service in enabled

    fun turnOn() {
        enabled += service
        Settings.Secure.putInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
    }

    /** Ghi lại đúng giá trị cũ thì hệ thống không thử kết nối lại, nên phải gỡ ra rồi mới bật. */
    suspend fun restart() {
        if (isOn) {
            enabled -= service
            delay(SETTLE_MS)
        }
        turnOn()
    }

    private companion object {
        const val ENABLED_SERVICES = Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        const val SETTLE_MS = 1_000L
    }
}
