package com.example.bluehive.livetv

/**
 * Live TV's Sports & News home (layout 2, the owner's pick of 2026-12-09:
 * docs/mockups/live-tv-redesign/live-tv-layout2-tweaked.html). A button rail on
 * the left, Sports and News side by side; under each column's stage, 4 channel
 * tiles the gold frame walks, and the stage plays the framed one (v792,
 * live-tv-home-tile-focus.html). The other buttons open the
 * guide (LiveTvScreen's design C list) on their category.
 *
 * What goes in each column, from the rows the page already has:
 * - Sports: On now's games first (when the server sends that row), then the
 *   sports channels that work right now, US first.
 * - News: the News row's working channels, then the Local News stations of the
 *   state picked on this TV.
 * Channels whose last try failed stay in the guide but not here.
 * Pure, so the JVM tests call it.
 */
internal object LiveHome {

    const val SPORTS = "Sports"
    const val NEWS = "News"
    const val HOME_LABEL = "Sports & News"
    /** The All channels button's target: the channels page on its first tab (v795; no All tab). */
    const val ALL = "All"
    private const val MOVIES_ROW = "Movies & Premium"
    private const val SPORTS_COLOR = 0xFF3B82F6
    private const val NEWS_COLOR = 0xFFEF4444

    /** The rows Sports draws its channels from, in the order it lists them. */
    private val SPORT_ROWS = listOf("US Sports", "Football", "Sky Sports", "World Sports", "Motorsport")

    /** A column: its title, colour dot, items, and the guide row its See all opens. */
    data class Column(val title: String, val color: Long, val items: List<LiveTvData.Channel>, val seeAll: String?)

    enum class Icon { HOME, ALL, RECENT, MOVIES, ENTERTAINMENT, KIDS, LOCAL }

    /** A rail button: [row] is the guide row it opens, null for the home itself. */
    data class Button(val label: String, val icon: Icon, val color: Long, val row: String?, val group: Int)

    fun sports(rows: List<LiveTvData.Row>): Column {
        val games = rows.firstOrNull { it.name == LiveGames.ROW }?.channels.orEmpty()
        val byName = rows.associateBy { it.name }
        val channels = SPORT_ROWS.flatMap { name -> byName[name]?.channels.orEmpty().filter { !it.off } }
        val items = (games + channels).distinctBy { it.id }
        val seeAll = when {
            games.isNotEmpty() -> LiveGames.ROW
            else -> SPORT_ROWS.firstOrNull { byName[it]?.channels?.isNotEmpty() == true }
        }
        return Column(SPORTS, SPORTS_COLOR, items, seeAll)
    }

    fun news(rows: List<LiveTvData.Row>): Column {
        val news = rows.firstOrNull { it.name == NEWS }?.channels.orEmpty().filter { !it.off }
        val local = rows.firstOrNull { it.name == LocalNews.ROW }?.channels.orEmpty().filter { !it.off }
        val items = (news + local).distinctBy { it.id }
        val seeAll = if (news.isNotEmpty()) NEWS else LocalNews.ROW.takeIf { rows.any { it.name == LocalNews.ROW } }
        return Column(NEWS, NEWS_COLOR, items, seeAll)
    }

    /** The home shows when either column has something (never for a kids profile: its rows are Kids only). */
    fun available(rows: List<LiveTvData.Row>): Boolean =
        sports(rows).items.isNotEmpty() || news(rows).items.isNotEmpty()

    /**
     * The rail's buttons, in two groups (0 = Watch, 1 = Categories); a category
     * the list doesn't have is left out. Favourites is not here yet: nothing
     * stores favourites.
     */
    fun buttons(rows: List<LiveTvData.Row>): List<Button> {
        val names = rows.map { it.name }.toSet()
        val first = rows.firstOrNull()?.name
        return listOfNotNull(
            Button(HOME_LABEL, Icon.HOME, 0xFFF5B841, null, 0),
            first?.let { Button("All channels", Icon.ALL, 0xFF2563EB, ALL, 0) },
            Button(LiveTvData.RECENT_ROW, Icon.RECENT, 0xFF5B7BE0, LiveTvData.RECENT_ROW, 0).takeIf { LiveTvData.RECENT_ROW in names },
            Button("Movies", Icon.MOVIES, 0xFFE0436A, MOVIES_ROW, 1).takeIf { MOVIES_ROW in names },
            Button("Entertainment", Icon.ENTERTAINMENT, 0xFFC04FD6, "Entertainment", 1).takeIf { "Entertainment" in names },
            Button(LiveTvData.KIDS_ROW, Icon.KIDS, 0xFFE0559A, LiveTvData.KIDS_ROW, 1).takeIf { LiveTvData.KIDS_ROW in names },
            Button(LocalNews.ROW, Icon.LOCAL, 0xFF7CB342, LocalNews.ROW, 1).takeIf { LocalNews.ROW in names },
        )
    }

