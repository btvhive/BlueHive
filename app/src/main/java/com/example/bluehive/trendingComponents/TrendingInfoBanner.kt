package com.example.bluehive.trendingComponents

// ─────────────────────────────────────────────────────────────────────────────
//  The Highest Trending Content panel's remote hints: design 10H·1, "Big title
//  + D-pad tile", the owner's pick from docs/mockups/trending-hints (2026-12-04).
//
//  A TV-box "Info" banner: a dark fade across the bottom of the picture.
//
//    focused    TRENDING NOW / 18 titles                [D-pad] Click to browse
//    entered    TRENDING #1 OF 18
//               The Man with the Bag  [◀▶ dial] Browse  [D-pad] Click to open  (↩) Exit
//               + the edge arrows (PanelHints.kt). No clock (owner, v772); no
//               "Movie · PG" line, lit left/right dial, round Exit (v775).
//
//  The D-pad tile is the owner's chosen icon: a dark rounded tile, a dark ring
//  with four small grey arrows, and a gold centre -- "this is the button".
//
//  Sizes are the mock-up's, which was drawn at 1 dp = 1.5 px. Replaces the
//  pulsing "Click to browse" chip and the gold-edged bar on this panel only;
//  Latest Trailers keeps PanelHintLayer's chip and bar.
// ─────────────────────────────────────────────────────────────────────────────

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.draw.paint
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.bluehive.api.TrendingItem
import com.example.bluehive.utilities.AppTypography

// The mock-up's colours.
private val BANNER_DARK  = Color(0xF504060E)   // rgba(4,6,14,.96)
private val EYEBROW_GOLD = Color(0xFFFFD66B)

// The Browse dial: its ring was 17 dp inside a 22.67 dp tile; since v777 it
// has no tile and 26 dp of ring (owner: bigger, clearer). Click to open keeps
// its tile at 22.67 dp.
internal val DIAL_SIZE = 24.dp   // 26 dp in v777-v778; owner: "very slightly smaller" (v779)

// Clear at the top, solid from 42% down (CSS: linear-gradient(transparent, dark 42%)).
internal val BANNER_FADE = Brush.verticalGradient(
    0f to Color.Transparent, 0.42f to BANNER_DARK, 1f to BANNER_DARK
)

/**
 * The banner over the trending picture. Sized by the caller to exactly the
 * picture; takes no focus and consumes no keys.
 *
 * @param focused  the panel has focus but is not entered
 * @param selected the panel is entered (LEFT/RIGHT browse)
 * @param index    0-based position of the title being shown
 */
@Composable
internal fun TrendingInfoBanner(
    focused: Boolean,
    selected: Boolean,
    total: Int,
    index: Int,
    item: TrendingItem?,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        AnimatedVisibility(
            visible  = focused,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter    = fadeIn(tween(250)),
            exit     = fadeOut(tween(150))
        ) {
            Banner(height = 52.dp) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("TRENDING NOW")
                    Text(
                        text       = if (total == 1) "1 title" else "$total titles",
                        color      = Color.White,
                        fontFamily = AppTypography.interBold,
                        fontSize   = 13.33.sp,
                        maxLines   = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.67.dp).paint(DpadTileIcon))
                    Spacer(Modifier.width(4.67.dp))
                    HintWord("Click to browse", 9.sp)
                }
            }
        }

        AnimatedVisibility(
            visible  = selected,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter    = fadeIn(tween(250)),
            exit     = fadeOut(tween(150))
        ) {
            // No "Movie · PG" line under the title (owner, v775): the eyebrow
            // and title sit at the bottom, level with the keys. The banner
            // grows with the title, so a title that wraps to two lines keeps
            // its first line on the solid part of the fade.
            FitBanner(minHeight = 52.dp) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Eyebrow("TRENDING #${index + 1} OF $total")
                    val title = item?.title.orEmpty()
                    Text(
                        text       = title,
                        color      = Color.White,
                        fontFamily = AppTypography.interBold,
                        fontSize   = titleSize(title.length),
                        lineHeight = 1.15.em,
                        maxLines   = 2,
                        overflow   = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(DIAL_SIZE).paint(DpadLeftRightIcon))
                        Spacer(Modifier.width(3.33.dp))
                        HintWord("Browse", 8.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.67.dp).paint(DpadTileIcon))
                        Spacer(Modifier.width(3.33.dp))
                        HintWord("Click to open", 8.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).paint(BackButtonIcon))
                        Spacer(Modifier.width(3.33.dp))
                        HintWord("Exit", 8.sp)
                    }
                }
            }
        }
    }
}

