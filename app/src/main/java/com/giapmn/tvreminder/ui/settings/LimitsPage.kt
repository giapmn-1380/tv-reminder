package com.giapmn.tvreminder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.LimitConfig
import com.giapmn.tvreminder.domain.LimitField
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.Palette

/** Chỉ lưu khi bấm nút: mỗi lần lưu là phiên xem đếm lại từ đầu. */
@Composable
fun LimitsPage(saved: LimitConfig, onSave: (LimitConfig) -> Unit) {
    var draft by remember { mutableStateOf(saved) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier = Modifier.width(640.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterText(stringResource(R.string.settings_limits), 32.sp, FontWeight.Bold)
        for (field in LimitField.entries) {
            LimitRow(
                label = stringResource(field.label()),
                minutes = field.minutesOf(draft),
                onStep = { draft = field.step(draft, it) },
                minusModifier = if (field == LimitField.entries.first()) Modifier.focusRequester(focus) else Modifier,
            )
        }
        GuardButton(stringResource(R.string.save), { onSave(draft) })
        CenterText(stringResource(R.string.limits_hint), 16.sp, color = Palette.TextDim)
    }
}

@Composable
private fun LimitRow(label: String, minutes: Int, onStep: (Int) -> Unit, minusModifier: Modifier) = Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(label, Modifier.weight(1f), color = Palette.Text, fontSize = 20.sp)
    StepButton("−", minusModifier) { onStep(-1) }
    Text(
        text = stringResource(R.string.duration_minutes, minutes),
        modifier = Modifier.width(110.dp),
        color = Palette.Highlight,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    StepButton("+") { onStep(+1) }
}

@Composable
private fun StepButton(sign: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    GuardButton(onClick, modifier.width(56.dp), PaddingValues(vertical = 7.dp)) {
        Text(sign, Modifier.fillMaxWidth(), fontSize = 24.sp, lineHeight = 30.sp, textAlign = TextAlign.Center)
    }

private fun LimitField.label(): Int = when (this) {
    LimitField.TV -> R.string.limit_tv
    LimitField.YOUTUBE -> R.string.limit_youtube
    LimitField.INTERVAL -> R.string.limit_interval
    LimitField.REST -> R.string.limit_rest
}
