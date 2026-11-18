package app.fandia.audio

import kotlin.math.pow

object Instrument {
    // Strings 1..3 = bottom, middle, top as the panduri is held. Octaves measured on the user's instrument
    // (2026-11-18: bottom 169 Hz, middle 273 Hz), so the open chord is A major voiced E3–C#4–A3.
    val tuning = intArrayOf(52, 61, 57) // E3, C#4, A3

    private val names = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    fun hz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun midi(string: Int, fret: Int): Int = tuning[string] + fret

    fun noteName(midi: Int): String = names[midi % 12]
}
