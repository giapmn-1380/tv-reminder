package com.giapmn.tvreminder.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.PinResult
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.Palette
import com.giapmn.tvreminder.ui.common.PinEntry
import com.giapmn.tvreminder.ui.common.SleepyTv
import com.giapmn.tvreminder.ui.common.formatDuration
import kotlinx.coroutines.delay

/** Phần cài đặt mà màn hình nhắc cần tới. */
data class PromptSettings(
    val limits: LimitConfig = LimitConfig(),
    val reminderMessage: String = "",
    val lockMessage: String = "",
)

class PromptActions(
    val skip: () -> Unit,
    val openPage: (PromptPage) -> Unit,
    val checkPin: suspend (String) -> PinResult,
    val perform: (ParentAction) -> Unit,
)

/** Màn hình che kín tivi: lời nhắc (lần 1, 2) hoặc khóa (lần 3), kèm lối vào cho phụ huynh. */
@Composable
fun PromptOverlay(
    content: OverlayContent.FullScreen,
    page: PromptPage,
    settings: PromptSettings,
    actions: PromptActions,
) {
    if (page != PromptPage.PROMPT) {
        // Phụ huynh bỏ đi giữa chừng thì trẻ không được dùng tiếp menu đang mở.
        LaunchedEffect(page) {
            delay(PARENT_PAGE_TIMEOUT_MS)
            actions.openPage(PromptPage.PROMPT)
        }
    }
    val isLock = content is OverlayContent.Lock
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isLock) Palette.LockBackground else Palette.Background)
            .padding(horizontal = 64.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (page) {
            PromptPage.PIN -> PinEntry(actions.checkPin, onSuccess = { actions.openPage(PromptPage.MENU) })
            PromptPage.MENU -> ParentMenu(
                settings.limits,
                ParentAction.entries,
                actions.perform,
                onBack = { actions.openPage(PromptPage.PROMPT) },
            )
            PromptPage.PROMPT -> {
                SleepyTv(isLock, restProgress = 1f - content.restLeftMs.toFloat() / settings.limits.restMs, size = 150.dp)
                when (content) {
                    is OverlayContent.Reminder -> ReminderBody(content, settings, actions)
                    is OverlayContent.Lock -> LockBody(content, settings, actions)
                }
            }
        }
    }
}

@Composable
private fun ReminderBody(content: OverlayContent.Reminder, settings: PromptSettings, actions: PromptActions) {
    val isYoutube = content.reason == AppCategory.YOUTUBE
    val watched = formatDuration(content.watchedMs, LocalResources.current)
    CenterText(settings.reminderMessage.ifBlank { stringResource(R.string.reminder_title) }, 40.sp, FontWeight.Bold)
    CenterText(stringResource(if (isYoutube) R.string.reminder_watched_youtube else R.string.reminder_watched_tv, watched), 24.sp)
    val isLastReminder = content.stage == LimitConfig.LOCK_STAGE - 1
    CenterText(
        stringResource(if (isLastReminder) R.string.reminder_last else R.string.reminder_count, content.stage),
        20.sp,
        color = Palette.Highlight,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        SkipButton(content.stage, settings.limits, actions.skip)
        GuardButton(stringResource(R.string.parent), { actions.openPage(PromptPage.PIN) })
    }
    CenterText(stringResource(R.string.reminder_rest_hint, formatCountdown(content.restLeftMs)), 18.sp, color = Palette.TextDim)
}

@Composable
private fun LockBody(content: OverlayContent.Lock, settings: PromptSettings, actions: PromptActions) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val isYoutube = content.reason == AppCategory.YOUTUBE
    CenterText(stringResource(if (isYoutube) R.string.lock_title_youtube else R.string.lock_title_tv), 40.sp, FontWeight.Bold)
    CenterText(settings.lockMessage.ifBlank { stringResource(R.string.lock_suggestion) }, 24.sp)
    CenterText(formatCountdown(content.restLeftMs), 60.sp, FontWeight.Bold, Palette.Highlight)
    CenterText(stringResource(R.string.lock_countdown_hint), 18.sp, color = Palette.TextDim)
    GuardButton(stringResource(R.string.parent), { actions.openPage(PromptPage.PIN) }, Modifier.focusRequester(focus))
}

/** Nút luôn giữ focus nhưng chỉ bấm được sau vài giây, để trẻ không bỏ qua theo phản xạ. */
@Composable
private fun SkipButton(stage: Int, limits: LimitConfig, onSkip: () -> Unit) {
    val focus = remember { FocusRequester() }
    var waitMs by remember(stage) { mutableLongStateOf(limits.skipDelayMs) }
    LaunchedEffect(stage) {
        focus.requestFocus()
        while (waitMs > 0) {
            delay(1_000)
            waitMs -= 1_000
        }
    }
    val isReady = waitMs <= 0
    GuardButton(
        text = if (isReady) {
            stringResource(R.string.skip_ready, formatDuration(limits.reminderIntervalMs, LocalResources.current))
        } else {
            stringResource(R.string.skip_wait, waitMs / 1_000)
        },
        onClick = { if (isReady) onSkip() },
        modifier = Modifier.focusRequester(focus).alpha(if (isReady) 1f else 0.6f),
    )
}

private const val PARENT_PAGE_TIMEOUT_MS = 60_000L
