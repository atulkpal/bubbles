package com.ashwathai.bubbles.domain.usecase

import com.ashwathai.bubbles.domain.model.Bubble
import com.ashwathai.bubbles.domain.model.BubbleType
import com.ashwathai.bubbles.domain.model.GameConfig
import com.ashwathai.bubbles.domain.model.LevelConfig
import com.ashwathai.bubbles.domain.model.Particle
import com.ashwathai.bubbles.domain.model.PopMessage
import com.ashwathai.bubbles.domain.model.PopWord
import com.ashwathai.bubbles.domain.model.PowerUpType
import androidx.compose.ui.graphics.Color
import com.ashwathai.bubbles.ui.theme.luxury.LuxuryColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Where a Challenge bubble starts (B27): a random point just outside one of the four edges,
 * so it slides in from anywhere along that edge instead of popping out of a corner.
 */
internal fun edgeSpawnPoint(width: Float, height: Float, radius: Float, random: Random): Pair<Float, Float> {
    val along = 0.1f + random.nextFloat() * 0.8f
    return when (random.nextInt(4)) {
        0 -> Pair(along * width, -radius)            // top
        1 -> Pair(width + radius, along * height)    // right
        2 -> Pair(along * width, height + radius)    // bottom
        else -> Pair(-radius, along * height)        // left
    }
}

/** Level at which each special bubble type unlocks (spec: Spawn Balance). */
internal fun unlockLevelFor(type: BubbleType): Int = when (type) {
    BubbleType.BOMB -> 3
    BubbleType.FROZEN -> 5
    BubbleType.RAINBOW -> 7
    BubbleType.MAGNET -> 9
    BubbleType.TICKING_BOMB -> 12
    BubbleType.CHAOS -> 15
    BubbleType.GHOST -> 18
    else -> 1
}

private const val BOMB_BLAST_RADIUS = 180f
private val BOMB_COLOR = Color(0xFF333333)
private val RAINBOW_COLOR = Color(0xFFFFFFFF)
private val FROZEN_COLOR = Color(0xFF81D4FA)
private val BOSS_COLOR = Color(0xFF4A148C)
private val MAGNET_COLOR = Color(0xFF00BCD4)
private val TICKING_BOMB_COLOR = Color(0xFFFF5722)
private val CHAOS_COLOR = Color(0xFF9C27B0)
private val GHOST_COLOR = Color(0xFFB3E5FC)

/** The fixed colour of a special bubble type; null for NORMAL (which takes a soap colour). Used by Director. */
internal fun specialColorFor(type: BubbleType): Color? = when (type) {
    BubbleType.BOMB -> BOMB_COLOR
    BubbleType.RAINBOW -> RAINBOW_COLOR
    BubbleType.FROZEN -> FROZEN_COLOR
    BubbleType.BOSS -> BOSS_COLOR
    BubbleType.MAGNET -> MAGNET_COLOR
    BubbleType.TICKING_BOMB -> TICKING_BOMB_COLOR
    BubbleType.CHAOS -> CHAOS_COLOR
    BubbleType.GHOST -> GHOST_COLOR
    BubbleType.NORMAL -> null
}

class SpawnBubblesUseCase {

    operator fun invoke(
        config: GameConfig,
        levelConfig: LevelConfig,
        width: Float,
        height: Float,
        existingBubbles: List<Bubble>,
        palette: List<Color>,
        specialChance: Float = 0.12f,
        prismBoost: Float = 1f,
        random: Random = Random.Default,
        forcePowerUp: Boolean = false,
        maxBubbles: Int = Int.MAX_VALUE,
        floatMode: Boolean = false
    ): List<Bubble> {
        // Spawn at most 1 bubble per call — caller controls timing via spawnInterval
        if (existingBubbles.size >= maxBubbles || width <= 0 || height <= 0) return emptyList()
        if (floatMode) return listOf(FloatMotion.spawn(config, width, height, palette, random))

        val newBubbles = mutableListOf<Bubble>()

        // Boss spawns first if not already present and we have room
        if (levelConfig.hasBoss && existingBubbles.none { it.bubbleType == BubbleType.BOSS } && existingBubbles.size < maxBubbles) {
            newBubbles.add(spawnBoss(config, levelConfig, width, height, random))
            // If boss was spawned and we're at cap, stop here
            if (existingBubbles.size + newBubbles.size >= maxBubbles) return newBubbles
        }

        // Spawn one regular bubble
        newBubbles.add(spawnLargeBubble(config, levelConfig, width, height, palette, specialChance, prismBoost, random, forcePowerUp = forcePowerUp))
        return newBubbles
    }

