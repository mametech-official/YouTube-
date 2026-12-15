package com.vancedplayer.app.ui.player

/** Uyku zamanlayıcısı yardımcıları (saf Kotlin, birim testli). */
object SleepTimer {
    val options: List<Int> = listOf(15, 30, 60)

    fun endAt(nowMs: Long, minutes: Int): Long = nowMs + minutes * 60_000L

    /** Kalan süre (dakika, yukarı yuvarlanır); bitmişse 0. */
    fun remainingMinutes(endAtMs: Long, nowMs: Long): Int {
        val left = endAtMs - nowMs
        return if (left <= 0) 0 else ((left + 59_999L) / 60_000L).toInt()
    }
}
