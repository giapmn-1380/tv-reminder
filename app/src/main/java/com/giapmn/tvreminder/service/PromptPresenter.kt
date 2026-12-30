package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.PinResult
import com.giapmn.tvreminder.ui.overlay.OverlayContent
import com.giapmn.tvreminder.ui.overlay.PromptActions
import com.giapmn.tvreminder.ui.overlay.PromptOverlay
import com.giapmn.tvreminder.ui.overlay.PromptPage
import com.giapmn.tvreminder.ui.overlay.PromptSettings
import com.giapmn.tvreminder.ui.overlay.SettingsPinOverlay
import com.giapmn.tvreminder.ui.overlay.WarningToast
import kotlinx.coroutines.flow.MutableStateFlow

/** Làm cho tivi khớp với [OverlayContent]: vẽ lớp phủ, chặn phím, tắt tiếng, thoát ra màn hình chính khi khóa. */
class PromptPresenter(
    private val service: AccessibilityService,
    private val playback: PlaybackController,
    onSkip: () -> Unit,
    private val checkPin: suspend (String) -> PinResult,
    onParentAction: (ParentAction) -> Unit,
    private val onSettingsPinPass: () -> Unit,
) {
    private val content = MutableStateFlow<OverlayContent>(OverlayContent.None)
    private val page = MutableStateFlow(PromptPage.PROMPT)
    private val settings = MutableStateFlow(PromptSettings())
    private val actions = PromptActions(onSkip, openPage = { page.value = it }, checkPin, onParentAction)
    private val prompt = OverlayWindow.fullScreen(service)
    private val settingsPin = OverlayWindow.fullScreen(service)
    private val warning = OverlayWindow.corner(service)

    fun configure(next: PromptSettings) {
        settings.value = next
    }

    fun render(next: OverlayContent, isScreenOn: Boolean) {
        val previous = content.value
        content.value = next

        if (next is OverlayContent.FullScreen) showPrompt(isScreenOn) else hidePrompt()
        // Tắt màn hình thì gỡ luôn, để PIN gõ dở không còn đó khi bật lại.
        if (next == OverlayContent.SettingsPin && isScreenOn) showSettingsPin() else settingsPin.hide()
        if (next is OverlayContent.Warning) showWarning() else warning.hide()

        // HDMI và truyền hình không dừng được bằng phím pause, phải thoát hẳn ra.
        if (next is OverlayContent.Lock && previous !is OverlayContent.Lock) {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        }
    }

    /** Màn hình đang bị che kín thì chỉ cho qua các phím cần để bấm nút. Trả về true nếu chặn phím. */
    fun interceptKey(keyCode: Int, isFirstPress: Boolean): Boolean {
        val isCovering = prompt.isShown || settingsPin.isShown
        if (!isCovering || keyCode in ALLOWED_KEYS) return false
        if (isFirstPress) onBlockedKey(keyCode)
        return true
    }

    private fun onBlockedKey(keyCode: Int) {
        if (settingsPin.isShown) {
            val isLeaving = keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME
            if (isLeaving) service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        } else if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Chỉ đi từ trang phụ huynh về lời nhắc, không bao giờ đóng được lời nhắc.
            showFirstPage()
        }
    }

    private fun showFirstPage() {
        page.value = PromptPage.PROMPT
    }

    fun close() = render(OverlayContent.None, isScreenOn = false)

    private fun showPrompt(isScreenOn: Boolean) {
        // Tắt màn hình giữa chừng thì lúc bật lại phải nhập PIN lại.
        if (!isScreenOn) showFirstPage()
        if (prompt.isShown) {
            // Lúc tắt màn hình tivi tự tắt tiếng, không được nhầm là do ứng dụng.
            if (isScreenOn) playback.keepSilent()
            return
        }
        showFirstPage()
        prompt.show {
            val current by content.collectAsState()
            val currentPage by page.collectAsState()
            val currentSettings by settings.collectAsState()
            (current as? OverlayContent.FullScreen)?.let { PromptOverlay(it, currentPage, currentSettings, actions) }
        }
        playback.silence()
    }

    private fun hidePrompt() {
        prompt.hide()
        playback.restore()
    }

    private fun showSettingsPin() = settingsPin.show { SettingsPinOverlay(checkPin, onSettingsPinPass) }

    private fun showWarning() = warning.show {
        val current by content.collectAsState()
        (current as? OverlayContent.Warning)?.let { WarningToast(it) }
    }

    private companion object {
        /** Không cho BACK qua: Compose hiểu là rời khỏi nút, làm nút mất focus. */
        val ALLOWED_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_POWER,
        ) + (KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9)
    }
}
