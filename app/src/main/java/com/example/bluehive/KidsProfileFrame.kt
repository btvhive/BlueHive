package com.example.bluehive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.api.ProfileResponse
import com.example.bluehive.utilities.AppTypography

/**
 * KIDS PROFILE CARD FRAME -- mockup "F" (docs/mockups/kids-profile-card-tabs.png).
 *
 * A white frame round the avatar with a folder tab on its top-right that reads
 * K I D S, each letter its own colour. Frame and tab are ONE path, so the tab's
 * right side runs straight into the frame's right edge (the frame's top-right
 * corner goes square under it) and a small concave curve joins the tab's left
 * foot to the frame's top edge. Selected: white frame, bright letters. Not
 * selected: grey frame, dimmed letters, thinner.
 *
 * Looks only. The profile's kind lives on the server (profiles.profile_type,
 * "standard" | "kids"), set at creation on ProfileCreationActivity; what a kids
 * profile may WATCH is a later piece of work.
 *
 * In its own layer that takes the card's focus scale, so frame and picture
 * grow together; only kids cards pay for it. Both screens use the INSIDE tab
 * and draw this over the avatar; the outside tab (behind the avatar) remains
 * for reference (mockup 13b).
 */

fun ProfileResponse.isKids(): Boolean = profile_type == "kids"

// 1920-px mockup values halved: the TV lays out 960 x 540 dp.
private val KIDS_FRAME_FOCUSED: Dp   = 2.5.dp
private val KIDS_FRAME_UNFOCUSED: Dp = 1.5.dp
private val KIDS_TAB_WIDTH: Dp       = 46.dp
private val KIDS_TAB_HEIGHT: Dp      = 19.dp
private val KIDS_TAB_CORNER: Dp      = 5.5.dp
private val KIDS_TAB_FILLET: Dp      = 6.dp

private val KIDS_FRAME_ON  = Color(0xFFFAFAFF)
private val KIDS_FRAME_OFF = Color(0xFF9698A5)
private val KIDS_LETTERS   = listOf(
    Color(0xFFFF595E),   // K red
    Color(0xFFFFAA28),   // I orange
    Color(0xFF3CBE5A),   // D green
    Color(0xFF2896FF),   // S blue
)
private const val KIDS_LETTER_DIM = 0.62f

private fun Color.dimmed(k: Float) = Color(red * k, green * k, blue * k, alpha)

/** Frame + tab outline in the card's own pixels (origin = avatar top-left). */
internal fun kidsFramePath(
    cardPx: Float, cornerPx: Float, bwPx: Float,
    tabW: Float, tabH: Float, tabCorner: Float, fillet: Float,
): Path {
    val frame = Path().apply {
        addRoundRect(RoundRect(-bwPx, -bwPx, cardPx + bwPx, cardPx + bwPx, CornerRadius(cornerPx + bwPx)))
    }
    val right = cardPx + bwPx
    val left = right - tabW
    val frameTop = -bwPx
    val tab = Path().apply {
        addRoundRect(
            RoundRect(
                left = left, top = frameTop - tabH, right = right,
                // past the frame's corner curve, so that corner is square
                bottom = cornerPx + bwPx + 1f,
                topLeftCornerRadius = CornerRadius(tabCorner),
                topRightCornerRadius = CornerRadius(tabCorner),
                bottomRightCornerRadius = CornerRadius.Zero,
                bottomLeftCornerRadius = CornerRadius.Zero,
            )
        )
    }
    val filletBox = Path().apply { addRect(Rect(left - fillet, frameTop - fillet, left + 1f, frameTop + bwPx)) }
    val filletCut = Path().apply {
        addOval(Rect(left - 2 * fillet, frameTop - 2 * fillet, left, frameTop))
    }
    val foot = Path.combine(PathOperation.Difference, filletBox, filletCut)
    val outline = Path.combine(PathOperation.Union, Path.combine(PathOperation.Union, frame, tab), foot)
    // A RING, not a filled card: Manage Profiles fades its avatars to ~half
    // opacity, and a filled shape would show through them as a grey wash.
    val hole = Path().apply { addRoundRect(RoundRect(0f, 0f, cardPx, cardPx, CornerRadius(cornerPx))) }
    return Path.combine(PathOperation.Difference, outline, hole)
}

/**
 * The INSIDE variant (Manage Profiles): the same ring, with the tab hanging
 * down INTO the picture from the frame's top-right corner. Square where it
 * meets the frame, a rounded bottom-left corner, and a concave curve at each
 * of its two joins (the frame's top edge and its right edge).
 */
