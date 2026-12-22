package com.example.bluehive.singleShelfComponents

import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import com.example.bluehive.api.ApiClient
import com.example.bluehive.models.MediaItem
import com.example.bluehive.utilities.GoodCopyCountdown
import java.time.LocalDate

/**
 * NEW CONTENT (2026-11-21, the owner's design), two jobs:
 *
 *  1. The NEW RELEASES row, first on the Movies and TV Shows tabs: every new
 *     release (movies, only once in HD) or new season / episode (TV), newest
 *     on the left. No red tab inside this row.
 *  2. The red tab (NewContentTab) on these same titles WHEREVER ELSE they
 *     appear -- Fresh Picks, What's Popular, Netflix, Disney+, search... --
 *     WITHOUT adding, removing or moving a single card in those rows: a card
 *     simply looks its title up in [tabs].
 *
 * The server picks them (/api/new-content, bluehive_plugin/new_content.py).
 * Fetched once a day per type.
 */
object NewContent {
    private const val TAG = "NewContent"

    /** "movie:123" / "tv:456" -> (label, detail); read by MediaCard (state, so cards update when it arrives). */
    private val tabs = mutableStateMapOf<String, Pair<String, String?>>()

    /** Same keys -> the server's whole item (new_kind, new_season, new_finale...), so
     *  any card -- search, Favorites, Continue Watching -- can draw the New Episodes
     *  row's tags (owner 2026-12-16: the same design everywhere). */
    private val newItems = mutableStateMapOf<String, MediaItem>()

    /** [kids]: the server answers a kids profile with kid-friendly titles only,
     *  so a cached list is good only for the same kind of profile. */
    private data class Entry(val day: LocalDate, val kids: Boolean, val items: List<MediaItem>)
    private val cache = HashMap<String, Entry>()

    /** Which keys each list filled, so a day's refresh clears only its own. */
    private val owned = HashMap<String, List<String>>()

    /** All lists, so a card on any tab or in search can show its tab. "anime"
     *  (2026-12-16): Japanese animation series, for the anime tab's tags only --
     *  keyed as "tv:", never part of the New Episodes row (page() reads "tv"). */
    suspend fun ensureLoaded() {
        items("movie"); items("tv"); items("anime")
    }

    /** The New Releases row's page [page] (all titles, no cap), tabs hidden. Null on failure. */
    suspend fun page(mediaType: MediaType, page: Int, pageSize: Int): List<MediaItem>? {
        val all = items(if (mediaType == MediaType.TV_SHOWS) "tv" else "movie") ?: return null
        if (all.isEmpty()) return null
        return slice(all, page, pageSize).map { it.copy(hideNewTab = true) }
    }

    /** The tab for a card anywhere but the New Releases row, or null. */
    fun tabFor(item: MediaItem): Pair<String, String?>? = tabs[key(item.mediaType, item.tmdbId)]

    /** The server's new-content item for this title (its new_* fields), or null. */
    fun newItemFor(mediaType: String?, tmdbId: Int): MediaItem? = newItems[key(mediaType, tmdbId)]

    private suspend fun items(type: String): List<MediaItem>? {
        val today = LocalDate.now()
        val kids = com.example.bluehive.auth.ActiveProfile.kids
        cache[type]?.takeIf { it.day == today && it.kids == kids }?.let { return it.items }
        val got = try {
            ApiClient.bluehiveApi.getNewContent(type).items
        } catch (e: Exception) {
            Log.e(TAG, "new content ($type) failed: ${e.message}")
            return null                            // not cached: tried again on the next load
        }
        val shown = eligible(got, today)
        cache[type] = Entry(today, kids, shown)
        val keyType = if (type == "anime") "tv" else type
        owned[type]?.forEach { tabs.remove(it); newItems.remove(it) }
        val keys = shown.map { key(keyType, it.tmdbId) }
        shown.forEachIndexed { i, it ->
            tabs[keys[i]] = it.newLabel!! to it.newDetail
            newItems[keys[i]] = it
        }
        owned[type] = keys
        Log.e(TAG, "new content ($type): ${shown.size} titles, newest ${shown.firstOrNull()?.title}")
        return shown
    }

    // ── Pure (unit-tested) ──────────────────────────────────────────────────

    fun key(mediaType: String?, tmdbId: Int) = "${mediaType ?: "?"}:$tmdbId"

    /**
     * Titles that may count as new: a label, and NEVER a movie the app still
     * counts down to HD (GoodCopyCountdown) -- the server applies the same
     * rule with a day's margin; this is the app making sure.
     */
    fun eligible(items: List<MediaItem>, today: LocalDate): List<MediaItem> =
        items.filter { !it.newLabel.isNullOrBlank() && GoodCopyCountdown.labelFor(it, today) == null }

    /** Page [page] of the whole list; empty past the end. */
    fun <T> slice(items: List<T>, page: Int, pageSize: Int): List<T> {
        val from = page * pageSize
        if (page < 0 || pageSize <= 0 || from >= items.size) return emptyList()
        return items.subList(from, minOf(items.size, from + pageSize))
    }
}
