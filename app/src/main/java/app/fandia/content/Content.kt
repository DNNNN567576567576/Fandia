package app.fandia.content

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Chord(val id: String, val name: String, val shapes: List<List<Int>>, val verified: Boolean)

@Serializable
data class Title(val ka: String, val en: String)

@Serializable
data class Song(
    val id: String,
    val title: Title,
    val meter: String,
    val bpm: Int,
    val pattern: String,
    val lines: List<String>,
    val source: String = "",
    val notes: String = "",
) {
    val beats get() = meter.substringBefore('/').toInt()
}

object Content {
    private var chords: List<Chord>? = null
    private var songs: List<Song>? = null
    private val lenient = Json { ignoreUnknownKeys = true }

    fun parseSong(json: String): Song = lenient.decodeFromString(json)

    fun songs(context: Context): List<Song> = songs ?: (context.assets.list("content/songs") ?: emptyArray())
        .filter { it.endsWith(".json") }
        .map { parseSong(context.assets.open("content/songs/$it").bufferedReader().use { r -> r.readText() }) }
        .sortedBy { it.title.ka }
        .also { songs = it }

    fun parseChords(json: String): List<Chord> = Json.decodeFromString(json)

    fun chords(context: Context): List<Chord> = chords ?: parseChords(
        context.assets.open("content/chords.json").bufferedReader().use { it.readText() },
    ).also { chords = it }
}
