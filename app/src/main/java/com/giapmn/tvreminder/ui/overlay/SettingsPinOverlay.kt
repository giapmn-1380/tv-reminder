package com.giapmn.tvreminder.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.PinResult
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.Palette
import com.giapmn.tvreminder.ui.common.PinEntry

/** Che Cài đặt của tivi cho tới khi nhập đúng PIN. */
@Composable
fun SettingsPinOverlay(checkPin: suspend (String) -> PinResult, onPass: () -> Unit) = Column(
    modifier = Modifier.fillMaxSize().background(Palette.Background),
    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    PinEntry(checkPin, onPass, hint = stringResource(R.string.gate_hint))
    CenterText(stringResource(R.string.gate_back_hint), 16.sp, color = Palette.TextDim)
}