/**
 * The title's size, in fixed steps by its length (owner, v772): up to 20
 * characters at the mock-up's full 14.67 sp, longer titles a step smaller, so
 * they fit instead of being cut.
 *
 * Measured on the onn box (v773, "The Hunger Games: Sunrise on the Reaping"):
 * the title has ~195 dp beside the keys and Inter Bold runs ~0.55 em a
 * character, so one line holds about 24 characters at 14.67 sp, 28 at 12.5 sp
 * and 32 at 11 sp. Longer titles wrap to a second line at 11 sp rather than
 * shrinking further (9.5 sp still cut that 40-character title, and smaller is
 * hard to read from the sofa). v775's bigger Browse dial and round Exit took
 * ~18 dp of that room, so a 26-28 character title may now wrap too.
 */
private fun titleSize(length: Int): TextUnit = when {   // each step 2 sp smaller since v776 (owner)
    length <= 20 -> 12.67.sp
    length <= 28 -> 10.5.sp
    else         -> 9.sp
}

/**
 * Like [Banner], but as tall as its content needs (at least [minHeight]), with
 * a clear band on top so the fade starts above the eyebrow.
 */
@Composable
private fun FitBanner(minHeight: Dp, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(BANNER_FADE)
            .padding(start = 10.67.dp, end = 10.67.dp, top = 24.dp, bottom = 6.67.dp),
        verticalAlignment = Alignment.Bottom,
        content           = content
    )
}

/** The dark fade across the bottom, its content in a row along the bottom edge. */
@Composable
private fun Banner(height: Dp, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().height(height).background(BANNER_FADE)) {
        Row(
            modifier          = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 10.67.dp, end = 10.67.dp, bottom = 6.67.dp),
            verticalAlignment = Alignment.Bottom,
            content           = content
        )
    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(
        text          = text,
        color         = EYEBROW_GOLD,
        fontFamily    = AppTypography.interSemiBold,
        fontSize      = 7.sp,
        letterSpacing = 0.12.em,
        maxLines      = 1
    )
}

@Composable
internal fun HintWord(text: String, size: TextUnit) {
    Text(text = text, color = Color.White, fontFamily = AppTypography.interBold, fontSize = size, maxLines = 1)
}

// ── Drawn icons (the mock-up's SVGs) ─────────────────────────────────────────

private val TILE_FILL   = Color(0xD108080C)   // rgba(8,8,12,.82)
private val TILE_EDGE   = Color(0x1FFFFFFF)   // 12% white
private val RING_FILL   = Color(0xFF16171D)
private val RING_EDGE   = Color(0xFF4A4D5A)
private val ARROW_GREY  = Color(0xFF7D808C)
internal val CENTRE_GOLD = Color(0xFFF5B841)
private val CENTRE_EDGE = Color(0xFFFFE08A)

// THE ICONS ARE PAINTER OBJECTS, NOT Canvas { } LAMBDAS. R8 merges every
// one-argument lambda in the app into a single class with one big invoke
// switch, which lands in livetv's method-size budget (checkMethodSizes); the
// three draw lambdas these replaced pushed it 82 units over (v771 build).

/**
 * The owner's D-pad tile (2026-12-04): a dark rounded tile, a dark ring, four
 * small grey arrows and a gold centre. Drawn from the mock-up's 48-unit SVG.
 */
internal object DpadTileIcon : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified
    override fun DrawScope.onDraw() {
        val k = size.minDimension / 48f
        drawRoundRect(TILE_FILL, Offset(1f * k, 1f * k), Size(46f * k, 46f * k), CornerRadius(11f * k))
        drawRoundRect(TILE_EDGE, Offset(1f * k, 1f * k), Size(46f * k, 46f * k), CornerRadius(11f * k), style = Stroke(1f * k))
        drawRing(k)
        val arrows = Path().apply {
            moveTo(24f * k, 8.5f * k);  lineTo(21f * k, 11.5f * k); lineTo(27f * k, 11.5f * k); close()   // up
            moveTo(24f * k, 39.5f * k); lineTo(21f * k, 36.5f * k); lineTo(27f * k, 36.5f * k); close()   // down
            moveTo(8.5f * k, 24f * k);  lineTo(11.5f * k, 21f * k); lineTo(11.5f * k, 27f * k); close()   // left
            moveTo(39.5f * k, 24f * k); lineTo(36.5f * k, 21f * k); lineTo(36.5f * k, 27f * k); close()   // right
        }
        drawPath(arrows, ARROW_GREY)
        val c = Offset(24f * k, 24f * k)
        drawCircle(CENTRE_GOLD, 8f * k, c)
        drawCircle(CENTRE_EDGE, 8f * k, c, style = Stroke(1f * k))
    }
}

