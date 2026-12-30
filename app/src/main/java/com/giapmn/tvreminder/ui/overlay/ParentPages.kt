package com.giapmn.tvreminder.ui.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.formatDuration

/** Trang đang mở trên màn hình nhắc. Hai trang sau dành cho phụ huynh. */
enum class PromptPage { PROMPT, PIN, MENU }

/** Hiện sau khi nhập đúng PIN, trên màn hình nhắc hoặc trong cài đặt. */
@Composable
fun ParentMenu(limits: LimitConfig, actions: List<ParentAction>, onAction: (ParentAction) -> Unit, onBack: () -> Unit) {
    val firstItem = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstItem.requestFocus() }
    Column(
        modifier = Modifier.width(420.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterText(stringResource(R.string.parent_menu_title), 32.sp, FontWeight.Bold)
        actions.forEachIndexed { index, action ->
            GuardButton(
                text = parentActionLabel(action, limits),
                onClick = { onAction(action) },
                modifier = Modifier.fillMaxWidth()
                    .then(if (index == 0) Modifier.focusRequester(firstItem) else Modifier),
            )
        }
        GuardButton(stringResource(R.string.back), onBack, Modifier.fillMaxWidth())
    }
}

@Composable
private fun parentActionLabel(action: ParentAction, limits: LimitConfig): String {
    val resources = LocalResources.current
    return when (action) {
        ParentAction.UNLOCK -> stringResource(R.string.action_unlock)
        ParentAction.BONUS -> stringResource(R.string.action_bonus, formatDuration(limits.bonusMs, resources))
        ParentAction.PAUSE_1H -> stringResource(R.string.action_pause, formatDuration(limits.pauseMs, resources))
        ParentAction.PAUSE_2H -> stringResource(R.string.action_pause, formatDuration(2 * limits.pauseMs, resources))
        ParentAction.PAUSE_UNTIL_OFF -> stringResource(R.string.action_pause_until_off)
    }
}
