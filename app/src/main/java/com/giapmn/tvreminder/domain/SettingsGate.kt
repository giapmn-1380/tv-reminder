package com.giapmn.tvreminder.domain

/**
 * Quyết định khi nào phải hỏi PIN trước khi cho dùng những ứng dụng tắt được dịch vụ hoặc gỡ được ứng dụng này.
 * Nhập PIN một lần, ở đó hoặc trong chính ứng dụng này, thì dùng được tới khi ra ứng dụng khác hoặc tắt màn hình.
 */
class SettingsGate(private val ownPackage: String) {
    private var isInside = false
    private var isGranted = false

    val isClosed: Boolean get() = isInside && !isGranted

    fun update(frontPackage: String?, isScreenOn: Boolean) {
        // Vài trang trong Cài đặt không cho đọc tên: coi như vẫn ở chỗ cũ.
        if (frontPackage != null) {
            val wasInside = isInside
            isInside = isProtected(frontPackage)
            // Nhập PIN ở ứng dụng này chỉ dùng cho một lần đi sang, quay về là hết.
            if (!isInside && (wasInside || frontPackage != ownPackage)) isGranted = false
        }
        if (!isScreenOn) isGranted = false
    }

    fun grant() {
        isGranted = true
    }

    fun isProtected(packageName: String): Boolean = packageName in PROTECTED_PACKAGES

    private companion object {
        val PROTECTED_PACKAGES = setOf(
            "com.android.tv.settings",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            // Safety Guard của TCL: thu hồi được quyền tự khởi động.
            "com.tcl.guard",
        )
    }
}
