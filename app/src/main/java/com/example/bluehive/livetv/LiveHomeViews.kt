package com.example.bluehive.livetv

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.bluehive.R
import com.example.bluehive.trendingComponents.BackButtonIcon
import com.example.bluehive.trendingComponents.DpadLeftRightIcon
import com.example.bluehive.trendingComponents.DpadTileIcon
import com.example.bluehive.utilities.AppTypography
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ─────────────────────────────────────────────────────────────────────────────
//  Layout 2, tweaked (the owner's pick, 2026-12-09): drawn at 1920 x 1080 px in
//  docs/mockups/live-tv-redesign/live-tv-layout2-tweaked.html, so every mockup
//  px is HALF a dp here (the TV is 960 x 540 dp).
// ─────────────────────────────────────────────────────────────────────────────

// Focus on the Live TV pages is white (owner, v796; was gold #F5B841).
internal val FOCUS_WHITE = Color.White
internal val PAGE_BLUE = Color(0xFF2644A6)
internal val INK = Color(0xFFDFE3EE)
internal val INK_DIM = Color(0xFF8B90A0)
private val INK_SUB = Color(0xFFAEB4C4)
internal val LIVE_RED = Color(0xFFC62828)

// Rail: always open, 175 dp (owner 2026-12-09: "Build 350 px" of
// live-tv-layout2-rail-narrower.html; it no longer tucks to icons)
private val RAIL_OPEN = 175.dp
private val RAIL_BG = Brush.verticalGradient(listOf(Color(0xFF0B0E20), Color(0x80060812)))
private val RAIL_EDGE = Color(0x12FFFFFF)
// Buttons: Broadcast (v796, live-tv-rail-broadcast-variations.html #7): capitals on
// a bar slanted 14 degrees, the button's colour as a slanted tag at its front.
private val RAIL_BUTTON_H = 32.dp
private val RAIL_BUTTON_GAP = 6.dp
private val RAIL_BUTTON_INSET = 4.dp
private val RAIL_TAG_W = 25.dp
private val RAIL_TAG_INSET = 3.dp
private val RAIL_GLYPH = 13.dp
private val RAIL_TEXT = 9.sp
private val RAIL_LABEL = Color(0xFF6F7590)
private val RAIL_BAR = Color(0x0DFFFFFF)
// The page you're on: grey (owner, v796; was blue).
private val RAIL_SELECTED = Brush.horizontalGradient(listOf(Color(0xFF4A4F60), Color(0xFF33374A)))
private val SLANT = GenericShape { size, _ ->
    val d = size.height / 2 * 0.2493f        // tan 14 degrees
    moveTo(d, 0f); lineTo(size.width + d, 0f); lineTo(size.width - d, size.height); lineTo(-d, size.height); close()
}
internal val RAIL_FOCUS_BG = Color(0xFF1C2040)
private val SEPARATOR = Color(0x12FFFFFF)

// Columns
private val COL_TOP = 52.dp
private val COLUMNS_LEFT = 193.dp
private val COLUMNS_GAP = 18.dp
private val PAGE_RIGHT = 32.dp
private val STAGE_RADIUS = 9.dp
internal val STAGE_BG = Color(0xFF0B0D16)
private val ROW_H = 42.dp
private val TILE_GAP = 5.dp
private val ROW_BG = Color(0xD912141B)
// v792 (live-tv-home-tile-focus.html): the tiles are 11 dp narrower, for a scroll bar.
private val TILE_CUT = 11.dp
private val TILES_H = ROW_H * LiveHome.TILES + TILE_GAP * (LiveHome.TILES - 1)
private val BAR_W = 4.dp
private val BAR_MIN = 14.dp
private val BAR_TRACK = Color(0x14FFFFFF)
private val BAR_THUMB = Color(0xBFFFFFFF)
private val BAR_THUMB_DIM = Color(0x59FFFFFF)
private val TILE_MARK = Color(0x59FFFFFF)
private const val SLIDE_MS = 140
private val THUMB_W = 48.dp
private val THUMB_H = 29.dp
private val VEIL_DIM = Color(0x8004060E)
private val VEIL_SOFT = Color(0x4D04060E)
private val CAPTION_FADE = Brush.verticalGradient(listOf(Color.Transparent, Color(0xF204060E)))
private val SEE_ALL_BG = Color(0xFF1A1D33)

private enum class Look { FOCUS, DIM, SOFT }

