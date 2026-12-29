package com.example

import com.example.data.LrcLyricsParser
import com.example.data.MusicVibe
import com.example.data.SrtSubtitleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicExtrasUnitTest {

    @Test
    fun lrcParserHandlesSyncedTimestampsAndOffset() {
        val raw = """
            [ar:Test Artist]
            [offset:500]
            [00:10.00]Line one
            [00:15.50][00:30.25]Chorus line
            [00:22.100]Line two
        """.trimIndent()

        val lines = LrcLyricsParser.parse(raw)
        assertTrue(LrcLyricsParser.isSynced(lines))
        assertEquals(4, lines.size)
        assertEquals(10_500L, lines[0].timeMs)
        assertEquals("Line one", lines[0].text)
        assertEquals(16_000L, lines[1].timeMs)
        assertEquals("Chorus line", lines[1].text)
        assertEquals(22_600L, lines[2].timeMs)
        assertEquals(30_750L, lines[3].timeMs)

        // Active line index lookup
        assertEquals(-1, LrcLyricsParser.activeLineIndex(lines, 5_000L, 0L))
        assertEquals(0, LrcLyricsParser.activeLineIndex(lines, 12_000L, 0L))
        assertEquals(1, LrcLyricsParser.activeLineIndex(lines, 18_000L, 0L))
        assertEquals(3, LrcLyricsParser.activeLineIndex(lines, 40_000L, 0L))
        // Offset shifts lyric timing cleanly
        assertEquals(0, LrcLyricsParser.activeLineIndex(lines, 18_000L, 3_000L))
    }

    @Test
    fun lrcParserFallsBackToPlainLinesWhenUnsynced() {
        val raw = "First verse\n\nSecond verse\nThird verse"
        val lines = LrcLyricsParser.parse(raw)
        assertFalse(LrcLyricsParser.isSynced(lines))
        assertEquals(3, lines.size)
        assertEquals(-1L, lines[0].timeMs)
        assertEquals("First verse", lines[0].text)
        assertEquals(-1, LrcLyricsParser.activeLineIndex(lines, 5_000L, 0L))
    }

    @Test
    fun musicVibesHaveValidSpeedAndPitchBounds() {
        MusicVibe.entries.forEach { vibe ->
            assertTrue(vibe.speed in 0.5f..2.0f)
            assertTrue(vibe.pitch in 0.5f..2.0f)
            assertEquals(vibe, MusicVibe.fromId(vibe.id))
        }
        assertTrue(MusicVibe.SLOWED_REVERB.speed < 1.0f)
        assertTrue(MusicVibe.NIGHTCORE.speed > 1.0f)
        assertEquals(MusicVibe.STUDIO, MusicVibe.fromId("unknown_id"))
    }

    @Test
    fun srtParserStripsHtmlTagsAndParsesMillis() {
        val srt = """
            1
            00:00:01,500 --> 00:00:04,000
            <i>Hello PlayX</i>
        """.trimIndent()
        val cues = SrtSubtitleParser.parse(srt)
        assertEquals(1, cues.size)
        assertEquals(1500L, cues[0].startMs)
        assertEquals(4000L, cues[0].endMs)
        assertEquals("Hello PlayX", cues[0].text)
    }
}
