package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ứng dụng đang ở phía trước, lấy từ danh sách cửa sổ. Không dùng TYPE_WINDOW_STATE_CHANGED vì sự kiện này
 * đến trễ và sai thứ tự: về màn hình chính rồi mà vẫn báo ứng dụng cũ.
 */
class ForegroundTracker(private val service: AccessibilityService) {
    private var lastKnown: String? = null

    /** Đọc `root` là gọi sang tiến trình khác, ứng dụng treo sẽ làm đứng theo nên không chạy ở luồng chính. */
    suspend fun current(): String? {
        val found = withContext(Dispatchers.IO) {
            service.windows
                .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                .maxByOrNull { it.layer }
                ?.root?.packageName?.toString()
        }
        if (found != null) lastKnown = found
        return lastKnown
    }
}