/** The whole home: the rail (always open), the two columns, the clock and the keys. */
@UnstableApi
@Composable
internal fun LiveHomePage(home: LiveHomeState, preview: LivePreview, nowS: Long) {
    val open = home.onRail
    val left = COLUMNS_LEFT
    val gap = COLUMNS_GAP
    val width = (960.dp - left - PAGE_RIGHT - gap) / 2
    for (i in 0..1) {
        val look = when {
            open -> Look.SOFT
            i == home.column -> Look.FOCUS
            else -> Look.DIM
        }
        HomeColumn(
            home.columnOf(i), home.cursorOf(i), home.firstOf(i), left + (width + gap) * i, width, look,
            seeAllFocused = !open && i == home.column && home.onSeeAll, preview, nowS,
        )
    }
    OpenRail(home.buttons, home.buttons.indexOfFirst { it.row == null }, if (open) home.railCursor else -1)
    HomeClock(nowS)
    HomeKeys(open, home.onSeeAll)
}

// ── Rail ────────────────────────────────────────────────────────────────────

@DrawableRes
private fun iconOf(icon: LiveHome.Icon): Int = when (icon) {
    LiveHome.Icon.HOME -> R.drawable.ic_live_rail_home
    LiveHome.Icon.ALL -> R.drawable.ic_live_rail_all
    LiveHome.Icon.RECENT -> R.drawable.ic_live_rail_recent
    LiveHome.Icon.MOVIES -> R.drawable.ic_live_rail_movies
    LiveHome.Icon.ENTERTAINMENT -> R.drawable.ic_live_rail_entertainment
    LiveHome.Icon.KIDS -> R.drawable.ic_live_rail_kids
    LiveHome.Icon.LOCAL -> R.drawable.ic_live_rail_local
}

/** The rail: [selected] is the page on screen (grey), [cursor] the remote's place (white edge; 0 = search, -1 = not on the rail). */
@Composable
internal fun OpenRail(buttons: List<LiveHome.Button>, selected: Int, cursor: Int) {
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.width(RAIL_OPEN).fillMaxHeight().background(RAIL_BG)
                .padding(start = 15.dp, end = 12.dp, top = 17.dp)
        ) {
            Brand()
            Spacer(Modifier.height(15.dp))
            SearchBox(focused = cursor == 0)
            Spacer(Modifier.height(14.dp))
            var group = -1
            buttons.forEachIndexed { i, b ->
                if (b.group != group) {
                    if (group >= 0) Box(Modifier.padding(start = 3.dp, end = 3.dp, top = 2.dp, bottom = 12.dp).fillMaxWidth().height(1.dp).background(SEPARATOR))
                    group = b.group
                    SpacedText(if (b.group == 0) "WATCH" else "CATEGORIES", 8.5.sp, RAIL_LABEL, AppTypography.interBold, 0.2.em,
                        Modifier.padding(start = 4.dp, bottom = 6.dp), italic = true)
                }
                RailButton(b, selected = i == selected, focused = cursor == i + 1)
                Spacer(Modifier.height(RAIL_BUTTON_GAP))
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(RAIL_EDGE))
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(Color(0xFFE23B3B), CircleShape))
        Spacer(Modifier.width(7.dp))
        SpacedText("LIVE TV", 15.sp, Color.White, AppTypography.interBold, 0.14.em)
    }
}

@Composable
private fun SearchBox(focused: Boolean) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(32.dp)
            .background(if (focused) RAIL_FOCUS_BG else Color(0xFF0E0F14), shape)
            .border(if (focused) 2.dp else 1.dp, if (focused) FOCUS_WHITE else Color(0xFF2A2D37), shape)
            .padding(horizontal = 7.dp),
    ) {
        Glyph(R.drawable.ic_live_rail_search, 13.dp, if (focused) Color.White else INK_DIM)
        Spacer(Modifier.width(5.dp))
        LiveText("Search channels", 11.sp, if (focused) Color.White else INK_DIM, AppTypography.interSemiBold)
    }
}

