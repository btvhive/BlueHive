package com.example.bluehive.themed.rows

import com.example.bluehive.utilities.homeBackdropPainter
import android.util.Log
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R
import com.example.bluehive.api.ApiClient
import com.example.bluehive.singleShelfComponents.SHELF_SLIDE_STIFFNESS
import com.example.bluehive.themed.data.fetchThemePage
import com.example.bluehive.themed.data.openTitleDetails
import com.example.bluehive.themed.openThemeGridScreen
import com.example.bluehive.themed.shared.ThemedEmptyState
import com.example.bluehive.themed.shared.LeaveQuestion
import com.example.bluehive.themed.shared.LeaveQuestionOverlay
import com.example.bluehive.themed.shared.backAsks
import com.example.bluehive.utilities.topFade
import com.example.bluehive.utilities.AppTypography
import androidx.compose.ui.focus.FocusRequester
import com.example.bluehive.themed.data.ThemeRow
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

// ─────────────────────────────────────────────────────────────────────────────
//  The Themed Content page: the title, then one row per theme (its title and
//  ›, the cards under it). Up from a row lands on its header, OK there opens
//  the theme's full grid; Down goes to the next row's cards.
//
//  MOVES LIKE THE HOME SHELVES (owner, 2026-11-28: "the entire page doesn't
//  move"). v689 was a LazyColumn scrolled by animateScrollToItem, and every
//  focus request then scrolled it again to bring the card into view: two
//  motions per press, the page jumping up and down. Now nothing scrolls. The
//  rows sit in one stack, a fixed distance apart, and the stack slides on the
//  home screen's own spring (ShelfStack's SHELF_SLIDE_STIFFNESS) so the
//  focused row always lands on the same line. Since 2026-11-28 the rows hold
//  WIDE cards (design 6, WideCard.kt) and run nearly edge to edge, the home
//  rows' frame pieces cut down to the wide card and moved 28 dp in.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun ThemedContentScreen(profileId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val rows = remember { mutableStateListOf<RowState>() }
    var error by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var focusRow by remember { mutableIntStateOf(0) }
    /** Down on the last row: the scroll bar's end bump (v820). */
    var scrollBump by remember { mutableIntStateOf(0) }
    var onHeader by remember { mutableStateOf(false) }
    var navigating by remember { mutableStateOf(false) }
    var lastNav by remember { mutableStateOf(0L) }
    val cardStepPx = remember(density) { with(density) { (WIDE_CARD_W + WIDE_GAP).toPx() } }
    // ALL MEDIA / MOVIES / TV SHOWS beside the title (ThemedTypeButtons).
    var show by remember { mutableStateOf("all") }
    var onButtons by remember { mutableStateOf(false) }
    val leave = remember { LeaveQuestion() }
    var themes by remember { mutableStateOf<List<ThemeRow>>(emptyList()) }
    var pickSeq by remember { mutableIntStateOf(0) }
    val typeRequesters = remember { TYPE_OPTIONS.associate { it.first to FocusRequester() } }

    // The one animation: the stack's offset, on the home shelves' spring. Row 0
    // sits under the page title; any later row, when focused, moves up to the
    // top line and the title slides away with the stack.
    // Up to the focused row (its title FOCUS_PEEK down the area), but never
    // past where the last row's cards reach the bottom of the area.
    val lastBottom = FIRST_HEADER_Y + ROW_PITCH * (rows.size - 1).coerceAtLeast(0) +
            CARDS_BELOW_HEAD + WIDE_CARD_H + WIDE_BASE_DROP
    val maxLiftPx = with(density) { (lastBottom - (ROWS_AREA_H - BOTTOM_MARGIN)).toPx() }.coerceAtLeast(0f)
    val wantPx = with(density) { (FIRST_HEADER_Y + ROW_PITCH * focusRow - FOCUS_PEEK).toPx() }
    val stackY by animateFloatAsState(
        targetValue = -wantPx.coerceIn(0f, maxLiftPx),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = SHELF_SLIDE_STIFFNESS,
            visibilityThreshold = 0.5f,
        ),
        label = "themedStackY",
    )

    LaunchedEffect(Unit) {
        try {
            val resp = ApiClient.bluehiveApi.getThemedContent(profileId.takeIf { it > 0 }, 20)
            themes = resp.themes
            rows.clear()
            rows.addAll(resp.themes.filter { it.items.isNotEmpty() }.map { RowState(it, "all", it.items) })
            Log.d("ThemedContent", "themes: ${resp.themes.map { "${it.slug}=${it.counts.all}" }}")
        } catch (e: Exception) {
            Log.e("ThemedContent", "load failed: ${e.message}", e)
            error = e.message ?: "Failed to load"
        }
        loaded = true
        if (rows.isNotEmpty()) {
            repeat(3) { awaitFrame() }
            runCatching { rows[0].requester(0).requestFocus() }
        }
    }

    /** More titles for a row when the focus gets near the end of what is loaded. */
    fun loadMore(r: RowState) {
        if (r.loading || r.items.size >= r.total) return
        r.loading = true
        scope.launch {
            try {
                val page = fetchThemePage(r.theme.slug, r.type, r.items.size, profileId)
                val have = r.items.map { it.mediaType to it.tmdbId }.toHashSet()
                r.items.addAll(page.items.filter { (it.mediaType to it.tmdbId) !in have })
            } catch (e: Exception) {
                Log.e("ThemedContent", "more ${r.theme.slug} failed: ${e.message}")
            } finally {
                r.loading = false
            }
        }
    }

    fun coolingDown(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastNav < NAV_COOLDOWN_MS) return true
        lastNav = now
        return false
    }

    /** Focus card [col] of row [ri]; the row scrolls the way the home rows do (rowScrollTarget). */
    fun focusCard(ri: Int, col: Int) {
        val r = rows.getOrNull(ri) ?: return
        if (r.items.isEmpty()) return
        val c = col.coerceIn(0, r.items.lastIndex)
        focusRow = ri; onHeader = false; onButtons = false; r.col = c
        // Where the row is going is kept in r.targetFirst, not read back from
        // the list: mid-slide the list is part-way between cards, and a second
        // press must aim from where the first was headed.
        val target = rowScrollTarget(c = c, first = r.targetFirst, aligned = true, size = r.items.size)
        if (target >= 0) r.targetFirst = target
        val goal = r.targetFirst
        scope.launch {
            // The card takes the focus at once (the glow moves with the press);
            // NoFocusScroll keeps that from scrolling the row by itself, which
            // stopped it part-way between cards before (.225, v691).
            runCatching { r.requester(c).requestFocus() }
            // THE ROW SLIDES (owner, 2026-11-29: "it doesn't look like the
            // title cards are coming out of the border like on the home
            // screen"): from wherever it is -- even mid-slide -- to whole cards
            // at goal, on a spring. A newer press cancels this slide and starts
            // its own from the same spot, so fast presses glide, never jump.
            val now = r.listState.firstVisibleItemIndex * cardStepPx + r.listState.firstVisibleItemScrollOffset
            val distance = goal * cardStepPx - now
            if (distance != 0f) r.listState.animateScrollBy(distance, ROW_SLIDE)
            // Landed: exactly on whole cards.
            if (r.listState.firstVisibleItemIndex != goal || r.listState.firstVisibleItemScrollOffset != 0) {
                r.listState.scrollToItem(goal, 0)
            }
            // The card again only if the remote is STILL on it (it may have been
            // off screen when the press came). v721 took it back
            // unconditionally: Right then a quick Down/Up, and half a second
            // later this row stole the focus from the row you had moved to,
            // pulling the page back -- the jerk (owner, 2026-11-29).
            if (focusRow == ri && !onHeader && !onButtons && r.col == c &&
                rows.getOrNull(ri) === r) {
                runCatching { r.requester(c).requestFocus() }
            }
        }
        if (c >= r.items.size - 10) loadMore(r)
    }

    fun focusHeader(ri: Int) {
        val r = rows.getOrNull(ri) ?: return
        focusRow = ri; onHeader = true; onButtons = false
        scope.launch {
            awaitFrame()
            runCatching { r.headRequester.requestFocus() }
        }
    }

    /** Up from the first row: the first type button that is not the picked one. */
    fun focusTypeButtons() {
        val k = TYPE_OPTIONS.map { it.first }.firstOrNull { it != show } ?: return
        focusRow = 0; onHeader = false; onButtons = true
        runCatching { typeRequesters[k]?.requestFocus() }
    }

    /**
     * A new type: every theme's row for it, each starting from its first
     * title. "all" is what the page opened with; Movies / TV Shows fetch one
     * page per theme, all at once. A theme with none of that type has no row.
     * The picked button cannot hold the focus, so it moves to the next one.
     */
    fun pickType(t: String) {
        if (t == show) return
        show = t
        val seq = ++pickSeq
        val next = TYPE_OPTIONS.map { it.first }.first { it != t }
        scope.launch {
            awaitFrame()
            runCatching { typeRequesters[next]?.requestFocus() }
        }
        scope.launch {
            val built = if (t == "all") {
                themes.filter { it.items.isNotEmpty() }.map { RowState(it, t, it.items) }
            } else coroutineScope {
                themes.filter { it.counts.of(t) > 0 }.map { th ->
                    async {
                        try { RowState(th, t, fetchThemePage(th.slug, t, 0, profileId).items) }
                        catch (e: Exception) { Log.e("ThemedContent", "${th.slug} $t failed: ${e.message}"); null }
                    }
                }.awaitAll().filterNotNull().filter { it.items.isNotEmpty() }
            }
            if (seq != pickSeq) return@launch                     // a newer pick won
            rows.clear()
            rows.addAll(built)
            focusRow = 0; onHeader = false
        }
    }

    /** Back to the card or header the viewer was on, without moving the row. */
    fun stayPut() {
        val r = rows.getOrNull(focusRow) ?: return
        runCatching { if (onHeader) r.headRequester.requestFocus() else r.requester(r.col).requestFocus() }
    }

    // BACK (owner, v799): from the rows it asks Close Page / Top of Page; from
    // the type buttons (already the top) it still leaves at once.
    Box(Modifier.fillMaxSize().backAsks(leave, atTop = { onButtons || rows.isEmpty() }, onBack = onBack, onStay = ::stayPut)) {
        Image(homeBackdropPainter(), null, contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))

        // The page title stays put.
        Text(
            text = "Themed Content",
            fontSize = 29.sp,
            fontFamily = AppTypography.lalezarRegular,
            color = Color.White.copy(alpha = 0.95f),
            modifier = Modifier.offset(x = ROWS_TITLE_X, y = ROWS_TITLE_Y),
        )
        // ALL MEDIA (picked when the page opens) / MOVIES / TV SHOWS.
        ThemedTypeButtons(
            show = show,
            requesters = typeRequesters,
            onPick = ::pickType,
            onFocused = { focusRow = 0; onHeader = false; onButtons = true },
            onDown = { if (rows.isNotEmpty()) focusCard(0, rows[0].col) },
        )
        // The rows' area; the stack of rows slides inside it on the spring.
        Box(
            Modifier
                .offset(y = ROWS_AREA_Y)
                .fillMaxWidth()
                .height(ROWS_AREA_H)
                .clipToBounds()
                .topFade { -stackY }
        ) {
            Box(Modifier.fillMaxSize().graphicsLayer { translationY = stackY }) {
                rows.forEachIndexed { ri, r ->
                    if (abs(ri - focusRow) > WINDOW_RADIUS) return@forEachIndexed
                    key(r.theme.slug, r.type) {
                        ThemeShelf(
                            row = r,
                            headerFocused = focusRow == ri && onHeader && !onButtons,
                            cardFocused = { ci -> focusRow == ri && !onHeader && !onButtons && r.col == ci },
                            scope = scope,
                            headerY = FIRST_HEADER_Y + ROW_PITCH * ri,
                            onHeaderKey = { key ->
                                when (key) {
                                    Key.DirectionDown -> { BlueHiveApplication.playHoverSound(); focusCard(ri, r.col); true }
                                    Key.DirectionUp -> {
                                        if (ri > 0 && !coolingDown()) {
                                            BlueHiveApplication.playTitleCardNavigation()
                                            focusCard(ri - 1, rows[ri - 1].col)
                                        } else if (ri == 0) {
                                            BlueHiveApplication.playHoverSound()
                                            focusTypeButtons()
                                        }
                                        true
                                    }
                                    Key.DirectionLeft, Key.DirectionRight -> true
                                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                        BlueHiveApplication.playClickSound()
                                        openThemeGridScreen(context, r.theme, profileId, r.type)
                                        true
                                    }
                                    else -> false
                                }
                            },
                            onCardFocused = { ci -> focusRow = ri; onHeader = false; onButtons = false; r.col = ci },
                            onCardKey = { ci, key ->
                                when (key) {
                                    Key.DirectionLeft -> {
                                        if (!coolingDown() && ci > 0) { BlueHiveApplication.playTitleCardNavigation(); focusCard(ri, ci - 1) }
                                        true
                                    }
                                    Key.DirectionRight -> {
                                        if (!coolingDown() && ci < r.items.size - 1) { BlueHiveApplication.playTitleCardNavigation(); focusCard(ri, ci + 1) }
                                        true
                                    }
                                    Key.DirectionUp -> { BlueHiveApplication.playHoverSound(); focusHeader(ri); true }
                                    Key.DirectionDown -> {
                                        if (ri < rows.size - 1 && !coolingDown()) {
                                            BlueHiveApplication.playHoverSound()
                                            focusCard(ri + 1, rows[ri + 1].col)
                                        } else if (ri >= rows.size - 1) {
                                            scrollBump++                  // the last row (v820)
                                        }
                                        true
                                    }
                                    else -> false
                                }
                            },
                            onOpen = { item ->
                                if (!navigating) {
                                    navigating = true
                                    scope.launch {
                                        try { openTitleDetails(context, item, profileId) }
                                        catch (e: Exception) { Log.e("ThemedContent", "open failed: ${e.message}") }
                                        navigating = false
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

        if (loaded && rows.isEmpty()) {
            ThemedEmptyState(
                title = when {
                    error != null -> "Failed to load Themed Content"
                    show == "movie" -> "No movies here yet"
                    show == "tv" -> "No TV shows here yet"
                    else -> "Nothing here yet"
                },
                body = error ?: "Try again in a little while.",
            )
        }

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(60.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
        )

        // Scroll bar left of the rows' frame pieces (v820; Home's design 4). Over the
        // bottom fade (crisp, as on Home), under the Leave question.
        com.example.bluehive.utilities.ShelfScrollBar(
            count    = rows.size,
            index    = focusRow,
            modifier = Modifier.offset(x = 4.dp, y = ROWS_AREA_Y + 8.dp),   // 2 until "2 px to the right" (owner, v822)
            length   = 430.dp,
            bump     = { scrollBump },
        )

        LeaveQuestionOverlay(leave, "Themed Content", onTop = ::focusTypeButtons, onStay = ::stayPut)
    }
}