    /**
     * The channels page's tabs: every row, with News and Local News moved up
     * next to Recently watched (owner, v795: no All tab; the All channels button
     * opens the first tab). Without Recently watched they follow On now, if any.
     */
    fun tabs(rows: List<LiveTvData.Row>): List<LiveTvData.Row> {
        val moved = listOf(NEWS, LocalNews.ROW).mapNotNull { name -> rows.firstOrNull { it.name == name } }
        val rest = rows - moved.toSet()
        val recent = rest.indexOfFirst { it.name == LiveTvData.RECENT_ROW }
        val at = if (recent >= 0) recent + 1 else rest.indexOfFirst { it.name != LiveGames.ROW }.let { if (it < 0) rest.size else it }
        return rest.take(at) + moved + rest.drop(at)
    }

    /** The tab a rail button or See all opens: the first for All channels; -1 when there is none. */
    fun tabIndex(tabs: List<LiveTvData.Row>, name: String): Int =
        if (name == ALL) (if (tabs.isEmpty()) -1 else 0) else tabs.indexOfFirst { it.name == name }

    /** All channels' count: every channel once, games left out. */
    fun allCount(tabs: List<LiveTvData.Row>): Int = LiveSearch.channels(tabs).count { it.start == 0L }

    /** The rail button lit (blue) for the channels page on [tab]: its own button, else All channels. */
    fun railSelection(buttons: List<Button>, tab: String): Int =
        buttons.indexOfFirst { it.row == tab }.takeIf { it >= 0 } ?: buttons.indexOfFirst { it.icon == Icon.ALL }

    /** The channel tiles under each column's stage (v792: the gold frame walks these). */
    const val TILES = 4

    /**
     * The first of the [TILES] tiles shown when item [at] has the frame: [first]
     * stays while [at] is inside the window; past an edge the window moves just
     * enough (one tile per Up / Down), never beyond the list's ends.
     */
    fun windowFirst(at: Int, first: Int, size: Int, tiles: Int = TILES): Int {
        val moved = when {
            at < first -> at
            at > first + tiles - 1 -> at - tiles + 1
            else -> first
        }
        return moved.coerceIn(0, maxOf(0, size - tiles))
    }

    fun channelsLabel(n: Int): String = if (n == 1) "1 channel" else "$n channels"

    private val COUNTRIES = mapOf(
        "US" to "United States", "UK" to "United Kingdom", "GB" to "United Kingdom", "DE" to "Germany",
        "ES" to "Spain", "FR" to "France", "IT" to "Italy", "PT" to "Portugal", "CA" to "Canada",
        "MX" to "Mexico", "AU" to "Australia", "NL" to "Netherlands", "IE" to "Ireland", "AR" to "Argentina",
        "BR" to "Brazil", "IN" to "India", "PL" to "Poland", "TR" to "Turkey", "SA" to "Saudi Arabia",
        "AE" to "UAE", "QA" to "Qatar", "NZ" to "New Zealand", "ZA" to "South Africa",
    )

    /** "US" -> "United States"; an unknown code stays as it is. */
    fun countryName(flag: String): String = COUNTRIES[flag.uppercase()] ?: flag

    /**
     * The text on a channel's stand-in logo tile: its first word, plus a trailing
     * number ("Sky Sport 2" -> "SKY 2", "beIN SPORTS 1" -> "BEIN 1", "ESPN News"
     * -> "ESPN"). No logos come from the server yet.
     */
    fun logoText(name: String): String {
        val words = name.replace("|", " ").split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return ""
        val head = words.first().uppercase().take(7)
        val tail = words.drop(1).lastOrNull()?.takeIf { w -> w.all { it.isDigit() } }
        return if (tail != null) "$head $tail" else head
    }

    /** "12 live · 27 later" when the column leads with games; "8 channels" otherwise. */
    fun countLine(items: List<LiveTvData.Channel>, nowS: Long): String {
        val games = items.filter { it.start > 0 }
        if (games.isEmpty()) return if (items.size == 1) "1 channel" else "${items.size} channels"
        val live = games.count { LiveGames.started(it, nowS) }
        return "$live live · ${games.size - live} later"
    }

    /** The small line under a channel's name: "US Sports · US · FHD"; a game's start line. */
    fun metaLine(c: LiveTvData.Channel, nowS: Long): String =
        if (c.start > 0) LiveGames.startLine(c, nowS)
        else listOf(c.row, c.flag, c.quality).filter { it.isNotEmpty() }.joinToString(" · ")
}
