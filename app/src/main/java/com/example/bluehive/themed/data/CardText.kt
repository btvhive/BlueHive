package com.example.bluehive.themed.data

import com.example.bluehive.models.MediaItem
import com.example.bluehive.utilities.TitleCardFormat

/** The card's date and length lines, as every other row in the app writes them. */
internal fun MediaItem.cardDate(): String? = TitleCardFormat.releaseDate(releaseDate)

internal fun MediaItem.cardMeta(): String? = TitleCardFormat.meta(mediaType, runtime, numberOfSeasons)
