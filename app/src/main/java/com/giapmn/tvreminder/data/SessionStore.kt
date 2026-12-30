package com.giapmn.tvreminder.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import com.giapmn.tvreminder.domain.SessionState
import java.io.IOException
import kotlinx.coroutines.flow.first

internal val SessionSerializer = JsonSerializer(SessionState(), SessionState.serializer())

private val Context.sessionDataStore: DataStore<SessionState> by dataStore(
    fileName = "session.json",
    serializer = SessionSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { SessionState() },
)

/** Giữ phiên xem qua khởi động lại. DataStore ghi ra tệp tạm rồi đổi tên, nên rút điện giữa chừng không hỏng tệp. */
class SessionStore(context: Context) {
    private val dataStore = context.applicationContext.sessionDataStore

    suspend fun load(): SessionState = try {
        dataStore.data.first()
    } catch (e: IOException) {
        Log.e(TAG, "Không đọc được phiên xem, bắt đầu phiên mới", e)
        SessionState()
    }

    suspend fun save(state: SessionState) {
        try {
            dataStore.updateData { state }
        } catch (e: IOException) {
            Log.e(TAG, "Không lưu được phiên xem", e)
        }
    }

    private companion object {
        const val TAG = "SessionStore"
    }
}
