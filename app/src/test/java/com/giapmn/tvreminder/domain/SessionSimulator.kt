package com.giapmn.tvreminder.domain

const val SEC = 1_000L
const val MIN = 60 * SEC

val YOUTUBE = ScreenStatus.Showing(AppCategory.YOUTUBE)
val NETFLIX = ScreenStatus.Showing(AppCategory.TV)
val MUSIC = ScreenStatus.Showing(AppCategory.IGNORED)

/** Giả lập một chiếc tivi: đồng hồ, nguồn điện và nhịp 1 giây của dịch vụ. */
class SessionSimulator(config: LimitConfig = LimitConfig()) {
    val engine = SessionEngine(config)
    var state = SessionState()
    var elapsed = 100 * SEC
    var wall = 1_800_000_000_000L
    var bootId = 1
    var isAutoTime = true

    val now get() = ClockReading(elapsed, wall, bootId, isAutoTime)

    fun show(screen: ScreenStatus) = apply { state = engine.advance(state, now, screen) }

    /** Màn hình bật: dịch vụ chạy mỗi giây. */
    fun watch(screen: ScreenStatus, durationMs: Long) = apply {
        show(screen)
        repeat((durationMs / SEC).toInt()) {
            passTime(SEC)
            show(screen)
        }
    }

    /** Màn hình tắt: CPU ngủ, chỉ có sự kiện lúc tắt và lúc bật lại. */
    fun screenOff(durationMs: Long, then: ScreenStatus = NETFLIX) = apply {
        show(ScreenStatus.Off)
        passTime(durationMs)
        show(then)
    }

    /** Rút điện đột ngột: không có sự kiện tắt màn hình, elapsed về 0. */
    fun unplug(offMs: Long, bootMs: Long = 40 * SEC, clockErrorMs: Long = 0) = apply {
        wall += offMs + bootMs + clockErrorMs
        elapsed = bootMs
        bootId++
    }

    fun passTime(ms: Long) = apply {
        elapsed += ms
        wall += ms
    }

    fun skip() = apply { state = engine.skip(state) }

    fun skipAndWatch(screen: ScreenStatus, durationMs: Long) = apply {
        skip()
        watch(screen, durationMs)
    }
}
