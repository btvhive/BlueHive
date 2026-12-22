package com.example.bluehive.trendingComponents

import android.util.Log
import com.example.bluehive.api.ApiClient
import com.example.bluehive.api.TrendingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TrendingRepository {

    companion object {
        private const val TAG = "TrendingRepository"
    }

    private val api = ApiClient.trailerApi

    /**
     * Kids mode (2026-12-19): the trending lists are new releases and come back
     * EMPTY for a kids profile (0 of 40 on 12-19, day and week alike), so a kids
     * banner shows the kid-friendly popular titles instead, films and shows one
     * and one. The server keeps them kid-friendly (X-Profile-Id).
     */
    suspend fun getKidsBanner(limit: Int = 40): List<TrendingItem> = withContext(Dispatchers.IO) {
        try {
            val half = limit / 2
            val movies = api.browseMedia(mediaType = "movie", listType = "popular", limit = half, offset = 0, sortBy = "popularity").items
            val shows = api.browseMedia(mediaType = "tv", listType = "popular", limit = half, offset = 0, sortBy = "popularity").items
            val mixed = buildList {
                for (i in 0 until maxOf(movies.size, shows.size)) {
                    movies.getOrNull(i)?.let { add(it) }
                    shows.getOrNull(i)?.let { add(it) }
                }
            }.filter { !it.backdropUrl.isNullOrBlank() }
            Log.d(TAG, "✅ Kids banner: ${mixed.size} titles")
            mixed.mapIndexed { i, m ->
                TrendingItem(
                    // Negative: never the same image cache key as a real trending row.
                    trendingId = -(m.mediaId.takeIf { it > 0 } ?: (i + 1)),
                    tmdbId = m.tmdbId, mediaType = m.mediaType, trendType = "kids", trendRank = i + 1,
                    trendDate = null, title = m.title, posterPath = m.posterUrl, backdropPath = m.backdropUrl,
                    logos = m.logoUrl, overview = m.overview, releaseDate = m.releaseDate,
                    voteAverage = m.voteAverage, voteCount = m.voteCount, popularity = m.popularity,
                    runtime = m.runtime, status = m.status, contentRating = m.contentRating,
                    originalLanguage = m.originalLanguage, budget = m.budget, revenue = m.revenue,
                    numberOfSeasons = m.numberOfSeasons, numberOfEpisodes = m.numberOfEpisodes,
                    trailerUrl = m.trailerUrl, genres = m.genres,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching the kids banner", e)
            emptyList()
        }
    }

    suspend fun getTrending(
        trendType: String = "day",   // "day" or "week"
        mediaType: String? = null,
        limit: Int = 40
    ): List<TrendingItem> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTrending(trendType, mediaType, limit)
            Log.d(TAG, "✅ Retrieved ${response.items.size} trending/$trendType items")
            response.items
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching trending/$trendType", e)
            emptyList()
        }
    }
}