    private fun spawnBoss(config: GameConfig, levelConfig: LevelConfig, width: Float, height: Float, random: Random): Bubble {
        val radius = config.minRadius * 2.6f
        val (x, y) = edgeSpawnPoint(width, height, radius, random)
        val targetX = width * 0.4f + random.nextFloat() * width * 0.2f
        val targetY = height * 0.4f + random.nextFloat() * height * 0.2f
        val dx = targetX - x
        val dy = targetY - y
        val dist = sqrt(dx * dx + dy * dy)
        val speed = levelConfig.baseSpeed * 0.4f
        return Bubble(
            id = System.nanoTime() + random.nextLong(),
            x = x,
            y = y,
            radius = radius,
            color = BOSS_COLOR,
            vx = if (dist > 0) (dx / dist) * speed else 0f,
            vy = if (dist > 0) (dy / dist) * speed else 0f,
            level = 3,
            bubbleType = BubbleType.BOSS,
            health = 5,
            entering = true
        )
    }

    private fun spawnLargeBubble(
        config: GameConfig,
        levelConfig: LevelConfig,
        width: Float,
        height: Float,
        palette: List<Color>,
        specialChance: Float,
        prismBoost: Float,
        random: Random,
        forcePowerUp: Boolean = false
    ): Bubble {
        val level = random.nextInt(config.maxBubbleLevel - 1) + 2
        val radius = config.minRadius + (level * config.radiusStep)
        val (x, y) = edgeSpawnPoint(width, height, radius, random)

        val targetX = width * 0.2f + random.nextFloat() * width * 0.6f
        val targetY = height * 0.2f + random.nextFloat() * height * 0.6f
        val dx = targetX - x
        val dy = targetY - y
        val dist = sqrt(dx * dx + dy * dy)

        val isPowerUp = forcePowerUp || random.nextFloat() < levelConfig.powerUpChance
        // PRISM is excluded: it never had an effect (audit B23), so it must not appear.
        val powerUpType = if (isPowerUp) PowerUpType.values().filter { it != PowerUpType.PRISM }.random(random) else null

        val hue = random.nextFloat()

        // ── Spawn balance (spec: LUXURY_DESIGN_PLAN.md — Spawn Balance & Bubble Tutorial) ──
        // NORMAL is the base experience. Special types unlock by level and share a
        // special budget that ramps with difficulty. Zen/Daily (level 0) use a
        // fixed gentle mix of BOMB/FROZEN/RAINBOW only.
        val configLevel = levelConfig.level
        val specialBudget = when {
            configLevel <= 0 -> 0.25f
            configLevel <= 25 -> 0.10f + (configLevel - 1) * (0.45f / 24f) // 10% → 55% by level 25
            else -> 0.65f
        }

        val prismFactor = 0.6f + 0.4f * min(1f, prismBoost)
        val baseWeights = linkedMapOf(
            BubbleType.BOMB to 0.20f,
            BubbleType.FROZEN to 0.18f,
            BubbleType.RAINBOW to 0.22f * prismFactor
            // Relaunch: MAGNET, TICKING_BOMB, CHAOS and GHOST no longer spawn. Their promised
            // effects (pull, fuse, fling) were never built; see docs/audit-2026-11-24.
        )
        val zenDailyUnlocked = setOf(BubbleType.BOMB, BubbleType.FROZEN, BubbleType.RAINBOW)

        fun unlockedWeight(type: BubbleType): Float {
            val unlock = unlockLevelFor(type)
            val unlocked = if (configLevel <= 0) type in zenDailyUnlocked else configLevel >= unlock
            if (!unlocked) return 0f
            val ramp = if (configLevel <= 0) 1f else min(1f, (configLevel - unlock + 1) / 4f)
            return (baseWeights[type] ?: 0f) * ramp
        }

        val weightSum = baseWeights.keys.sumOf { unlockedWeight(it).toDouble() }.toFloat()
        val bubbleType = if (weightSum <= 0f) {
            BubbleType.NORMAL
        } else {
            // Roll over the full [0,1) range: unlocked specials consume
            // specialBudget proportionally; everything beyond it is NORMAL.
            var roll = random.nextFloat()
            var picked = BubbleType.NORMAL
            for (type in baseWeights.keys) {
                val w = unlockedWeight(type) / weightSum * specialBudget
                if (roll < w) {
                    picked = type
                    break
                }
                roll -= w
            }
            picked
        }

        val color = when {
            isPowerUp -> LuxuryColors.Gold400
            bubbleType == BubbleType.BOMB -> BOMB_COLOR
            bubbleType == BubbleType.RAINBOW -> RAINBOW_COLOR
            bubbleType == BubbleType.FROZEN -> FROZEN_COLOR
            bubbleType == BubbleType.MAGNET -> MAGNET_COLOR
            bubbleType == BubbleType.TICKING_BOMB -> TICKING_BOMB_COLOR
            bubbleType == BubbleType.CHAOS -> CHAOS_COLOR
            bubbleType == BubbleType.GHOST -> GHOST_COLOR
            else -> palette[(hue * palette.size).toInt().mod(palette.size)]
        }

        val speed = levelConfig.baseSpeed * (0.7f + random.nextFloat() * 0.6f)

        return Bubble(
            id = System.nanoTime() + random.nextLong(),
            x = x,
            y = y,
            radius = radius,
            color = color,
            vx = if (dist > 0) (dx / dist) * speed else 0f,
            vy = if (dist > 0) (dy / dist) * speed else 0f,
            level = level,
            isPowerUp = isPowerUp,
            powerUpType = powerUpType,
            bubbleType = bubbleType,
            health = if (bubbleType == BubbleType.FROZEN) 2 else 1,
            entering = true
        )
    }
}

