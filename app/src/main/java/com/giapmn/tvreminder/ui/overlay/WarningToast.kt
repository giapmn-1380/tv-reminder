package com.giapmn.tvreminder.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.ui.common.Palette
import com.giapmn.tvreminder.ui.common.formatDuration

/** Báo trước ở góc màn hình để trẻ không bị ngắt đột ngột. */
@Composable
fun WarningToast(content: OverlayContent.Warning) {
    val template = if (content.reason == AppCategory.YOUTUBE) R.string.warning_youtube else R.string.warning_tv
    Text(
        text = stringResource(template, formatDuration(content.leftMs, LocalResources.current)),
        color = Palette.Text,
        fontSize = 20.sp,
        modifier = Modifier
            .background(Palette.Background.copy(alpha = 0.9f), RoundedCornerShape(16.dp))
            .padding(horizontal = 24.dp, vertical = 16.dp),
    )
}
