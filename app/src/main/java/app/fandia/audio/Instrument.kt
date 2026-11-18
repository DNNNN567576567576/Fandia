package app.fandia.audio

import kotlin.math.pow

object Instrument {
    // shortcut: octave of E and C# assumed (A4 confirmed at 440 Hz); confirm with the user's tuner reading
    val tuning = intArrayOf(76, 73, 69) // strings 1..3 = E5, C#5, A4

    private val names = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun midi(string: Int, fret: Int): Int = tuning[string] + fret

    fun noteName(midi: Int): String = names[midi % 12]
}
