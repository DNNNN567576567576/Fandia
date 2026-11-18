package app.fandia

import app.fandia.audio.Instrument
import app.fandia.audio.Synth
import app.fandia.tune.Yin
import app.fandia.tune.offsetCents
import app.fandia.tune.pitchOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M2Test {
    private val rate = Synth.SAMPLE_RATE

    private fun cents(hz: Double, expected: Double) = 1200 * log2(hz / expected)

    @Test
    fun tunerTunings() {
        for (t in Instrument.tunings) {
            assertEquals(3, t.midis.size)
            assertTrue(t.midis.all { it in 53..64 })
        }
        assertEquals(0.0, offsetCents(196.0, Instrument.tunings[1].midis[2]), 0.5)
    }

    @Test
    fun sines() {
        for (f in doubleArrayOf(220.0, 329.63, 440.0, 554.37, 659.26, 1318.5)) {
            val x = FloatArray(4096) { (0.5 * sin(2 * PI * f * it / rate)).toFloat() }
            val c = cents(Yin.detect(x, rate)!!, f)
            println("sine $f: $c cents")
            assertTrue("$f off by $c cents", abs(c) <= 2)
        }
    }

    @Test
    fun sineBelowMinHzIsNull() {
        val x = FloatArray(4096) { (0.5 * sin(2 * PI * 87.4 * it / rate)).toFloat() }
        assertNull(Yin.detect(x, rate))
    }

    @Test
    fun pluckedNotes() {
        for (midi in intArrayOf(52, 57, 61, 64, 69, 73, 76)) {
            val x = Synth.note(midi).copyOfRange(rate / 10, rate / 10 + 4096)
            val c = cents(Yin.detect(x, rate)!!, Instrument.hz(midi))
            println("pluck $midi: $c cents")
            assertTrue("midi $midi off by $c cents", abs(c) <= 3) // 1200 cents would be an octave error
        }
    }

    @Test
    fun silenceAndNoise() {
        assertNull(Yin.detect(FloatArray(4096), rate))
        val r = Random(1)
        assertNull(Yin.detect(FloatArray(4096) { (r.nextFloat() - 0.5f) * 0.004f }, rate))
    }

    @Test
    fun hzToNote() {
        pitchOf(440.0).let { assertEquals(69, it.midi); assertEquals(0f, it.cents, 1e-3f) }
        pitchOf(Instrument.hz(76)).let { assertEquals(76, it.midi); assertEquals(0f, it.cents, 1e-3f) }
        val edge = 440.0 * Math.pow(2.0, 0.5 / 12) // exactly 50 cents above A4
        pitchOf(edge * 0.999).let { assertEquals(69, it.midi); assertTrue(it.cents in 40f..50f) }
        pitchOf(edge * 1.001).let { assertEquals(70, it.midi); assertTrue(it.cents in -50f..-40f) }
    }

    @Test
    fun offsetToTarget() {
        assertEquals(0.0, offsetCents(220.0, 57), 1e-9) // A3 on the bass string
        assertEquals(-100.0, offsetCents(311.13, 64), 0.5) // E♭4 vs E4: raise one semitone
        assertEquals(800.0, offsetCents(349.23, 57), 0.5) // F4 on the A3 string: lower 8, never "raise to A4"
        assertEquals(-1200.0, offsetCents(164.81, 64), 0.5) // an octave low reads as an octave low
        var hz = 150.0 // whatever is heard, the advice never points above the target
        while (hz < 1500) { assertTrue(offsetCents(hz, 57) < 0 == hz < 220.0); hz *= 1.013 }
    }
}
