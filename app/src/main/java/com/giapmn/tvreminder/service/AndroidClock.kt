package com.giapmn.tvreminder.service

import android.content.ContentResolver
import android.os.SystemClock
import android.provider.Settings
import com.giapmn.tvreminder.domain.ClockReading

class AndroidClock(private val resolver: ContentResolver) {
    /** Không đổi trong suốt một lần khởi động, mà tiến trình này không sống qua khởi động lại. */
    val bootId: Int = Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT, 0)

    fun now() = ClockReading(
        elapsedMs = SystemClock.elapsedRealtime(),
        wallMs = System.currentTimeMillis(),
        bootId = bootId,
        isAutoTime = Settings.Global.getInt(resolver, Settings.Global.AUTO_TIME, 1) == 1,
    )
}
