package com.giapmn.tvreminder.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat

/** Điều khiển bản debug qua `adb shell am broadcast`. Chỉ tiến trình có quyền DUMP (adb shell) gửi được. */
object DebugCommands {
    private const val ACTION = "com.giapmn.tvreminder.DEBUG"
    private var receiver: BroadcastReceiver? = null

    fun register(context: Context, onCommand: (String) -> Unit) {
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                intent.getStringExtra("cmd")?.let(onCommand)
            }
        }
        ContextCompat.registerReceiver(
            context, newReceiver, IntentFilter(ACTION), Manifest.permission.DUMP, null,
            ContextCompat.RECEIVER_EXPORTED,
        )
        receiver = newReceiver
    }

    fun unregister(context: Context) {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }
}
