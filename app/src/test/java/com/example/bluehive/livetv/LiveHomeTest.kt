package com.example.bluehive.livetv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveHomeTest {

    private fun ch(id: String, row: String, off: Boolean = false, start: Long = 0L) =
        LiveTvData.Channel(id, id, row, 0xFF2644A6, "US", "HD", false, off, 0, start)

    private fun row(name: String, vararg c: LiveTvData.Channel) = LiveTvData.Row(name, 0xFF2644A6, c.toList())

    @Test
    fun sports_gamesFirst_thenWorkingSportsChannels_usFirst() {
        val rows = listOf(
            row(LiveGames.ROW, ch("g1", LiveGames.ROW, start = 100)),
            row("Football", ch("tudn", "Football"), ch("dead", "Football", off = true)),
            row("US Sports", ch("espn", "US Sports")),
            row("Entertainment", ch("tbs", "Entertainment")),
        )
        val sports = LiveHome.sports(rows)
        assertEquals(listOf("g1", "espn", "tudn"), sports.items.map { it.id })
        assertEquals(LiveGames.ROW, sports.seeAll)
    }

    @Test
    fun sports_withoutGames_seeAllOpensTheFirstSportsRow() {
        val rows = listOf(row("Football", ch("tudn", "Football")), row("US Sports", ch("espn", "US Sports")))
        assertEquals("US Sports", LiveHome.sports(rows).seeAll)
    }

    @Test
    fun news_newsRowThenLocalStations_offLeftOut() {
        val rows = listOf(
            row(LiveHome.NEWS, ch("cnbc", "News"), ch("nova", "News", off = true)),
            row(LocalNews.ROW, ch("loc-1", LocalNews.ROW)),
        )
        val news = LiveHome.news(rows)
        assertEquals(listOf("cnbc", "loc-1"), news.items.map { it.id })
        assertEquals(LiveHome.NEWS, news.seeAll)
    }

    @Test
    fun windowFirst_frameWalksTheFourTiles_thenTheListSlidesOneAtATime() {
        // Down from the top: the window stays until the frame passes the 4th tile.
        assertEquals(0, LiveHome.windowFirst(at = 3, first = 0, size = 18))
        assertEquals(1, LiveHome.windowFirst(at = 4, first = 0, size = 18))
        assertEquals(3, LiveHome.windowFirst(at = 6, first = 3, size = 18))
        // Up inside the window: no slide; above it: one up.
        assertEquals(3, LiveHome.windowFirst(at = 3, first = 3, size = 18))
        assertEquals(2, LiveHome.windowFirst(at = 2, first = 3, size = 18))
        // Never past the ends, and short lists never slide.
        assertEquals(14, LiveHome.windowFirst(at = 17, first = 20, size = 18))
        assertEquals(0, LiveHome.windowFirst(at = 2, first = 1, size = 3))
    }

    @Test
    fun available_falseForAKidsProfile() {
        assertFalse(LiveHome.available(listOf(row(LiveTvData.KIDS_ROW, ch("nick", "Kids")))))
        assertTrue(LiveHome.available(listOf(row("US Sports", ch("espn", "US Sports")))))
    }

    @Test
    fun buttons_onlyTheCategoriesTheListHas() {
        val rows = listOf(row("US Sports", ch("espn", "US Sports")), row("Entertainment", ch("tbs", "Entertainment")))
        val labels = LiveHome.buttons(rows).map { it.label }
        assertEquals(listOf(LiveHome.HOME_LABEL, "All channels", "Entertainment"), labels)
        assertEquals(LiveHome.ALL, LiveHome.buttons(rows)[1].row)
    }

    @Test
    fun tabs_noAllTab_newsAndLocalNewsAfterRecent_andTheRailLightsTheRightButton() {
        val rows = listOf(
            row(LiveGames.ROW, ch("g1", LiveGames.ROW, start = 100)),
            row(LiveTvData.RECENT_ROW, ch("tbs", LiveTvData.RECENT_ROW)),
            row("US Sports", ch("espn", "US Sports"), ch("fs1", "US Sports")),
            row("Entertainment", ch("tbs", "Entertainment"), ch("espn", "Entertainment")),
            row(LiveHome.NEWS, ch("cnbc", "News")),
            row(LocalNews.ROW, ch("loc-1", LocalNews.ROW)),
        )
        val tabs = LiveHome.tabs(rows)
        assertEquals(listOf(LiveGames.ROW, LiveTvData.RECENT_ROW, LiveHome.NEWS, LocalNews.ROW, "US Sports", "Entertainment"),
            tabs.map { it.name })
        // All channels opens the first tab; its count is every channel once, no games.
        assertEquals(0, LiveHome.tabIndex(tabs, LiveHome.ALL))
        assertEquals(-1, LiveHome.tabIndex(emptyList(), LiveHome.ALL))
        assertEquals(4, LiveHome.tabIndex(tabs, "US Sports"))
        assertEquals(5, LiveHome.allCount(tabs))
        // Without Recently watched, News and Local News follow On now.
        assertEquals(listOf(LiveGames.ROW, LiveHome.NEWS, LocalNews.ROW, "US Sports", "Entertainment"),
            LiveHome.tabs(rows.filter { it.name != LiveTvData.RECENT_ROW }).map { it.name })
        val buttons = LiveHome.buttons(rows)
        assertEquals("All channels", buttons[LiveHome.railSelection(buttons, LiveHome.ALL)].label)
        assertEquals("All channels", buttons[LiveHome.railSelection(buttons, "US Sports")].label)
        assertEquals("Entertainment", buttons[LiveHome.railSelection(buttons, "Entertainment")].label)
        assertEquals("United States", LiveHome.countryName("US"))
        assertEquals("XX", LiveHome.countryName("XX"))
    }

    @Test
    fun logoText_firstWordPlusATrailingNumber() {
        assertEquals("SKY 2", LiveHome.logoText("Sky Sport 2"))
        assertEquals("BEIN 1", LiveHome.logoText("beIN SPORTS 1"))
        assertEquals("ESPN", LiveHome.logoText("ESPN News"))
        assertEquals("MLB", LiveHome.logoText("MLB | Boston Red Sox"))
        assertEquals("MOVISTA 2", LiveHome.logoText("Movistar Deportes 2"))
    }

    @Test
    fun countLine_channelsOrGames() {
        assertEquals("2 channels", LiveHome.countLine(listOf(ch("a", "x"), ch("b", "x")), 0))
        assertEquals("1 live · 1 later", LiveHome.countLine(listOf(ch("a", "x", start = 50), ch("b", "x", start = 500)), 100))
    }
}
