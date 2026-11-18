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

@Serializable
data class Step(
    val type: String,
    val chord: String? = null,
    val chords: List<String> = emptyList(),
    val song: String? = null,
    val pattern: String? = null,
    val meter: String? = null,
    val bpm: Int = 60,
) {
    val beats get() = (pattern?.length ?: 0) / 2

    /** False when the step refers to a chord or song that does not exist, or lacks what its type needs. */
    fun valid(chordIds: Set<String>, songIds: Set<String>) = when (type) {
        "tune" -> true
        "chord" -> chord in chordIds
        "change" -> chords.size == 2 && chords.all { it in chordIds }
        "pattern" -> !pattern.isNullOrEmpty() && pattern.length % 2 == 0 && meter != null
        "song" -> song in songIds
        else -> false
    }
}

@Serializable
data class LearnUnit(val id: String, val title: Title, val steps: List<Step>)

@Serializable
private class Lessons(val units: List<LearnUnit>)

object Content {
    private var lessons: List<LearnUnit>? = null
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

    fun parseLessons(json: String): List<LearnUnit> = lenient.decodeFromString<Lessons>(json).units

    /** Units with unusable steps dropped; a unit left with no steps is dropped too. */
    fun lessons(context: Context): List<LearnUnit> = lessons ?: run {
        val chordIds = chords(context).map { it.id }.toSet()
        val songIds = songs(context).map { it.id }.toSet()
        parseLessons(context.assets.open("content/lessons.json").bufferedReader().use { it.readText() })
            .map { u -> u.copy(steps = u.steps.filter { it.valid(chordIds, songIds) }) }
            .filter { it.steps.isNotEmpty() }
    }.also { lessons = it }
}
