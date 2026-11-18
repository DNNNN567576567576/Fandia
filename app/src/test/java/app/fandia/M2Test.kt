package app.fandia

import app.fandia.audio.Instrument
import app.fandia.audio.Synth
import app.fandia.tune.Yin
import app.fandia.tune.autoTarget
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
        for (midi in intArrayOf(64, 69, 73, 76)) {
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
        assertEquals(0.0, offsetCents(329.63, 76), 0.5) // E4 vs E5: other octave
        assertEquals(-100.0, offsetCents(311.13, 76), 0.5)
        assertEquals(100.0, offsetCents(466.16, 69), 0.5)
        assertEquals(-100.0, offsetCents(415.30, 69), 0.5)
        assertEquals(0.0, offsetCents(440.0, 69), 1e-9)
        var hz = 70.0
        while (hz < 1500) { assertTrue(offsetCents(hz, 73) in -600.0..600.0); hz *= 1.013 }
    }

    @Test
    fun autoTargetString() {
        assertEquals(1, autoTarget(587.33)) // D5: +100 from C#, -200 from E
        assertEquals(1, autoTarget(523.25)) // C5: -100 from C#
        assertEquals(0, autoTarget(349.23)) // F4: +100 from E
    }
}
