package com.example.bluehive.themed.grid

import com.example.bluehive.utilities.homeBackdropPainter
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R
import com.example.bluehive.models.MediaItem
import com.example.bluehive.themed.data.THEME_PAGE
import com.example.bluehive.themed.data.fetchThemePage
import com.example.bluehive.themed.data.openTitleDetails
import com.example.bluehive.themed.shared.CARD_COLUMN_W
import com.example.bluehive.themed.shared.CARD_SPACING
import com.example.bluehive.themed.shared.PAGE_TITLE_X
import com.example.bluehive.themed.shared.PAGE_TITLE_Y
import com.example.bluehive.themed.shared.TAGLINE_COLOR
import com.example.bluehive.themed.shared.ThemedEmptyState
import com.example.bluehive.themed.shared.LeaveQuestion
import com.example.bluehive.themed.shared.LeaveQuestionOverlay
import com.example.bluehive.themed.shared.backAsks
import com.example.bluehive.utilities.topFade
import com.example.bluehive.utilities.AppTypography
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// ─────────────────────────────────────────────────────────────────────────────
//  One theme as a full grid (what a row header's › opens): the Media Catalog's
//  7-across grid and cards in today's order, All / Movies / TV Shows at top
//  right (ThemeGridButtons). The title count follows the tagline; no
//  "new order" line (mock-up frame 4).
// ─────────────────────────────────────────────────────────────────────────────

private const val COLUMNS = 7
private val GRID_Y = 82.dp            // mock-up card top 92 (the catalog grid draws ~10 dp down)
private const val NAV_COOLDOWN_MS = 80L   // the Media Catalog's navigationCooldownMs
// The Media Catalog's scroll spring (focusGridItem's scrollSpec).
private val GRID_SLIDE = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)

