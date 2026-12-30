package com.giapmn.tvreminder.domain

import kotlinx.serialization.Serializable

/** Mọi thứ phụ huynh cài đặt. */
@Serializable
data class GuardConfig(
    val limits: LimitConfig = LimitConfig(),
    val pinHash: String? = null,
    val pinAttempts: PinAttempts = PinAttempts(),
    /** Chỉ chứa những ứng dụng phụ huynh xếp khác với mặc định. */
    val appCategories: Map<String, AppCategory> = emptyMap(),
    /** Để trống thì dùng câu mặc định. */
    val reminderMessage: String = "",
    val lockMessage: String = "",
    /** Hỏi PIN khi mở Cài đặt của tivi, xem [SettingsGate]. */
    val isSettingsGuarded: Boolean = true,
) {
    /** Chưa đặt PIN thì chưa đếm giờ: khóa mà không ai mở được còn tệ hơn là chưa khóa. */
    val isActive: Boolean get() = pinHash != null

    fun withPin(pin: String): GuardConfig = copy(pinHash = PinGuard.hash(pin), pinAttempts = PinAttempts())

    /** Trả về cả cấu hình mới vì số lần nhập sai phải được lưu lại. */
    fun checkPin(pin: String, now: ClockReading): Pair<GuardConfig, PinResult> {
        val waitMs = PinGuard.remainingWaitMs(pinAttempts, now)
        if (waitMs > 0) return this to PinResult.Blocked(waitMs)
        if (pinHash != null && PinGuard.matches(pin, pinHash)) {
            return copy(pinAttempts = PinAttempts()) to PinResult.Ok
        }
        val attempts = PinGuard.recordFailure(pinAttempts, now)
        val nextWaitMs = PinGuard.remainingWaitMs(attempts, now)
        val result = if (nextWaitMs > 0) PinResult.Blocked(nextWaitMs) else PinResult.Wrong(PinGuard.triesLeft(attempts))
        return copy(pinAttempts = attempts) to result
    }

    fun withCategory(packageName: String, category: AppCategory): GuardConfig = copy(
        appCategories = if (category == AppClassifier.defaultCategoryOf(packageName)) {
            appCategories - packageName
        } else {
            appCategories + (packageName to category)
        },
    )
}

sealed interface PinResult {
    data object Ok : PinResult
    data class Wrong(val triesLeft: Int) : PinResult
    data class Blocked(val waitMs: Long) : PinResult
}
