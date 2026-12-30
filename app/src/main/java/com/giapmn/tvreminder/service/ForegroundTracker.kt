package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [pip] là ứng dụng đang phát trong cửa sổ thu nhỏ, nếu có. */
data class FrontApps(val main: String? = null, val pip: String? = null)

/**
 * Ứng dụng đang ở phía trước, lấy từ danh sách cửa sổ. Không dùng TYPE_WINDOW_STATE_CHANGED vì sự kiện này
 * đến trễ và sai thứ tự: về màn hình chính rồi mà vẫn báo ứng dụng cũ.
 */
class ForegroundTracker(private val service: AccessibilityService) {
    private val resolver = FrontAppResolver()

    fun learnFrom(event: AccessibilityEvent) {
        val packageName = event.packageName ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) resolver.learn(event.windowId, packageName.toString())
    }

    /** Đọc `root` là gọi sang tiến trình khác, ứng dụng treo sẽ làm đứng theo nên không chạy ở luồng chính. */
    suspend fun current(): FrontApps {
        val (windowId, packageName, pip) = withContext(Dispatchers.IO) {
            // Cửa sổ thu nhỏ luôn nằm trên cùng nhưng không phải thứ đang được điều khiển.
            val (small, full) = service.windows
                .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                .partition { it.isInPictureInPictureMode }
            val top = full.maxByOrNull { it.layer }
            Triple(top?.id, top?.packageName, small.firstNotNullOfOrNull { it.packageName })
        }
        return FrontApps(resolver.resolve(windowId, packageName, SystemClock.elapsedRealtime()), pip)
    }

    private val AccessibilityWindowInfo.packageName: String? get() = root?.packageName?.toString()
}