internal fun kidsFramePathInside(
    cardPx: Float, cornerPx: Float, bwPx: Float,
    tabW: Float, tabH: Float, tabCorner: Float, fillet: Float,
): Path {
    val outer = Path().apply {
        addRoundRect(RoundRect(-bwPx, -bwPx, cardPx + bwPx, cardPx + bwPx, CornerRadius(cornerPx + bwPx)))
    }
    val hole = Path().apply { addRoundRect(RoundRect(0f, 0f, cardPx, cardPx, CornerRadius(cornerPx))) }
    val ring = Path.combine(PathOperation.Difference, outer, hole)
    val left = cardPx - tabW
    val tab = Path().apply {
        addRoundRect(
            RoundRect(
                left = left, top = -1f, right = cardPx + 1f, bottom = tabH,
                topLeftCornerRadius = CornerRadius.Zero,
                topRightCornerRadius = CornerRadius.Zero,
                bottomRightCornerRadius = CornerRadius.Zero,
                bottomLeftCornerRadius = CornerRadius(tabCorner),
            )
        )
    }
    // join with the frame's top edge, left of the tab
    val topBox = Path().apply { addRect(Rect(left - fillet, -1f, left + 1f, fillet)) }
    val topCut = Path().apply { addOval(Rect(left - 2 * fillet, 0f, left, 2 * fillet)) }
    // join with the frame's right edge, under the tab
    val sideBox = Path().apply { addRect(Rect(cardPx - fillet, tabH - 1f, cardPx + 1f, tabH + fillet)) }
    val sideCut = Path().apply { addOval(Rect(cardPx - 2 * fillet, tabH, cardPx, tabH + 2 * fillet)) }
    var out = Path.combine(PathOperation.Union, ring, tab)
    out = Path.combine(PathOperation.Union, out, Path.combine(PathOperation.Difference, topBox, topCut))
    out = Path.combine(PathOperation.Union, out, Path.combine(PathOperation.Difference, sideBox, sideCut))
    // Trimmed to the frame's outer edge: the tab's square corner would
    // otherwise poke out past the rounded top-right corner.
    return Path.combine(PathOperation.Intersect, out, outer)
}

@Composable
internal fun KidsProfileFrame(
    focused:  Boolean,
    cardSize: Dp,
    corner:   Dp,
    scale:    Float,
    modifier: Modifier = Modifier,
    tabScale: Float = 1f,
    // The tab hangs INSIDE the card (both screens since 2026-12-18, the
    // owner's call); the caller then draws this frame OVER the avatar.
    inside:   Boolean = false,
) {
    val tabW = KIDS_TAB_WIDTH * tabScale
    val tabH = KIDS_TAB_HEIGHT * tabScale
    val on by animateFloatAsState(
        targetValue   = if (focused) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label         = "kidsFrameFocus",
    )
    val frameColor = lerp(KIDS_FRAME_OFF, KIDS_FRAME_ON, on)
    val bw = KIDS_FRAME_UNFOCUSED + (KIDS_FRAME_FOCUSED - KIDS_FRAME_UNFOCUSED) * on

    Box(
        modifier = modifier
            .size(cardSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Spacer(
            Modifier
                .matchParentSize()
                .drawWithCache {
                    // cardPx, cornerPx, bwPx, tabW, tabH, tabCorner, fillet
                    val path = (if (inside) ::kidsFramePathInside else ::kidsFramePath)(
                        size.width,
                        corner.toPx(),
                        bw.toPx(),
                        tabW.toPx(),
                        tabH.toPx(),
                        (KIDS_TAB_CORNER * tabScale).toPx(),
                        (KIDS_TAB_FILLET * tabScale).toPx(),
                    )
                    onDrawBehind { drawPath(path, frameColor) }
                },
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = if (inside) 0.dp else bw, y = if (inside) 0.dp else -(bw + tabH))
                .size(width = tabW, height = tabH),
        ) {
            val k = KIDS_LETTER_DIM + (1f - KIDS_LETTER_DIM) * on
            Text(
                text = buildAnnotatedString {
                    "KIDS".forEachIndexed { i, ch ->
                        withStyle(SpanStyle(color = KIDS_LETTERS[i].dimmed(k))) { append(ch) }
                    }
                },
                fontSize   = (12f * tabScale).sp,
                fontFamily = AppTypography.interBold,
                textAlign  = TextAlign.Center,
                maxLines   = 1,
            )
        }
    }
}
