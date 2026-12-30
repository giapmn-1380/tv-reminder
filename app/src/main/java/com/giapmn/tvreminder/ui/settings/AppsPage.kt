package com.giapmn.tvreminder.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.giapmn.tvreminder.R
import com.giapmn.tvreminder.data.InstalledApp
import com.giapmn.tvreminder.data.loadInstalledApps
import com.giapmn.tvreminder.domain.AppCategory
import com.giapmn.tvreminder.domain.AppClassifier
import com.giapmn.tvreminder.domain.GuardConfig
import com.giapmn.tvreminder.ui.common.CenterText
import com.giapmn.tvreminder.ui.common.GuardButton
import com.giapmn.tvreminder.ui.common.Palette

/** Bấm OK trên một ứng dụng để chuyển lần lượt qua ba nhóm, đổi là lưu ngay. */
@Composable
fun AppsPage(config: GuardConfig, onChange: (String, AppCategory) -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) { value = loadInstalledApps(context) }
    val classifier = remember(config) { AppClassifier(context.packageName, config.appCategories) }
    val focus = remember { FocusRequester() }
    var isFocusPlaced by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.width(640.dp).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterText(stringResource(R.string.settings_apps), 32.sp, FontWeight.Bold)
        CenterText(stringResource(R.string.apps_hint), 16.sp, color = Palette.TextDim)
        val loaded = apps ?: return@Column CenterText(stringResource(R.string.apps_loading), 20.sp)
        LazyColumn(
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(loaded, key = { _, app -> app.packageName }) { index, app ->
                if (index == 0) {
                    // Chờ mục đầu có mặt rồi mới đặt con trỏ, và chỉ một lần: cuộn đi rồi quay lại thì thôi.
                    LaunchedEffect(Unit) {
                        if (!isFocusPlaced) focus.requestFocus()
                        isFocusPlaced = true
                    }
                }
                val category = classifier.categoryOf(app.packageName)
                AppRow(
                    app,
                    category,
                    onClick = { onChange(app.packageName, category.next()) },
                    modifier = if (index == 0) Modifier.focusRequester(focus) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, category: AppCategory, onClick: () -> Unit, modifier: Modifier) =
    GuardButton(onClick, modifier.fillMaxWidth()) {
        Image(app.icon, contentDescription = null, Modifier.padding(end = 16.dp).size(32.dp))
        Text(app.label, Modifier.weight(1f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(stringResource(category.label()), fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }

private fun AppCategory.next(): AppCategory = AppCategory.entries[(ordinal + 1) % AppCategory.entries.size]

private fun AppCategory.label(): Int = when (this) {
    AppCategory.TV -> R.string.category_tv
    AppCategory.YOUTUBE -> R.string.category_youtube
    AppCategory.IGNORED -> R.string.category_ignored
}
