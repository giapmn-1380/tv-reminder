package com.giapmn.tvreminder.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        val enabled = Settings.Secure
            .getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty()
            .contains(packageName)
        setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF1B2A4A)), Alignment.Center) {
                Text(
                    if (enabled) "Dịch vụ đang bật" else "Dịch vụ chưa bật, hãy chạy scripts/setup-tv.sh",
                    color = Color.White,
                    fontSize = 32.sp,
                )
            }
        }
    }
}
