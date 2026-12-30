package com.giapmn.tvreminder.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.giapmn.tvreminder.ui.settings.SettingsScreen

/** Màn hình cài đặt cho phụ huynh. Rời đi là phải nhập PIN lại. */
class MainActivity : ComponentActivity() {
    private var isUnlocked by mutableStateOf(false)
    private var visit by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Mỗi lần mở là một màn hình mới, để PIN gõ dở không nằm lại cho người sau gõ tiếp.
            key(visit) { SettingsScreen(isUnlocked, onUnlock = { isUnlocked = true }) }
        }
    }

    override fun onStop() {
        isUnlocked = false
        visit++
        super.onStop()
    }
}
