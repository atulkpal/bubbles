package com.ashwathai.bubbles

import com.ashwathai.bubbles.domain.model.AudioConfig
import com.ashwathai.bubbles.domain.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AudioConfigTest {

    @Test
    fun `default sfx volume is full`() {
        assertEquals(1.0f, AudioConfig.DEFAULT_SFX_VOLUME)
    }

    @Test
    fun `default music volume is subtle`() {
        assertEquals(0.35f, AudioConfig.DEFAULT_MUSIC_VOLUME)
    }

    @Test
    fun `crossfade duration is 1_5 seconds`() {
        assertEquals(1500L, AudioConfig.CROSSFADE_MS)
    }

    @Test
    fun `coerceVolume clamps below zero to zero`() {
        assertEquals(0f, AudioConfig.coerceVolume(-0.5f))
    }

    @Test
    fun `coerceVolume clamps above one to one`() {
        assertEquals(1f, AudioConfig.coerceVolume(1.4f))
    }

    @Test
    fun `coerceVolume passes through in-range values`() {
        assertEquals(0.35f, AudioConfig.coerceVolume(0.35f))
    }

    @Test
    fun `float plays the pick, breathe plays calm, challenge its own loop`() {
        assertEquals(MusicTrack.HOUSE, AudioConfig.trackFor(isZen = true, breathing = false, floatPick = MusicTrack.HOUSE))
        assertEquals(MusicTrack.CALM, AudioConfig.trackFor(isZen = true, breathing = true, floatPick = MusicTrack.HOUSE))
        assertEquals(MusicTrack.ADVENTURE, AudioConfig.trackFor(isZen = false, breathing = false, floatPick = MusicTrack.HOUSE))
    }

    @Test
    fun `saved float pick falls back to lo-fi when unknown or challenge-only`() {
        assertEquals(MusicTrack.LOFI, MusicTrack.floatFromName(null))
        assertEquals(MusicTrack.LOFI, MusicTrack.floatFromName("ZEN"))
        assertEquals(MusicTrack.LOFI, MusicTrack.floatFromName("ADVENTURE"))
        assertEquals(MusicTrack.SONG_GROOVY_DAY, MusicTrack.floatFromName("SONG_GROOVY_DAY"))
    }

    @Test
    fun `picker offers nine tracks and every song is credited`() {
        assertEquals(9, MusicTrack.floatChoices.size)
        assertEquals(false, MusicTrack.ADVENTURE in MusicTrack.floatChoices)
        MusicTrack.floatChoices.filter { it.name.startsWith("SONG_") }.forEach {
            assertNotNull(it.name, it.credit)
            assertEquals(true, it.bpm > 0f)
        }
        listOf(MusicTrack.LOFI, MusicTrack.HOUSE, MusicTrack.CALM).forEach { assertNull(it.credit) }
    }
}
