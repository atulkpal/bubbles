package com.ashwathai.bubbles.domain.model

/**
 * Which loop to play. ADVENTURE covers the Challenge; the rest are Float's music, picked in Settings.
 * LOFI / HOUSE / CALM are made in code (`tools/sound/make_music.py`). The SONG_ entries are CC BY 3.0 songs from
 * Jamendo, cut to beat-exact loops by `tools/sound/prep_songs.py` (BPM measured there, see tools/sound/beats.json);
 * each is credited in Settings > About via [credit]. [bpm] 0 means no beat.
 */
enum class MusicTrack(val bpm: Float, val credit: MusicCredit? = null) {
    ADVENTURE(0f),
    LOFI(80f),
    HOUSE(118f),
    CALM(0f),
    SONG_MELLOW_FELLOW(92f, MusicCredit("Some soft n mellow fellow", "K4MMERER", "https://www.jamendo.com/track/384089")),
    SONG_BEACH_BREAKS(93f, MusicCredit("Lazy beach breaks", "K4MMERER", "https://www.jamendo.com/track/384091")),
    SONG_DREAM_KEEPER(90f, MusicCredit("Dream keeper", "zero-project", "https://www.jamendo.com/track/2193528")),
    SONG_GROOVY_DAY(106f, MusicCredit("Groovy Day", "Alexander Blu", "https://www.jamendo.com/track/1476518")),
    SONG_MAKE_BELIEVE(128f, MusicCredit("Make Believe", "Felixjd", "https://www.jamendo.com/track/366748")),
    SONG_MONOTONY(119.99f, MusicCredit("Monotony (Original Mix)", "Spencer Newton", "https://www.jamendo.com/track/1674328"));

    companion object {
        /** What the Settings picker offers, in order. */
        val floatChoices: List<MusicTrack> = entries.filter { it != ADVENTURE }

        /** Float's default when nothing is saved. */
        val DEFAULT_FLOAT = LOFI

        /** Saved name -> track; unknown, removed or Challenge-only names fall back to [DEFAULT_FLOAT]. */
        fun floatFromName(name: String?): MusicTrack =
            floatChoices.firstOrNull { it.name == name } ?: DEFAULT_FLOAT
    }
}

/** Attribution for a CC BY song (title, artist, source page). */
data class MusicCredit(val title: String, val artist: String, val url: String) {
    companion object {
        const val LICENSE = "CC BY 3.0"
        const val LICENSE_URL = "https://creativecommons.org/licenses/by/3.0/"
    }
}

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

    /** New bubbles every [beatsPerSpawn] beats (every other beat from 100 BPM up, every beat below). */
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

    /** Float plays the player's pick, Breathe plays Calm, the Challenge its own loop. */
    fun trackFor(isZen: Boolean, breathing: Boolean, floatPick: MusicTrack): MusicTrack = when {
        !isZen -> MusicTrack.ADVENTURE
        breathing -> MusicTrack.CALM
        else -> floatPick
    }
}
