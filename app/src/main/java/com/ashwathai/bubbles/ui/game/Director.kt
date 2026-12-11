package com.ashwathai.bubbles.ui.game

import com.ashwathai.bubbles.domain.model.BubbleType

/**
 * Director mode (debug capture only, docs/DIRECTOR_MODE.md): a written scene the real game performs,
 * for the store promo and trailers. Pure Kotlin: [parse] reads the script, [due] hands out the events
 * whose time has come. GameViewModel turns each event into a real spawn, tap or blow.
 */
class Director(val script: Script) {

    data class Script(
        val challengeLevel: Int?,      // null = Float
        val gameSpawns: Boolean,       // let the game keep spawning its own bubbles
        val events: List<Event>
    )

    sealed class Event {
        abstract val t: Float

        /** x, y: fractions of the screen; r: multiple of the smallest bubble; vx, vy: screens per second. */
        data class Spawn(
            override val t: Float, val id: String, val type: BubbleType,
            val x: Float, val y: Float, val r: Float,
            val vx: Float = 0f, val vy: Float = 0f, val hp: Int? = null, val colorIndex: Int? = null
        ) : Event()

        data class Tap(override val t: Float, val id: String) : Event()
        data class TapAt(override val t: Float, val x: Float, val y: Float) : Event()
        data class Blow(override val t: Float, val x: Float, val y: Float, val holdSec: Float) : Event()
    }

    private var next = 0
    var clock = 0f
        private set

    /** Advance the scene clock and return the events now due, in order. */
    fun due(dt: Float): List<Event> {
        clock += dt
        val out = ArrayList<Event>()
        val ev = script.events
        while (next < ev.size && ev[next].t <= clock) out += ev[next++]
        return out
    }

    val finished: Boolean get() = next >= script.events.size

    companion object {
        /** Only the types the game really has today (relaunch cut magnet, ticking bomb, chaos, ghost). */
        val ALLOWED = setOf(BubbleType.NORMAL, BubbleType.BOMB, BubbleType.FROZEN, BubbleType.RAINBOW, BubbleType.BOSS)

        fun parse(text: String): Script {
            var level: Int? = null
            var spawns = false
            val events = ArrayList<Event>()
            text.lineSequence().forEachIndexed { n, raw ->
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty()) return@forEachIndexed
                val w = line.split(Regex("\\s+"))
                fun bad(why: String): Nothing = throw IllegalArgumentException("line ${n + 1}: $why: '$raw'")
                when (w[0].lowercase()) {
                    "mode" -> level = when (w.getOrNull(1)?.lowercase()) {
                        "float" -> null
                        "challenge" -> w.getOrNull(2)?.toIntOrNull()?.takeIf { it in 1..20 } ?: bad("challenge needs a level 1-20")
                        else -> bad("mode is float or challenge")
                    }
                    "spawns" -> spawns = when (w.getOrNull(1)?.lowercase()) { "on" -> true; "off" -> false; else -> bad("spawns on|off") }
                    else -> {
                        val t = w[0].toFloatOrNull() ?: bad("expected a time")
                        fun f(i: Int) = w.getOrNull(i)?.toFloatOrNull() ?: bad("missing number")
                        when (w.getOrNull(1)?.lowercase()) {
                            "spawn" -> {
                                val id = w.getOrNull(2) ?: bad("spawn needs an id")
                                val type = runCatching { BubbleType.valueOf(w.getOrNull(3) ?: "") }.getOrNull() ?: bad("unknown bubble type")
                                if (type !in ALLOWED) bad("$type is not in the game any more")
                                val kv = w.drop(4).associate { p ->
                                    val (k, v) = p.split('=').takeIf { it.size == 2 } ?: bad("expected key=value")
                                    k.lowercase() to (v.toFloatOrNull() ?: bad("bad number for $k"))
                                }
                                events += Event.Spawn(
                                    t, id, type,
                                    x = kv["x"] ?: bad("spawn needs x"), y = kv["y"] ?: bad("spawn needs y"),
                                    r = kv["r"] ?: 1f, vx = kv["vx"] ?: 0f, vy = kv["vy"] ?: 0f,
                                    hp = kv["hp"]?.toInt(), colorIndex = kv["c"]?.toInt()
                                )
                            }
                            "tap" -> events += Event.Tap(t, w.getOrNull(2) ?: bad("tap needs an id"))
                            "tapat" -> events += Event.TapAt(t, f(2), f(3))
                            "blow" -> events += Event.Blow(t, f(2), f(3), f(4))
                            else -> bad("unknown event")
                        }
                    }
                }
            }
            return Script(level, spawns, events.sortedBy { it.t }) // stable: same-time events keep their order
        }
    }
}
