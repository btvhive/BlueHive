package com.example.bluehive.latestTrailersComponents

// ─────────────────────────────────────────────────────────────────────────────
//  The Latest Trailers panel's remote hints in the trending panel's style
//  (owner, v781, 2026-12-04): a dark fade across the bottom with the controls
//  on the right. Replaces PanelHintLayer's pulsing "Click to browse" chip and
//  its gold-edged bar on this panel; the edge arrows stay (PanelHintLayer).
//
//    focused    (title, bottom-left, as before)        [D-pad] Click to browse
//    entered    (title, top-right, as before)   [◀▶] Browse  [D-pad] Click to play  (↩) Exit
//    playing    hint while a trailer plays:              [D-pad] Click to pause  (↩) Close
//
//  The title and subtitle (PanelCaption) are untouched. The fade behind the
//  focused/entered controls is drawn INSIDE each slide, under the caption
//  (HomeScreenTrailerAdapterCompose's hintFade), so it never darkens the
//  title; only the playing hint, over the video, carries its own fade.
//
//  Icons and sizes are the trending banner's (TrendingInfoBanner.kt).
// ─────────────────────────────────────────────────────────────────────────────

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.trendingComponents.BANNER_FADE
import com.example.bluehive.trendingComponents.BackButtonIcon
import com.example.bluehive.trendingComponents.CENTRE_GOLD
import com.example.bluehive.trendingComponents.DIAL_SIZE
import com.example.bluehive.trendingComponents.DpadLeftRightIcon
import com.example.bluehive.trendingComponents.DpadTileIcon
import com.example.bluehive.trendingComponents.HintWord

/** Height of the dark fade behind the controls (also drawn in each slide). */
internal val TRAILER_HINT_FADE_H = 60.dp

/**
 * Room the focused "[D-pad] Click to browse" takes at the bottom-right, kept
 * free of the bottom-left title (PanelCaption's reservedStart): the tile
 * 30.67 dp + 4.67 dp + the words (~78 dp at 9 sp) + the 10.67 dp margin,
 * less the caption's own 8 dp inset, plus a 6 dp gap.
 */
internal val TRAILER_FOCUS_KEYS_RESERVE = 118.dp

/**
 * The controls over the trailer picture. Sized by the caller to exactly the
 * picture; takes no focus and consumes no keys.
 *
 * @param focused  the panel has focus, not entered, no trailer playing
 * @param browsing the panel is entered, no trailer playing
 * @param playing  the play hint is up over a playing trailer
 * @param click    the playing hint's Click word ("Click to pause" / "Click to
 *                 play"), or null when the trailer failed and Click does nothing
 * @param timer    1 -> 0 countdown of the playing hint, read at draw time, or null
 */
@Composable
internal fun TrailerHintBanner(
    focused: Boolean,
    browsing: Boolean,
    playing: Boolean,
    click: String?,
    timer: (() -> Float)?,
    modifier: Modifier = Modifier,
) {
    // The last playing words, so the fade-out still has them.
    val lastClick = remember { arrayOf<String?>("Click to pause") }
    if (playing) lastClick[0] = click

    Box(modifier) {
        // Arrives a beat late: the title is still gliding out of this corner.
        AnimatedVisibility(
            visible  = focused,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.67.dp, bottom = 6.67.dp),
            enter    = fadeIn(tween(250, delayMillis = 200)),
            exit     = fadeOut(tween(120))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.67.dp).paint(DpadTileIcon))
                Spacer(Modifier.width(4.67.dp))
                HintWord("Click to browse", 9.sp)
            }
        }

        AnimatedVisibility(
            visible  = browsing,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.67.dp, bottom = 6.67.dp),
            enter    = fadeIn(tween(250, delayMillis = 150)),
            exit     = fadeOut(tween(150))
        ) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Key(DpadLeftRightIcon, DIAL_SIZE.value, "Browse")
                Key(DpadTileIcon, 22.67f, "Click to play")
                Key(BackButtonIcon, 18f, "Exit")
            }
        }

        AnimatedVisibility(
            visible  = playing,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter    = fadeIn(tween(250)),
            exit     = fadeOut(tween(150))
        ) {
            Box(Modifier.fillMaxWidth().height(TRAILER_HINT_FADE_H).background(BANNER_FADE)) {
                Row(
                    modifier              = Modifier.align(Alignment.BottomEnd).padding(end = 10.67.dp, bottom = 6.67.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val c = lastClick[0]
                    if (c != null) Key(DpadTileIcon, 22.67f, c)
                    Key(BackButtonIcon, 18f, "Close")
                }
                // The countdown: a gold hairline along the bottom edge, as the
                // old bar had. A Painter, not a drawBehind lambda (R8 merges
                // app lambdas into livetv's method budget; TrendingInfoBanner).
                if (timer != null) {
                    Box(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.5.dp)
                            .paint(remember(timer) { CountdownLine(timer) })
                    )
                }
            }
        }
    }
}

@Composable
private fun Key(icon: Painter, sizeDp: Float, word: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(sizeDp.dp).paint(icon))
        Spacer(Modifier.width(3.33.dp))
        HintWord(word, 8.sp)
    }
}

/** The countdown hairline: gold from the left, as long as [timer] says. */
private class CountdownLine(private val timer: () -> Float) : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified
    override fun DrawScope.onDraw() {
        val f = timer().coerceIn(0f, 1f)
        if (f > 0f) drawRect(CENTRE_GOLD, size = Size(size.width * f, size.height))
    }
}
