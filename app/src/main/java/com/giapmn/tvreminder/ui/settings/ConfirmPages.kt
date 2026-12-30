package com.giapmn.tvreminder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.service.GuardLink
import com.giapmn.tvreminder.service.UninstallGuard
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.Palette
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hỏi lại trước khi bỏ lớp chặn gỡ: bỏ rồi mà không gỡ thì phải có máy tính mới bật lại được. */
@Composable
fun UninstallPage(onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    MessagePage(R.string.uninstall, stringResource(R.string.uninstall_hint), onDone) {
        GuardButton(
            text = stringResource(R.string.uninstall_confirm),
            onClick = {
                scope.launch {
                    // Đã bắt đầu bỏ quyền thì phải mở được hộp thoại gỡ, dù có người bấm quay lại giữa chừng.
                    withContext(NonCancellable) {
                        GuardLink.gateGrants.emit(Unit)
                        UninstallGuard.uninstall(context)
                    }
                    onDone()
                }
            },
        )
    }
}

@Composable
fun ForgotPinPage(isAdbOn: Boolean, onBack: () -> Unit) =
    MessagePage(R.string.forgot_pin, stringResource(if (isAdbOn) R.string.forgot_pin_hint else R.string.forgot_pin_manual), onBack)

@Composable
private fun MessagePage(title: Int, message: String, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier = Modifier.width(640.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterText(stringResource(title), 32.sp, FontWeight.Bold)
        CenterText(message, 20.sp, color = Palette.TextDim)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            GuardButton(stringResource(R.string.back), onBack, Modifier.focusRequester(focus))
            action()
        }
    }
}
