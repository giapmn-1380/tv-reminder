package com.giapmn.tvreminder.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.domain.ScreenStatus

/** Màn hình đang bật, tắt hay chạy screensaver. */
class ScreenMonitor(private val context: Context, private val onChange: (event: String) -> Unit) {
    private val power = context.getSystemService(PowerManager::class.java)
    private var isDreaming = false

    val isOn: Boolean get() = power.isInteractive

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_DREAMING_STARTED -> isDreaming = true
                Intent.ACTION_DREAMING_STOPPED, Intent.ACTION_SCREEN_OFF -> isDreaming = false
            }
            onChange(intent.action.orEmpty().substringAfterLast('.'))
        }
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_DREAMING_STARTED)
            addAction(Intent.ACTION_DREAMING_STOPPED)
        }
        context.registerReceiver(receiver, filter)
    }

    fun stop() = context.unregisterReceiver(receiver)

    fun statusWith(frontCategory: AppCategory): ScreenStatus = when {
        !isOn -> ScreenStatus.Off
        isDreaming -> ScreenStatus.Dreaming
        else -> ScreenStatus.Showing(frontCategory)
    }
}
