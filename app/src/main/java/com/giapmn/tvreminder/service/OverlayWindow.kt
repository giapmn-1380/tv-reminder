package com.giapmn.tvreminder.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/** Cửa sổ Compose nằm trên mọi ứng dụng. */
class OverlayWindow(private val service: AccessibilityService, private val params: LayoutParams) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null

    val isShown: Boolean get() = view != null

    fun show(content: @Composable () -> Unit) {
        if (isShown) return
        val newOwner = OverlayOwner().apply { start() }
        val newView = ComposeView(service).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setContent(content)
        }
        windowManager.addView(newView, params)
        newView.requestFocus()
        view = newView
        owner = newOwner
    }

    fun hide() {
        view?.let(windowManager::removeViewImmediate)
        owner?.destroy()
        view = null
        owner = null
    }

    private class OverlayOwner : SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val savedState = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

        fun start() {
            savedState.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    companion object {
        /** Phủ kín màn hình và nhận phím điều khiển. */
        fun fullScreen(service: AccessibilityService) = OverlayWindow(
            service,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT,
                LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE,
            ),
        )

        /** Nằm ở góc, phím vẫn vào ứng dụng bên dưới. */
        fun corner(service: AccessibilityService) = OverlayWindow(
            service,
            LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = CORNER_MARGIN_PX
                y = CORNER_MARGIN_PX
            },
        )

        private const val CORNER_MARGIN_PX = 48
    }
}
