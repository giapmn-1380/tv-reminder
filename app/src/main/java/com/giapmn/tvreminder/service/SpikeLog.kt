package com.giapmn.tvreminder.service

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import java.io.File
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Nhật ký của bước thử trên tivi. Ghi ra file để xem lại được sau khi khởi động lại hoặc để qua đêm. */
class SpikeLog(private val context: Context) {
    private val file = File(context.filesDir, "spike.log")

    fun write(message: String) {
        val time = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        val line = "$time boot=$boot up=${SystemClock.elapsedRealtime() / 1000}s $message"
        Log.i("TvReminderSpike", line)
        file.appendText(line + "\n")
    }
}
