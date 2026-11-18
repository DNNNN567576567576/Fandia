package app.fandia.tune

import app.fandia.audio.Instrument
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class Pitch(val hz: Double, val midi: Int, val cents: Float)

/** Nearest equal-tempered note (A4 = 440 Hz) and the offset from it in cents, -50..+50. */
fun pitchOf(hz: Double): Pitch {
    val m = 69 + 12 * log2(hz / 440.0)
    val n = m.roundToInt()
    return Pitch(hz, n, ((m - n) * 100).toFloat())
}

/** Cents from the target note's pitch class in the nearest octave, -600..+600: never more than half an octave away. */
fun offsetCents(hz: Double, targetMidi: Int): Double {
    val c = 1200 * log2(hz / Instrument.hz(targetMidi))
    return c - 1200 * round(c / 1200)
}

/** Index of the open string closest to hz by [offsetCents]. */
fun autoTarget(hz: Double): Int = Instrument.tuning.indices.minBy { abs(offsetCents(hz, Instrument.tuning[it])) }

/** YIN pitch detection (de Cheveigné & Kawahara 2002) on one analysis window. */
object Yin {
    private const val THRESHOLD = 0.15
    private const val SILENCE_RMS = 0.005
    private const val MIN_HZ = 180.0 // panduri strings never sit below ~A3; ignores room hum
    private const val MAX_HZ = 1500.0

    /** Frequency in Hz, or null when the window is silent or has no clear pitch. */
    fun detect(x: FloatArray, sampleRate: Int): Double? {
        val n = x.size
        var energy = 0.0
        for (v in x) energy += v.toDouble() * v
        if (sqrt(energy / n) < SILENCE_RMS) return null
        val tauMin = (sampleRate / MAX_HZ).toInt()
        val tauMax = min((sampleRate / MIN_HZ).toInt(), n / 2)
        val w = n - tauMax
        val cmnd = DoubleArray(tauMax + 1)
        cmnd[0] = 1.0
        var running = 0.0
        for (tau in 1..tauMax) {
            var d = 0.0
            for (i in 0 until w) {
                val diff = (x[i] - x[i + tau]).toDouble()
                d += diff * diff
            }
            running += d
            cmnd[tau] = if (running == 0.0) 1.0 else d * tau / running
        }
        var tau = tauMin
        while (tau < tauMax) {
            if (cmnd[tau] < THRESHOLD) {
                while (tau + 1 < tauMax && cmnd[tau + 1] < cmnd[tau]) tau++
                val (a, b, c) = Triple(cmnd[tau - 1], cmnd[tau], cmnd[tau + 1])
                val denom = 2 * (2 * b - c - a)
                return sampleRate / (tau + if (denom == 0.0) 0.0 else (c - a) / denom)
            }
            tau++
        }
        return null
    }
}
