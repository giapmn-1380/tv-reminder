package com.giapmn.tvreminder.ui.settings

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.giapmn.tvreminder.BuildConfig
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.data.ConfigStore
import com.giapmn.tvreminder.domain.GuardConfig
import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.PinResult
import com.giapmn.tvreminder.service.AdbWifi
import com.giapmn.tvreminder.service.AndroidClock
import com.giapmn.tvreminder.service.GuardLink
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.NewPinEntry
import com.giapmn.tvreminder.ui.common.Palette
import com.giapmn.tvreminder.ui.common.PinEntry
import com.giapmn.tvreminder.ui.overlay.ParentMenu
import kotlinx.coroutines.launch

enum class SettingsPage { HOME, PAUSE, LIMITS, APPS, MESSAGES, NEW_PIN, UNINSTALL }

/** Chưa có PIN thì đặt PIN, có rồi thì hỏi PIN, sau đó mới vào được các trang cài đặt. */
@Composable
fun SettingsScreen(isUnlocked: Boolean, onUnlock: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ConfigStore(context) }
    val clock = remember { AndroidClock(context.contentResolver) }
    val scope = rememberCoroutineScope()
    val loaded by store.config.collectAsStateWithLifecycle(initialValue = null)

    fun update(change: (GuardConfig) -> GuardConfig) {
        scope.launch { store.update(change) }
    }

    Box(
        Modifier.fillMaxSize().background(Palette.Background).padding(horizontal = 56.dp, vertical = 28.dp),
        Alignment.Center,
    ) {
        val config = loaded ?: return@Box
        when {
            !config.isActive -> NewPinEntry { pin ->
                onUnlock()
                update { it.withPin(pin) }
            }
            !isUnlocked -> LockedSettings(checkPin = { pin -> store.checkPin(pin, clock.now()) }, onUnlock)
            else -> UnlockedSettings(config, ::update)
        }
    }
}

@Composable
private fun LockedSettings(checkPin: suspend (String) -> PinResult, onUnlock: () -> Unit) {
    val context = LocalContext.current
    /** null khi chưa bấm "Quên PIN?", còn lại là đã bật được gỡ lỗi Wi-Fi hay chưa. */
    var isAdbOn by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    val goBack = { isAdbOn = null }
    BackHandler(enabled = isAdbOn != null, onBack = goBack)

    isAdbOn?.let { return ForgotPinPage(it, goBack) }
    Column(verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PinEntry(checkPin, onUnlock, hint = stringResource(R.string.pin_settings_hint))
        GuardButton(stringResource(R.string.forgot_pin), { scope.launch { isAdbOn = AdbWifi.turnOn(context) } })
    }
}

@Composable
private fun UnlockedSettings(config: GuardConfig, update: ((GuardConfig) -> GuardConfig) -> Unit) {
    var page by remember { mutableStateOf(SettingsPage.HOME) }
    // Để quay lại trang chính thì con trỏ nằm đúng mục vừa mở.
    var lastPage by remember { mutableStateOf(SettingsPage.PAUSE) }
    val goHome = { page = SettingsPage.HOME }
    val session by GuardLink.session.collectAsStateWithLifecycle()
    BackHandler(enabled = page != SettingsPage.HOME, onBack = goHome)

    when (page) {
        SettingsPage.HOME -> HomePage(
            session,
            lastPage,
            SystemClock.elapsedRealtime(),
            config.isSettingsGuarded,
            onOpen = {
                lastPage = it
                page = it
            },
            onToggleSettingsGuard = { update { it.copy(isSettingsGuarded = !it.isSettingsGuarded) } },
        )
        SettingsPage.PAUSE -> ParentMenu(
            // Cùng thang thời gian với dịch vụ, kể cả ở bản chạy nhanh.
            limits = config.limits.acceleratedBy(BuildConfig.TIME_SCALE),
            // Không có "cho thêm 15 phút": chưa bị nhắc thì bấm vào không thấy gì thay đổi.
            actions = ParentAction.entries - ParentAction.BONUS,
            onAction = {
                GuardLink.actions.tryEmit(it)
                goHome()
            },
            onBack = goHome,
        )
        SettingsPage.LIMITS -> LimitsPage(config.limits) { limits ->
            update { it.copy(limits = limits) }
            goHome()
        }
        SettingsPage.APPS -> AppsPage(config) { packageName, category ->
            update { it.withCategory(packageName, category) }
        }
        SettingsPage.MESSAGES -> MessagesPage(config.reminderMessage, config.lockMessage) { reminder, lock ->
            update { it.copy(reminderMessage = reminder, lockMessage = lock) }
            goHome()
        }
        SettingsPage.UNINSTALL -> UninstallPage(goHome)
        SettingsPage.NEW_PIN -> NewPinEntry { pin ->
            update { it.withPin(pin) }
            goHome()
        }
    }
}
