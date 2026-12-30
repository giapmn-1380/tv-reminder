package com.giapmn.tvreminder.domain

private const val MINUTE_MS = 60_000L

/** Các mốc thời gian phụ huynh chỉnh được, tính bằng phút. */
enum class LimitField(
    val minutes: IntRange,
    private val stepMinutes: Int,
    private val get: (LimitConfig) -> Long,
    private val set: LimitConfig.(Long) -> LimitConfig,
) {
    TV(10..240, 5, LimitConfig::tvLimitMs, { copy(tvLimitMs = it) }),
    YOUTUBE(5..240, 5, LimitConfig::youtubeLimitMs, { copy(youtubeLimitMs = it) }),
    INTERVAL(1..15, 1, LimitConfig::reminderIntervalMs, { copy(reminderIntervalMs = it) }),
    REST(5..120, 5, LimitConfig::restMs, { copy(restMs = it) }),
    ;

    fun minutesOf(limits: LimitConfig): Int = (get(limits) / MINUTE_MS).toInt()

    fun step(limits: LimitConfig, direction: Int): LimitConfig {
        val next = (minutesOf(limits) + direction * stepMinutes).coerceIn(minutes)
        return limits.set(next * MINUTE_MS)
    }
}
