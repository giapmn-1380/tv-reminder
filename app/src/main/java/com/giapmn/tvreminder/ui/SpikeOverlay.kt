package com.giapmn.tvreminder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.Text

@Composable
fun SpikeOverlay(onButton: (String) -> Unit) {
    val firstButton = remember { FocusRequester() }
    var lastPressed by remember { mutableStateOf("chưa bấm") }
    LaunchedEffect(Unit) { firstButton.requestFocus() }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF1B2A4A)),
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Mình nghỉ mắt một chút nhé!", color = Color.White, fontSize = 48.sp)
        Text("Nút vừa bấm: $lastPressed", color = Color(0xFFFFD166), fontSize = 24.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            listOf("Trái", "Giữa", "Phải").forEachIndexed { index, label ->
                Button(
                    onClick = {
                        lastPressed = label
                        onButton(label)
                    },
                    modifier = if (index == 0) Modifier.focusRequester(firstButton) else Modifier,
                ) { Text(label) }
            }
        }
    }
}
