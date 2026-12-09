package com.example.bluehive.themed.data

import android.content.Context
import android.content.Intent
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.api.ApiClient
import com.example.bluehive.details.moviesdetails.MoviesDetailsScreenCompose
import com.example.bluehive.details.tvshowdetails.TVShowsDetailsScreenCompose
import com.example.bluehive.models.MediaItem
import com.example.bluehive.repository.EpisodesRepository
import com.example.bluehive.repository.RecommendationsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/**
 * Open a title's details page: the Media Catalog's own steps (details,
 * episodes and recommendations fetched together, handed over as a prefetch),
 * so a title opens the same from either page.
 */
internal suspend fun openTitleDetails(context: Context, item: MediaItem, profileId: Int) = coroutineScope {
    val tmdbId = item.tmdbId
    val mediaType = item.mediaType
    val detailsDeferred = async { ApiClient.trailerApi.getMediaDetails(tmdbId = tmdbId, mediaType = mediaType) }
    val episodesDeferred = if (mediaType == "tv") async {
        try { EpisodesRepository().getSeasonEpisodes(tmdbId = tmdbId, seasonNumber = 1).episodes }
        catch (_: Exception) { null }
    } else null
    val recsDeferred = async {
        try { RecommendationsRepository().getRecommendations(tmdbId, mediaType) }
        catch (_: Exception) { emptyList() }
    }
    delay(600)

    val details = detailsDeferred.await()
    (context.applicationContext as? BlueHiveApplication)?.storePrefetch(
        BlueHiveApplication.MediaPrefetchData(
            tmdbId          = tmdbId,
            mediaType       = mediaType,
            episodes        = episodesDeferred?.await(),
            recommendations = recsDeferred.await(),
        )
    )
    val logoUrl = (details.logos as? String)?.takeIf { it.isNotBlank() } ?: ""
    val genresString = item.genres?.joinToString(", ")?.ifBlank { "N/A" } ?: "N/A"
    val target = if (mediaType == "movie") MoviesDetailsScreenCompose::class.java
                 else TVShowsDetailsScreenCompose::class.java
    val intent = Intent(context, target).apply {
        putExtra("media_type",          details.media_type)
        putExtra("media_id",            details.tmdb_id)
        putExtra("media_title",         details.title ?: "")
        putExtra("poster_url",          details.poster_path ?: "")
        putExtra("backdrop_url",        details.backdrop_path ?: "")
        putExtra("youtube_trailer_url", details.youtube_trailer_url ?: "")
        putExtra("overview",            details.overview ?: "")
        putExtra("vote_average",        details.vote_average ?: 0.0)
        putExtra("contentRating",       details.content_rating ?: "N/A")
        putExtra("original_language",   details.original_language ?: "N/A")
        putExtra("release_date",        details.release_date ?: "N/A")
        putExtra("logo_url",            logoUrl)
        putExtra("genres",              genresString)
        putExtra("PROFILE_ID",          profileId)
        if (mediaType == "movie") {
            putExtra("on_streaming",    item.onStreaming == true)
        } else {
            putExtra("number_of_seasons", details.number_of_seasons ?: 0)
            putExtra("status",            details.status ?: "N/A")
        }
    }
    context.startActivity(intent)
}
