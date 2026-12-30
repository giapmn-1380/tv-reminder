package com.giapmn.tvreminder.service

import com.giapmn.tvreminder.domain.ClockReading
import com.giapmn.tvreminder.domain.Exemption
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.ScreenStatus
import com.giapmn.tvreminder.domain.SessionEngine
import com.giapmn.tvreminder.domain.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Giữ phiên xem hiện tại và quyết định lúc nào phải lưu. Chỉ gọi từ luồng chính. */
class SessionController(
    limits: LimitConfig,
    initial: SessionState,
    private val clock: () -> ClockReading,
    private val save: (SessionState) -> Unit,
) {
    private val current = MutableStateFlow(initial)
    val state: StateFlow<SessionState> = current.asStateFlow()

    var limits: LimitConfig = limits
        private set
    var engine = SessionEngine(limits)
        private set

    private var lastSaved: SessionState = initial

    fun update(screen: ScreenStatus) = replace(engine.advance(current.value, clock(), screen))

    fun skip() = replace(engine.skip(current.value))

    fun perform(action: ParentAction) = replace(
        when (action) {
            ParentAction.UNLOCK -> engine.unlock(current.value)
            ParentAction.BONUS -> engine.grantBonus(current.value)
            ParentAction.PAUSE_1H -> engine.exempt(current.value, pauseFor(limits.pauseMs))
            ParentAction.PAUSE_2H -> engine.exempt(current.value, pauseFor(2 * limits.pauseMs))
            ParentAction.PAUSE_UNTIL_OFF -> engine.exempt(current.value, Exemption.UntilScreenOff(clock().bootId))
        },
        saveNow = true,
    )

    /** Mở phiên mới: số phút đã đếm theo giới hạn cũ không còn ý nghĩa với giới hạn mới. */
    fun changeLimits(newLimits: LimitConfig) {
        limits = newLimits
        engine = SessionEngine(newLimits)
        replace(engine.unlock(current.value), saveNow = true)
    }

    private fun pauseFor(durationMs: Long): Exemption {
        val now = clock()
        return Exemption.Timed(untilElapsedMs = now.elapsedMs + durationMs, bootId = now.bootId)
    }

    private fun replace(next: SessionState, saveNow: Boolean = false) {
        current.value = next
        if (!saveNow && !isWorthSaving(next)) return
        lastSaved = next
        save(next)
    }

    private fun isWorthSaving(next: SessionState): Boolean {
        if (next.withoutProgress() != lastSaved.withoutProgress()) return true
        val now = next.lastReading ?: return false
        val before = lastSaved.lastReading ?: return true
        return now.bootId != before.bootId || now.elapsedMs - before.elapsedMs >= SAVE_INTERVAL_MS
    }

    /** Bỏ các con số tăng đều mỗi giây, phần còn lại đổi thì phải lưu ngay. */
    private fun SessionState.withoutProgress(): SessionState = copy(
        lastReading = null,
        restedMs = 0,
        tv = tv.copy(usedMs = 0),
        youtube = youtube.copy(usedMs = 0),
        powerGap = null,
    )

    private companion object {
        const val SAVE_INTERVAL_MS = 30_000L
    }
}
