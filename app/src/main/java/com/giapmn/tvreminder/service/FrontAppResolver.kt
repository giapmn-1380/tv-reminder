package com.giapmn.tvreminder.service

/**
 * Chọn tên ứng dụng phía trước khi có lúc không đọc được tên. Vài màn hình của hệ thống luôn từ chối cho đọc,
 * còn ứng dụng thường thì chỉ thiếu tên trong chốc lát lúc đang mở.
 */
class FrontAppResolver {
    private val learnedPackages = LinkedHashMap<Int, String>()
    private var knownWindowId: Int? = null
    private var knownPackage: String? = null
    private var unreadableSinceMs: Long? = null

    /** Sự kiện trợ năng cho biết cửa sổ nào của ứng dụng nào, dùng khi không đọc được nội dung cửa sổ đó. */
    fun learn(windowId: Int, packageName: String) {
        learnedPackages.remove(windowId)
        learnedPackages[windowId] = packageName
        if (learnedPackages.size > MAX_LEARNED) learnedPackages.remove(learnedPackages.keys.first())
    }

    /** Trả về null khi đang ở một cửa sổ khác mà không biết là của ứng dụng nào. */
    fun resolve(windowId: Int?, packageName: String?, nowMs: Long): String? {
        val name = packageName ?: windowId?.let(learnedPackages::get)
        if (name != null) {
            knownWindowId = windowId
            knownPackage = name
        }
        val isUnreadable = name == null && windowId != null && windowId != knownWindowId
        val sinceMs = if (isUnreadable) unreadableSinceMs ?: nowMs else null
        unreadableSinceMs = sinceMs
        return if (sinceMs != null && nowMs - sinceMs >= MAX_UNREADABLE_MS) null else knownPackage
    }

    private companion object {
        const val MAX_UNREADABLE_MS = 3_000L
        const val MAX_LEARNED = 16
    }
}
