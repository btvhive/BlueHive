package com.example.bluehive.livetv

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.webview.exoplayer_resources.ExoPlayerConfig

/**
 * Where the remote is on the Sports & News home (LiveHome.kt) and what its keys do.
 *
 * Rail open (the remote on the buttons): Up/Down move, Right goes to the games,
 * Click opens (the search box, a category's guide, or back to the columns), Back
 * is the Activity's (Exit / Cancel).
 * In the columns (v792, live-tv-home-tile-focus.html): Up/Down move the gold
 * frame over the 4 tiles under the stage; past the 4th (or above the 1st) the
 * tiles slide one and the frame stays on the edge tile. The stage is never
 * focused: it plays the framed tile's channel once the frame rests (LivePreview's
 * dwell). Up from the list's first tile reaches See all, Left/Right go
 * Sports -> News and back to the rail, Click watches the framed tile full screen
 * (or opens See all), Back opens the rail.
 */
@Stable
internal class LiveHomeState {

    /** What the page does for the home: kept as an interface, not lambdas (see checkMethodSizes). */
    interface Actions {
        fun search()
        fun openRow(name: String)
        fun watch(column: LiveHome.Column, index: Int)
    }

    var sports by mutableStateOf(LiveHome.Column(LiveHome.SPORTS, 0, emptyList(), null))
        private set
    var news by mutableStateOf(LiveHome.Column(LiveHome.NEWS, 0, emptyList(), null))
        private set
    var buttons by mutableStateOf<List<LiveHome.Button>>(emptyList())
        private set
    var onRail by mutableStateOf(false)
        private set
    /** 0 = the search box, then the buttons from 1. */
    var railCursor by mutableIntStateOf(HOME_BUTTON)
        private set
    /** 0 = Sports, 1 = News. */
    var column by mutableIntStateOf(0)
        private set
    var onSeeAll by mutableStateOf(false)
        private set
    var sportsAt by mutableIntStateOf(0)
        private set
    var newsAt by mutableIntStateOf(0)
        private set
    /** Each column's first tile on screen (LiveHome.windowFirst). */
    var sportsFirst by mutableIntStateOf(0)
        private set
    var newsFirst by mutableIntStateOf(0)
        private set

    fun columnOf(i: Int): LiveHome.Column = if (i == 0) sports else news
    fun cursorOf(i: Int): Int = if (i == 0) sportsAt else newsAt
    fun firstOf(i: Int): Int = if (i == 0) sportsFirst else newsFirst

    private fun setCursor(i: Int, v: Int) {
        val first = LiveHome.windowFirst(v, firstOf(i), columnOf(i).items.size)
        if (i == 0) { sportsAt = v; sportsFirst = first } else { newsAt = v; newsFirst = first }
    }

    /** The item whose preview plays: the focused column's, while the remote is in the columns. */
    fun previewItem(): LiveTvData.Channel? =
        if (onRail) null else columnOf(column).items.getOrNull(cursorOf(column))

    /** Fresh rows: the columns follow, each keeping its place by channel id. */
    fun update(rows: List<LiveTvData.Row>) {
        val keepSports = sports.items.getOrNull(sportsAt)?.id
        val keepNews = news.items.getOrNull(newsAt)?.id
        sports = LiveHome.sports(rows)
        news = LiveHome.news(rows)
        buttons = LiveHome.buttons(rows)
        setCursor(0, sports.items.indexOfFirst { it.id == keepSports }.takeIf { it >= 0 } ?: sportsAt.coerceIn(0, maxOf(0, sports.items.lastIndex)))
        setCursor(1, news.items.indexOfFirst { it.id == keepNews }.takeIf { it >= 0 } ?: newsAt.coerceIn(0, maxOf(0, news.items.lastIndex)))
        railCursor = railCursor.coerceIn(0, buttons.size)
        if (columnOf(column).items.isEmpty()) column = 1 - column
    }

    /** Opening the page: the remote starts on the columns, on Sports' first item. */
    fun reset() {
        onRail = false
        onSeeAll = false
        railCursor = HOME_BUTTON
        column = if (sports.items.isEmpty()) 1 else 0
        sportsAt = 0
        newsAt = 0
        sportsFirst = 0
        newsFirst = 0
    }

    /** Back from the columns, or from a guide the rail opened: the rail, on [button] (the home's own by default). */
    fun openRail(button: Int = HOME_BUTTON) {
        onRail = true
        onSeeAll = false
        railCursor = button.coerceIn(0, buttons.size)
    }

    fun onKey(code: Int, repeat: Int, actions: Actions): Boolean =
        if (onRail) railKey(code, repeat, actions) else columnKey(code, repeat, actions)

    private fun railKey(code: Int, repeat: Int, actions: Actions): Boolean {
        when (code) {
            AndroidKeyEvent.KEYCODE_DPAD_UP -> if (railCursor > 0) { railCursor--; hover() }
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> if (railCursor < buttons.size) { railCursor++; hover() }
            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> toColumns()
            AndroidKeyEvent.KEYCODE_DPAD_LEFT -> Unit
            else -> {
                if (!ExoPlayerConfig.isCenterKey(code)) return false
                if (repeat == 0) {
                    BlueHiveApplication.playClickSound()
                    val button = buttons.getOrNull(railCursor - 1)
                    when {
                        railCursor == 0 -> actions.search()
                        button?.row == null -> toColumns(sound = false)
                        else -> actions.openRow(button.row)
                    }
                }
            }
        }
        return true
    }

    private fun toColumns(sound: Boolean = true) {
        if (sports.items.isEmpty() && news.items.isEmpty()) return
        onRail = false
        if (columnOf(column).items.isEmpty()) column = 1 - column
        if (sound) hover()
    }

    private fun columnKey(code: Int, repeat: Int, actions: Actions): Boolean {
        val col = columnOf(column)
        val at = cursorOf(column)
        when (code) {
            AndroidKeyEvent.KEYCODE_DPAD_UP -> when {
                onSeeAll -> Unit
                at > 0 -> { setCursor(column, at - 1); hover() }
                col.seeAll != null -> { onSeeAll = true; hover() }
            }
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> when {
                onSeeAll -> { onSeeAll = false; hover() }
                at < col.items.lastIndex -> { setCursor(column, at + 1); hover() }
            }
            AndroidKeyEvent.KEYCODE_DPAD_LEFT ->
                if (column == 1 && sports.items.isNotEmpty()) moveColumn(0) else { openRail(); hover() }
            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> if (column == 0 && news.items.isNotEmpty()) moveColumn(1)
            else -> {
                if (!ExoPlayerConfig.isCenterKey(code)) return false
                if (repeat == 0) {
                    BlueHiveApplication.playClickSound()
                    val seeAll = col.seeAll
                    if (onSeeAll && seeAll != null) actions.openRow(seeAll)
                    else if (at <= col.items.lastIndex) actions.watch(col, at)
                }
            }
        }
        return true
    }

    private fun moveColumn(to: Int) {
        column = to
        if (columnOf(to).seeAll == null) onSeeAll = false
        hover()
    }

    private fun hover() = BlueHiveApplication.playHoverSound()

    companion object {
        /** The rail's first button, the home itself (0 is the search box). */
        const val HOME_BUTTON = 1
    }
}
