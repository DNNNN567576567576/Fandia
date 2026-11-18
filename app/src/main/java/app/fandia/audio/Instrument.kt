package app.fandia.audio

import kotlin.math.pow

object Instrument {
    // string 1 is the bottom/highest string and string 3 the top/bass string, as the panduri is held
    val tuning = intArrayOf(64, 61, 57) // strings 1..3 = E4, C#4, A3

    private val names = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun midi(string: Int, fret: Int): Int = tuning[string] + fret

    fun noteName(midi: Int): String = names[midi % 12]
}
