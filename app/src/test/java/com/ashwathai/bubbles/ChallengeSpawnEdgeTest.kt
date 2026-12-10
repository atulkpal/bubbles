package com.ashwathai.bubbles

import com.ashwathai.bubbles.domain.model.Bubble
import com.ashwathai.bubbles.domain.model.BubbleSkins
import com.ashwathai.bubbles.domain.model.GameConfig
import com.ashwathai.bubbles.domain.model.LevelConfig
import com.ashwathai.bubbles.domain.usecase.SpawnBubblesUseCase
import com.ashwathai.bubbles.domain.usecase.UpdateBubblesUseCase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** B27: Challenge bubbles slide in from anywhere along an edge, not teleport out of a corner. */
class ChallengeSpawnEdgeTest {

    private val w = 800f
    private val h = 1200f
    private val config = GameConfig()
    private val level = LevelConfig(level = 5, maxBubbles = 20, spawnInterval = 1f, baseSpeed = 400f, powerUpChance = 0f, hasBoss = true)

    private fun spawnMany(n: Int): List<Bubble> {
        val r = Random(7)
        return (0 until n).flatMap {
            SpawnBubblesUseCase()(config, level, w, h, emptyList(), BubbleSkins.CLASSIC.palette, random = r)
        }
    }

    @Test
    fun `new bubbles start just outside one edge, not in a corner`() {
        spawnMany(200).forEach { b ->
            assertTrue("spawns flagged as entering", b.entering)
            val outside = b.x < 0f || b.x > w || b.y < 0f || b.y > h
            assertTrue("starts off-screen: $b", outside)
            // Along the edge it came from, it sits between 10% and 90% of that edge: never a corner.
            val alongEdge = if (b.y < 0f || b.y > h) b.x / w else b.y / h
            assertTrue("not in a corner: (${b.x}, ${b.y})", alongEdge in 0.1f..0.9f)
        }
    }

    @Test
    fun `an entering bubble is not snapped onto the screen on its first frame`() {
        val b = spawnMany(1).first()
        val moved = UpdateBubblesUseCase()(listOf(b), 1f / 60f, w, h, level, isFrozen = false, slowMoFactor = 1f).single()
        val step = kotlin.math.hypot(moved.x - b.x, moved.y - b.y)
        val expected = kotlin.math.hypot(b.vx, b.vy) / 60f
        assertTrue("moved by its own velocity ($step vs $expected), no teleport", step <= expected * 1.5f + 0.01f)
    }

    @Test
    fun `once fully inside it bounces off walls as before`() {
        var list = spawnMany(1)
        repeat(600) { list = UpdateBubblesUseCase()(list, 1f / 60f, w, h, level, isFrozen = false, slowMoFactor = 1f) }
        assertTrue("bubbles still on screen", list.isNotEmpty())
        list.forEach { b ->
            assertFalse("no longer entering", b.entering)
            assertTrue(b.x - b.radius >= -0.01f && b.x + b.radius <= w + 0.01f)
            assertTrue(b.y - b.radius >= -0.01f && b.y + b.radius <= h + 0.01f)
        }
    }
}
