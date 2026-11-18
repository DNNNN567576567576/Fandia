package app.fandia

import app.fandia.audio.Instrument
import app.fandia.audio.Synth
import app.fandia.content.Content
import java.io.File
import kotlin.math.abs
import kotlin.math.log2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M1Test {
    @Test
    fun midiMath() {
        assertEquals(440.0, Instrument.hz(69), 1e-9)
        assertEquals(880.0, Instrument.hz(81), 1e-9)
        assertEquals(54, Instrument.midi(0, 2)) // string 1 fret 2 = F#3
        assertEquals("F♯", Instrument.noteName(54))
    }

    @Test
    fun pluckPitch() {
        for (midi in Instrument.tuning) {
            val x = Synth.note(midi)
            val from = Synth.SAMPLE_RATE * 50 / 1000
            val n = Synth.SAMPLE_RATE * 300 / 1000
            val mean = (from until from + n).sumOf { x[it].toDouble() } / n
            fun r(lag: Int) = (from until from + n).sumOf { (x[it] - mean) * (x[it + lag] - mean) }
            val p = Synth.SAMPLE_RATE / Instrument.hz(midi)
            val best = (p * 0.8).toInt()..(p * 1.2).toInt()
            val peak = best.maxBy { r(it) }
            val (a, b, c) = Triple(r(peak - 1), r(peak), r(peak + 1))
            val lag = peak + 0.5 * (a - c) / (a - 2 * b + c)
            val cents = 1200 * log2(Synth.SAMPLE_RATE / lag / Instrument.hz(midi))
            println("midi $midi: $cents cents")
            assertTrue("midi $midi off by $cents cents", abs(cents) <= 5)
        }
    }

    @Test
    fun chordsJson() {
        val chords = Content.parseChords(File("src/main/assets/content/chords.json").readText())
        assertEquals(12, chords.size)
        assertEquals(chords.size, chords.map { it.id }.toSet().size)
        chords.forEach { c ->
            assertTrue(c.id, c.shapes.isNotEmpty())
            c.shapes.forEach { assertTrue(c.id, it.size == 3 && it.all { f -> f in 0..12 }) }
        }
    }
}
