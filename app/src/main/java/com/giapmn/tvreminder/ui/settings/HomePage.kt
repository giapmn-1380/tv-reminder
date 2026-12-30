package com.giapmn.tvreminder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.domain.Exemption
import com.giapmn.tvreminder.domain.SessionState
import com.giapmn.tvreminder.service.SetupCheck
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.Palette
import com.giapmn.tvreminder.ui.common.formatDuration

/** Bên trái là các mục cài đặt, bên phải cho biết ứng dụng có đang chạy ổn không. */
@Composable
fun HomePage(session: SessionState?, initialFocus: SettingsPage, nowElapsedMs: Long, onOpen: (SettingsPage) -> Unit) {
    val focus = remember { FocusRequester() }
    // Dịch vụ chưa chạy thì không có gì để tạm tắt.
    val pages = SettingsPage.entries - SettingsPage.HOME - (if (session == null) setOf(SettingsPage.PAUSE) else emptySet())
    val focusedPage = if (initialFocus in pages) initialFocus else pages.first()
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(horizontalArrangement = Arrangement.spacedBy(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (page in pages) {
                GuardButton(
                    text = stringResource(page.title()),
                    onClick = { onOpen(page) },
                    modifier = Modifier.fillMaxWidth()
                        .then(if (page == focusedPage) Modifier.focusRequester(focus) else Modifier),
                )
            }
        }
        Column(Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.app_name), color = Palette.Text, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(sessionSummary(session, nowElapsedMs), color = Palette.Text, fontSize = 20.sp, lineHeight = 28.sp)
            SetupChecks(isServiceRunning = session != null)
        }
    }
}

@Composable
private fun SetupChecks(isServiceRunning: Boolean) {
    val context = LocalContext.current
    val checks = remember(isServiceRunning) { SetupCheck.readAll(context, isServiceRunning) }
    for (check in checks) {
        val label = stringResource(
            when (check.item) {
                SetupCheck.Item.SERVICE -> R.string.check_service
                SetupCheck.Item.SELF_REPAIR -> R.string.check_self_repair
                SetupCheck.Item.AUTO_START -> R.string.check_auto_start
            },
        )
        Text(
            text = (if (check.isOk) "✓  " else "✗  ") + label,
            color = if (check.isOk) Palette.Good else Palette.Bad,
            fontSize = 18.sp,
        )
    }
    if (checks.any { !it.isOk }) {
        Text(stringResource(R.string.check_fix_hint), color = Palette.TextDim, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun sessionSummary(session: SessionState?, nowElapsedMs: Long): String {
    val resources = LocalResources.current
    return when (val exemption = session?.exemption) {
        is Exemption.Timed -> {
            val leftMs = (exemption.untilElapsedMs - nowElapsedMs).coerceAtLeast(0)
            stringResource(R.string.summary_paused, formatDuration(leftMs, resources))
        }
        is Exemption.UntilScreenOff -> stringResource(R.string.summary_paused_until_off)
        null -> if (session == null) {
            stringResource(R.string.summary_not_running)
        } else {
            stringResource(
                R.string.summary_watched,
                formatDuration(session.tv.usedMs, resources),
                formatDuration(session.youtube.usedMs, resources),
            )
        }
    }
}

fun SettingsPage.title(): Int = when (this) {
    SettingsPage.HOME -> R.string.app_name
    SettingsPage.PAUSE -> R.string.settings_pause
    SettingsPage.LIMITS -> R.string.settings_limits
    SettingsPage.APPS -> R.string.settings_apps
    SettingsPage.MESSAGES -> R.string.settings_messages
    SettingsPage.NEW_PIN -> R.string.settings_new_pin
}