/** A Broadcast button: the slanted bar (grey for the page you're on, white-edged where the remote is) and its colour tag. */
@Composable
private fun RailButton(b: LiveHome.Button, selected: Boolean, focused: Boolean) {
    val bar = Modifier.fillMaxWidth().height(RAIL_BUTTON_H).padding(start = RAIL_BUTTON_INSET)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = when {
            focused -> bar.background(RAIL_FOCUS_BG, SLANT).border(2.dp, FOCUS_WHITE, SLANT)
            selected -> bar.background(RAIL_SELECTED, SLANT)
            else -> bar.background(RAIL_BAR, SLANT)
        }.padding(start = RAIL_TAG_INSET),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(RAIL_TAG_W).fillMaxHeight().background(Color(b.color), SLANT),
        ) {
            Glyph(iconOf(b.icon), RAIL_GLYPH, Color.White)
        }
        Spacer(Modifier.width(8.dp))
        SpacedText(b.label.uppercase(), RAIL_TEXT, if (selected || focused) Color.White else INK, AppTypography.interBold, 0.05.em)
    }
}

@Composable
private fun Glyph(@DrawableRes icon: Int, size: Dp, tint: Color) {
    Image(painterResource(icon), contentDescription = null, colorFilter = ColorFilter.tint(tint), modifier = Modifier.size(size))
}

// ── Columns ─────────────────────────────────────────────────────────────────

@UnstableApi
@Composable
private fun HomeColumn(
    col: LiveHome.Column, at: Int, first: Int, x: Dp, width: Dp, look: Look,
    seeAllFocused: Boolean, preview: LivePreview, nowS: Long,
) {
    if (col.items.isEmpty()) return
    Column(Modifier.offset(x, COL_TOP).width(width)) {
        ColumnHeader(col, nowS, seeAllFocused, look == Look.DIM)
        Spacer(Modifier.height(6.dp))
        col.items.getOrNull(at)?.let { Stage(it, width, look, preview, nowS) }
        Spacer(Modifier.height(9.dp))
        Row {
            Tiles(col.items, at, first, width - TILE_CUT, framed = look == Look.FOCUS && !seeAllFocused, look != Look.FOCUS, nowS)
            Spacer(Modifier.weight(1f))
            ScrollBar(first, col.items.size, look == Look.FOCUS)
        }
    }
}

/**
 * The 4 tiles from [first]: the gold frame on [at] when [framed], else a faint
 * outline there. A one-tile move of the window slides them (drawn from an
 * animated first, read only when placing: no recomposing per frame).
 */
@Composable
private fun Tiles(
    items: List<LiveTvData.Channel>, at: Int, first: Int, width: Dp, framed: Boolean, faded: Boolean, nowS: Long,
) {
    val shown = remember { Animatable(first.toFloat()) }
    // Where the last slide ended: only the tiles between it and [first] are drawn
    // (a still window draws its 4, not the 2 hidden past its edges).
    var settled by remember { mutableIntStateOf(first) }
    LaunchedEffect(first) {
        if (abs(first - shown.value) > 1.5f) shown.snapTo(first.toFloat())
        else shown.animateTo(first.toFloat(), tween(SLIDE_MS))
        settled = first
    }
    Box(Modifier.size(width, TILES_H).clipToBounds()) {
        for (i in minOf(first, settled)..maxOf(first, settled) + LiveHome.TILES - 1) {
            val item = items.getOrNull(i) ?: continue
            key(item.id) {
                ItemRow(
                    item, nowS, framed = framed && i == at, marked = !framed && i == at, faded,
                    Modifier.offset { IntOffset(0, ((i - shown.value) * (ROW_H + TILE_GAP).toPx()).roundToInt()) },
                )
            }
        }
    }
}

