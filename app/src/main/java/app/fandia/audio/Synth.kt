package app.fandia.audio

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.tanh
import kotlin.random.Random

/** Karplus–Strong plucked string rendered to PCM. */
object Synth {
    const val SAMPLE_RATE = 44100
    const val STRUM_MS = 15
    const val ARPEGGIO_MS = 350
    private const val DECAY = 0.996f
    private const val NOTE_SECONDS = 2.5f
    private const val FADE_SECONDS = 0.05f

    private val cache = ConcurrentHashMap<Int, FloatArray>()

    fun note(midi: Int): FloatArray = cache.getOrPut(midi) { pluck(Instrument.hz(midi)) }

    private fun pluck(hz: Double): FloatArray {
        // Loop delay = ring length + 0.5 (averaging filter) + d (allpass, d in [0.5, 1.5) keeps it stable).
        val loop = SAMPLE_RATE / hz
        val n = floor(loop - 1).toInt()
        val d = (loop - 0.5 - n).toFloat()
        val a = (1 - d) / (1 + d)
        val rnd = Random(hz.toBits())
        val ring = FloatArray(n) { rnd.nextFloat() * 2 - 1 }
        val mean = ring.average().toFloat()
        for (i in ring.indices) ring[i] -= mean
        val out = FloatArray((SAMPLE_RATE * NOTE_SECONDS).toInt())
        var i = 0
        var last = 0f
        var apX = 0f
        var apY = 0f
        for (k in out.indices) {
            val s = ring[i]
            out[k] = s
            val lp = DECAY * 0.5f * (s + last)
            last = s
            apY = a * lp + apX - a * apY
            apX = lp
            ring[i] = apY
            if (++i == n) i = 0
        }
        val fade = (SAMPLE_RATE * FADE_SECONDS).toInt()
        for (k in 0 until fade) out[out.size - 1 - k] *= k / fade.toFloat()
        return out
    }

    /** Notes in the order they are plucked, [gapMs] apart. */
    fun chord(midis: List<Int>, gapMs: Int): ShortArray {
        val offset = SAMPLE_RATE * gapMs / 1000
        val notes = midis.map(::note)
        val mix = FloatArray(notes.maxOf { it.size } + offset * (notes.size - 1))
        notes.forEachIndexed { k, s -> for (i in s.indices) mix[k * offset + i] += s[i] * 0.5f }
        return ShortArray(mix.size) { (tanh(mix[it].toDouble()) * Short.MAX_VALUE).toInt().toShort() }
    }
}
