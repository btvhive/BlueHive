package com.example.bluehive.livetv

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import com.example.bluehive.trendingComponents.BackButtonIcon
import com.example.bluehive.trendingComponents.DpadLeftRightIcon
import com.example.bluehive.trendingComponents.DpadTileIcon
import com.example.bluehive.utilities.AppTypography

// ─────────────────────────────────────────────────────────────────────────────
//  The channels page, A3 (the owner's pick, 2026-12-09): drawn at 1920 x 1080 px
//  in docs/mockups/live-tv-redesign/live-tv-channels-page-a3.html, so every
//  mockup px is HALF a dp. The rail stays (the page's button in blue); folder
//  tabs on a blue rule; the channel list; the focused channel playing muted.
// ─────────────────────────────────────────────────────────────────────────────

private val CH_LEFT = 193.dp                 // 386 px: rail 350 + 36
private val CH_RIGHT = 928.dp                // 1856 px
private val TITLE_TOP = 19.dp
private val TABS_TOP = 78.dp                 // 156 px
private val TABS_H = 32.dp
private val TAB_H = 26.dp
private val TAB_OPEN_H = 30.dp
private val TAB_RULE = 2.dp
private val TAB_GAP = 3.dp
private val TAB_PAD = 11.dp
private val TAB_SHAPE = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)
private val TAB_BG = Color(0xFF12141F)
private val TAB_EDGE = Color(0x0FFFFFFF)
private val TAB_INK = Color(0xFF9AA0B4)
private val TAB_COUNT = Color(0xFF5D6276)
private val TAB_COUNT_ON = Color(0xFFC7D2FE)
private val LIST_Y = 128.dp                  // 256 px
private val LIST_W = 395.dp                  // 790 px
private val LINE_H = 38.dp                   // 76 px
private val LINE_GAP = 4.dp
private const val LINES = 8
private val LINE_SHAPE = RoundedCornerShape(7.dp)
private val LINE_BG = Color(0xD912141B)
private val RING = 2.dp
private val NUM_INK = Color(0xFF7D8296)
private val NUM_INK_ON = Color(0xFFDFE6FF)
private val NAME_INK_OFF = Color(0xFF7D8496)
private val DOT_LIVE = Color(0xFFEF4444)
private val DOT_OFF = Color(0xFF6B7080)
private val ASIDE_X = 608.dp                 // 1216 px
private val ASIDE_W = 320.dp                 // 640 px
private val META_INK = Color(0xFFCFD3E0)
private val LIVE_INK = Color(0xFFFF6B6B)
// The preview's "tuning" look (scan lines, live-tv-preview-loading-animations.html):
// faint lines, a bright band rolling down every 1.5 s, the picture fading in over it.
private val SCAN_BG = Color(0xFF10131F)
private val SCAN_LINE = Color(0x0FFFFFFF)
private val SCAN_BAND = 44.dp
private val SCAN_GLOW = Color(0x7378AAFF)
private const val SCAN_ROLL_MS = 1_500
private const val PICTURE_FADE_MS = 400
private val STATE_H = 30.dp
private const val LINE_TYPE = "line"
private const val STATES_LIST = "states"
private val STATE_BG = Color(0x2E7CB342)
private val STATE_EDGE = Color(0x997CB342)
private val STATE_INK = Color(0xFFCDEBA6)

