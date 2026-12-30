package com.giapmn.tvreminder.domain

/** Xếp ứng dụng đang mở vào nhóm tính giờ. Không rõ tên thì vẫn tính là xem tivi. */
class AppClassifier(
    private val ownPackage: String,
    private val overrides: Map<String, AppCategory> = emptyMap(),
) {
    fun categoryOf(packageName: String?): AppCategory = when (packageName) {
        null -> AppCategory.TV
        ownPackage -> AppCategory.IGNORED
        else -> overrides[packageName] ?: defaultCategoryOf(packageName)
    }

    /** Có video thu nhỏ ở góc thì lấy nhóm bị giới hạn chặt hơn, để không né được bằng cách mở ứng dụng khác ở dưới. */
    fun categoryOf(packageName: String?, pipPackage: String?): AppCategory {
        val categories = listOfNotNull(categoryOf(packageName), pipPackage?.let(::categoryOf))
        return STRICTEST_FIRST.first { it in categories }
    }

    companion object {
        private val STRICTEST_FIRST = listOf(AppCategory.YOUTUBE, AppCategory.TV, AppCategory.IGNORED)
        private val YOUTUBE_PACKAGES = setOf(
            "com.google.android.youtube.tv",
            "com.google.android.youtube.tvkids",
        )

        fun defaultCategoryOf(packageName: String): AppCategory =
            if (packageName in YOUTUBE_PACKAGES) AppCategory.YOUTUBE else AppCategory.TV
    }
}
