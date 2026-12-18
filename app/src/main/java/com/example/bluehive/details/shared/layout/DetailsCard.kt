package com.example.bluehive.details.shared.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.ButtonLabelShadow

// The details card (design B1, 2026-10-27): a picture across the top, fading
// into the card under the title and a line of facts, then the card's own
// content. The TV page's episode card had it first; the movie page's anime
// server card uses it too since v830. Sizes are the approved mockup's
// (scratchpad ep_overlay_mock.py / ep_overlay_b.py, b1(12)).

internal val DETAILS_CARD_WIDTH = 400.dp
/** The whole card drawn at 85% of the mockup's size (the user's call, 2026-10-27). */
internal const val DETAILS_CARD_SCALE = 0.85f
internal val DETAILS_CARD_SHAPE = RoundedCornerShape(10.dp)
internal val DETAILS_CARD_EDGE = Color(0xFF343648)
// The app's background black, 0B0B0B, with no blue in it (the user's call,
// 2026-10-27; was the dark grey-blue 0xFF12131C, then 0A0A0C). The picture
// fades into it too.
internal val DETAILS_CARD_FACE = Color(0xFF0B0B0B)
private val DETAILS_CARD_IMAGE_HEIGHT = 190.dp

/** The picture fades into the card from 45% of its height down, as in the mockup. */
private val ImageFade = Brush.verticalGradient(
    0.45f to Color.Transparent,
    1.00f to DETAILS_CARD_FACE,
)

/**
 * The top of the card: the picture, fading into the card from 45% down, with
 * the title (and its Watch-button label shadow) and [meta] -- "Season 6 ·
 * Episode 7 · 11/25/2007" -- over the faded part.
 */
@Composable
internal fun DetailsCardHeader(
    imageUrl: String?,
    title: String,
    meta: String,
    passionFont: FontFamily,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(DETAILS_CARD_IMAGE_HEIGHT)
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(ImageFade))
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, bottom = 3.dp)
        ) {
            Text(
                text = title,
                fontFamily = passionFont,
                fontSize = 22.sp,
                lineHeight = 22.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // The Watch buttons' label shadow -- see ButtonLabelShadow.
                style = TextStyle(shadow = ButtonLabelShadow),
            )
            Text(
                text = meta,
                fontFamily = AppTypography.interSemiBold,
                fontSize = 9.5.sp,
                color = Color(0xFFBEC0CD),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