@UnstableApi
@Composable
internal fun LiveChannelsPage(page: LiveTvPageState, preview: LivePreview) {
    val tabs = page.tabs
    val row = tabs.getOrNull(page.tab) ?: return
    val buttons = page.home.buttons
    val lit = LiveHome.railSelection(buttons, row.name)
    val button = buttons.getOrNull(lit)
    val all = remember(tabs) { LiveHome.allCount(tabs) }
    val count = if (button == null || button.icon == LiveHome.Icon.ALL) all else row.channels.size
    OpenRail(buttons, lit, cursor = -1)
    HomeClock(page.nowS)
    PageTitle(button?.label ?: "All channels", LiveHome.channelsLabel(count))
    FolderTabs(tabs, page.tab)
    val local = row.name == LocalNews.ROW
    val top = if (local) LIST_Y + STATE_H + 8.dp else LIST_Y
    val lines = if (local) LINES - 1 else LINES
    if (local) StateLine(page.localState, page.onPill && !page.picking)
    when {
        page.picking -> {
            StateChoices(page.choices, page.pickCursor, top, lines)
            page.choices.getOrNull(page.pickCursor)?.let {
                InfoAside(it.name, "${LocalNews.ROW} · ${LocalNews.stationsLabel(it.stations)}", LocalNews.examples(it), "Click to choose")
            }
        }
        local && row.channels.isEmpty() -> {
            LiveText("Pick your state to see its local stations", 12.sp, INK_DIM, AppTypography.interSemiBold,
                Modifier.offset(CH_LEFT + 8.dp, top + 8.dp))
            InfoAside("Pick your state", "${LocalNews.ROW} · ${LiveTvData.stateChoices().size} states",
                "Local news for where you live", "Click to choose")
        }
        else -> {
            ChannelLines(row, page.focused, !page.onPill, top, lines, page.nowS)
            if (page.onPill) {
                InfoAside(page.localState?.let { LocalNews.stateName(it) } ?: "Pick your state",
                    "${LocalNews.ROW} · ${LocalNews.stationsLabel(row.channels.size)}", "Your state, kept on this TV", "Click to change")
            } else {
                row.channels.getOrNull(page.focused)?.let { ChannelAside(it, page.focused, row, preview, page.nowS) }
            }
        }
    }
    ChannelsKeys(page.picking, page.onPill)
}

@Composable
private fun PageTitle(title: String, count: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.offset(CH_LEFT, TITLE_TOP).height(20.dp)) {
        Box(Modifier.size(7.dp).background(Color(0xFF2563EB), CircleShape))
        Spacer(Modifier.width(7.dp))
        SpacedText(title.uppercase(), 15.sp, Color.White, AppTypography.interBold, 0.16.em)
        Spacer(Modifier.width(7.dp))
        LiveText(count, 11.sp, INK_DIM, AppTypography.interSemiBold)
    }
}

// ── Folder tabs ─────────────────────────────────────────────────────────────

@Composable
private fun FolderTabs(tabs: List<LiveTvData.Row>, open: Int) {
    val state = rememberLazyListState()
    LaunchedEffect(open) { state.animateScrollToItem((open - 1).coerceAtLeast(0)) }
    Box(Modifier.offset(CH_LEFT, TABS_TOP).size(CH_RIGHT - CH_LEFT, TABS_H)) {
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(TAB_RULE).background(PAGE_BLUE))
        LazyRow(
            state = state,
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.spacedBy(TAB_GAP),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxSize().padding(bottom = TAB_RULE),
        ) {
            itemsIndexed(tabs, key = { _, r -> r.name }) { i, r -> FolderTab(r, i == open) }
        }
    }
}

@Composable
private fun FolderTab(row: LiveTvData.Row, on: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(if (on) TAB_OPEN_H else TAB_H)
            .background(if (on) PAGE_BLUE else TAB_BG, TAB_SHAPE)
            .then(if (on) Modifier else Modifier.border(1.dp, TAB_EDGE, TAB_SHAPE))
            .padding(horizontal = TAB_PAD),
    ) {
        LiveText(row.name, 11.sp, if (on) Color.White else TAB_INK, AppTypography.interSemiBold)
        Spacer(Modifier.width(4.dp))
        LiveText(row.channels.size.toString(), 8.5.sp, if (on) TAB_COUNT_ON else TAB_COUNT, AppTypography.interSemiBold)
    }
}

// ── Channel list ────────────────────────────────────────────────────────────

/** The focus ring (white since v796), drawn OUTSIDE the line (the list leaves room for it). */
private fun Modifier.focusRing2(show: Boolean): Modifier = if (!show) this else drawBehind {
    val r = RING.toPx()
    drawRoundRect(
        color = FOCUS_WHITE,
        topLeft = Offset(-r, -r),
        size = Size(size.width + 2 * r, size.height + 2 * r),
        cornerRadius = CornerRadius(7.dp.toPx() + r),
    )
}

/**
 * The list keeps its LazyColumn across tabs, so a new tab's lines REUSE the old
 * lines' compositions (v790: a key(tab) around it rebuilt the whole list, a
 * ~65 ms freeze on every tab change). [list] names what is shown: a new one
 * starts its own scroll at the place that shows [focused].
 */