/**
 * Float mode (relaunch spec §4): calm soap bubbles rise from below the screen, sway
 * gently and drift away off the top. No walls top/bottom, no timer, no fail.
 * Units are world units (see WorldScale); 1 dp = 2.625 world.
 */
object FloatMotion {
    /** Base rise speed, world units/s (≈ 65 dp/s). */
    const val RISE_SPEED = 170f
    /** How quickly velocity eases back to the calm drift after a split kick (1/s). */
    private const val EASE = 1.1f
    /** Sideways sway amplitude, world units/s. */
    private const val SWAY = 28f

    fun riseSpeedFor(b: Bubble): Float = RISE_SPEED * (0.8f + ((b.id ushr 3) % 40L).toFloat() / 100f)

    fun spawn(config: GameConfig, width: Float, height: Float, palette: List<Color>, random: Random): Bubble {
        val level = 1 + random.nextInt(2) // 1..2 → pops cascade into 3 or 7 bubbles
        val radius = config.minRadius + level * config.radiusStep
        val x = if (width > 2 * radius) radius + random.nextFloat() * (width - 2 * radius) else width / 2f
        val color = palette[random.nextInt(palette.size)]
        val b = Bubble(
            id = System.nanoTime() + random.nextLong(),
            x = x,
            y = height + radius,
            radius = radius,
            color = color,
            vx = 0f,
            vy = 0f,
            level = level
        )
        return b.copy(vy = -riseSpeedFor(b))
    }

    fun update(bubbles: List<Bubble>, dt: Float, width: Float, timeSec: Float): List<Bubble> {
        val k = min(1f, EASE * dt)
        return bubbles.map { b ->
            val phase = (b.id % 997L).toFloat() * 0.37f
            val targetVx = sin(timeSec * 0.8f + phase) * SWAY
            val targetVy = -riseSpeedFor(b)
            var vx = b.vx + (targetVx - b.vx) * k
            val vy = b.vy + (targetVy - b.vy) * k
            var x = b.x + vx * dt
            if (x - b.radius < 0f) { x = b.radius; vx = abs(vx) * 0.5f }
            else if (x + b.radius > width) { x = width - b.radius; vx = -abs(vx) * 0.5f }
            b.copy(x = x, y = b.y + vy * dt, vx = vx, vy = vy)
        }.filter { it.y + it.radius > 0f } // floated away off the top
    }
}

class UpdateBubblesUseCase {

    operator fun invoke(
        bubbles: List<Bubble>,
        dt: Float,
        width: Float,
        height: Float,
        levelConfig: LevelConfig,
        isFrozen: Boolean,
        slowMoFactor: Float,
        floatMode: Boolean = false,
        timeSec: Float = 0f
    ): List<Bubble> {
        if (floatMode) return FloatMotion.update(bubbles, dt, width, timeSec)
        if (isFrozen) return bubbles

        val effectiveDt = dt * slowMoFactor

        return bubbles.map { bubble ->
            var newX = bubble.x + bubble.vx * effectiveDt
            var newY = bubble.y + bubble.vy * effectiveDt
            var newVx = bubble.vx
            var newVy = bubble.vy

            if (levelConfig.wind != 0f) {
                newVx += levelConfig.wind * effectiveDt
            }

            if (levelConfig.gravity != 0f) {
                newVy += levelConfig.gravity * effectiveDt
            }

            val radius = bubble.radius
            // B27: a bubble sliding in from off-screen is not bounced until it is fully inside.
            val entering = bubble.entering &&
                !(newX - radius >= 0 && newX + radius <= width && newY - radius >= 0 && newY + radius <= height)
            if (entering) {
                return@map bubble.copy(x = newX, y = newY, vx = newVx, vy = newVy, entering = true)
            }
            if (newX - radius < 0) {
                newX = radius
                newVx = abs(newVx) * 0.8f
            } else if (newX + radius > width) {
                newX = width - radius
                newVx = -abs(newVx) * 0.8f
            }

            if (newY - radius < 0) {
                newY = radius
                newVy = abs(newVy) * 0.8f
            } else if (newY + radius > height) {
                newY = height - radius
                newVy = -abs(newVy) * 0.8f
            }

            bubble.copy(x = newX, y = newY, vx = newVx, vy = newVy, entering = false)
        }.filter { it.x > -200 && it.x < width + 200 && it.y > -200 && it.y < height + 200 }
    }
}

