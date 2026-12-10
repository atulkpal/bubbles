package com.ashwathai.bubbles.domain.model

/**
 * Which loop to play. ADVENTURE covers the Challenge. ZEN is the old rain bed (kept for now).
 * LOFI / HOUSE / CALM are made in code by `tools/sound/make_music.py`; [bpm] 0 means no beat.
 */
enum class MusicTrack(val bpm: Float) { ADVENTURE(0f), ZEN(0f), LOFI(80f), HOUSE(118f), CALM(0f) }

/** Beat maths for music-synced bubbles. Pure and unit-tested. */
object MusicBeats {
    /** Audio leaves the speaker a little after MediaPlayer reports it; visuals wait for it. */
    const val OUTPUT_LATENCY_MS = 80

    /** Beats elapsed at [positionMs] of a [bpm] track (fractional), or null when there is no beat. */
    fun beatsAt(positionMs: Int, bpm: Float): Double? =
        if (bpm <= 0f || positionMs < 0) null
        else (positionMs - OUTPUT_LATENCY_MS).coerceAtLeast(0) * bpm / 60_000.0

    /** 1 right on the beat, falling quickly to 0 before the next one. */
    fun pulse(beats: Double?): Float {
        if (beats == null) return 0f
        val frac = (beats - kotlin.math.floor(beats)).toFloat()
        return kotlin.math.exp(-frac * 6f)
    }

    /** New bubbles every [beatsPerSpawn] beats (every other beat at 118 BPM, every beat at 80). */
    fun beatsPerSpawn(bpm: Float): Int = if (bpm >= 100f) 2 else 1
}

/** Audio design tokens — volumes, crossfade, track mapping. Pure and unit-tested. */
object AudioConfig {
    const val DEFAULT_SFX_VOLUME = 1.0f
    const val DEFAULT_MUSIC_VOLUME = 0.35f

    /** Every track switch crossfades over this duration — never a hard cut. */
    const val CROSSFADE_MS = 1500L

    /** Volume ramp granularity for the crossfade. */
    const val CROSSFADE_STEPS = 30

    fun coerceVolume(volume: Float): Float = volume.coerceIn(0f, 1f)

    fun trackForMode(isZen: Boolean): MusicTrack =
        if (isZen) MusicTrack.ZEN else MusicTrack.ADVENTURE
}
