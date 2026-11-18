package app.fandia.content

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Chord(val id: String, val name: String, val shapes: List<List<Int>>, val verified: Boolean)

object Content {
    private var chords: List<Chord>? = null

    fun parseChords(json: String): List<Chord> = Json.decodeFromString(json)

    fun chords(context: Context): List<Chord> = chords ?: parseChords(
        context.assets.open("content/chords.json").bufferedReader().use { it.readText() },
    ).also { chords = it }
}
