package com.example.bluehive.utilities

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * THE GLOW SCROLL BAR (owner's mock-up design 4, docs/mockups/shelf-scrollbar).
 *   v817  Home shelves: track + light-blue thumb with a blue glow, slides 0.2 s.
 *   v818  thumb 10 -> 4 dp, glow halved, row ticks removed ("way too fat").
 *   v819  thumb length = track / rows (min 24 dp).
 *   v820  END BUMP: Down on the last row nudges the thumb 6 dp past the end and
 *         springs it back. And the same bar on Favorites, Themed Content (rows
 *         and a theme's grid) and the Media Catalog (GridScrollBar).
 *
 * NO BLUR: the glow is three painted round-rects of falling alpha -- a live blur
 * under a moving thumb costs frames on the AFTMM stick. Positions are read inside
 * the draw lambdas, so scrolling redraws the bar, it never recomposes it.
 * Never focusable: it only shows where you are. Callers place it BEFORE their
 * overlays (Leave / Remove questions) so those cover it.
 */
private val TRACK = Color.White.copy(alpha = 0.14f)
private val THUMB = Color(0xFFAABEFF)
private val GLOW = Color(0xFF4060E6)
private val BAR_W = 24.dp
private val BUMP = 6.dp
private val MIN_THUMB = 24.dp
/** Presses closer together than this are one press: a held key bumps once. */
private const val HOLD_MS = 600L

/** [pos] 0 = top, 1 = bottom; [thumbFrac] the thumb's share of the track; [bumpPx] pushes it down. */
private fun DrawScope.drawGlowBar(pos: Float, thumbFrac: Float, bumpPx: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    val cx = size.width / 2
    val trackW = 2.dp.toPx()
    val thumbW = 4.dp.toPx()
    val thumbLen = maxOf(size.height * thumbFrac.coerceIn(0f, 1f), MIN_THUMB.toPx()).coerceAtMost(size.height)
    val y0 = (size.height - thumbLen) * pos.coerceIn(0f, 1f) + bumpPx

    drawRoundRect(TRACK, Offset(cx - trackW / 2, 0f), Size(trackW, size.height),
        CornerRadius(trackW / 2), alpha = alpha)
    for (k in 3 downTo 1) {                               // the glow, widest and faintest first
        val g = k * 1.5.dp.toPx()
        drawRoundRect(GLOW, Offset(cx - thumbW / 2 - g, y0 - g),
            Size(thumbW + 2 * g, thumbLen + 2 * g), CornerRadius(thumbW / 2 + g), alpha = 0.16f * alpha)
    }
    drawRoundRect(THUMB, Offset(cx - thumbW / 2, y0), Size(thumbW, thumbLen),
        CornerRadius(thumbW / 2), alpha = alpha)
}

/**
 * The end bump: when [bump] reads a new value, 0 -> 1 in 90 ms, then a soft spring
 * back to 0. ONE BUMP PER PRESS: a held key repeats every ~50 ms after ~0.5 s, and
 * any change less than HOLD_MS after the last one is part of the same press, so
 * holding Down at the end bumps once instead of pulsing. The bump plays in its own
 * coroutine, so the timing is taken when each press comes, not when the last
 * bump ends. The first value is not a bump. A LAMBDA, read only here: passing the
 * count itself would recompose the caller (all of Home's row stack, or the
 * 1,600-line catalog) on every bump.
 */
@Composable
private fun rememberBump(bump: () -> Int): Animatable<Float, AnimationVector1D> {
    val a = remember { Animatable(0f) }
    val latest by rememberUpdatedState(bump)
    LaunchedEffect(a) {
        var lastPress = 0L
        var playing: Job? = null
        snapshotFlow { latest() }.drop(1).collect {
            val now = SystemClock.uptimeMillis()
            val fresh = now - lastPress > HOLD_MS
            lastPress = now
            if (fresh && playing?.isActive != true) {
                playing = launch {
                    a.animateTo(1f, tween(90))
                    a.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 700f))
                }
            }
        }
    }
    return a
}

/**
 * Home's shelves and the Themed Content rows: [count] rows, [index] focused.
 * Increment [bump] when Down is pressed on the last row.
 */
@Composable
fun ShelfScrollBar(
    count: Int,
    index: Int,
    modifier: Modifier = Modifier,
    length: Dp = 232.dp,
    bump: () -> Int = { 0 },
) {
    if (count < 2) return
    val target = index.coerceIn(0, count - 1).toFloat() / (count - 1)
    val pos by animateFloatAsState(target, tween(200), label = "shelfScroll")
    val b = rememberBump(bump)
    Canvas(modifier.size(BAR_W, length)) {
        drawGlowBar(pos, 1f / count, b.value * BUMP.toPx(), 1f)
    }
}

/**
 * A LazyVerticalGrid's bar (Favorites, Media Catalog, a theme's grid). Follows the
 * grid's own scrolling (already a slide on these pages), the thumb sized by how
 * much of the grid is on screen. Draws nothing when the grid cannot scroll.
 * [alpha] follows the grid's own dimming (a dropdown open over it).
 */
@Composable
fun GridScrollBar(
    state: LazyGridState,
    columns: Int,
    modifier: Modifier = Modifier,
    length: Dp,
    bump: () -> Int = { 0 },
    alpha: () -> Float = { 1f },
) {
    val b = rememberBump(bump)
    Canvas(modifier.size(BAR_W, length)) {
        val m = gridMetrics(state, columns) ?: return@Canvas
        drawGlowBar(m.first, m.second, b.value * BUMP.toPx(), alpha())
    }
}

/** (position 0..1, thumb share 0..1), or null when the grid cannot scroll. */
private fun gridMetrics(state: LazyGridState, columns: Int): Pair<Float, Float>? {
    val fwd = state.canScrollForward
    val back = state.canScrollBackward
    if (!fwd && !back) return null
    val info = state.layoutInfo
    val vis = info.visibleItemsInfo
    if (vis.isEmpty() || columns < 1 || info.totalItemsCount == 0) return null
    val rows = (info.totalItemsCount + columns - 1) / columns
    val first = vis.first()
    val last = vis.last()
    // Row pitch from two visible rows (cards and gaps as laid out), else one card + the gap.
    val pitch = if (last.row > first.row) (last.offset.y - first.offset.y).toFloat() / (last.row - first.row)
                else (first.size.height + info.mainAxisItemSpacing).toFloat()
    if (pitch <= 0f) return null
    val viewport = info.viewportSize.height.toFloat()
    val content = rows * pitch + info.beforeContentPadding + info.afterContentPadding
    val thumb = (viewport / content).coerceIn(0f, 1f)
    val pos = when {
        !back -> 0f
        !fwd -> 1f
        else -> ((state.firstVisibleItemIndex / columns) * pitch + state.firstVisibleItemScrollOffset) /
                (content - viewport).coerceAtLeast(1f)
    }
    return pos.coerceIn(0f, 1f) to thumb
}
