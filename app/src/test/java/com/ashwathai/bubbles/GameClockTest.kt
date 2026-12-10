package com.ashwathai.bubbles

import com.ashwathai.bubbles.domain.model.GameClock
import org.junit.Assert.assertEquals
import org.junit.Test

/** B15: power-up and combo timers run on game time, which only the running game loop advances. */
class GameClockTest {

    @Test
    fun `advances by frame time in ms`() {
        val c = GameClock()
        c.advance(0.5f)
        c.advance(0.25f)
        assertEquals(750L, c.nowMs)
    }

    @Test
    fun `fractions of a ms carry over instead of drifting`() {
        val c = GameClock()
        repeat(600) { c.advance(1f / 60f) } // ten seconds at 60 fps
        assertEquals(10_000.0, c.nowMs.toDouble(), 2.0)
    }

    @Test
    fun `time does not move while nothing advances it (pause, hit-stop)`() {
        val c = GameClock()
        c.advance(1f)
        val before = c.nowMs
        Thread.sleep(30) // wall clock moves; game clock must not
        assertEquals(before, c.nowMs)
    }

    @Test
    fun `zero or negative frames are ignored`() {
        val c = GameClock()
        c.advance(0f)
        c.advance(-1f)
        assertEquals(0L, c.nowMs)
    }
}
