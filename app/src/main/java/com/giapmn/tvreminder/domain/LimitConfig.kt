package com.giapmn.tvreminder.domain

import kotlinx.serialization.Serializable

private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND

@Serializable
data class LimitConfig(
    val tvLimitMs: Long = 60 * MINUTE,
    val youtubeLimitMs: Long = 30 * MINUTE,
    val reminderIntervalMs: Long = 5 * MINUTE,
    val restMs: Long = 30 * MINUTE,
    val bonusMs: Long = 15 * MINUTE,
    val warningLeadMs: Long = 5 * MINUTE,
    val skipDelayMs: Long = 10 * SECOND,
    /** Một nấc "tạm tắt" trong menu phụ huynh. */
    val pauseMs: Long = 60 * MINUTE,
) {
    init {
        require(tvLimitMs > 0 && youtubeLimitMs > 0 && reminderIntervalMs > 0 && restMs > 0) {
            "Các mốc thời gian phải lớn hơn 0"
        }
    }

    /** Rút ngắn mọi mốc để thử nhanh trên máy ảo. Giữ nguyên thời gian chờ nút "Bỏ qua". */
    fun acceleratedBy(factor: Int): LimitConfig = copy(
        tvLimitMs = tvLimitMs / factor,
        youtubeLimitMs = youtubeLimitMs / factor,
        reminderIntervalMs = reminderIntervalMs / factor,
        restMs = restMs / factor,
        bonusMs = bonusMs / factor,
        warningLeadMs = warningLeadMs / factor,
        pauseMs = pauseMs / factor,
    )

    companion object {
        /** Mức cuối cùng: khóa, không bỏ qua được. */
        const val LOCK_STAGE = 3
    }
}