/**
 * The same tile for Browse: design B "Pressed halves" (owner, v776, from
 * docs/mockups/trending-hints/browse-key-designs.html). The dial's left and
 * right quarters are solid gold with dark arrows, as if they're the parts to
 * press; up and down stay dark, and so does the centre.
 */
internal object DpadLeftRightIcon : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified
    override fun DrawScope.onDraw() {
        // No square tile behind the Browse dial since v777 (owner; Click to open keeps its tile).
        val k = size.minDimension / DIAL_SPAN
        translate(-DIAL_INSET * k, -DIAL_INSET * k) {
            drawRing(k)
            val outer = Rect(6f * k, 6f * k, 42f * k, 42f * k)     // r 18
            val inner = Rect(15f * k, 15f * k, 33f * k, 33f * k)   // r 9
            val halves = Path().apply {
                arcTo(outer, 225f, -90f, true)                      // left quarter
                lineTo(17.64f * k, 30.36f * k)
                arcTo(inner, 135f, 90f, false)
                close()
                arcTo(outer, -45f, 90f, true)                       // right quarter
                lineTo(30.36f * k, 30.36f * k)
                arcTo(inner, 45f, -90f, false)
                close()
            }
            drawPath(halves, CENTRE_GOLD)
            val arrows = Path().apply {
                moveTo(9.5f * k, 24f * k);  lineTo(14.5f * k, 20f * k); lineTo(14.5f * k, 28f * k); close()   // left
                moveTo(38.5f * k, 24f * k); lineTo(33.5f * k, 20f * k); lineTo(33.5f * k, 28f * k); close()   // right
            }
            drawPath(arrows, PRESSED_ARROW)
            val dim = Path().apply {
                moveTo(24f * k, 8.5f * k);  lineTo(21.5f * k, 11f * k); lineTo(26.5f * k, 11f * k); close()   // up
                moveTo(24f * k, 39.5f * k); lineTo(21.5f * k, 37f * k); lineTo(26.5f * k, 37f * k); close()   // down
            }
            drawPath(dim, DIM_ARROW)
            val c = Offset(24f * k, 24f * k)
            drawCircle(RING_FILL, 7f * k, c)
            drawCircle(RING_EDGE, 7f * k, c, style = Stroke(1f * k))
        }
    }
}

private val PRESSED_ARROW = Color(0xFF1A1206)
private val DIM_ARROW     = Color(0xFF3A3C46)

// The dial is drawn on the mock-up's 48-unit grid, but only its ring (r 18 at
// 24,24 plus half its 1.4 stroke, so 5.3..42.7) is shown, filling the box.
private const val DIAL_INSET = 5.3f
private const val DIAL_SPAN  = 37.4f

/** The dial's ring, on the 48-unit grid. */
private fun DrawScope.drawRing(k: Float) {
    val c = Offset(24f * k, 24f * k)
    drawCircle(RING_FILL, 18f * k, c)
    drawCircle(RING_EDGE, 18f * k, c, style = Stroke(1.4f * k))
}

/**
 * The curved Back arrow in gold on a round dark button (owner, v775), the
 * ring in the D-pad tile's colours. The arrow is the mock-up's 24-unit icon,
 * drawn at 58% inside a 24-unit circle.
 */
internal object BackButtonIcon : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified
    override fun DrawScope.onDraw() {
        val r = size.minDimension / 2f
        val c = Offset(r, r)
        drawCircle(TILE_FILL, r, c)
        drawCircle(RING_FILL, r * 0.88f, c)
        drawCircle(RING_EDGE, r * 0.88f, c, style = Stroke(r * 0.1f))
        val k = size.minDimension * 0.58f / 24f
        val o = size.minDimension * 0.21f   // centres the 24-unit arrow
        val p = Path().apply {
            moveTo(o + 9f * k, o + 4f * k); lineTo(o + 4f * k, o + 9f * k); lineTo(o + 9f * k, o + 14f * k)
            moveTo(o + 4f * k, o + 9f * k); lineTo(o + 14f * k, o + 9f * k)
            arcTo(Rect(o + 8f * k, o + 9f * k, o + 20f * k, o + 21f * k), -90f, 180f, false)
            lineTo(o + 12f * k, o + 21f * k)
        }
        drawPath(p, EYEBROW_GOLD, style = Stroke(2.8f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
