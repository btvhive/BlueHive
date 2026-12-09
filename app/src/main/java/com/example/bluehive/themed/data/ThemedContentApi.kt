package com.example.bluehive.themed.data

import com.example.bluehive.api.ApiClient
import com.example.bluehive.models.MediaBrowseResponse

/** Titles fetched per page when a row or the grid needs more. */
internal const val THEME_PAGE = 40

/** One page of a theme: the rest of a row, or the grid behind its ›. */
internal suspend fun fetchThemePage(slug: String, mediaType: String, offset: Int, profileId: Int): MediaBrowseResponse =
    ApiClient.bluehiveApi.getThemePage(
        theme     = slug,
        mediaType = mediaType,
        offset    = offset,
        limit     = THEME_PAGE,
        profileId = profileId.takeIf { it > 0 },
    )
