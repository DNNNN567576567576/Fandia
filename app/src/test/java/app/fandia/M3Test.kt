package app.fandia

import app.fandia.audio.Metronome
import app.fandia.audio.Synth
import app.fandia.content.Content
import app.fandia.content.Song
import app.fandia.content.Title
import app.fandia.songs.Segment
import app.fandia.songs.groupWords
import app.fandia.songs.parseChordPro
import app.fandia.songs.practicePairs
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3Test {
    @Test
    fun chordPro() {
        assertEquals(listOf(Segment(null, "la "), Segment("A", "lo "), Segment("D", "x")), parseChordPro("la [A]lo [D]x"))
        assertEquals(listOf(Segment("A", "la")), parseChordPro("[A]la"))
        assertEquals(listOf(Segment("A", "la "), Segment("D", "")), parseChordPro("[A]la [D]"))
        assertEquals(listOf(Segment(null, "la la")), parseChordPro("la la"))
        assertEquals(listOf(Segment("A", ""), Segment("D", "la")), parseChordPro("[A][D]la"))
        assertEquals(emptyList<Segment>(), parseChordPro(""))
    }

    @Test
    fun fixtureParses() {
        val song = Content.parseSong(javaClass.getResource("/song-fixture.json")!!.readText())
        assertEquals("ტესტი", song.title.ka)
        assertEquals(song.beats * 2, song.pattern.length)
        assertEquals(listOf(Segment("A", "la la "), Segment("D", "la")), parseChordPro(song.lines[0]))
    }

    @Test
    fun badSongsRejected() {
        val ok = """{"id":"a","title":{"ka":"k","en":"e"},"meter":"3/4","bpm":80,"pattern":"D.DUDU","lines":[]}"""
        assertEquals(3, Content.parseSong(ok).beats)
        val bad = listOf(
            "{not json",
            ok.replace("3/4", "x"),
            ok.replace("3/4", "0/4"),
            ok.replace("\"D.DUDU\"", "\"\""),
            ok.replace("D.DUDU", "D.DU"),
            ok.replace("D.DUDU", "D.DUDX"),
        )
        bad.forEach { b -> assertTrue(runCatching { Content.parseSong(b) }.isFailure) }
        assertEquals(listOf(ok), (bad + ok).filter { runCatching { Content.parseSong(it) }.isSuccess })
    }

    @Test
    fun wordGroups() {
        val g = groupWords(parseChordPro("[G]მოხ ქა[C]ლო [G]თი[C]ნა[G]ო"))
        assertEquals(3, g.size)
        assertEquals(3, g.last().size)
        assertEquals(emptyList<List<Segment>>(), groupWords(emptyList()))
    }

    private fun song(vararg lines: String) = Song("s", Title("", ""), "3/4", 80, "D.DUDU", lines.toList())

    @Test
    fun pairs() {
        // song 1: A>D, D>A, A>D (line break joins), D>E; song 2: A>E
        val songs = listOf(song("[A]x [D]x [A]x", "[D]x [E]x"), song("[A]x [E]x [E]x"))
        assertEquals(listOf("D", "E"), practicePairs(songs, "A"))
        assertEquals(listOf("A", "E"), practicePairs(songs, "D"))
        assertEquals(emptyList<String>(), practicePairs(songs, "G"))
    }

    @Test
    fun metronomeBar() {
        val bpm = 84
        val pcm = Metronome.bar(bpm, 3)
        assertTrue(abs(pcm.size - 60.0 / bpm * 3 * Synth.SAMPLE_RATE) <= 1)
        val third = pcm.size / 3
        val first = pcm.take(third).maxOf { abs(it.toInt()) }
        val second = pcm.drop(third).take(third).maxOf { abs(it.toInt()) }
        assertTrue(first > second && second > 0)
    }
}
