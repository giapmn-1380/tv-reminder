package com.giapmn.tvreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppClassifierTest {
    private val classifier = AppClassifier(ownPackage = "com.giapmn.tvreminder")

    @Test
    fun `YouTube và YouTube Kids thuộc nhóm YouTube`() {
        assertEquals(AppCategory.YOUTUBE, classifier.categoryOf("com.google.android.youtube.tv"))
        assertEquals(AppCategory.YOUTUBE, classifier.categoryOf("com.google.android.youtube.tvkids"))
    }

    @Test
    fun `chính ứng dụng này không tính giờ`() {
        assertEquals(AppCategory.IGNORED, classifier.categoryOf("com.giapmn.tvreminder"))
    }

    @Test
    fun `phụ huynh chọn nhóm khác thì theo phụ huynh`() {
        val custom = AppClassifier(
            ownPackage = "com.giapmn.tvreminder",
            overrides = mapOf(
                "org.smarttube.stable" to AppCategory.YOUTUBE,
                "com.google.android.youtube.tvkids" to AppCategory.TV,
                "com.spotify.tv.android" to AppCategory.IGNORED,
                "com.giapmn.tvreminder" to AppCategory.TV,
            ),
        )
        assertEquals(AppCategory.YOUTUBE, custom.categoryOf("org.smarttube.stable"))
        assertEquals(AppCategory.TV, custom.categoryOf("com.google.android.youtube.tvkids"))
        assertEquals(AppCategory.IGNORED, custom.categoryOf("com.spotify.tv.android"))
        assertEquals("ứng dụng này luôn không tính", AppCategory.IGNORED, custom.categoryOf("com.giapmn.tvreminder"))
    }

    @Test
    fun `ứng dụng khác và ứng dụng không rõ tên đều tính là xem tivi`() {
        assertEquals(AppCategory.TV, classifier.categoryOf("com.netflix.ninja"))
        assertEquals(AppCategory.TV, classifier.categoryOf(null))
    }

    @Test
    fun `video thu nhỏ vẫn tính giờ dù ở dưới là ứng dụng không tính giờ`() {
        val own = "com.giapmn.tvreminder"
        assertEquals(AppCategory.TV, classifier.categoryOf(own, pipPackage = "com.netflix.ninja"))
        assertEquals(AppCategory.YOUTUBE, classifier.categoryOf(own, pipPackage = YOUTUBE))
        assertEquals("mở ứng dụng khác lên trên", AppCategory.YOUTUBE, classifier.categoryOf("com.netflix.ninja", YOUTUBE))
        assertEquals("nghe nhạc thu nhỏ trong lúc xem", AppCategory.YOUTUBE, classifier.categoryOf(YOUTUBE, own))
        assertEquals(AppCategory.IGNORED, classifier.categoryOf(own, pipPackage = null))
    }

    private companion object {
        const val YOUTUBE = "com.google.android.youtube.tv"
    }
}
