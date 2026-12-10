package com.ashwathai.bubbles.domain.model

/**
 * Game time in ms (B15). The game loop advances it only while play really runs, so
 * power-ups and combos don't run out during pause, a tutorial card or hit-stop.
 * Whole ms are counted; the leftover fraction carries over so the clock never drifts.
 */
class GameClock {
    var nowMs: Long = 0
        private set
    private var carry = 0f

    fun advance(dtSec: Float) {
        if (dtSec <= 0f) return
        val ms = dtSec * 1000f + carry
        val whole = ms.toLong()
        carry = ms - whole
        nowMs += whole
    }
}
