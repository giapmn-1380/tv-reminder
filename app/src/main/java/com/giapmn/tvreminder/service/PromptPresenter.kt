package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.PinResult
import com.giapmn.tvreminder.ui.overlay.OverlayContent
import com.giapmn.tvreminder.ui.overlay.PromptActions
import com.giapmn.tvreminder.ui.overlay.PromptOverlay
import com.giapmn.tvreminder.ui.overlay.PromptPage
import com.giapmn.tvreminder.ui.overlay.PromptSettings
import com.giapmn.tvreminder.ui.overlay.WarningToast
import kotlinx.coroutines.flow.MutableStateFlow

/** Làm cho tivi khớp với [OverlayContent]: vẽ lớp phủ, tắt tiếng, thoát ra màn hình chính khi khóa. */
class PromptPresenter(
    private val service: AccessibilityService,
    private val playback: PlaybackController,
    onSkip: () -> Unit,
    checkPin: suspend (String) -> PinResult,
    onParentAction: (ParentAction) -> Unit,
) {
    private val content = MutableStateFlow<OverlayContent>(OverlayContent.None)
    private val page = MutableStateFlow(PromptPage.PROMPT)
    private val settings = MutableStateFlow(PromptSettings())
    private val actions = PromptActions(onSkip, openPage = { page.value = it }, checkPin, onParentAction)
    private val prompt = OverlayWindow.fullScreen(service)
    private val warning = OverlayWindow.corner(service)

    /** Khi màn hình bị che kín, mọi phím phải qua bộ lọc. */
    val isCoveringScreen: Boolean get() = prompt.isShown

    fun configure(next: PromptSettings) {
        settings.value = next
    }

    fun render(next: OverlayContent, isScreenOn: Boolean) {
        val previous = content.value
        content.value = next

        if (next is OverlayContent.FullScreen) showPrompt(isScreenOn) else hidePrompt()
        if (next is OverlayContent.Warning) showWarning() else warning.hide()

        // HDMI và truyền hình không dừng được bằng phím pause, phải thoát hẳn ra.
        if (next is OverlayContent.Lock && previous !is OverlayContent.Lock) {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        }
    }

    /** Phím BACK chỉ đi từ trang phụ huynh về lời nhắc, không bao giờ đóng được lời nhắc. */
    fun goBack() {
        page.value = PromptPage.PROMPT
    }

    fun close() = render(OverlayContent.None, isScreenOn = false)

    private fun showPrompt(isScreenOn: Boolean) {
        // Tắt màn hình giữa chừng thì lúc bật lại phải nhập PIN lại.
        if (!isScreenOn) goBack()
        if (prompt.isShown) {
            // Lúc tắt màn hình tivi tự tắt tiếng, không được nhầm là do ứng dụng.
            if (isScreenOn) playback.keepSilent()
            return
        }
        goBack()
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

    private fun showWarning() = warning.show {
        val current by content.collectAsState()
        (current as? OverlayContent.Warning)?.let { WarningToast(it) }
    }
}
