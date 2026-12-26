package com.halil.ozel.exoplayerdemo

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSpeedTest {

    @Test
    fun goesInQuarters() {
        assertEquals(1.25f, PlaybackSpeed.faster(PlaybackSpeed.NORMAL), 0f)
        assertEquals(0.75f, PlaybackSpeed.slower(PlaybackSpeed.NORMAL), 0f)
    }

    @Test
    fun staysBetweenHalfAndDouble() {
        assertEquals(2f, PlaybackSpeed.faster(2f), 0f)
        assertEquals(0.5f, PlaybackSpeed.slower(0.5f), 0f)
    }
}
