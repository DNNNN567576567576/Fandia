package app.fandia.songs

import app.fandia.content.Song

/** A run of lyrics with the chord (if any) that is played where it begins. */
data class Segment(val chord: String?, val text: String)

private val bracket = Regex("\\[([^\\]]*)]")

/** "[A]Hello [D]world" -> (A, "Hello "), (D, "world"). Text before the first chord has no chord. */
fun parseChordPro(line: String): List<Segment> {
    val marks = bracket.findAll(line).toList()
    val head = line.substring(0, marks.firstOrNull()?.range?.first ?: line.length)
    return buildList {
        if (head.isNotEmpty()) add(Segment(null, head))
        marks.forEachIndexed { i, m ->
            add(Segment(m.groupValues[1], line.substring(m.range.last + 1, marks.getOrNull(i + 1)?.range?.first ?: line.length)))
        }
    }
}

/** Consecutive segments forming one word: a group ends after a segment whose text ends with a space. Text with inner spaces is split there (later pieces have no chord). */
fun groupWords(segments: List<Segment>): List<List<Segment>> {
    val out = mutableListOf<MutableList<Segment>>()
    var open = false
    for (s in segments.flatMap(::splitAtSpaces)) {
        if (!open) out.add(mutableListOf())
        out.last().add(s)
        open = !s.text.endsWith(' ')
    }
    return out
}

private fun splitAtSpaces(s: Segment): List<Segment> {
    val parts = Regex("[^ ]* *").findAll(s.text).map { it.value }.filter { it.isNotEmpty() }.toList()
    return if (parts.size < 2) listOf(s) else parts.mapIndexed { i, t -> Segment(if (i == 0) s.chord else null, t) }
}

/** Chord names are matched with a plain # treated as ♯ (chords.json uses ♯). */
fun normChord(name: String) = name.replace('#', '♯')

/** Chords that most often directly follow or precede [chord] across all songs, most frequent first. */
fun practicePairs(songs: List<Song>, chord: String): List<String> {
    val counts = HashMap<String, Int>()
    for (song in songs) {
        val seq = song.lines.flatMap { l -> parseChordPro(l).mapNotNull { it.chord?.let(::normChord) } }
        for ((a, b) in seq.zipWithNext()) {
            if (a == b) continue
            if (a == chord) counts.merge(b, 1, Int::plus)
            if (b == chord) counts.merge(a, 1, Int::plus)
        }
    }
    return counts.entries.sortedWith(compareBy({ -it.value }, { it.key })).map { it.key }
}
