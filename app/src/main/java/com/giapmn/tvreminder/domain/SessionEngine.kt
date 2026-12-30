package com.giapmn.tvreminder.domain

import com.giapmn.tvreminder.domain.LimitConfig.Companion.LOCK_STAGE

/**
 * Luật đếm giờ và nhắc nhở. Không giữ trạng thái và không phụ thuộc Android: mỗi hàm nhận [SessionState]
 * và trả về trạng thái mới, giao diện chỉ việc vẽ theo trạng thái đó.
 */
class SessionEngine(private val config: LimitConfig) {

    /** Gọi mỗi giây khi màn hình bật, và ngay khi đổi ứng dụng hoặc bật/tắt màn hình. */
    fun advance(state: SessionState, now: ClockReading, screen: ScreenStatus): SessionState {
        val updated = state
            .creditTimeUntil(now)
            .endExemptionIfDue(now, screen)
            .resetIfRested()
            .raisePromptIfDue(screen)
        return updated.copy(lastReading = now.notBefore(state.lastReading), lastActivity = updated.activityOn(screen))
    }

    /** Lần 1 và 2 bỏ qua được, lần khóa thì không. */
    fun skip(state: SessionState): SessionState {
        val prompt = state.prompt ?: return state
        if (prompt.isLock) return state
        return state.copy(
            prompt = null,
            tv = state.tv.acknowledge(config.tvLimitMs, prompt.stage),
            youtube = state.youtube.acknowledge(config.youtubeLimitMs, prompt.stage),
        )
    }

    fun unlock(state: SessionState): SessionState = newSession(state)

    /** Cho xem thêm [LimitConfig.bonusMs] kể từ bây giờ, rồi nhắc lại từ lần 1. */
    fun grantBonus(state: SessionState): SessionState = state.copy(
        prompt = null,
        restedMs = 0,
        tv = state.tv.withBonus(config.tvLimitMs),
        youtube = state.youtube.withBonus(config.youtubeLimitMs),
    )

    fun exempt(state: SessionState, exemption: Exemption): SessionState =
        newSession(state).copy(exemption = exemption)

    fun remainingRestMs(state: SessionState): Long = (config.restMs - state.restedMs).coerceAtLeast(0)

    /** Giới hạn sắp chạm tới, chỉ khác null trong vài giây để hiện thông báo nhỏ. */
    fun upcomingLimit(state: SessionState, screen: ScreenStatus): AppCategory? {
        if (state.prompt != null || state.exemption != null || screen !is ScreenStatus.Showing) return null
        return when {
            screen.category == AppCategory.IGNORED -> null
            screen.category == AppCategory.YOUTUBE && state.youtube.isInWarningWindow(config.youtubeLimitMs) ->
                AppCategory.YOUTUBE
            state.tv.isInWarningWindow(config.tvLimitMs) -> AppCategory.TV
            else -> null
        }
    }

    private fun SessionState.creditTimeUntil(now: ClockReading): SessionState {
        val last = lastReading ?: return this
        if (last.bootId != now.bootId) {
            return copy(powerGap = PowerGap(last.wallMs, restBeforeMs = restedMs))
                .creditPowerGap(now, isFirstReading = true)
        }
        val delta = (now.elapsedMs - last.elapsedMs).coerceAtLeast(0)
        // Đang bật màn hình mà nhịp đứt quãng nghĩa là dịch vụ đã chết: không biết trẻ xem hay nghỉ.
        val isUnknownGap = lastActivity != Activity.AWAY && hasMissedTicks(now)
        return (if (isUnknownGap) this else creditActivity(delta)).creditPowerGap(now)
    }

    private fun SessionState.hasMissedTicks(now: ClockReading): Boolean =
        lastReading != null && now.elapsedMs - lastReading.elapsedMs > MAX_TICK_GAP_MS

    private fun SessionState.creditActivity(delta: Long): SessionState = when (lastActivity) {
        Activity.NEUTRAL -> this
        Activity.PROMPTED, Activity.AWAY -> copy(restedMs = restedMs + delta)
        Activity.WATCHING_TV -> watched(delta, isYoutube = false)
        Activity.WATCHING_YOUTUBE -> watched(delta, isYoutube = true)
    }

    private fun SessionState.watched(delta: Long, isYoutube: Boolean): SessionState {
        if (delta == 0L) return this
        return copy(
            restedMs = 0,
            tv = tv.copy(usedMs = tv.usedMs + delta),
            youtube = if (isYoutube) youtube.copy(usedMs = youtube.usedMs + delta) else youtube,
            powerGap = powerGap?.copy(watchedSinceBoot = true),
        )
    }

