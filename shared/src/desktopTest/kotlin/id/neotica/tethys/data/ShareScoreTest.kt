package id.neotica.tethys.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShareScoreTest {
    @Test
    fun gameShareTextHasScoreAndNoLink() {
        val share = ScoreShare(
            title = "REEF RUN",
            scoreLabel = "SCORE",
            scoreValue = "12",
            bestLabel = "BEST",
            bestValue = "12",
            detail = "COINS +6"
        )
        assertEquals(
            "REEF RUN — SCORE 12 · BEST 12 · COINS +6\nPlayed on Tethys",
            share.shareText()
        )
        assertFalse(share.shareText().contains("http"))
        assertFalse(share.shareText().contains("www"))
    }

    @Test
    fun profileShareTextKeepsStatsOffTheCaption() {
        val share = ScoreShare(
            title = "SHARK PROFILE",
            scoreLabel = "LEVEL",
            scoreValue = "5",
            detail = "FISH EATEN 43 · COINS 13",
            stats = listOf("REEF RUN" to "7")
        )
        val text = share.shareText()
        assertTrue(text.startsWith("SHARK PROFILE — LEVEL 5 · FISH EATEN 43 · COINS 13"))
        assertTrue(text.endsWith("Played on Tethys"))
        assertFalse(text.contains("REEF RUN"))
    }

    @Test
    fun shareTextOmitsMissingFields() {
        val share = ScoreShare(
            title = "DEEP DUEL",
            scoreLabel = "WAVE",
            scoreValue = "1/3",
            detail = "DEFEATED"
        )
        assertEquals("DEEP DUEL — WAVE 1/3 · DEFEATED\nPlayed on Tethys", share.shareText())
    }
}