/** Where the tiles are in the whole list: a thin bar beside them. */
@Composable
private fun ScrollBar(first: Int, size: Int, bright: Boolean) {
    val tiles = LiveHome.TILES
    val thumb = maxOf(BAR_MIN, TILES_H * minOf(1f, tiles.toFloat() / maxOf(1, size)))
    val top by animateFloatAsState((TILES_H - thumb).value * first / maxOf(1, size - tiles), tween(SLIDE_MS), label = "bar")
    Box(Modifier.size(BAR_W, TILES_H).background(BAR_TRACK, RoundedCornerShape(2.dp))) {
        Box(
            Modifier.offset { IntOffset(0, top.dp.roundToPx()) }.size(BAR_W, thumb)
                .background(if (bright) BAR_THUMB else BAR_THUMB_DIM, RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun ColumnHeader(col: LiveHome.Column, nowS: Long, seeAllFocused: Boolean, dim: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(20.dp).fade(if (dim) 0.7f else 1f)) {
        Box(Modifier.size(6.dp).background(Color(col.color), CircleShape))
        Spacer(Modifier.width(6.dp))
        SpacedText(col.title.uppercase(), 12.sp, Color.White, AppTypography.interBold, 0.16.em)
        Spacer(Modifier.width(6.dp))
        LiveText(LiveHome.countLine(col.items, nowS), 10.sp, INK_DIM, AppTypography.interSemiBold, Modifier.weight(1f))
        if (col.seeAll != null) SeeAllPill(seeAllFocused)
    }
}

@Composable
private fun SeeAllPill(focused: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.height(18.dp)
            .background(if (focused) PAGE_BLUE else SEE_ALL_BG, CircleShape)
            .border(if (focused) 2.dp else 1.dp, if (focused) FOCUS_WHITE else Color(0x14FFFFFF), CircleShape)
            .padding(horizontal = 8.dp),
    ) {
        LiveText("See all ›", 10.sp, if (focused) Color.White else INK, AppTypography.interBold)
    }
}

/**
 * The big picture: the framed tile's live preview over its still, with its name.
 * Never focused (v792): the gold frame is on the tiles. While a channel tunes in,
 * its still shows the scan lines.
 */
@UnstableApi
@Composable
private fun Stage(item: LiveTvData.Channel, width: Dp, look: Look, preview: LivePreview, nowS: Long) {
    val shape = RoundedCornerShape(STAGE_RADIUS)
    val height = width * 9 / 16
    val edge = 1.dp
    Box(Modifier.size(width, height).clip(shape).background(STAGE_BG)) {
        // The video sits under everything (a SurfaceView ignores clipping, so it
        // is inset by the edge's width to keep its corners inside the frame).
        if (look == Look.FOCUS) PreviewVideo(preview, Modifier.fillMaxSize().padding(edge))
        if (look != Look.FOCUS || preview.showing != item.id) {
            Still(item, width, height)
            // Tuning looks right only for a channel that is coming (as on the channels page).
            if (look == Look.FOCUS && !item.off && item.start == 0L && preview.failed != item.id) {
                ScanSweep(height)
                LiveText("Tuning in…", 10.sp, INK, AppTypography.interSemiBold,
                    Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 10.dp)
                        .background(Color(0xB304060E), RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(CAPTION_FADE)
            .padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 8.dp)) {
            Column {
                LiveText(item.name, 23.sp, Color.White, AppTypography.asapCondensedBold)
                Spacer(Modifier.height(2.dp))
                LiveText(LiveHome.metaLine(item, nowS), 11.sp, INK, AppTypography.interSemiBold)
            }
        }
        StatusTag(item, nowS, Modifier.padding(start = 7.dp, top = 6.dp))
        when (look) {
            Look.DIM -> Box(Modifier.fillMaxSize().background(VEIL_DIM))
            Look.SOFT -> Box(Modifier.fillMaxSize().background(VEIL_SOFT))
            Look.FOCUS -> Unit
        }
        Box(Modifier.fillMaxSize().border(edge, Color(0x1AFFFFFF), shape))
    }
}

@UnstableApi
@Composable
internal fun PreviewVideo(preview: LivePreview, modifier: Modifier) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                isFocusable = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                player = preview.player()
            }
        },
        modifier = modifier,
    )
}

/** What the stage shows until (or instead of) the picture: a game's matchup picture, or the channel's stand-in logo. */
@Composable
internal fun Still(item: LiveTvData.Channel, width: Dp, height: Dp) {
    if (item.thumb.isNotEmpty()) {
        AsyncImage(model = item.thumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(width, height))
    } else {
        LogoTile(item, Modifier.size(width, height), (width.value / 7f).sp, square = true)
    }
}

/** A channel's stand-in logo: its short name on its row's colour (no logos from the server yet). */
@Composable
internal fun LogoTile(item: LiveTvData.Channel, modifier: Modifier, text: TextUnit, square: Boolean = false) {
    val brush = Brush.linearGradient(listOf(Color(item.rowColor), STAGE_BG))
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(brush, if (square) RoundedCornerShape(0.dp) else RoundedCornerShape(4.dp)),
    ) {
        LiveText(LiveHome.logoText(item.name), text, Color.White, AppTypography.asapCondensedBold)
    }
}

