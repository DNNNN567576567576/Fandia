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

    /** Throws on malformed JSON or an unusable meter/pattern, so a bad file can be skipped. */
    fun parseSong(json: String): Song = lenient.decodeFromString<Song>(json).also {
        val n = Regex("(\\d+)/(\\d+)").matchEntire(it.meter)?.groupValues?.get(1)?.toIntOrNull()
        require(n != null && n >= 1) { "bad meter ${it.meter}" }
        require(it.pattern.length == n * 2 && it.pattern.all { c -> c in "DU." }) { "bad pattern ${it.pattern}" }
    }

    fun songs(context: Context): List<Song> = songs ?: (context.assets.list("content/songs") ?: emptyArray())
        .filter { it.endsWith(".json") }
        .mapNotNull { runCatching { parseSong(context.assets.open("content/songs/$it").bufferedReader().use { r -> r.readText() }) }.getOrNull() }
        .sortedBy { it.title.ka }
        .also { songs = it }

    fun parseChords(json: String): List<Chord> = Json.decodeFromString(json)

    fun chords(context: Context): List<Chord> = chords ?: parseChords(
        context.assets.open("content/chords.json").bufferedReader().use { it.readText() },
    ).also { chords = it }
}
