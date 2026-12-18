package com.example.bluehive.details.moviesdetails

import com.example.bluehive.testutil.MainSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The anime film's server choice is a card over the page, like the TV page's
 * episode card (v830): no popup, no choice in place, every step change holds
 * focus off the page, and the card snaps before playing.
 */
class MovieAnimeCardTest {

    private val screen = MainSource.code("details/moviesdetails/MovieDetailsScreen.kt")
    private val card = MainSource.code("details/moviesdetails/MovieAnimeCard.kt")

    @Test
    fun `English and Japanese open the card, with no popup and no row snap`() {
        assertEquals(2, Regex("""\n\s*anime\.showDefaultPrompt = true\n""").findAll(screen).count())
        assertTrue(screen.contains("AnimeServerOverlays(anime, dongleRegular, serverChoiceInCard = true)"))
        assertTrue(screen.contains("MovieAnimeCard("))
        assertFalse(MainSource.code("details/moviesdetails/MovieSourceGrid.kt").contains("rowSnap"))
    }

    @Test
    fun `the page blurs and holds focus behind the card`() {
        assertTrue(screen.contains(".detailsBackdropBlur { movieAnimeCardOpen(anime, animeSnap) }"))
        assertTrue(screen.contains(".blockFocusWhileSnapping(animeSnap)"))
        assertTrue(card.contains("snap.pageLanding = landing"))
        assertTrue(card.contains("anime.launchGate = { start -> snap.snapThenOrNow(start) }"))
    }

    @Test
    fun `every step change holds focus off the page first`() {
        assertTrue(card.contains("onChoose     = { snap.holdFocusForStep(); anime.onChooseServer() }"))
        assertTrue(card.contains("onBack       = { snap.holdFocusForStep(landing()); anime.onPromptBack() }"))
        assertTrue(card.contains("onBack       = { snap.holdFocusForStep(); anime.onPromptBack() }"))
        assertEquals(2, Regex("""onFocusTaken\s*=\s*\{ snap\.stepFocused\(\) \}""").findAll(card).count())
    }

    @Test
    fun `the card is the episode card's frame and buttons`() {
        assertTrue(card.contains(".width(DETAILS_CARD_WIDTH)"))
        assertTrue(card.contains("DetailsCardHeader("))
        val button = card.substringAfter("private fun MovieCardButton(").substringBefore("\n}\n")
        assertTrue(button.contains("glowWidth = CARD_BUTTON_WIDTH + 23.8.dp"))
        assertTrue(button.contains("button_focus_wide_glow"))
        assertTrue(card.contains("tween(SERVER_PAIR_FADE_MS)"))
        val tv = MainSource.code("details/tvshowdetails/EpisodeSourceOverlay.kt")
        assertTrue(tv.contains("private val OVERLAY_WIDTH = DETAILS_CARD_WIDTH"))
    }

    @Test
    fun `the meta line reads Movie and the release date`() {
        assertEquals("Movie  ·  10/01/2006", movieCardMeta("2006-10-01"))
        assertEquals("Movie", movieCardMeta(null))
        assertEquals("Movie", movieCardMeta("N/A"))
    }
}
