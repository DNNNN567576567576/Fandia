package app.fandia.audio

import kotlin.math.pow

object Instrument {
    // Strings 1..3 = bottom, middle, top as the panduri is held. Equal-gauge nylon strings sit close in pitch:
    // the user's middle string reads C#4, a loose bottom string at E3 sounds bad, a top string at F4 is near its limit.
    val tuning = intArrayOf(64, 61, 57) // E4, C#4, A3

    private val names = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun midi(string: Int, fret: Int): Int = tuning[string] + fret

    fun noteName(midi: Int): String = names[midi % 12]
}
