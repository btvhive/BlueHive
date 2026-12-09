package com.example.bluehive.themed.data

import com.example.bluehive.models.MediaItem
import com.google.gson.annotations.SerializedName

// ─────────────────────────────────────────────────────────────────────────────
//  THEMED CONTENT (2026-11-28, the owner's plan): one page in the sidebar with
//  a row per theme -- Lifetime, Nostalgia, Black Storytelling, Martial Arts,
//  Sword and Sorcery -- each holding its whole pool in a new random order
//  every day. A row header's › opens that theme as a full grid with
//  All / Movies / TV Shows. The server builds it all (/api/themed-content,
//  bluehive_plugin/themed_content.py + themed_content.json); the mock-up is
//  docs/mockups/themed-content/themed-content-page.html.
//
//  Gson fills these: proguard-rules.pro keeps all three by name.
// ─────────────────────────────────────────────────────────────────────────────

data class ThemeCounts(
    val all: Int = 0,
    val movie: Int = 0,
    val tv: Int = 0,
) {
    /** The count for "all", "movie" or "tv". */
    fun of(type: String): Int = when (type) {
        "movie" -> movie
        "tv" -> tv
        else -> all
    }
}

data class ThemeRow(
    val slug: String,
    val title: String,
    val tagline: String = "",
    val counts: ThemeCounts = ThemeCounts(),
    val items: List<MediaItem> = emptyList(),
)

data class ThemedContentResponse(
    val themes: List<ThemeRow> = emptyList(),
    @SerializedName("window_ends_at")
    val windowEndsAt: String? = null,
)