data class TapResult(
    val newBubbles: List<Bubble>,
    val newMessages: List<PopMessage>,
    val newParticles: List<Particle>,
    val scoreGain: Int,
    val powerUpCollected: PowerUpType?,
    val bubblesPopped: Int,
    val isBigPop: Boolean
)

class HandleTapUseCase {

    operator fun invoke(
        bubbles: List<Bubble>,
        tapX: Float,
        tapY: Float,
        config: GameConfig,
        levelConfig: LevelConfig,
        palette: List<Color>,
        multiPopRadius: Float = 0f,
        random: Random = Random.Default
    ): TapResult {
        // Bubbles are drawn in list order, so the LAST hit is the one on top.
        val hitIndex = bubbles.indexOfLast { b ->
            sqrt((tapX - b.x) * (tapX - b.x) + (tapY - b.y) * (tapY - b.y)) <
                b.radius + com.ashwathai.bubbles.domain.model.WorldScale.TOUCH_SLOP
        }

        if (hitIndex == -1) {
            return TapResult(bubbles, emptyList(), emptyList(), 0, null, 0, false)
        }

        val hitBubble = bubbles[hitIndex]

        // Multi-pop power-up: destroy every bubble within radius of the tap
        if (multiPopRadius > 0f) {
            val toDestroy = bubbles.filter {
                sqrt((tapX - it.x) * (tapX - it.x) + (tapY - it.y) * (tapY - it.y)) < multiPopRadius
            }.toMutableSet()
            return destroySet(toDestroy, bubbles, config, levelConfig, palette, random, big = true)
        }

        // Frozen bubble cracks instead of popping
        if (hitBubble.bubbleType == BubbleType.FROZEN && hitBubble.health > 1) {
            val updated = bubbles.mapIndexed { i, b ->
                if (i == hitIndex) b.copy(health = b.health - 1, cracked = true) else b
            }
            val msg = PopMessage(
                id = System.nanoTime() + 1,
                text = "CRACK!", word = PopWord.CRACK,
                x = hitBubble.x,
                y = hitBubble.y,
                rotation = 0f,
                scale = 0.8f,
                color = FROZEN_COLOR
            )
            val particles = crackParticles(hitBubble, random)
            return TapResult(updated, listOf(msg), particles, 1, null, 0, false)
        }

        // Boss takes damage per tap
        if (hitBubble.bubbleType == BubbleType.BOSS) {
            return handleBossHit(hitBubble, hitIndex, bubbles, config, levelConfig, random)
        }

        // BOMB, RAINBOW, NORMAL: expand a destructive chain
        val toDestroy = LinkedHashSet<Bubble>()
        val queue = ArrayDeque<Bubble>()
        queue.add(hitBubble)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!toDestroy.add(current)) continue
            for (other in bubbles) {
                if (other in toDestroy) continue
                if (other.bubbleType == BubbleType.BOSS) continue
                val overlap = sqrt(
                    (current.x - other.x) * (current.x - other.x) +
                    (current.y - other.y) * (current.y - other.y)
                ) < (current.radius + other.radius) * 1.1f
                val chainable = when {
                    current.bubbleType == BubbleType.BOMB ->
                        sqrt((current.x - other.x) * (current.x - other.x) + (current.y - other.y) * (current.y - other.y)) < BOMB_BLAST_RADIUS
                    current.bubbleType == BubbleType.MAGNET ->
                        false // Magnet doesn't chain — only pulls
                    current.bubbleType == BubbleType.TICKING_BOMB ->
                        sqrt((current.x - other.x) * (current.x - other.x) + (current.y - other.y) * (current.y - other.y)) < BOMB_BLAST_RADIUS * 1.5f // Larger blast
                    current.bubbleType == BubbleType.CHAOS ->
                        overlap // Chaos chains by overlap only
                    current.bubbleType == BubbleType.GHOST || other.bubbleType == BubbleType.GHOST ->
                        false // Ghosts don't chain at all
                    current.bubbleType == BubbleType.RAINBOW || other.bubbleType == BubbleType.RAINBOW -> overlap
                    else -> overlap && current.color == other.color
                }
                if (chainable) queue.add(other)
            }
        }

        val big = hitBubble.bubbleType in setOf(BubbleType.BOMB, BubbleType.TICKING_BOMB) || hitBubble.level >= 3 || toDestroy.size >= 4
        return destroySet(toDestroy, bubbles, config, levelConfig, palette, random, big = big)
    }

    private fun handleBossHit(
        hitBubble: Bubble,
        hitIndex: Int,
        bubbles: List<Bubble>,
        config: GameConfig,
        levelConfig: LevelConfig,
        random: Random
    ): TapResult {
        val newHealth = hitBubble.health - 1
        if (newHealth > 0) {
            val updated = bubbles.mapIndexed { i, b ->
                if (i == hitIndex) b.copy(health = newHealth) else b
            }
            val minions = (0 until 2).map { spawnMinion(hitBubble, config, random) }
            val msg = PopMessage(
                id = System.nanoTime() + 1,
                text = "BOSS $newHealth", word = PopWord.BOSS_HITS, n = newHealth,
                x = hitBubble.x,
                y = hitBubble.y - hitBubble.radius,
                rotation = 0f,
                scale = 0.9f,
                color = Color(0xFFE1BEE7),
                fontSize = 20
            )
            return TapResult(updated + minions, listOf(msg), smallHitParticles(hitBubble, random), 25, null, 1, false)
        }

        // Boss destroyed: big explosion, destroys everything in blast radius
        val toDestroy = bubbles.filter {
            sqrt((hitBubble.x - it.x) * (hitBubble.x - it.x) + (hitBubble.y - it.y) * (hitBubble.y - it.y)) < hitBubble.radius * 2.5f
        }.toMutableSet()
        toDestroy.add(hitBubble)
        return destroySet(toDestroy, bubbles, config, levelConfig, palette = null, random = random, big = true, bossDown = true, boss = hitBubble)
    }

    private fun spawnMinion(boss: Bubble, config: GameConfig, random: Random): Bubble {
        val radius = config.minRadius
        val angle = random.nextFloat() * 2 * 3.14159f
        val speed = 120f + random.nextFloat() * 80f
        return Bubble(
            id = System.nanoTime() + random.nextLong(),
            x = boss.x,
            y = boss.y,
            radius = radius,
            color = Color(0xFF9575CD),
            vx = cos(angle) * speed,
            vy = sin(angle) * speed,
            level = 1,
            bubbleType = BubbleType.NORMAL
        )
    }

    private fun destroySet(
        toDestroy: MutableSet<Bubble>,
        bubbles: List<Bubble>,
        config: GameConfig,
        levelConfig: LevelConfig,
        palette: List<Color>?,
        random: Random,
        big: Boolean,
        bossDown: Boolean = false,
        boss: Bubble? = null
    ): TapResult {
        val remaining = bubbles.filterNot { it in toDestroy }
        val newBubbles = mutableListOf<Bubble>()
        val particles = mutableListOf<Particle>()
        var scoreGain = 0
        var powerUpCollected: PowerUpType? = null
        var chainCount = 0

        toDestroy.forEach { b ->
            when (b.bubbleType) {
                BubbleType.BOMB -> scoreGain += 20
                BubbleType.RAINBOW -> scoreGain += 30
                else -> {}
            }
            if (b.isPowerUp) {
                powerUpCollected = b.powerUpType
                scoreGain += 50
            } else if (b.bubbleType != BubbleType.BOMB && b.bubbleType != BubbleType.RAINBOW && b.bubbleType != BubbleType.MAGNET && b.bubbleType != BubbleType.TICKING_BOMB && b.bubbleType != BubbleType.CHAOS && b.bubbleType != BubbleType.GHOST) {
                scoreGain += (b.level + 1) * 10
            } else if (b.bubbleType in listOf(BubbleType.MAGNET, BubbleType.TICKING_BOMB, BubbleType.CHAOS, BubbleType.GHOST)) {
                scoreGain += (b.level + 1) * 15 // Special bubbles worth more
            }

            when (b.bubbleType) {
                BubbleType.RAINBOW -> particles.addAll(sparkleParticles(b, config, random))
                BubbleType.TICKING_BOMB -> particles.addAll(explosionParticles(b, random))
                BubbleType.CHAOS -> particles.addAll(sparkleParticles(b, config, random))
                BubbleType.GHOST -> particles.addAll(ghostParticles(b, random))
                BubbleType.MAGNET -> particles.addAll(createParticles(b, config, random))
                else -> particles.addAll(createParticles(b, config, random))
            }

            if (b.level > 0 && b.bubbleType == BubbleType.NORMAL && !b.isPowerUp) {
                val newLevel = b.level - 1
                val newRadius = config.minRadius + (newLevel * config.radiusStep)
                val angle = random.nextFloat() * 2 * 3.14159f
                val speed = 150f * (1f + random.nextFloat() * 0.5f)

                newBubbles.add(Bubble(
                    id = System.nanoTime() + 2,
                    x = b.x,
                    y = b.y,
                    radius = newRadius,
                    color = b.color,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    level = newLevel
                ))
                newBubbles.add(Bubble(
                    id = System.nanoTime() + 3,
                    x = b.x,
                    y = b.y,
                    radius = newRadius,
                    color = b.color,
                    vx = cos(angle + 3.14159f) * speed,
                    vy = sin(angle + 3.14159f) * speed,
                    level = newLevel
                ))
            } else if (b.bubbleType == BubbleType.GHOST && !b.isPowerUp && b.splitGeneration == 0) {
                // Ghost splits ONCE: 3 children at floored minimum radius that never re-split.
                // (Unbounded recursion produced unhittable sub-minimum bubbles — see spec.)
                val childCount = 3
                repeat(childCount) {
                    val angle = random.nextFloat() * 2 * 3.14159f
                    val speed = 100f + random.nextFloat() * 100f
                    newBubbles.add(Bubble(
                        id = System.nanoTime() + 100 + it.toLong(),
                        x = b.x,
                        y = b.y,
                        radius = maxOf(b.radius * 0.5f, config.minRadius),
                        color = b.color.copy(alpha = 0.7f),
                        vx = cos(angle) * speed,
                        vy = sin(angle) * speed,
                        level = b.level,
                        bubbleType = BubbleType.GHOST,
                        health = 1,
                        splitGeneration = 1
                    ))
                }
            } else if (b.bubbleType == BubbleType.CHAOS && !b.isPowerUp) {
                // Chaos: sends all bubbles within radius flying outward randomly
                val chaosRadius = b.radius * 3f
                for (i in remaining.indices) {
                    val other = remaining[i]
                    val dist = kotlin.math.sqrt((b.x - other.x) * (b.x - other.x) + (b.y - other.y) * (b.y - other.y))
                    if (dist < chaosRadius) {
                        val angle = random.nextFloat() * 2 * 3.14159f
                        val speed = 200f + random.nextFloat() * 200f
                        // Mutate via mutable copy — we'll rebuild remaining at the end
                        remaining.toMutableList()[i] = other.copy(
                            vx = cos(angle) * speed,
                            vy = sin(angle) * speed
                        )
                    }
                }
            }

            if (b.bubbleType == BubbleType.BOMB) {
                particles.addAll(explosionParticles(b, random))
            }
            chainCount++
        }

        val messages = mutableListOf<PopMessage>()

        // Special type pop messages
        toDestroy.forEach { b ->
            when (b.bubbleType) {
                BubbleType.TICKING_BOMB -> messages.add(
                    PopMessage(
                        id = System.nanoTime() + 10,
                        text = "TICK! +${scoreGain}",
                        x = b.x,
                        y = b.y - b.radius,
                        rotation = 0f,
                        scale = 1.1f,
                        color = TICKING_BOMB_COLOR,
                        fontSize = 24
                    )
                )
                BubbleType.MAGNET -> messages.add(
                    PopMessage(
                        id = System.nanoTime() + 10,
                        text = "MAGNET!",
                        x = b.x,
                        y = b.y - b.radius,
                        rotation = 0f,
                        scale = 1.0f,
                        color = MAGNET_COLOR,
                        fontSize = 20
                    )
                )
                BubbleType.CHAOS -> messages.add(
                    PopMessage(
                        id = System.nanoTime() + 10,
                        text = "CHAOS!",
                        x = b.x,
                        y = b.y - b.radius,
                        rotation = (random.nextFloat() - 0.5f) * 0.5f,
                        scale = 1.2f,
                        color = CHAOS_COLOR,
                        fontSize = 28
                    )
                )
                BubbleType.GHOST -> messages.add(
                    PopMessage(
                        id = System.nanoTime() + 10,
                        text = "PHANTOM!",
                        x = b.x,
                        y = b.y - b.radius,
                        rotation = 0f,
                        scale = 1.1f,
                        color = GHOST_COLOR,
                        fontSize = 22
                    )
                )
                else -> {}
            }
        }

        val poppedSize = toDestroy.size

        when {
            bossDown -> {
                messages.add(PopMessage(
                    id = System.nanoTime() + 5,
                    text = "BOSS DOWN! +$scoreGain", word = PopWord.BOSS_DOWN, n = scoreGain,
                    x = boss!!.x,
                    y = boss.y,
                    rotation = 0f,
                    scale = 1.2f,
                    color = LuxuryColors.Gold400
                ))
                scoreGain += 100
            }
            poppedSize >= 4 -> {
                messages.add(PopMessage(
                    id = System.nanoTime() + 5,
                    text = "CHAIN x$poppedSize! +$scoreGain", word = PopWord.CHAIN, n = poppedSize, n2 = scoreGain,
                    x = bubbles.first().x,
                    y = bubbles.first().y,
                    rotation = 0f,
                    scale = 1.1f,
                    color = LuxuryColors.Gold400,
                    fontSize = 30
                ))
            }
            else -> {
                val praiseIndex = random.nextInt(config.popTexts.size)
                messages.add(PopMessage(
                    id = System.nanoTime() + 5,
                    text = config.popTexts[praiseIndex], word = PopWord.PRAISE, n = praiseIndex,
                    x = bubbles.first().x,
                    y = bubbles.first().y,
                    rotation = (random.nextFloat() - 0.5f) * 0.5f,
                    scale = 0.8f
                ))
            }
        }

        return TapResult(
            newBubbles = remaining.toMutableList() + newBubbles,
            newMessages = messages,
            newParticles = particles,
            scoreGain = scoreGain,
            powerUpCollected = powerUpCollected,
            bubblesPopped = chainCount,
            isBigPop = big
        )
    }

    private fun createParticles(bubble: Bubble, config: GameConfig, random: Random): List<Particle> {
        val particles = mutableListOf<Particle>()
        val count = config.particleCount
        for (i in 0 until count) {
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = 100f + random.nextFloat() * 200f
            val radius = (2f + random.nextFloat() * 4f) * (bubble.radius / config.minRadius)
            particles.add(Particle(
                id = System.nanoTime() + i.toLong(),
                x = bubble.x,
                y = bubble.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = radius,
                color = bubble.color,
                alpha = 1f,
                life = 1f
            ))
        }
        particles.add(Particle(
            id = System.nanoTime() + 999,
            x = bubble.x,
            y = bubble.y,
            vx = 0f,
            vy = 0f,
            radius = bubble.radius * 0.8f,
            color = bubble.color,
            alpha = 0.8f,
            life = 0.5f,
            isRing = true
        ))
        return particles
    }

    private fun crackParticles(bubble: Bubble, random: Random): List<Particle> {
        val particles = mutableListOf<Particle>()
        for (i in 0 until 6) {
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = 60f + random.nextFloat() * 100f
            particles.add(Particle(
                id = System.nanoTime() + i.toLong(),
                x = bubble.x,
                y = bubble.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 2f + random.nextFloat() * 3f,
                color = Color(0xFFE1F5FE),
                alpha = 0.9f,
                life = 0.6f
            ))
        }
        return particles
    }

    private fun smallHitParticles(bubble: Bubble, random: Random): List<Particle> {
        val particles = mutableListOf<Particle>()
        for (i in 0 until 8) {
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = 80f + random.nextFloat() * 120f
            particles.add(Particle(
                id = System.nanoTime() + i.toLong(),
                x = bubble.x,
                y = bubble.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 2f + random.nextFloat() * 3f,
                color = Color(0xFFE1BEE7),
                alpha = 0.9f,
                life = 0.6f
            ))
        }
        return particles
    }

    private fun explosionParticles(bubble: Bubble, random: Random): List<Particle> {
        val particles = mutableListOf<Particle>()
        for (i in 0 until 24) {
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = 150f + random.nextFloat() * 350f
            particles.add(Particle(
                id = System.nanoTime() + 50 + i.toLong(),
                x = bubble.x,
                y = bubble.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 3f + random.nextFloat() * 4f,
                color = if (i % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFF7043),
                alpha = 1f,
                life = 0.9f
            ))
        }
        particles.add(Particle(
            id = System.nanoTime() + 200,
            x = bubble.x,
            y = bubble.y,
            vx = 0f,
            vy = 0f,
            radius = 100f,
            color = Color(0xFFFFF3E0),
            alpha = 0.9f,
            life = 0.5f,
            isRing = true
        ))
        return particles
    }

    private fun sparkleParticles(bubble: Bubble, config: GameConfig, random: Random): List<Particle> {
        val particles = mutableListOf<Particle>()
        for (i in 0 until 20) {
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = 120f + random.nextFloat() * 260f
            particles.add(Particle(
                id = System.nanoTime() + i.toLong(),
                x = bubble.x,
                y = bubble.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 2f + random.nextFloat() * 3f,
                color = RainbowPalette[i % RainbowPalette.size],
                alpha = 1f,
                life = 0.8f
            ))
        }
        particles.add(Particle(
            id = System.nanoTime() + 999,
            x = bubble.x,
            y = bubble.y,
            vx = 0f,
            vy = 0f,
            radius = bubble.radius,
            color = Color.White,
            alpha = 0.9f,
            life = 0.6f,
            isRing = true
        ))
        return particles
    }

    private fun ghostParticles(bubble: Bubble, random: Random): List<Particle> {
        val particles = mutableListOf<Particle>()
        for (i in 0 until 10) {
            val angle = random.nextFloat() * 2 * 3.14159f
            val speed = 80f + random.nextFloat() * 120f
            particles.add(Particle(
                id = System.nanoTime() + i.toLong(),
                x = bubble.x,
                y = bubble.y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 2f + random.nextFloat() * 3f,
                color = bubble.color.copy(alpha = 0.7f),
                alpha = 0.8f,
                life = 0.7f
            ))
        }
        // Ghostly wispy ring
        particles.add(Particle(
            id = System.nanoTime() + 999,
            x = bubble.x,
            y = bubble.y,
            vx = 0f,
            vy = 0f,
            radius = bubble.radius * 1.2f,
            color = Color.White.copy(alpha = 0.3f),
            alpha = 0.6f,
            life = 0.8f,
            isRing = true
        ))
        return particles
    }

    private companion object {
        val RainbowPalette = listOf(
            Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFFDD835),
            Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA)
        )
    }
}

