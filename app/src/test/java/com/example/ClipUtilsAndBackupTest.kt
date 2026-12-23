package com.example

import com.example.data.ClipCategory
import com.example.data.ClipEntity
import com.example.data.ClipPlatform
import com.example.data.ClipStatus
import com.example.util.BackupUtils
import com.example.util.ClipUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipUtilsAndBackupTest {

    @Test
    fun `buildYouTubeTimestampUrl handles watch, youtu_be, and live links`() {
        val ts = "01:02:03" // 3723s
        assertEquals(
            "https://www.youtube.com/watch?v=abc123XYZ&t=3723s",
            ClipUtils.buildYouTubeTimestampUrl("https://www.youtube.com/watch?v=abc123XYZ&t=10s", ts)
        )
        assertEquals(
            "https://youtu.be/abc123XYZ?t=3723s",
            ClipUtils.buildYouTubeTimestampUrl("https://youtu.be/abc123XYZ", ts)
        )
        assertEquals(
            "https://www.youtube.com/live/abc123XYZ?t=3723s",
            ClipUtils.buildYouTubeTimestampUrl("https://www.youtube.com/live/abc123XYZ?feature=share", ts)
        )
        assertNull(ClipUtils.buildYouTubeTimestampUrl("https://example.com/not-youtube", ts))
    }

    @Test
    fun `buildCaption matches exact required format`() {
        assertEquals(
            "Windah teriak! - Horor Sekolah #windahbasudara #clips #shorts #tiktok",
            ClipUtils.buildCaption("Windah teriak!", "Horor Sekolah")
        )
    }

    @Test
    fun `timestamp validation and normalization work`() {
        assertTrue(ClipUtils.isValidTimestamp("00:00:00"))
        assertTrue(ClipUtils.isValidTimestamp("12:34"))
        assertFalse(ClipUtils.isValidTimestamp("00:99:00"))
        assertEquals("00:12:34", ClipUtils.normalizeTimestamp("12:34"))
        assertEquals(3723L, ClipUtils.parseTimestampToSeconds("01:02:03"))
    }

    @Test
    fun `csv export includes UTF-8 BOM and escapes commas and quotes`() {
        val clip = ClipEntity(
            id = "c1",
            vodTitle = "Game, \"Seru\"",
            timestamp = "00:05:10",
            category = ClipCategory.HOROR.label,
            hook = "Kaget parah!",
            platform = ClipPlatform.TIKTOK.label,
            status = ClipStatus.READY.label,
            isViral = true
        )
        val csv = BackupUtils.exportClipsToCsv(listOf(clip))
        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Game, \"\"Seru\"\"\""))
    }

    @Test
    fun `json export and import roundtrip succeeds and rejects invalid json`() {
        val clip = ClipEntity(
            id = "c1",
            vodTitle = "Main Horor",
            timestamp = "00:10:20",
            youtubeUrl = "https://youtu.be/testVid99",
            category = ClipCategory.RAGE.label,
            hook = "Lempar mouse!",
            platform = ClipPlatform.SHORTS.label,
            duration = "45s",
            scheduledAt = "2026-12-25 19:00",
            status = ClipStatus.READY.label,
            isViral = true
        )
        val json = BackupUtils.exportClipsToJson(listOf(clip))
        val parsed = BackupUtils.parseClipsFromJson(json)
        assertTrue(parsed.isSuccess)
        val imported = parsed.getOrThrow().single()
        assertEquals("c1", imported.id)
        assertEquals("Main Horor", imported.vodTitle)
        assertEquals("00:10:20", imported.timestamp)
        assertTrue(imported.isViral)

        assertTrue(BackupUtils.parseClipsFromJson("{}").isFailure)
        assertTrue(BackupUtils.parseClipsFromJson("not-json").isFailure)
    }

    @Test
    fun `calendar date key and monday-first grid work accurately`() {
        assertEquals("2026-12-24", ClipUtils.extractDateKey("2026-12-24 19:30"))
        assertEquals("19:30", ClipUtils.extractTimePart("2026-12-24 19:30"))
        assertNull(ClipUtils.extractDateKey(""))
        assertEquals("", ClipUtils.extractTimePart("2026-12-24"))

        // December 2026 starts on Tuesday -> 1 leading blank in Monday-first grid, 31 days -> 35 cells total
        val cells = ClipUtils.buildMonthGridCells(2026, 11)
        assertEquals(35, cells.size)
        assertNull(cells[0])
        assertEquals(1, cells[1])
        assertEquals(31, cells.filterNotNull().last())
    }

    @Test
    fun `caption template replaces all supported placeholders`() {
        val out = ClipUtils.buildCaptionFromTemplate(
            hook = "Kaget parah!",
            vodTitle = "Horor Sekolah",
            category = "Horor",
            platform = "TikTok",
            template = "{hook} | {vod} #{category} #{platform}"
        )
        assertEquals("Kaget parah! | Horor Sekolah #Horor #TikTok", out)
    }

    @Test
    fun `extractSharedYouTube parses url and suggested title from share text`() {
        val payload = ClipUtils.extractSharedYouTube(
            "Main Game Horor Sekolah - Windah Basudara https://youtu.be/abc123XYZ"
        )
        assertEquals("https://youtu.be/abc123XYZ", payload?.url)
        assertEquals("Main Game Horor Sekolah - Windah Basudara", payload?.suggestedTitle)
        assertNull(ClipUtils.extractSharedYouTube("Cuma teks biasa tanpa link"))
    }

    @Test
    fun `formatCompactNumber formats Indonesian thousands and millions`() {
        assertEquals("850", ClipUtils.formatCompactNumber(850))
        assertEquals("48.2Rb", ClipUtils.formatCompactNumber(48_200))
        assertEquals("2Jt", ClipUtils.formatCompactNumber(2_000_000))
    }

    @Test
    fun `json roundtrip preserves checklist, notes, views, and likes`() {
        val clip = ClipEntity(
            id = "v2-1",
            vodTitle = "VOD Horor",
            hook = "Teriak keras",
            editNotes = "Zoom wajah detik 04",
            checkCut = true,
            checkSubtitle = true,
            checkSfx = false,
            checkColor = true,
            viewsCount = 123_456L,
            likesCount = 9_876L,
            postedAt = 1_700_000_000_000L
        )
        val json = BackupUtils.exportClipsToJson(listOf(clip))
        val parsed = BackupUtils.parseClipsFromJson(json).getOrThrow().single()
        assertEquals("Zoom wajah detik 04", parsed.editNotes)
        assertTrue(parsed.checkCut)
        assertTrue(parsed.checkSubtitle)
        assertFalse(parsed.checkSfx)
        assertTrue(parsed.checkColor)
        assertEquals(123_456L, parsed.viewsCount)
        assertEquals(9_876L, parsed.likesCount)
        assertEquals(1_700_000_000_000L, parsed.postedAt)
    }
}
