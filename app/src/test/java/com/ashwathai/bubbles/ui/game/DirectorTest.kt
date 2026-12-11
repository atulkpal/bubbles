package com.ashwathai.bubbles.ui.game

import com.ashwathai.bubbles.domain.model.BubbleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DirectorTest {

    private val scene = """
        # boss scene
        mode challenge 3
        0.4 spawn boss BOSS x=0.5 y=0.38 r=2.6 hp=5
        0.6 spawn a BOMB x=0.3 y=0.6 r=1.2 vx=0.02 vy=-0.03
        1.5 tap boss
        0.6 spawn b NORMAL x=0.42 y=0.62 c=2   # out of order on purpose
        2.1 tapat 0.5 0.5
        3.0 blow 0.5 0.7 2.6
    """.trimIndent()

    @Test
    fun parsesModeAndEveryEventKind() {
        val s = Director.parse(scene)
        assertEquals(3, s.challengeLevel)
        assertFalse(s.gameSpawns)
        assertEquals(6, s.events.size)
        val boss = s.events[0] as Director.Event.Spawn
        assertEquals(BubbleType.BOSS, boss.type)
        assertEquals(2.6f, boss.r, 1e-6f)
        assertEquals(5, boss.hp)
        val b = s.events[2] as Director.Event.Spawn
        assertEquals("b", b.id)
        assertEquals(1f, b.r, 1e-6f) // default size
        assertEquals(2, b.colorIndex)
        assertEquals(Director.Event.Blow(3.0f, 0.5f, 0.7f, 2.6f), s.events[5])
    }

    @Test
    fun eventsSortByTimeAndSameTimeKeepsWrittenOrder() {
        val ids = Director.parse(scene).events.filterIsInstance<Director.Event.Spawn>().map { it.id }
        assertEquals(listOf("boss", "a", "b"), ids)
    }

    @Test
    fun dueHandsOutEachEventOnceWhenItsTimeComes() {
        val d = Director(Director.parse(scene))
        assertTrue(d.due(0.3f).isEmpty())
        assertEquals(1, d.due(0.2f).size)          // 0.5: boss
        assertEquals(2, d.due(0.2f).size)          // 0.7: a and b
        assertEquals(2, d.due(2.0f).size)          // 2.7: a long frame still gets tap + tapat
        assertFalse(d.finished)
        assertEquals(1, d.due(1.0f).size)          // blow
        assertTrue(d.finished)
        assertTrue(d.due(5f).isEmpty())
    }

    @Test
    fun floatModeWithGameSpawns() {
        val s = Director.parse("mode float\nspawns on\n1 tapat 0.5 0.5")
        assertNull(s.challengeLevel)
        assertTrue(s.gameSpawns)
    }

    @Test
    fun refusesBubblesTheGameNoLongerHas() {
        for (cut in listOf("GHOST", "CHAOS", "MAGNET", "TICKING_BOMB")) {
            try {
                Director.parse("1 spawn x $cut x=0.5 y=0.5")
                fail("$cut should be refused")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message!!.contains("not in the game"))
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun challengeLevelMustBeOneToTwenty() {
        Director.parse("mode challenge 21")
    }

    @Test(expected = IllegalArgumentException::class)
    fun spawnNeedsAPosition() {
        Director.parse("1 spawn a NORMAL y=0.5")
    }
}