class UpdateMessagesUseCase {
    operator fun invoke(messages: List<PopMessage>, dt: Float): List<PopMessage> {
        return messages.map { msg ->
            msg.copy(
                y = msg.y - 80f * dt,
                alpha = msg.alpha - 1.2f * dt,
                scale = msg.scale + 0.3f * dt
            )
        }.filter { it.alpha > 0 }
    }
}

class UpdateParticlesUseCase {
    operator fun invoke(particles: List<Particle>, dt: Float): List<Particle> {
        return particles.map { p ->
            if (p.isRing) {
                p.copy(
                    radius = p.radius + 400f * dt,
                    alpha = p.alpha - 1.8f * dt,
                    life = p.life - dt
                )
            } else {
                val gravity = 200f
                p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + gravity * dt,
                    alpha = p.alpha - 1.5f * dt,
                    life = p.life - dt
                )
            }
        }.filter { it.alpha > 0 && it.life > 0 }
    }
}

/**
 * Decides whether the spawn timer may emit a bubble this frame.
 *
 * Adventure: a level has a fixed budget of [maxBubbles] spawns — once the
 * budget is spent, no more bubbles spawn and the level completes when the
 * board is cleared. Board occupancy alone must NOT gate spawning, otherwise
 * every pop frees a slot and the board refills forever, making the level
 * uncompletable.
 *
 * Zen/Daily: endless mode — refill up to the board cap.
 */
