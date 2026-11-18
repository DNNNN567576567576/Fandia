package app.fandia

import app.fandia.content.Content
import app.fandia.learn.nextStep
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M4Test {
    private val units = Content.parseLessons(File("src/main/assets/content/lessons.json").readText())

    @Test
    fun lessonsParse() {
        val chordIds = Content.parseChords(File("src/main/assets/content/chords.json").readText()).map { it.id }.toSet()
        val songIds = File("src/main/assets/content/songs").listFiles { f -> f.name.endsWith(".json") }!!.map { Content.parseSong(it.readText()).id }.toSet()
        assertEquals(5, units.size)
        units.flatMap { it.steps }.forEach { s ->
            assertTrue("bad step $s", s.valid(chordIds, songIds))
            when (s.type) {
                "change" -> assertEquals(2, s.chords.size)
                "pattern" -> assertEquals(s.meter!!.substringBefore('/').toInt() * 2, s.pattern!!.length)
            }
        }
    }

    @Test
    fun nextStepIsFirstUndone() {
        val first = nextStep(units, emptySet())!!
        assertEquals("${units[0].id}/0", first.id)
        assertEquals("chords/1", nextStep(units, setOf("tune/0", "chords/0"))!!.id)
        assertEquals("chords/0", nextStep(units, setOf("tune/0", "chords/1"))!!.id)
        val all = units.flatMap { u -> u.steps.indices.map { "${u.id}/$it" } }.toSet()
        assertNull(nextStep(units, all))
    }
}
