package com.giapmn.tvreminder.service

/**
 * Chọn tên ứng dụng phía trước khi có lúc không đọc được tên. Vài màn hình của hệ thống luôn từ chối cho đọc,
 * còn ứng dụng thường thì chỉ thiếu tên trong chốc lát lúc đang mở.
 */
class FrontAppResolver {
    private var knownWindowId: Int? = null
    private var knownPackage: String? = null
    private var unreadableCount = 0

    /** Trả về null khi đang ở một cửa sổ khác mà không biết là của ứng dụng nào. */
    fun resolve(windowId: Int?, packageName: String?): String? {
        if (packageName != null) {
            knownWindowId = windowId
            knownPackage = packageName
        }
        val isUnreadable = packageName == null && windowId != null && windowId != knownWindowId
        unreadableCount = if (isUnreadable) unreadableCount + 1 else 0
        return if (unreadableCount > MAX_UNREADABLE) null else knownPackage
    }

    private companion object {
        const val MAX_UNREADABLE = 3
    }
}
