package com.giapmn.tvreminder.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import com.giapmn.tvreminder.domain.ClockReading
import com.giapmn.tvreminder.domain.GuardConfig
import com.giapmn.tvreminder.domain.PinResult
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.withContext

internal val ConfigSerializer = JsonSerializer(GuardConfig(), GuardConfig.serializer())

private val Context.configDataStore: DataStore<GuardConfig> by dataStore(
    fileName = "config.json",
    serializer = ConfigSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { GuardConfig() },
)

class ConfigStore(context: Context) {
    private val dataStore = context.applicationContext.configDataStore

    /** Lỗi đọc ổ thì thử lại, không trả về cấu hình trống: cấu hình trống nghĩa là ai cũng đặt được PIN mới. */
    val config: Flow<GuardConfig> = dataStore.data.retryWhen { cause, _ ->
        if (cause !is IOException) return@retryWhen false
        Log.e(TAG, "Không đọc được cài đặt, thử lại", cause)
        delay(RETRY_MS)
        true
    }

    suspend fun update(change: (GuardConfig) -> GuardConfig) {
        try {
            // DataStore chạy [change] ở luồng của nơi gọi, mà băm PIN thì đủ lâu để làm khựng giao diện.
            withContext(Dispatchers.Default) { dataStore.updateData(change) }
        } catch (e: IOException) {
            Log.e(TAG, "Không lưu được cài đặt", e)
        }
    }

    /** Kiểm tra và ghi số lần sai trong cùng một lượt, nên bấm dồn dập cũng không được thêm lần thử. */
    suspend fun checkPin(pin: String, now: ClockReading): PinResult {
        var result: PinResult = PinResult.Wrong(triesLeft = 0)
        update { config -> config.checkPin(pin, now).also { result = it.second }.first }
        return result
    }

    private companion object {
        const val TAG = "ConfigStore"
        const val RETRY_MS = 1_000L
    }
}