@Composable
private fun ListFrame(
    list: Any,
    top: Dp,
    lines: Int,
    focused: Int,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val state = remember(list) { LazyListState(keepInView(focused, 0, 0, lines) ?: 0) }
    LaunchedEffect(state, focused) {
        keepInView(focused, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset, lines)?.let { state.scrollToItem(it) }
    }
    LazyColumn(
        state = state,
        userScrollEnabled = false,
        verticalArrangement = Arrangement.spacedBy(LINE_GAP),
        contentPadding = PaddingValues(RING),
        modifier = Modifier
            .offset(CH_LEFT - RING, top - RING)
            .size(LIST_W + RING * 2, LINE_H * lines + LINE_GAP * (lines - 1) + RING * 2),
        content = content,
    )
}

@Composable
private fun ChannelLines(row: LiveTvData.Row, focused: Int, showFocus: Boolean, top: Dp, lines: Int, nowS: Long) {
    // On All and Recently watched the category is worth saying; in a category it is the tab.
    val mixed = row.name == LiveTvData.RECENT_ROW
    ListFrame(row.name, top, lines, focused) {
        itemsIndexed(row.channels, key = { _, c -> c.id }, contentType = { _, _ -> LINE_TYPE }) { i, c ->
            ChannelLine(c, showFocus && i == focused, mixed, nowS)
        }
    }
}

@Composable
private fun LineFrame(focused: Boolean, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(LINE_H)
            .focusRing2(focused)
            .background(if (focused) RAIL_FOCUS_BG else LINE_BG, LINE_SHAPE)
            .padding(start = 8.dp, end = 10.dp),
        content = content,
    )
}

@Composable
private fun ChannelLine(c: LiveTvData.Channel, focused: Boolean, mixed: Boolean, nowS: Long) {
    val game = c.start > 0
    LineFrame(focused) {
        Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterEnd) {
            LiveText(if (game) "" else c.number.toString(), 11.sp, if (focused) NUM_INK_ON else NUM_INK, AppTypography.interSemiBold)
        }
        Spacer(Modifier.width(9.dp))
        LogoTile(c, Modifier.size(48.dp, 28.dp), 9.5.sp)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            LiveText(c.name, 14.sp, if (c.off && !focused) NAME_INK_OFF else Color.White, AppTypography.asapCondensedBold)
            val country = LiveHome.countryName(c.flag)
            val sub = when {
                game -> LiveHome.metaLine(c, nowS)
                mixed -> listOf(c.row, country).filter { it.isNotEmpty() }.joinToString(" · ")
                else -> country
            }
            if (sub.isNotEmpty()) LiveText(sub, 9.sp, INK_DIM, AppTypography.interSemiBold)
        }
        if (game) {
            StatusTag(c, nowS, Modifier)
        } else {
            if (c.quality.isNotEmpty()) QualityTag(c.quality)
            Spacer(Modifier.width(9.dp))
            Box(Modifier.size(6.dp).background(if (c.off) DOT_OFF else DOT_LIVE, CircleShape))
        }
    }
}

