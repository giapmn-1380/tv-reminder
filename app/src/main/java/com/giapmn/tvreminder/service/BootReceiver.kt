package com.giapmn.tvreminder.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Ghi lại lúc khởi động xong dịch vụ còn được bật không. Bước 4 sẽ bật lại nếu đã bị tắt. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = Settings.Secure
            .getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        EventLog(context, AndroidClock(context.contentResolver).bootId).write("BOOT_COMPLETED enabledServices=$enabled")
    }
}
