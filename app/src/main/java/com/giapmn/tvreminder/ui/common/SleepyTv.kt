package com.giapmn.tvreminder.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

private val Screen = Color(0xFF8ECAE6)
private val Ink = Color(0xFF1B2A4A)
private val Cheek = Color(0xFFFFB3C1)

/**
 * Chiếc tivi có mặt, cho trẻ chưa biết đọc: buồn ngủ là lời nhắc, ngủ say là đã khóa.
 * Vòng tròn bao quanh đầy dần theo thời gian nghỉ, đầy là được xem lại.
 */
@Composable
fun SleepyTv(isAsleep: Boolean, restProgress: Float, size: Dp) = Canvas(Modifier.size(size)) {
    val unit = this.size.minDimension / 100
    val ring = Stroke(5 * unit, cap = StrokeCap.Round)
    val ringOrigin = Offset(4 * unit, 4 * unit)
    val ringSize = Size(92 * unit, 92 * unit)
    drawArc(Palette.Button, 0f, 360f, useCenter = false, ringOrigin, ringSize, style = ring)
    drawArc(Palette.Highlight, -90f, 360f * restProgress.coerceIn(0f, 1f), useCenter = false, ringOrigin, ringSize, style = ring)

    val line = Stroke(2.6f * unit, cap = StrokeCap.Round)
    drawLine(Palette.TextDim, Offset(50 * unit, 31 * unit), Offset(41 * unit, 20 * unit), 2.6f * unit, StrokeCap.Round)
    drawLine(Palette.TextDim, Offset(50 * unit, 31 * unit), Offset(59 * unit, 20 * unit), 2.6f * unit, StrokeCap.Round)
    drawRoundRect(Palette.Text, Offset(20 * unit, 31 * unit), Size(60 * unit, 43 * unit), CornerRadius(8 * unit))
    drawRoundRect(Screen, Offset(24 * unit, 35 * unit), Size(52 * unit, 35 * unit), CornerRadius(5 * unit))

    for (eyeX in listOf(33f, 55f)) {
        if (!isAsleep) drawCircle(Ink, 3 * unit, Offset((eyeX + 6) * unit, 51 * unit))
        // Mi mắt: cong xuống khi ngủ, nằm ngang che nửa con mắt khi buồn ngủ.
        if (isAsleep) {
            drawArc(Ink, 0f, 180f, useCenter = false, Offset(eyeX * unit, 45 * unit), Size(12 * unit, 8 * unit), style = line)
        } else {
            drawLine(Ink, Offset((eyeX + 1) * unit, 48.5f * unit), Offset((eyeX + 11) * unit, 48.5f * unit), 2.6f * unit, StrokeCap.Round)
        }
    }
    drawCircle(Cheek, 3 * unit, Offset(31 * unit, 60 * unit))
    drawCircle(Cheek, 3 * unit, Offset(69 * unit, 60 * unit))
    if (isAsleep) {
        drawCircle(Ink, 2.4f * unit, Offset(50 * unit, 62 * unit))
        drawZ(68f, 27f, 7f, unit)
        drawZ(77f, 18f, 5f, unit)
    } else {
        drawArc(Ink, 20f, 140f, useCenter = false, Offset(45 * unit, 55 * unit), Size(10 * unit, 7 * unit), style = line)
    }
}

private fun DrawScope.drawZ(x: Float, y: Float, side: Float, unit: Float) {
    val corners = listOf(Offset(x, y), Offset(x + side, y), Offset(x, y + side), Offset(x + side, y + side)).map { it * unit }
    corners.zipWithNext { start, end -> drawLine(Palette.Highlight, start, end, 1.8f * unit, StrokeCap.Round) }
}