class CanSpawnBubbleUseCase {
    operator fun invoke(
        bubblesOnBoard: Int,
        maxBubbles: Int,
        bubblesSpawnedSoFar: Int,
        isEndlessMode: Boolean
    ): Boolean {
        if (bubblesOnBoard >= maxBubbles) return false
        return if (isEndlessMode) true else bubblesSpawnedSoFar < maxBubbles
    }
}

class CheckLevelCompleteUseCase {
    /**
     * A level is complete only when every bubble assigned to the level has been
     * spawned AND the board has been cleared. An empty board alone is NOT enough:
     * at level start no bubbles have spawned yet, which previously caused
     * instant back-to-back level completion.
     */
    operator fun invoke(
        bubbles: List<Bubble>,
        totalBubblesToSpawn: Int,
        bubblesSpawnedSoFar: Int
    ): Boolean {
        if (bubblesSpawnedSoFar < totalBubblesToSpawn) return false
        return bubbles.isEmpty()
    }
}

class ActivatePowerUpUseCase {
    operator fun invoke(
        powerUpType: PowerUpType,
        activePowerUps: MutableList<PowerUpType>,
        slowMoEndTime: Long,
        freezeEndTime: Long
    ): Pair<Long, Long> {
        var newSlowMoEndTime = slowMoEndTime
        var newFreezeEndTime = freezeEndTime

        when (powerUpType) {
            PowerUpType.SLOW_MO -> {
                if (powerUpType !in activePowerUps) activePowerUps.add(PowerUpType.SLOW_MO)
            }
            PowerUpType.FREEZE -> {
                if (powerUpType !in activePowerUps) activePowerUps.add(PowerUpType.FREEZE)
            }
            PowerUpType.MULTI_POP -> {
                if (powerUpType !in activePowerUps) activePowerUps.add(PowerUpType.MULTI_POP)
            }
            PowerUpType.PRISM -> {
                if (powerUpType !in activePowerUps) activePowerUps.add(PowerUpType.PRISM)
            }
        }

        return Pair(System.currentTimeMillis() + 5000, System.currentTimeMillis() + 3000)
    }
}

class CheckPowerUpExpirationUseCase {
    operator fun invoke(
        activePowerUps: MutableList<PowerUpType>,
        slowMoEndTime: Long,
        freezeEndTime: Long
    ): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val expired = activePowerUps.filter {
            (it == PowerUpType.SLOW_MO && slowMoEndTime <= now) ||
            (it == PowerUpType.FREEZE && freezeEndTime <= now)
        }.toList()

        expired.forEach { activePowerUps.remove(it) }

        return Pair(slowMoEndTime, freezeEndTime)
    }
}