@Composable
internal fun StatusTag(item: LiveTvData.Channel, nowS: Long, modifier: Modifier) {
    if (item.start > 0 && LiveGames.upcoming(item, nowS)) {
        Box(modifier.background(Color(0xB8000000), RoundedCornerShape(3.dp)).padding(horizontal = 5.dp, vertical = 2.dp)) {
            LiveText(LiveGames.clock(item.start), 10.sp, Color.White, AppTypography.interBold)
        }
    } else {
        Box(modifier.background(LIVE_RED, RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
            SpacedText("LIVE", 10.sp, Color.White, AppTypography.interBold, 0.08.em)
        }
    }
}

/** A channel tile: white-edged when [framed] (the remote's place), a faint outline when [marked] (the other column's place). */
@Composable
private fun ItemRow(item: LiveTvData.Channel, nowS: Long, framed: Boolean, marked: Boolean, faded: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().height(ROW_H).fade(if (!faded) 1f else if (marked) 0.9f else 0.62f)
            .background(if (framed) RAIL_FOCUS_BG else ROW_BG, shape)
            .then(
                if (framed) Modifier.border(2.dp, FOCUS_WHITE, shape)
                else if (marked) Modifier.border(1.dp, TILE_MARK, shape) else Modifier
            )
            .padding(horizontal = 9.dp),
    ) {
        if (item.thumb.isNotEmpty()) {
            AsyncImage(model = item.thumb, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(THUMB_W, THUMB_H).clip(RoundedCornerShape(4.dp)))
        } else {
            LogoTile(item, Modifier.size(THUMB_W, THUMB_H), 10.sp)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            LiveText(item.name, 14.sp, Color.White, AppTypography.asapCondensedBold)
            Spacer(Modifier.height(1.dp))
            LiveText(LiveHome.metaLine(item, nowS), 9.5.sp, INK_SUB, AppTypography.interSemiBold)
        }
        Spacer(Modifier.width(8.dp))
        StatusTag(item, nowS, Modifier)
    }
}

/**
 * Faded without an offscreen layer (v793): each draw is dimmed on its own, where
 * alpha() gives every faded tile its own buffer on frames the page animates (the
 * stage's scan lines). No measurable change on the AFTKA (2026-12-09, a TV under
 * memory pressure); kept as the cheaper of the two.
 */
private fun Modifier.fade(alpha: Float): Modifier =
    if (alpha >= 1f) this else graphicsLayer { this.alpha = alpha; compositingStrategy = CompositingStrategy.ModulateAlpha }

// ── Clock and keys ──────────────────────────────────────────────────────────

private val CLOCK_TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val CLOCK_DATE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)

@Composable
internal fun HomeClock(nowS: Long) {
    val now = Instant.ofEpochSecond(nowS).atZone(ZoneId.systemDefault())
    Box(Modifier.fillMaxSize().padding(top = 13.dp, end = PAGE_RIGHT), contentAlignment = Alignment.TopEnd) {
        Column(horizontalAlignment = Alignment.End) {
            LiveText(now.format(CLOCK_TIME), 17.sp, Color(0xFFE6E8F0), AppTypography.interSemiBold)
            LiveText(now.format(CLOCK_DATE), 10.sp, INK_DIM, AppTypography.interSemiBold)
        }
    }
}

@Composable
private fun HomeKeys(onRail: Boolean, onSeeAll: Boolean) {
    Box(Modifier.fillMaxSize().padding(bottom = 13.dp, end = PAGE_RIGHT), contentAlignment = Alignment.BottomEnd) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Key(DpadLeftRightIcon, 23.dp, "Move", turned = true)
            if (onRail) {
                Key(DpadTileIcon, 23.dp, "Click to open")
                Key(DpadLeftRightIcon, 23.dp, "To the games")
                Key(BackButtonIcon, 18.dp, "Exit")
            } else {
                Key(DpadLeftRightIcon, 23.dp, "Sports / News / Buttons")
                Key(DpadTileIcon, 23.dp, if (onSeeAll) "Click to see all" else "Click to watch")
                Key(BackButtonIcon, 18.dp, "Buttons")
            }
        }
    }
}

@Composable
internal fun Key(icon: Painter, size: Dp, word: String, turned: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(size).then(if (turned) Modifier.rotate(90f) else Modifier).paint(icon))
        Spacer(Modifier.width(5.dp))
        LiveText(word, 12.sp, Color.White, AppTypography.interBold)
    }
}

@Composable
internal fun SpacedText(
    text: String, size: TextUnit, color: Color, family: FontFamily, spacing: TextUnit, modifier: Modifier = Modifier,
    italic: Boolean = false,
) {
    Text(
        text = text, color = color, fontSize = size, fontFamily = family, letterSpacing = spacing, maxLines = 1,
        fontStyle = if (italic) FontStyle.Italic else null,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        modifier = modifier,
    )
}
