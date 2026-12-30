package com.giapmn.tvreminder.service

import android.content.Context
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Nhật ký để tìm lỗi trên tivi, xem lại được sau khi khởi động lại. Chỉ nằm trong thư mục riêng của ứng dụng. */
class EventLog(context: Context, private val bootId: Int) {
    private val file = File(context.filesDir, "events.log")

    fun write(message: String) {
        val time = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val line = "$time boot=$bootId up=${SystemClock.elapsedRealtime() / 1000}s $message"
        Log.i("TvReminder", line)
        try {
            if (file.length() > MAX_BYTES) file.renameTo(File(file.parentFile, "events-old.log"))
            file.appendText(line + "\n")
        } catch (e: IOException) {
            Log.w("TvReminder", "Không ghi được nhật ký", e)
        }
    }

    private companion object {
        const val MAX_BYTES = 256 * 1024L
    }
}
