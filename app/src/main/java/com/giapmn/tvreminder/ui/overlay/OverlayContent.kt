package com.giapmn.tvreminder.ui.overlay

import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.ScreenStatus
import com.giapmn.tvreminder.domain.SessionEngine
import com.giapmn.tvreminder.domain.SessionState

/** Thứ đang vẽ đè lên tivi, suy ra hoàn toàn từ phiên xem. */
sealed interface OverlayContent {
    data object None : OverlayContent

    /** Báo nhỏ ở góc, không chặn phím. */
    data class Warning(val reason: AppCategory, val leftMs: Long) : OverlayContent

    /** Hỏi PIN trước khi cho vào Cài đặt của tivi. */
    data object SettingsPin : OverlayContent

    /** Che kín màn hình để nhắc hoặc khóa. */
    sealed interface FullScreen : OverlayContent {
        val reason: AppCategory
        val restLeftMs: Long
    }

    data class Reminder(
        val stage: Int,
        override val reason: AppCategory,
        val watchedMs: Long,
        override val restLeftMs: Long,
    ) : FullScreen

    data class Lock(override val reason: AppCategory, override val restLeftMs: Long) : FullScreen
}

fun overlayContentOf(
    state: SessionState,
    screen: ScreenStatus,
    engine: SessionEngine,
    config: LimitConfig,
    isGateClosed: Boolean,
): OverlayContent {
    // Lời nhắc và khóa luôn đứng trước cổng PIN. Screensaver đang chạy thì không ai bấm gì trong Cài đặt.
    if (state.prompt == null && isGateClosed && screen is ScreenStatus.Showing) return OverlayContent.SettingsPin
    val prompt = state.prompt
        ?: return engine.upcomingLimit(state, screen)
            ?.let { OverlayContent.Warning(it, config.warningLeadMs) }
            ?: OverlayContent.None
    val restLeftMs = engine.remainingRestMs(state)
    if (prompt.isLock) return OverlayContent.Lock(prompt.reason, restLeftMs)
    val meter = if (prompt.reason == AppCategory.YOUTUBE) state.youtube else state.tv
    return OverlayContent.Reminder(prompt.stage, prompt.reason, meter.usedMs, restLeftMs)
}

/** 65 giây → "1:05". Làm tròn lên để số cuối cùng trẻ thấy là 0:01. */
fun formatCountdown(ms: Long): String {
    val seconds = (ms + 999) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
