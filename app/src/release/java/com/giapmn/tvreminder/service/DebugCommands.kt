package com.giapmn.tvreminder.service

import android.content.Context

object DebugCommands {
    fun register(context: Context, onCommand: (String) -> Unit) = Unit
    fun unregister(context: Context) = Unit
}
