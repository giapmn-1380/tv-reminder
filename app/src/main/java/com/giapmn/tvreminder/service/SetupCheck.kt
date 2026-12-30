package com.giapmn.tvreminder.service

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process

/** Một điều kiện để ứng dụng chạy bền trên tivi; điều kiện nào hỏng thì chạy lại `scripts/setup-tv.sh`. */
data class SetupCheck(val item: Item, val isOk: Boolean) {
    enum class Item { SERVICE, SELF_REPAIR, AUTO_START }

    companion object {
        /** Quyền riêng của TCL: thiếu nó thì sau khi rút điện dịch vụ không tự chạy lại. */
        private const val TCL_AUTO_START = "android:auto_start"

        fun readAll(context: Context, isServiceRunning: Boolean): List<SetupCheck> = listOfNotNull(
            SetupCheck(Item.SERVICE, isServiceRunning),
            SetupCheck(
                Item.SELF_REPAIR,
                context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED,
            ),
            isAutoStartAllowed(context)?.let { SetupCheck(Item.AUTO_START, it) },
        )

        /** null khi tivi không phải TCL nên không có quyền này. */
        @Suppress("DEPRECATION") // Hàm thay thế chỉ có từ Android 10.
        private fun isAutoStartAllowed(context: Context): Boolean? = try {
            val mode = context.getSystemService(AppOpsManager::class.java)
                .checkOpNoThrow(TCL_AUTO_START, Process.myUid(), context.packageName)
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