@Composable
private fun QualityTag(q: String) {
    val uhd = q.equals("UHD", ignoreCase = true) || q.equals("4K", ignoreCase = true)
    Box(
        Modifier.background(if (uhd) Color(0xFF3B2F0C) else Color(0x1AFFFFFF), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        LiveText(q, 9.sp, if (uhd) Color(0xFFFFD66B) else Color(0xFFDFE3EE), AppTypography.interBold)
    }
}

// ── Right side ──────────────────────────────────────────────────────────────

/** The focused channel: its muted live preview over its stand-in tile, then what it is and how to watch. */
@UnstableApi
@Composable
private fun ChannelAside(c: LiveTvData.Channel, index: Int, row: LiveTvData.Row, preview: LivePreview, nowS: Long) {
    val shape = RoundedCornerShape(9.dp)
    val height = ASIDE_W * 9 / 16
    val playing = preview.showing == c.id
    // Tuning looks right only for a channel that is coming: not one off the air,
    // a game's matchup picture, or a preview that failed (those keep the still).
    val tuning = !c.off && c.start == 0L && preview.failed != c.id
    // The cover fades off the picture as it arrives; a new channel snaps it back.
    val cover by animateFloatAsState(
        if (playing) 0f else 1f, if (playing) tween(PICTURE_FADE_MS) else snap(), label = "cover",
    )
    Column(Modifier.offset(ASIDE_X, LIST_Y).width(ASIDE_W)) {
        Box(Modifier.size(ASIDE_W, height).clip(shape).background(STAGE_BG)) {
            // A SurfaceView ignores clipping: inset by the frame's width.
            PreviewVideo(preview, Modifier.fillMaxSize().padding(2.dp))
            if (cover > 0f) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = cover }) {
                    if (tuning) ScanLines(c, height) else Still(c, ASIDE_W, height)
                }
            }
            StatusTag(c, nowS, Modifier.padding(start = 7.dp, top = 6.dp))
            if (playing) {
                LiveText("Preview · sound off", 9.sp, META_INK, AppTypography.interSemiBold,
                    Modifier.align(Alignment.BottomEnd).padding(7.dp)
                        .background(Color(0xB304060E), RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
            }
            Box(Modifier.fillMaxSize().border(2.dp, FOCUS_WHITE, shape))
        }
        Spacer(Modifier.height(11.dp))
        LiveText(c.name, 28.sp, Color.White, AppTypography.asapCondensedBold)
        Spacer(Modifier.height(4.dp))
        val meta = listOf(c.row, LiveHome.countryName(c.flag), c.quality).filter { it.isNotEmpty() }.joinToString(" · ")
        LiveText(meta, 12.sp, META_INK, AppTypography.interSemiBold)
        Spacer(Modifier.height(4.dp))
        val status = when {
            c.start > 0 -> LiveHome.metaLine(c, nowS)
            c.off -> "Off air when last tried"
            else -> "● Live now · channel ${c.number}"
        }
        LiveText(status, 12.sp, if (c.off) INK_DIM else LIVE_INK, AppTypography.interSemiBold)
        Spacer(Modifier.height(10.dp))
        Cta("Click to watch")
        Spacer(Modifier.height(6.dp))
        val where = "in ${row.name}"
        LiveText("${index + 1} of ${row.channels.size} $where", 10.sp, NUM_INK, AppTypography.interSemiBold)
    }
}

/** Faint lines, the channel's name, a band of light rolling down (in its own layer: no recomposing per frame). */
@Composable
private fun ScanLines(c: LiveTvData.Channel, height: Dp) {
    val roll = rememberInfiniteTransition(label = "scan").animateFloat(
        0f, 1f, infiniteRepeatable(tween(SCAN_ROLL_MS, easing = LinearEasing)), label = "roll",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(SCAN_BG).drawWithCache {
            val step = 4.4.dp.toPx()
            val line = 1.5.dp.toPx()
            onDrawBehind {
                var y = 0f
                while (y < size.height) {
                    drawRect(SCAN_LINE, Offset(0f, y), Size(size.width, line))
                    y += step
                }
            }
        },
    ) {
        LiveText(LiveHome.logoText(c.name), 47.sp, Color(0x40FFFFFF), AppTypography.asapCondensedBold)
        Box(
            Modifier.align(Alignment.TopStart).fillMaxWidth().height(SCAN_BAND)
                .graphicsLayer { translationY = roll.value * (height + SCAN_BAND).toPx() - SCAN_BAND.toPx() }
                .background(Brush.verticalGradient(listOf(Color.Transparent, SCAN_GLOW, Color.Transparent)))
        )
        LiveText("Tuning in…", 9.5.sp, Color(0xFFDFE3EE), AppTypography.interSemiBold,
            Modifier.align(Alignment.BottomStart).padding(start = 9.dp, bottom = 8.dp))
    }
}

/**
 * Just the lines and the rolling band, over whatever is under it: the Sports &
 * News stage's still while its channel tunes in (v792).
 */
