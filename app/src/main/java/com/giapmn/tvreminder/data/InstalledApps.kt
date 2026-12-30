package com.giapmn.tvreminder.data

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledApp(val packageName: String, val label: String, val icon: ImageBitmap)

/** Mọi ứng dụng mở được từ màn hình chính, kể cả ứng dụng điện thoại cài thêm, trừ chính ứng dụng này. */
suspend fun loadInstalledApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
    val packages = context.packageManager
    listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        .flatMap { packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(it), 0) }
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName != context.packageName }
        .map {
            InstalledApp(
                packageName = it.packageName,
                label = it.loadLabel(packages).toString(),
                icon = it.loadIcon(packages).toBitmap(ICON_PX, ICON_PX).asImageBitmap(),
            )
        }
        .sortedWith(compareBy(Collator.getInstance(Locale.forLanguageTag("vi"))) { it.label })
}

private const val ICON_PX = 80