    /**
     * Khi mất điện, chỉ giờ hệ thống cho biết tivi tắt bao lâu, mà giờ này có thể sai tới khi có mạng.
     * Vì vậy tính lại ở mỗi nhịp trong vài phút đầu sau khi bật máy, rồi chốt.
     */
    private fun SessionState.creditPowerGap(now: ClockReading, isFirstReading: Boolean = false): SessionState {
        val gap = powerGap ?: return this
        // Lần đo đầu tiên luôn được xét: tivi có thể tự bật ở chế độ chờ từ lâu trước khi có người xem.
        if (!isFirstReading && now.elapsedMs > CLOCK_SYNC_WINDOW_MS) return copy(powerGap = null)
        if (!now.isAutoTime) return this
        val offMs = (now.bootWallMs - gap.offSinceWallMs).coerceAtLeast(0)
        if (gap.restBeforeMs + offMs >= config.restMs) return newSession(this)
        val extra = offMs - gap.creditedMs
        if (extra <= 0) return this
        return copy(
            restedMs = if (gap.watchedSinceBoot) restedMs else restedMs + extra,
            powerGap = gap.copy(creditedMs = offMs),
        )
    }

    private fun SessionState.endExemptionIfDue(now: ClockReading, screen: ScreenStatus): SessionState {
        val current = exemption ?: return this
        val isOver = current.bootId != now.bootId || when (current) {
            is Exemption.Timed -> now.elapsedMs >= current.untilElapsedMs
            // Nhịp đứt quãng: dịch vụ đã chết và có thể đã bỏ lỡ lúc tắt màn hình.
            is Exemption.UntilScreenOff -> screen == ScreenStatus.Off || hasMissedTicks(now)
        }
        return if (isOver) newSession(this) else this
    }

    private fun SessionState.resetIfRested(): SessionState =
        if (restedMs >= config.restMs) newSession(this) else this

    private fun SessionState.raisePromptIfDue(screen: ScreenStatus): SessionState {
        if (prompt != null || exemption != null || screen !is ScreenStatus.Showing) return this
        if (screen.category == AppCategory.IGNORED) return this

        val tvStage = tv.dueStage(config.tvLimitMs)
        val youtubeStage =
            if (screen.category == AppCategory.YOUTUBE) youtube.dueStage(config.youtubeLimitMs) else 0
        return when {
            youtubeStage > 0 && youtubeStage >= tvStage -> copy(prompt = Prompt(youtubeStage, AppCategory.YOUTUBE))
            tvStage > 0 -> copy(prompt = Prompt(tvStage, AppCategory.TV))
            else -> this
        }
    }

    private fun SessionState.activityOn(screen: ScreenStatus): Activity = when {
        exemption != null -> Activity.NEUTRAL
        screen !is ScreenStatus.Showing -> Activity.AWAY
        prompt != null -> Activity.PROMPTED
        else -> when (screen.category) {
            AppCategory.TV -> Activity.WATCHING_TV
            AppCategory.YOUTUBE -> Activity.WATCHING_YOUTUBE
            AppCategory.IGNORED -> Activity.NEUTRAL
        }
    }

    private fun UsageMeter.stage(limitMs: Long): Int {
        val overMs = usedMs - limitMs - extraMs
        if (overMs < 0) return 0
        return (1 + overMs / config.reminderIntervalMs).coerceAtMost(LOCK_STAGE.toLong()).toInt()
    }

    /** Mức cần hiện tiếp theo, 0 nếu chưa có. Luôn tăng từng mức để không khóa khi chưa nhắc đủ. */
    private fun UsageMeter.dueStage(limitMs: Long): Int =
        if (stage(limitMs) > acknowledgedStage) acknowledgedStage + 1 else 0

    private fun UsageMeter.acknowledge(limitMs: Long, shownStage: Int): UsageMeter =
        copy(acknowledgedStage = maxOf(acknowledgedStage, minOf(stage(limitMs), shownStage)))

    private fun UsageMeter.withBonus(limitMs: Long): UsageMeter = copy(
        extraMs = maxOf(extraMs, usedMs + config.bonusMs - limitMs),
        acknowledgedStage = 0,
    )

    private fun UsageMeter.isInWarningWindow(limitMs: Long): Boolean {
        if (limitMs + extraMs <= config.warningLeadMs) return false
        val remaining = limitMs + extraMs - usedMs
        return remaining <= config.warningLeadMs && remaining > config.warningLeadMs - WARNING_VISIBLE_MS
    }

    private fun newSession(state: SessionState) =
        SessionState(lastReading = state.lastReading, lastActivity = state.lastActivity)

    private companion object {
        const val MAX_TICK_GAP_MS = 30_000L
        const val CLOCK_SYNC_WINDOW_MS = 10 * 60_000L
        const val WARNING_VISIBLE_MS = 10_000L
    }
}
