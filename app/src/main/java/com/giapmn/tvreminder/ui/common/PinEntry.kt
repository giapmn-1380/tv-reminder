package com.giapmn.tvreminder.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.PinGuard
import com.giapmn.tvreminder.domain.PinResult
import com.giapmn.tvreminder.ui.overlay.formatCountdown
import kotlinx.coroutines.delay

/** Hỏi PIN hiện tại. Nhập đủ số là kiểm tra luôn, không cần nút xác nhận. */
@Composable
fun PinEntry(check: suspend (String) -> PinResult, onSuccess: () -> Unit, hint: String = "") {
    val currentOnSuccess by rememberUpdatedState(onSuccess)
    var entered by remember { mutableStateOf("") }
    var triesLeft by remember { mutableStateOf<Int?>(null) }
    var waitMs by remember { mutableLongStateOf(0) }

    LaunchedEffect(entered) {
        if (entered.length < PinGuard.PIN_LENGTH) return@LaunchedEffect
        when (val result = check(entered)) {
            PinResult.Ok -> currentOnSuccess()
            is PinResult.Wrong -> triesLeft = result.triesLeft
            is PinResult.Blocked -> waitMs = result.waitMs
        }
        entered = ""
    }
    LaunchedEffect(waitMs > 0) {
        while (waitMs > 0) {
            delay(1_000)
            waitMs -= 1_000
        }
        triesLeft = null
    }

    val wrongTries = triesLeft
    PinForm(
        title = stringResource(R.string.pin_title),
        note = when {
            waitMs > 0 -> stringResource(R.string.pin_blocked, formatCountdown(waitMs))
            wrongTries != null -> stringResource(R.string.pin_wrong, wrongTries)
            else -> hint
        },
        isError = waitMs > 0 || wrongTries != null,
    ) {
        PinPad(entered) { if (waitMs <= 0) entered = it }
    }
}

/** Đặt PIN mới, phải nhập hai lần giống nhau. */
@Composable
fun NewPinEntry(onDone: (String) -> Unit) {
    var entered by remember { mutableStateOf("") }
    var first by remember { mutableStateOf<String?>(null) }
    var isMismatch by remember { mutableStateOf(false) }

    LaunchedEffect(entered) {
        if (entered.length < PinGuard.PIN_LENGTH) return@LaunchedEffect
        // Để kịp thấy chấm thứ tư sáng lên trước khi chuyển bước.
        delay(200)
        val expected = first
        isMismatch = expected != null && expected != entered
        when (expected) {
            null -> first = entered
            entered -> onDone(entered)
            else -> first = null
        }
        entered = ""
    }

    PinForm(
        title = stringResource(if (first == null) R.string.pin_new_title else R.string.pin_repeat_title),
        note = stringResource(if (isMismatch) R.string.pin_mismatch else R.string.pin_new_hint),
        isError = isMismatch,
    ) {
        PinPad(entered) { entered = it }
    }
}

@Composable
private fun PinForm(title: String, note: String, isError: Boolean, pad: @Composable () -> Unit) = Column(
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    CenterText(title, 32.sp, FontWeight.Bold)
    CenterText(note, 18.sp, color = if (isError) Palette.Bad else Palette.TextDim)
    pad()
}
