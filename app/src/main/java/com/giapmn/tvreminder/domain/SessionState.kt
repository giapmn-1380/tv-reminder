package com.giapmn.tvreminder.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AppCategory { TV, YOUTUBE, IGNORED }

/**
 * Một thời điểm đo bằng cả hai đồng hồ. [elapsedMs] không chỉnh tay được nhưng về 0 khi khởi động lại,
 * nên chỉ so sánh được giữa hai lần đo có cùng [bootId].
 */
@Serializable
data class ClockReading(
    val elapsedMs: Long,
    val wallMs: Long,
    val bootId: Int,
    /** Giờ do mạng cấp. Nếu false, giờ hệ thống có thể do trẻ tự chỉnh nên không dùng để tính nghỉ. */
    val isAutoTime: Boolean = true,
) {
    val bootWallMs: Long get() = wallMs - elapsedMs

    /**
     * Không cho giờ hệ thống lùi so với lần đo trước. Nếu không, bật máy với đồng hồ sai (năm 2021 chẳng hạn)
     * rồi rút điện lần nữa sẽ bị hiểu là đã nghỉ nhiều năm.
     */
    fun notBefore(previous: ClockReading?): ClockReading {
        if (previous == null) return this
        val sincePrevious = if (previous.bootId == bootId) elapsedMs - previous.elapsedMs else 0
        return copy(wallMs = maxOf(wallMs, previous.wallMs + sincePrevious))
    }
}

sealed interface ScreenStatus {
    data object Off : ScreenStatus
    data object Dreaming : ScreenStatus
    data class Showing(val category: AppCategory) : ScreenStatus
}

/** Việc đang diễn ra kể từ lần đo gần nhất, quyết định khoảng thời gian kế tiếp được tính vào đâu. */
@Serializable
enum class Activity { WATCHING_TV, WATCHING_YOUTUBE, PROMPTED, AWAY, NEUTRAL }

@Serializable
data class UsageMeter(
    val usedMs: Long = 0,
    /** Phần phụ huynh cho thêm, cộng vào giới hạn. */
    val extraMs: Long = 0,
    val acknowledgedStage: Int = 0,
)

@Serializable
data class Prompt(val stage: Int, val reason: AppCategory) {
    val isLock: Boolean get() = stage >= LimitConfig.LOCK_STAGE
}

/** Khoảng tivi mất điện hoặc khởi động lại, đo bằng giờ hệ thống nên phải chờ đồng hồ đồng bộ xong. */
@Serializable
data class PowerGap(
    val offSinceWallMs: Long,
    val restBeforeMs: Long,
    val creditedMs: Long = 0,
    val watchedSinceBoot: Boolean = false,
)

@Serializable
sealed interface Exemption {
    val bootId: Int

    @Serializable
    @SerialName("timed")
    data class Timed(val untilElapsedMs: Long, override val bootId: Int) : Exemption

    @Serializable
    @SerialName("untilScreenOff")
    data class UntilScreenOff(override val bootId: Int) : Exemption
}

@Serializable
data class SessionState(
    val lastReading: ClockReading? = null,
    val lastActivity: Activity = Activity.NEUTRAL,
    val tv: UsageMeter = UsageMeter(),
    val youtube: UsageMeter = UsageMeter(),
    val prompt: Prompt? = null,
    val restedMs: Long = 0,
    val powerGap: PowerGap? = null,
    val exemption: Exemption? = null,
)
