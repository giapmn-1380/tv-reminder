package com.giapmn.tvreminder.service

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.delay

/**
 * Hệ thống không cho gỡ ứng dụng đang là quản trị thiết bị, kể cả từ Play Store. Chỉ dùng cho việc đó, không khai
 * chính sách nào. `setup-tv.sh` bật quyền này; ADB không gỡ ra được nên chỉ có [uninstall] mới mở lại đường gỡ.
 */
class UninstallGuard : DeviceAdminReceiver() {
    companion object {
        private const val RELEASE_CHECK_MS = 200L
        private const val RELEASE_CHECKS = 15

        fun isActive(context: Context): Boolean = context.policyManager.isAdminActive(context.guard)

        /** Bỏ quyền quản trị rồi mở hộp thoại gỡ ứng dụng của hệ thống. */
        suspend fun uninstall(context: Context) {
            if (isActive(context)) context.policyManager.removeActiveAdmin(context.guard)
            // Hệ thống bỏ quyền ở tiến trình khác, mở hộp thoại sớm quá thì vẫn bị từ chối.
            repeat(RELEASE_CHECKS) {
                if (isActive(context)) delay(RELEASE_CHECK_MS)
            }
            context.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", context.packageName, null)))
        }

        private val Context.policyManager get() = getSystemService(DevicePolicyManager::class.java)
        private val Context.guard get() = ComponentName(this, UninstallGuard::class.java)
    }
}
