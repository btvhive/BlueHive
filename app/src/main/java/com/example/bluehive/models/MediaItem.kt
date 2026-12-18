// MediaItem.kt
package com.example.bluehive.models

import androidx.compose.runtime.Immutable
import com.google.gson.annotations.SerializedName

@Immutable
data class MediaItem(
    @SerializedName("tmdb_id")
    val tmdbId: Int,

    @SerializedName("media_id")
    val mediaId: Int,

    val title: String,

    @SerializedName("media_type")
    val mediaType: String,

    @SerializedName("poster_path")
    val posterUrl: String?,

    @SerializedName("backdrop_path")
    val backdropUrl: String?,

    @SerializedName("logos")
    val logoUrl: String?,

    @SerializedName("overview")
    val overview: String?,

    @SerializedName("release_date")
    val releaseDate: String?,

    @SerializedName("status")
    val status: String?,

    @SerializedName("vote_average")
    val voteAverage: Double?,

    @SerializedName("vote_count")
    val voteCount: Int?,

    val popularity: Double?,

    @SerializedName("popularity_rank")
    val popularityRank: Int?,

    @SerializedName("original_language")
    val originalLanguage: String?,

    @SerializedName("number_of_seasons")
    val numberOfSeasons: Int?,

    @SerializedName("number_of_episodes")
    val numberOfEpisodes: Int?,

    @SerializedName("content_rating")
    val contentRating: String?,

    val runtime: Int?,

    val budget: Long?,

    val revenue: Long?,

    @SerializedName("youtube_trailer_url")
    val trailerUrl: String?,

    val genres: List<String>?,

    @SerializedName("similar_items")
    val similarItems: List<MediaItem>?,

    @SerializedName("where_to_watch")
    val whereToWatch: List<WatchProvider>?,

    // Movies only: true when on a US streaming service, so the "until HD"
    // badge skips it (GoodCopyCountdown). Null from servers before 2026-10-25,
    // and nullable because Gson would otherwise read a missing field as false.
    @SerializedName("on_streaming")
    val onStreaming: Boolean? = null,

    // New content (2026-11-21): "NEW RELEASE"/"HD", "NEW SEASON"/"S3",
    // "NEW EPISODE"/"S2 E5". Only /api/new-content sets them; other rows find
    // their red tab through NewContent.tabFor.
    @SerializedName("new_label")
    val newLabel: String? = null,
    @SerializedName("new_detail")
    val newDetail: String? = null,

    // The New Episodes row's own tags (2026-12-16), TV only, /api/new-content only:
    // "new_episode" | "new_season" | "new_show", the latest aired episode's season,
    // number and air date (YYYY-MM-DD), and whether TMDB calls it the season finale.
    // Null from servers before that day: the row then shows NEW / NEW SEASON as before.
    @SerializedName("new_kind")
    val newKind: String? = null,
    @SerializedName("new_season")
    val newSeason: Int? = null,
    @SerializedName("new_episode")
    val newEpisode: Int? = null,
    @SerializedName("new_air_date")
    val newAirDate: String? = null,
    @SerializedName("new_finale")
    val newFinale: Boolean? = null,
    // Every episode of that season came out on one day (Netflix-style drop): the row
    // says NEW SEASON / NEW SHOW, never FINALE (server 2026-12-16 round 2).
    @SerializedName("new_whole_season")
    val newWholeSeason: Boolean? = null,

    // Wide cards (Themed Content, 2026-11-28): the title's best ENGLISH backdrop
    // (it carries the title on the art), full w780 URL. Null when TMDB has none
    // or the server has not looked it up yet: the card then draws backdropUrl
    // with logoUrl over it. Only /api/themed-content sets it.
    @SerializedName("wide_backdrop")
    val wideBackdrop: String? = null,

    // Set by the app on the New Releases row's own cards: no red tab there
    // (the whole row is new). Never sent or read by the server.
    @Transient
    val hideNewTab: Boolean = false,
)

data class GenreDto(
    val genre_id: Int,
    val name: String,
)

data class WatchProvider(
    val name: String,
    @SerializedName("logo_url")
    val logoUrl: String,
    val url: String
)

data class MediaBrowseResponse(
    @SerializedName("group_slug")
    val groupSlug: String?,

    @SerializedName("group_name")
    val groupName: String?,

    @SerializedName("media_type")
    val mediaType: String?,

    @SerializedName("total_count")
    val totalCount: Int,

    val count: Int,
    val limit: Int,
    val offset: Int,
    val items: List<MediaItem>,

    /** Fresh Picks only: when this day's set is replaced (ISO-8601, UTC). */
    @SerializedName("window_ends_at")
    val windowEndsAt: String? = null,
)


data class RecommendationResponse(
    val source: SourceMedia,
    val count: Int,
    val recommendations: List<MediaItem>
)

data class SourceMedia(
    val tmdb_id: Int,
    val title: String,
    val media_type: String
)

/**
 * Models for: GET /api/tv/{tmdb_id}/seasons/{season_number}/episodes
 * (Matches the TMDB_Api_Server episode payload)
 */
data class Episode(
    @SerializedName("episode_id")
    val episodeId: Int,

    @SerializedName("tmdb_episode_id")
    val tmdbEpisodeId: Int,

    @SerializedName("episode_number")
    val episodeNumber: Int,

    @SerializedName("episode_title")
    val title: String,

    @SerializedName("episode_overview")
    val overview: String?,

    @SerializedName("air_date")
    val airDate: String?,

    val runtime: Int?,

    @SerializedName("episode_still_image")
    val stillImageUrl: String?,    // full URL from your API

    @SerializedName("episode_rating")
    val rating: Double?,

)

data class SeasonEpisodesResponse(
    @SerializedName("tmdb_id")
    val tmdbId: Int,

    @SerializedName("show_title")
    val showTitle: String,

    @SerializedName("season_number")
    val seasonNumber: Int,

    @SerializedName("season_name")
    val seasonName: String?,

    @SerializedName("season_overview")
    val seasonOverview: String?,

    @SerializedName("season_poster")
    val seasonPosterUrl: String?,

    @SerializedName("season_air_date")
    val seasonAirDate: String?,

    @SerializedName("total_episodes")
    val totalEpisodes: Int,

    @SerializedName("episode_count")
    val episodeCount: Int,

    val episodes: List<Episode>
)