@Composable
internal fun ScanSweep(height: Dp) {
    val roll = rememberInfiniteTransition(label = "sweep").animateFloat(
        0f, 1f, infiniteRepeatable(tween(SCAN_ROLL_MS, easing = LinearEasing)), label = "roll",
    )
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val step = 4.4.dp.toPx()
            val line = 1.5.dp.toPx()
            onDrawBehind {
                var y = 0f
                while (y < size.height) {
                    drawRect(SCAN_LINE, Offset(0f, y), Size(size.width, line))
                    y += step
                }
            }
        },
    ) {
        Box(
            Modifier.fillMaxWidth().height(SCAN_BAND)
                .graphicsLayer { translationY = roll.value * (height + SCAN_BAND).toPx() - SCAN_BAND.toPx() }
                .background(Brush.verticalGradient(listOf(Color.Transparent, SCAN_GLOW, Color.Transparent)))
        )
    }
}

/** The right side when it is not a channel: Local News' state, or the state under the list's cursor. */
@Composable
private fun InfoAside(title: String, meta: String, note: String, hint: String) {
    Column(Modifier.offset(ASIDE_X, LIST_Y).width(ASIDE_W)) {
        LiveText(title, 28.sp, Color.White, AppTypography.asapCondensedBold)
        Spacer(Modifier.height(4.dp))
        LiveText(meta, 12.sp, META_INK, AppTypography.interSemiBold)
        Spacer(Modifier.height(4.dp))
        LiveText(note, 11.sp, INK_DIM, AppTypography.interSemiBold, maxLines = 2)
        Spacer(Modifier.height(10.dp))
        Cta(hint)
    }
}

@Composable
private fun Cta(word: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.border(1.5.dp, FOCUS_WHITE, RoundedCornerShape(7.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Key(DpadTileIcon, 18.dp, word)
    }
}

// ── Local News ──────────────────────────────────────────────────────────────

/** Local News' line over its stations: the state picked (or a prompt); Up from the first station, Click to change. */
@Composable
private fun StateLine(state: String?, focused: Boolean) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .offset(CH_LEFT, LIST_Y)
            .size(LIST_W, STATE_H)
            .focusRing2(focused)
            .background(if (focused) RAIL_FOCUS_BG else STATE_BG, shape)
            .then(if (focused) Modifier else Modifier.border(1.dp, STATE_EDGE, shape))
            .padding(horizontal = 10.dp),
    ) {
        LiveText(state?.let { "Your state: ${LocalNews.stateName(it)}" } ?: "Pick your state", 12.sp,
            if (focused) Color.White else STATE_INK, AppTypography.interSemiBold, Modifier.weight(1f))
        LiveText(if (state != null) "Change ›" else "Choose ›", 11.sp, if (focused) Color.White else STATE_INK, AppTypography.interBold)
    }
}

@Composable
private fun StateChoices(choices: List<LocalNews.StateChoice>, cursor: Int, top: Dp, lines: Int) {
    ListFrame(STATES_LIST, top, lines, cursor) {
        itemsIndexed(choices, key = { _, c -> c.code }) { i, c ->
            LineFrame(i == cursor) {
                Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterEnd) {
                    LiveText(c.code, 11.sp, if (i == cursor) NUM_INK_ON else NUM_INK, AppTypography.interSemiBold)
                }
                Spacer(Modifier.width(12.dp))
                LiveText(c.name, 14.sp, Color.White, AppTypography.asapCondensedBold, Modifier.weight(1f))
                QualityTag(LocalNews.stationsLabel(c.stations))
            }
        }
    }
}

// ── Keys ────────────────────────────────────────────────────────────────────

@Composable
private fun ChannelsKeys(picking: Boolean, onState: Boolean) {
    Box(Modifier.fillMaxSize().padding(bottom = 13.dp, end = 32.dp), contentAlignment = Alignment.BottomEnd) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (picking) {
                Key(DpadLeftRightIcon, 23.dp, "States", turned = true)
                Key(DpadTileIcon, 23.dp, "Click to choose")
                Key(BackButtonIcon, 18.dp, "Cancel")
            } else {
                Key(DpadLeftRightIcon, 23.dp, "Channels", turned = true)
                Key(DpadLeftRightIcon, 23.dp, "Categories")
                Key(DpadTileIcon, 23.dp, if (onState) "Click to change state" else "Click to watch")
                Key(BackButtonIcon, 18.dp, "Buttons")
            }
        }
    }
}
