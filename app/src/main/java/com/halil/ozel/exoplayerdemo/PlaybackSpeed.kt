package com.halil.ozel.exoplayerdemo

/** The speeds of the - and + buttons, from half to double speed in steps of a quarter. */
object PlaybackSpeed {
    const val NORMAL = 1f
    private const val STEP = 0.25f
    private const val MIN = 0.5f
    private const val MAX = 2f

    fun faster(speed: Float): Float = (speed + STEP).coerceAtMost(MAX)

    fun slower(speed: Float): Float = (speed - STEP).coerceAtLeast(MIN)
}
