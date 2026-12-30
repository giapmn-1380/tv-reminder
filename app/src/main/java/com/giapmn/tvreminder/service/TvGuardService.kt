package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.giapmn.tvreminder.BuildConfig
import com.giapmn.tvreminder.data.ConfigStore
import com.giapmn.tvreminder.data.SessionStore
import com.giapmn.tvreminder.domain.AppClassifier
import com.giapmn.tvreminder.domain.GuardConfig
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.ScreenStatus
import com.giapmn.tvreminder.domain.SessionEngine
import com.giapmn.tvreminder.domain.SessionState
import com.giapmn.tvreminder.domain.SettingsGate
import com.giapmn.tvreminder.ui.overlay.OverlayContent
import com.giapmn.tvreminder.ui.overlay.PromptSettings
import com.giapmn.tvreminder.ui.overlay.overlayContentOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lõi của ứng dụng: mỗi giây xem ứng dụng nào ở phía trước, đưa cho [SessionEngine] tính giờ rồi vẽ kết quả.
 * Là dịch vụ trợ năng vì chỉ loại này vẽ đè được lên mọi thứ, chặn được phím và tự chạy lại sau khi bật máy.
 */
class TvGuardService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clock by lazy { AndroidClock(contentResolver) }
    private val log by lazy { EventLog(this, clock.bootId) }
    private val playback by lazy { PlaybackController(this) }
    private val configStore by lazy { ConfigStore(this) }
    private val presenter by lazy {
        PromptPresenter(
            this,
            playback,
            onSkip = { change("skip") { it.skip() } },
            checkPin = { pin -> configStore.checkPin(pin, clock.now()).also { log.write("PIN $it") } },
            onParentAction = ::perform,
            onSettingsPinPass = {
                gate.grant()
                session?.state?.value?.let(::draw)
            },
        )
    }
    private val foreground by lazy { ForegroundTracker(this) }
    private val screen by lazy {
        ScreenMonitor(this) { event ->
            log.write("SCREEN $event")
            // Ghi nhận ngay: chờ tới lượt vòng lặp thì tivi có thể đã bật lại, coi như chưa từng tắt.
            if (event == "SCREEN_OFF") {
                gate.update(null, isScreenOn = false)
                if (config.isActive) change("screen off") { it.update(ScreenStatus.Off) }
            }
            refreshRequests.trySend(Unit)
        }
    }

    private val gate by lazy { SettingsGate(packageName) }
    /** Mọi lần làm mới đều chạy trong một vòng lặp, để kết quả đọc cũ không đè lên kết quả mới. */
    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)
    private var loop: Job? = null
    private var session: SessionController? = null
    private var config = GuardConfig()
    private var classifier = AppClassifier(ownPackage = "")
    private var front = FrontApps()
    private var lastHeartbeatMs = 0L

    override fun onServiceConnected() {
        if (loop != null) return
        log.write("SERVICE connected")
        loop = scope.launch {
            applyConfig(configStore.config.first())
            val store = SessionStore(this@TvGuardService)
            session = SessionController(scaledLimits(), store.load(), clock::now) { state ->
                scope.launch { store.save(state) }
            }
            screen.start()
            DebugCommands.register(this@TvGuardService, ::runDebugCommand)
            launch { configStore.config.collect(::applyConfig) }
            launch { GuardLink.actions.collect(::perform) }
            launch { GuardLink.gateGrants.collect { gate.grant() } }
            refresh()
            while (true) {
                val isRequested = withTimeoutOrNull(TICK_MS) { refreshRequests.receive() } != null
                // Tắt màn hình thì thôi: lúc bật lại sẽ tính cả khoảng đó một lần, đỡ ghi ổ suốt đêm.
                if (isRequested || screen.isOn) refresh()
            }
        }
    }

    private fun scaledLimits(): LimitConfig = config.limits.acceleratedBy(BuildConfig.TIME_SCALE)

    private fun applyConfig(next: GuardConfig) {
        config = next
        classifier = AppClassifier(ownPackage = packageName, overrides = next.appCategories)
        val limits = scaledLimits()
        presenter.configure(PromptSettings(limits, next.reminderMessage, next.lockMessage))
        if (session?.limits != limits) change("limits") { it.changeLimits(limits) }
    }

    private suspend fun refresh() {
        val current = if (screen.isOn) foreground.current() else front
        val session = session ?: return
        if (current != front) log.write("FRONT ${current.main}" + current.pip?.let { " pip=$it" }.orEmpty())
        front = current

        // Hỏi lại màn hình sau khi đọc xong ứng dụng: tivi có thể vừa tắt trong lúc chờ.
        val status = currentStatus()
        gate.update(front.main, isScreenOn = status is ScreenStatus.Showing)
        val before = session.state.value
        if (config.isActive) session.update(status)
        draw(before)
    }

    private fun draw(before: SessionState) {
        val session = session ?: return
        val state = session.state.value
        GuardLink.session.value = state
        if (state.prompt != before.prompt) log.write("PROMPT ${state.prompt} ${describe(state)}")
        presenter.render(contentFor(session), screen.isOn)

        val now = SystemClock.elapsedRealtime()
        if (now - lastHeartbeatMs < HEARTBEAT_MS) return
        lastHeartbeatMs = now
        log.write("HEARTBEAT ${describe(state)}")
    }

    private fun currentStatus(): ScreenStatus = screen.statusWith(classifier.categoryOf(front.main, front.pip))

    private fun contentFor(session: SessionController): OverlayContent {
        if (!config.isActive) return OverlayContent.None
        val isGateClosed = config.isSettingsGuarded && gate.isClosed
        return overlayContentOf(session.state.value, currentStatus(), session.engine, session.limits, isGateClosed)
    }

    private fun perform(action: ParentAction) = change("parent $action") { it.perform(action) }

    private fun change(name: String, action: (SessionController) -> Unit) {
        val session = session ?: return
        log.write("CHANGE $name")
        val before = session.state.value
        action(session)
        draw(before)
    }

    /** Không chờ tới nhịp sau: một giây là đủ để bấm OK trong hộp thoại gỡ ứng dụng. */
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        foreground.learnFrom(event)
        val source = event.packageName?.toString() ?: return
        if (gate.isProtected(source)) refreshRequests.trySend(Unit)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val isFirstPress = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        val isBlocked = presenter.interceptKey(event.keyCode, isFirstPress)
        if (isBlocked && isFirstPress) log.write("KEY ${KeyEvent.keyCodeToString(event.keyCode)} blocked")
        return isBlocked
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        log.write("SERVICE destroyed")
        GuardLink.session.value = null
        if (session != null) {
            screen.stop()
            DebugCommands.unregister(this)
        }
        presenter.close()
        scope.cancel()
        super.onDestroy()
    }

    private fun runDebugCommand(command: String) {
        when (command) {
            "unlock" -> perform(ParentAction.UNLOCK)
            "status" -> session?.state?.value?.let { log.write("STATUS ${it.prompt} ${describe(it)}") }
        }
    }

    private fun describe(state: SessionState): String =
        "front=${front.main} screenOn=${screen.isOn} tv=${state.tv.usedMs / 1000}s " +
            "youtube=${state.youtube.usedMs / 1000}s rested=${state.restedMs / 1000}s ${playback.describe()}"

    private companion object {
        const val TICK_MS = 1_000L
        const val HEARTBEAT_MS = 10 * 60_000L
    }
}
