package com.giapmn.tvreminder.ui.common

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.giapmn.tvreminder.domain.PinGuard

private const val DELETE = "⌫"
private val KEY_ROWS = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(DELETE, "0", ""))

/** Bàn phím số bấm bằng phím mũi tên; điều khiển có phím số thì bấm thẳng cũng được. */
@Composable
fun PinPad(entered: String, onChange: (String) -> Unit) {
    // Đứng sẵn ở phím xóa: trẻ bấm OK liên tục cũng không thành PIN sai làm phụ huynh bị bắt chờ.
    val deleteKey = remember { FocusRequester() }
    LaunchedEffect(Unit) { deleteKey.requestFocus() }

    fun press(key: String) {
        if (key == DELETE) onChange(entered.dropLast(1))
        else if (entered.length < PinGuard.PIN_LENGTH) onChange(entered + key)
    }

    Column(
        modifier = Modifier.onPreviewKeyEvent { event ->
            val digit = event.nativeKeyEvent.keyCode - KeyEvent.KEYCODE_0
            if (digit !in 0..9) return@onPreviewKeyEvent false
            if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN && event.nativeKeyEvent.repeatCount == 0) {
                press(digit.toString())
            }
            true
        },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PinDots(entered.length)
        for (row in KEY_ROWS) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (key in row) {
                    if (key.isEmpty()) {
                        Box(Modifier.size(72.dp, 48.dp))
                        continue
                    }
                    GuardButton(
                        onClick = { press(key) },
                        modifier = Modifier.width(72.dp)
                            .then(if (key == DELETE) Modifier.focusRequester(deleteKey) else Modifier),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Text(key, Modifier.fillMaxWidth(), fontSize = 22.sp, lineHeight = 28.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDots(filled: Int) = Row(
    modifier = Modifier.size(width = 120.dp, height = 32.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
) {
    repeat(PinGuard.PIN_LENGTH) { index ->
        Box(Modifier.size(16.dp).background(if (index < filled) Palette.Highlight else Palette.Button, CircleShape))
    }
}
