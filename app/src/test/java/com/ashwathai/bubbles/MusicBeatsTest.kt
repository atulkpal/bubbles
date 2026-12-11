package com.ashwathai.bubbles

import com.ashwathai.bubbles.domain.model.MusicBeats
import com.ashwathai.bubbles.domain.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicBeatsTest {
    private val lat = MusicBeats.OUTPUT_LATENCY_MS

    @Test fun beatsFollowTempo() {
        // 120 BPM = one beat every 500 ms (after the output latency)
        assertEquals(4.0, MusicBeats.beatsAt(2000 + lat, 120f)!!, 1e-9)
        assertEquals(80f / 60f, MusicBeats.beatsAt(1000 + lat, 80f)!!.toFloat(), 1e-6f)
    }

    @Test fun noBeatWithoutTempoOrPlayback() {
        assertNull(MusicBeats.beatsAt(5000, 0f))
        assertNull(MusicBeats.beatsAt(-1, 118f))
        assertEquals(0f, MusicBeats.pulse(null))
    }

    @Test fun pulsePeaksOnTheBeatAndFades() {
        assertEquals(1f, MusicBeats.pulse(7.0), 1e-6f)
        assertTrue(MusicBeats.pulse(7.5) < 0.1f)
        assertTrue(MusicBeats.pulse(7.1) > MusicBeats.pulse(7.4))
    }

    @Test fun tracksCarryTheirTempo() {
        assertEquals(80f, MusicTrack.LOFI.bpm)
        assertEquals(118f, MusicTrack.HOUSE.bpm)
        assertEquals(0f, MusicTrack.CALM.bpm)
        assertEquals(1, MusicBeats.beatsPerSpawn(80f))
        assertEquals(2, MusicBeats.beatsPerSpawn(118f))
    }
}
