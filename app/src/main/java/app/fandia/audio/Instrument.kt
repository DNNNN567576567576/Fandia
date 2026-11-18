package app.fandia.audio

import androidx.annotation.StringRes
import app.fandia.R
import kotlin.math.pow

class Tuning(@StringRes val label: Int, val midis: IntArray)

object Instrument {
    // Strings 1..3 = bottom, middle, top as the panduri is held. Equal-gauge nylon strings sit close in pitch:
    // the user's middle string reads C#4, a loose bottom string at E3 sounds bad, a top string at F4 is near its limit.
    val tuning = intArrayOf(64, 61, 57) // E4, C#4, A3

    // Tuner-only; chords and the synth stay on `tuning`. hangebi.ge: folk "ქვემოდან I დო (1st oct.), II ლა, III სოლ (bass)"; alternative "სი, სოლ, ფა".
    val tunings = listOf(
        Tuning(R.string.tuning_classical, tuning),
        Tuning(R.string.tuning_folk, intArrayOf(60, 57, 55)), // C4, A3, G3
        Tuning(R.string.tuning_folk2, intArrayOf(59, 55, 53)), // B3, G3, F3
    )

    private val names = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun midi(string: Int, fret: Int): Int = tuning[string] + fret

    fun noteName(midi: Int): String = names[midi % 12]
}
