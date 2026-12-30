package com.giapmn.tvreminder.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Bản thử của bước 0: ghi lại tivi có báo khởi động xong không, và khi đó dịch vụ còn được bật không. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = Settings.Secure
            .getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        SpikeLog(context).write("BOOT_COMPLETED enabledServices=$enabled")
    }
}
