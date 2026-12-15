package com.vancedplayer.app

import com.vancedplayer.app.ui.player.SleepTimer
import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerTest {
    @Test
    fun optionsAre15_30_60() {
        assertEquals(listOf(15, 30, 60), SleepTimer.options)
    }

    @Test
    fun endAndRemaining() {
        val end = SleepTimer.endAt(1_000L, 30)
        assertEquals(1_000L + 30 * 60_000L, end)
        assertEquals(30, SleepTimer.remainingMinutes(end, 1_000L))
        assertEquals(1, SleepTimer.remainingMinutes(end, end - 1L))
        assertEquals(0, SleepTimer.remainingMinutes(end, end))
        assertEquals(0, SleepTimer.remainingMinutes(end, end + 5_000L))
    }
}
