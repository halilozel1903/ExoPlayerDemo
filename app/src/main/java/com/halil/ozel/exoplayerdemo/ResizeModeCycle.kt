package com.halil.ozel.exoplayerdemo

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout

/** The resize modes of [AspectRatioFrameLayout] that the resize button goes through. */
@OptIn(UnstableApi::class)
object ResizeModeCycle {

    const val FIT = AspectRatioFrameLayout.RESIZE_MODE_FIT
    const val ZOOM = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    const val FILL = AspectRatioFrameLayout.RESIZE_MODE_FILL

    private val modes: IntArray = intArrayOf(FIT, ZOOM, FILL)

    fun next(current: Int): Int {
        val index = modes.indexOf(current).let { if (it < 0) 0 else it }
        return modes[(index + 1) % modes.size]
    }

    fun labelRes(mode: Int): Int {
        return when (mode) {
            ZOOM -> R.string.resize_zoom
            FILL -> R.string.resize_fill
            else -> R.string.resize_fit
        }
    }
}
