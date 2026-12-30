package com.giapmn.tvreminder.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.Palette

/** Câu nào để trống thì màn hình nhắc dùng câu mặc định. */
@Composable
fun MessagesPage(savedReminder: String, savedLock: String, onSave: (reminder: String, lock: String) -> Unit) {
    var reminder by remember { mutableStateOf(savedReminder) }
    var lock by remember { mutableStateOf(savedLock) }
    val focus = remember { FocusRequester() }
    // Đứng ở nút Lưu trước, để bàn phím không bật lên che mất trang vừa mở.
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier = Modifier.width(640.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterText(stringResource(R.string.settings_messages), 32.sp, FontWeight.Bold)
        MessageField(R.string.message_reminder, R.string.reminder_title, reminder) { reminder = it }
        MessageField(R.string.message_lock, R.string.lock_suggestion, lock) { lock = it }
        GuardButton(
            text = stringResource(R.string.save),
            onClick = { onSave(reminder.trim(), lock.trim()) },
            modifier = Modifier.focusRequester(focus),
        )
        CenterText(stringResource(R.string.messages_hint), 16.sp, color = Palette.TextDim)
    }
}

@Composable
private fun MessageField(label: Int, default: Int, value: String, onChange: (String) -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(14.dp)
    Text(stringResource(label), Modifier.fillMaxWidth(), color = Palette.Text, fontSize = 20.sp)
    BasicTextField(
        value = value,
        onValueChange = { onChange(it.take(MAX_MESSAGE_LENGTH)) },
        modifier = Modifier.fillMaxWidth().leaveWithArrows(focusManager).onFocusChanged { isFocused = it.isFocused },
        singleLine = true,
        textStyle = TextStyle(color = Palette.Text, fontSize = 20.sp),
        cursorBrush = SolidColor(Palette.Highlight),
        decorationBox = { field ->
            Box(
                Modifier.background(Palette.Button, shape)
                    .border(3.dp, if (isFocused) Palette.Highlight else Palette.Button, shape)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                if (value.isEmpty()) Text(stringResource(default), color = Palette.TextDim, fontSize = 20.sp)
                field()
            }
        },
    )
}

/** Ô nhập của Compose giữ luôn phím lên, xuống để dời con trỏ, làm điều khiển tivi không ra khỏi ô được. */
private fun Modifier.leaveWithArrows(focusManager: FocusManager) = onPreviewKeyEvent { event ->
    val direction = when (event.key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        else -> return@onPreviewKeyEvent false
    }
    if (event.type == KeyEventType.KeyDown) focusManager.moveFocus(direction)
    true
}

/** Dài hơn thì tràn màn hình nhắc. */
private const val MAX_MESSAGE_LENGTH = 80
