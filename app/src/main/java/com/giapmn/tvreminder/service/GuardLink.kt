package com.giapmn.tvreminder.service

import com.giapmn.tvreminder.domain.ParentAction
import com.giapmn.tvreminder.domain.SessionState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Nối màn hình cài đặt với dịch vụ. Hai bên chạy chung một tiến trình nên không cần binder. */
object GuardLink {
    /** null khi dịch vụ chưa chạy. */
    val session = MutableStateFlow<SessionState?>(null)

    val actions = MutableSharedFlow<ParentAction>(extraBufferCapacity = 4)
}