@Composable
internal fun ThemeGridScreen(
    slug: String, title: String, tagline: String, counts: Map<String, Int>, profileId: Int,
    initialShow: String = "all",      // the rows page's ALL MEDIA / MOVIES / TV SHOWS pick
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var show by remember { mutableStateOf(initialShow) }
    val items = remember { mutableStateMapOf<Int, MediaItem>() }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var focused by remember { mutableIntStateOf(-1) }
    /** Down on the grid's last row: the scroll bar's end bump (v820). */
    var scrollBump by remember { mutableIntStateOf(0) }
    var gridHasFocus by remember { mutableStateOf(false) }
    val leave = remember { LeaveQuestion() }
    var navigating by remember { mutableStateOf(false) }
    val pages = remember { HashSet<Int>() }
    val mutex = remember { Mutex() }
    val grid = rememberLazyGridState()
    val requesters = remember { HashMap<Int, FocusRequester>() }
    val buttons = remember { SHOW_OPTIONS.associate { it.first to FocusRequester() } }
    var firstLoad by remember { mutableStateOf(true) }
    var lastNav by remember { mutableLongStateOf(0L) }

    val background = painterResource(id = R.drawable.titlecard_base)
    val focusedPainter = painterResource(id = R.drawable.titlecard_focused)
    val shadow = painterResource(id = R.drawable.titlecard_shadow)

    fun requester(i: Int) = requesters.getOrPut(i) { FocusRequester() }

    suspend fun loadPage(p: Int) {
        mutex.withLock { if (!pages.add(p)) return }
        try {
            val resp = fetchThemePage(slug, show, p * THEME_PAGE, profileId)
            if (total == 0) total = resp.totalCount
            resp.items.forEachIndexed { k, it -> items[p * THEME_PAGE + k] = it }
        } catch (e: Exception) {
            Log.e("ThemeGrid", "page $p failed: ${e.message}")
            error = e.message
            mutex.withLock { pages.remove(p) }
        }
    }

    fun ensureAround(i: Int) {
        val p = i / THEME_PAGE
        for (q in listOf(p, p + 1)) {
            if (q * THEME_PAGE < total && q !in pages) scope.launch { loadPage(q) }
        }
    }

    // A new choice (All / Movies / TV Shows): start again at the top.
    LaunchedEffect(show) {
        items.clear(); pages.clear(); requesters.clear()
        total = 0; focused = -1; error = null; loading = true
        grid.scrollToItem(0)
        loadPage(0)
        loading = false
        // The page opens on the first title; a later choice keeps the focus on the buttons.
        if (firstLoad && total > 0) {
            firstLoad = false
            repeat(3) { awaitFrame() }
            focused = 0
            runCatching { requester(0).requestFocus() }
        }
    }

    // SMOOTH LIKE THE MEDIA CATALOG (owner, 2026-11-29: "it feels so choppy"):
    // its focusGridItem exactly -- the focus moves AT ONCE and the grid then
    // slides on a stiff no-bounce spring (it used to wait for the slide to end
    // before moving the focus, on the softer default spring), and a held key
    // steps every NAV_COOLDOWN_MS instead of piling up slides that cancel.
    /** Moves the focus to card [i]; false when it did not (off the ends, or inside the cooldown). */
    fun focusItem(i: Int): Boolean {
        if (i < 0 || i >= total) return false
        val now = System.currentTimeMillis()
        if (now - lastNav < NAV_COOLDOWN_MS) return false
        lastNav = now
        focused = i
        ensureAround(i)
        if (items[i] != null) runCatching { requester(i).requestFocus() }
        scope.launch {
            // Not loaded yet (a long jump): wait for its page, up to ~2 s.
            if (items[i] == null) {
                loadPage(i / THEME_PAGE)
                var waited = 0
                while (items[i] == null && waited < 40) { delay(50); waited++ }
            }
            val info = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }
            if (info == null) grid.scrollToItem(i, -40)
            else {
                val bottom = info.offset.y + info.size.height + 40
                val top = info.offset.y - 40
                if (bottom > grid.layoutInfo.viewportEndOffset) grid.animateScrollBy((bottom - grid.layoutInfo.viewportEndOffset).toFloat(), GRID_SLIDE)
                else if (top < grid.layoutInfo.viewportStartOffset) grid.animateScrollBy((top - grid.layoutInfo.viewportStartOffset).toFloat(), GRID_SLIDE)
            }
            awaitFrame()
            if (focused == i) runCatching { requester(i).requestFocus() }
        }
        return true
    }

    /** The first button that is not the picked one (the picked one cannot take focus). */
    fun focusButtons() {
        val k = SHOW_OPTIONS.map { it.first }.firstOrNull { it != show } ?: return
        runCatching { buttons[k]?.requestFocus() }
    }

    val stayPut = { if (focused >= 0) runCatching { requester(focused).requestFocus() } }

    // BACK (owner, v799): from the grid it asks Close Page / Top of Page; from
    // the buttons (already the top) it still leaves at once.
    Box(Modifier.fillMaxSize().backAsks(leave, atTop = { !gridHasFocus }, onBack = onBack, onStay = { stayPut() })) {
        Image(homeBackdropPainter(), null, contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))

        Text(
            text = title,
            fontSize = 29.sp,
            fontFamily = AppTypography.lalezarRegular,
            color = Color.White.copy(alpha = 0.95f),
            modifier = Modifier.align(Alignment.TopStart).offset(x = PAGE_TITLE_X, y = PAGE_TITLE_Y),
        )
        Text(
            text = buildAnnotatedString {
                append(tagline)
                withStyle(SpanStyle(color = Color(0xFF6B7386))) {
                    append(" · ${counts[show] ?: total} titles")
                }
            },
            color = TAGLINE_COLOR,
            fontSize = 11.sp,
            fontFamily = AppTypography.interRegular,
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart).offset(x = PAGE_TITLE_X + 1.dp, y = 60.dp),
        )

        ThemeGridButtons(
            show = show,
            buttons = buttons,
            onPick = { show = it },
            onDown = { if (total > 0) { BlueHiveApplication.playHoverSound(); focusItem(focused.coerceAtLeast(0)) } },
        )

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = GRID_Y)
                .width(860.dp)
                .height(540.dp - GRID_Y + 8.dp),
        ) {
            if (!loading && total == 0) {
                ThemedEmptyState(
                    title = if (error != null) "Failed to load" else "Nothing here",
                    body = error ?: "Try All, Movies or TV Shows.",
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(COLUMNS),
                    state = grid,
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(bottom = 50.dp),
                    horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
                    modifier = Modifier
                        .fillMaxSize()
                        // Cards scrolled up under the title fade out, as on the rows page.
                        .topFade { if (grid.firstVisibleItemIndex >= COLUMNS) Float.MAX_VALUE else grid.firstVisibleItemScrollOffset.toFloat() }
                        .focusGroup()
                        .onFocusChanged { gridHasFocus = it.hasFocus },
                ) {
                    items(count = total, key = { "slot-$show-$it" }) { i ->
                        val item = items[i]
                        // Only the card losing and the card taking the focus redraw (as in the catalog).
                        val isFocused by remember(i) { derivedStateOf { gridHasFocus && focused == i } }
                        if (item == null) {
                            LaunchedEffect(i) { ensureAround(i) }
                            Box(Modifier.width(CARD_COLUMN_W).height(180.dp))
                        } else {
                            ThemeCard(
                                item = item,
                                focused = isFocused,
                                requester = requester(i),
                                background = background, focusedPainter = focusedPainter, shadow = shadow,
                                scope = scope,
                                onFocused = { focused = i },
                                onKey = { key ->
                                    when (key) {
                                        Key.DirectionLeft -> { if (focusItem(i - 1)) BlueHiveApplication.playHoverSound(); true }
                                        Key.DirectionRight -> { if (focusItem(i + 1)) BlueHiveApplication.playHoverSound(); true }
                                        Key.DirectionUp -> {
                                            if (i >= COLUMNS) { if (focusItem(i - COLUMNS)) BlueHiveApplication.playHoverSound() }
                                            else { BlueHiveApplication.playHoverSound(); focusButtons() }
                                            true
                                        }
                                        Key.DirectionDown -> {
                                            val t = i + COLUMNS
                                            val moved = when {
                                                t < total -> focusItem(t)
                                                i / COLUMNS < (total - 1) / COLUMNS -> focusItem(total - 1)
                                                else -> { scrollBump++; false }   // the last row (v820)
                                            }
                                            if (moved) BlueHiveApplication.playTitleCardNavigation()
                                            true
                                        }
                                        else -> false
                                    }
                                },
                                onOpen = {
                                    if (!navigating) {
                                        navigating = true
                                        scope.launch {
                                            try { openTitleDetails(context, item, profileId) }
                                            catch (e: Exception) { Log.e("ThemeGrid", "open failed: ${e.message}") }
                                            navigating = false
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(65.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
        )

        // Scroll bar in the margin left of the grid (v820; Home's design 4). Over
        // the bottom fade (crisp, as on Home), under the Leave / Remove questions.
        // Not over the empty state (the grid has left the screen then).
        if (total > 0) {
            com.example.bluehive.utilities.GridScrollBar(
                state    = grid,
                columns  = COLUMNS,
                modifier = Modifier.offset(x = 13.dp, y = GRID_Y + 10.dp),
                length   = 420.dp,
                bump     = { scrollBump },
            )
        }

        LeaveQuestionOverlay(leave, title, onTop = { focusButtons() }, onStay = { stayPut() })
    }
}
