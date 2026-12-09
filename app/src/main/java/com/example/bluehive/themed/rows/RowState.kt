package com.example.bluehive.themed.rows

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.focus.FocusRequester
import com.example.bluehive.models.MediaItem
import com.example.bluehive.themed.data.ThemeRow

/**
 * One theme on the page, for one media type ("all", "movie" or "tv" -- the
 * buttons beside the title): its header data and the titles loaded so far.
 */
internal class RowState(val theme: ThemeRow, val type: String, first: List<MediaItem>) {
    val items: SnapshotStateList<MediaItem> = mutableStateListOf<MediaItem>().apply { addAll(first) }
    /** How many titles of this type the theme has (the end of the row). */
    val total: Int = theme.counts.of(type)
    val listState = LazyListState()
    var col by mutableIntStateOf(0)                 // the card this row comes back to
    var targetFirst = 0                             // the first card the row is sliding to (or sits at)
    var loading = false
    val requesters = HashMap<Int, FocusRequester>()
    val headRequester = FocusRequester()
    fun requester(i: Int) = requesters.getOrPut(i) { FocusRequester() }
}

/** A focused card never scrolls its row by itself (see ThemeShelf). */
@OptIn(ExperimentalFoundationApi::class)
internal val NoFocusScroll = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

/**
 * Where a row's first card should be for the remote on card [c], or -1 to
 * leave it. The row moves BEFORE the edge, like the home rows (owner,
 * 2026-11-29: "on the third one ... it naturally moves"): going right past the
 * 3rd card keeps the remote on the 3rd, going left before the 2nd keeps it on
 * the 2nd -- so there is always a card ahead to see. Never past either end of
 * the row, and always on whole cards ([aligned] = the row is not part-way).
 */
internal fun rowScrollTarget(c: Int, first: Int, aligned: Boolean, size: Int): Int {
    val maxFirst = (size - SLOTS).coerceAtLeast(0)
    val target = when {
        c > first + LEAD_RIGHT -> (c - LEAD_RIGHT).coerceAtMost(maxFirst)
        c < first + LEAD_LEFT -> (c - LEAD_LEFT).coerceAtLeast(0)
        !aligned -> first
        else -> -1
    }
    return if (target == first && aligned) -1 else target
}
