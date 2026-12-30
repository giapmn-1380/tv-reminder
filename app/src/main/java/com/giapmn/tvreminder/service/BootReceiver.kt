package com.giapmn.tvreminder.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Dịch vụ bị tắt trong Cài đặt thì lần bật máy sau tự bật lại. Đang bật sẵn thì hệ thống tự chạy, không cần làm gì. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val log = EventLog(context, AndroidClock(context.contentResolver).bootId)
        val switch = ServiceSwitch(context)
        log.write("BOOT_COMPLETED isServiceOn=${switch.isOn} canChange=${switch.canChange}")
        if (switch.isOn || !switch.canChange) return
        switch.turnOn()
        log.write("SERVICE turned back on")
    }
}
