package com.giapmn.tvreminder.ui.common

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.giapmn.tvreminder.R

/** Nút dùng chung: đang chọn thì vàng, để nhìn từ xa vẫn biết con trỏ ở đâu. */
@Composable
fun GuardButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) = Button(
    onClick = onClick,
    modifier = modifier,
    scale = ButtonDefaults.scale(focusedScale = 1.03f),
    shape = ButtonDefaults.shape(RoundedCornerShape(14.dp)),
    colors = ButtonDefaults.colors(
        containerColor = Palette.Button,
        contentColor = Palette.Text,
        focusedContainerColor = Palette.Highlight,
        focusedContentColor = Palette.OnHighlight,
        pressedContainerColor = Palette.Highlight,
        pressedContentColor = Palette.OnHighlight,
    ),
    contentPadding = contentPadding,
    content = content,
)

@Composable
fun GuardButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    GuardButton(onClick, modifier) { Text(text, fontSize = 18.sp) }

@Composable
fun CenterText(text: String, size: TextUnit, weight: FontWeight? = null, color: Color = Palette.Text) =
    Text(text, color = color, fontSize = size, fontWeight = weight, textAlign = TextAlign.Center, lineHeight = size * 1.25f)

/** Dưới 1 phút thì hiện giây, chỉ gặp khi chạy thử với thời gian rút ngắn. */
fun formatDuration(ms: Long, resources: Resources): String {
    val minutes = ms / 60_000
    return when {
        minutes >= 60 && minutes % 60 == 0L -> resources.countOf(R.plurals.duration_hours, minutes / 60)
        minutes > 0 -> resources.countOf(R.plurals.duration_minutes, minutes)
        else -> resources.countOf(R.plurals.duration_seconds, ms / 1_000)
    }
}

private fun Resources.countOf(@PluralsRes id: Int, count: Long): String = getQuantityString(id, count.toInt(), count)
