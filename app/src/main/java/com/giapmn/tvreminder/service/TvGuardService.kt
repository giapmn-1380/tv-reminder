package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.giapmn.tvreminder.ui.SpikeOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Bản thử của bước 0: chưa đếm giờ, chỉ ghi lại những gì tivi cho phép làm. */
class TvGuardService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val log by lazy { SpikeLog(this) }
    private val playback by lazy { PlaybackController(this) }
    private val overlay by lazy { OverlayWindow(this) }
    private val foreground by lazy { ForegroundTracker(this) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private var frontPackage: String? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            log.write("SCREEN ${intent.action?.substringAfterLast('.')}")
        }
    }

    override fun onServiceConnected() {
        log.write("SERVICE connected")
        registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_DREAMING_STARTED)
                addAction(Intent.ACTION_DREAMING_STOPPED)
            },
        )
        SpikeCommands.register(this, ::runCommand)
        scope.launch {
            while (true) {
                delay(HEARTBEAT_MS)
                log.write("HEARTBEAT front=$frontPackage screenOn=${power.isInteractive} ${playback.describe()}")
            }
        }
        scope.launch {
            while (true) {
                delay(TICK_MS)
                if (power.isInteractive) tick()
            }
        }
    }

    private suspend fun tick() {
        val front = foreground.current()
        if (front != frontPackage) {
            frontPackage = front
            log.write("FRONT $front")
        }
        if (overlay.isShown && playback.keepSilent()) log.write("MUTED again ${playback.describe()}")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!overlay.isShown) return false
        val blocked = event.keyCode !in ALLOWED_KEYS
        if (event.action == KeyEvent.ACTION_DOWN) {
            log.write("KEY ${KeyEvent.keyCodeToString(event.keyCode)} blocked=$blocked")
        }
        return blocked
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        log.write("SERVICE destroyed")
        overlay.hide()
        playback.restore()
        SpikeCommands.unregister(this)
        unregisterReceiver(screenReceiver)
        scope.cancel()
        super.onDestroy()
    }

    private fun runCommand(command: String) {
        when (command) {
            "show" -> {
                log.write("SHOW before: ${playback.describe()}")
                overlay.show { SpikeOverlay(onButton = { log.write("BUTTON $it") }) }
                log.write("SHOW after: ${playback.silence()}")
                scope.launch {
                    delay(SETTLE_MS)
                    log.write("SHOW settled: ${playback.describe()}")
                }
            }
            "hide" -> {
                overlay.hide()
                playback.restore()
                log.write("HIDE ${playback.describe()}")
            }
            "home" -> log.write("HOME performed=${performGlobalAction(GLOBAL_ACTION_HOME)}")
            "status" -> scope.launch { logWindows() }
            else -> log.write("UNKNOWN $command")
        }
    }

    private suspend fun logWindows() {
        val summary = withContext(Dispatchers.IO) {
            windows.joinToString { "${typeName(it.type)}#${it.layer}:${it.root?.packageName}" }
        }
        log.write("STATUS front=$frontPackage windows=[$summary] ${playback.describe()}")
    }

    private fun typeName(type: Int) = when (type) {
        AccessibilityWindowInfo.TYPE_APPLICATION -> "app"
        AccessibilityWindowInfo.TYPE_SYSTEM -> "system"
        AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY -> "overlay"
        AccessibilityWindowInfo.TYPE_INPUT_METHOD -> "ime"
        else -> "type$type"
    }

    private companion object {
        const val HEARTBEAT_MS = 60_000L
        const val SETTLE_MS = 2_000L
        const val TICK_MS = 1_000L
        val ALLOWED_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_POWER,
        ) + (KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9)
    }
}
