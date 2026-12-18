package com.example.bluehive.catalog

import com.example.bluehive.utilities.homeBackdropPainter
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.example.bluehive.utilities.TitleCardPress
import com.example.bluehive.utilities.runTitleCardPress
import com.example.bluehive.utilities.topFade
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.details.moviesdetails.MoviesDetailsScreenCompose
import com.example.bluehive.R
import com.example.bluehive.details.tvshowdetails.TVShowsDetailsScreenCompose
import com.example.bluehive.api.ApiClient
import com.example.bluehive.models.MediaItem
import com.example.bluehive.repository.EpisodesRepository
import com.example.bluehive.repository.RecommendationsRepository
import com.example.bluehive.sidebarComponents.HistoryDropdown
import com.example.bluehive.searchBarComponent.HoneycombKeyboardPopup
import com.example.bluehive.searchBarComponent.hiveBackdropBlur
import com.example.bluehive.searchBarComponent.openSearchScreen
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.MediaCard
import com.example.bluehive.utilities.ModularButton
import com.example.bluehive.utilities.ModularButtonAnimationConfig
import com.example.bluehive.utilities.ModularButtonColors
import com.example.bluehive.utilities.ModularButtonDimensions
import com.example.bluehive.utilities.ModularButtonGlowConfig
import com.example.bluehive.utilities.ModularButtonTextConfig
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock


// ─────────────────────────────────────────────────────────────────────────────
//  Entry point
// ─────────────────────────────────────────────────────────────────────────────

fun openMediaCatalogScreen(context: Context, profileId: Int = -1) {
    context.startActivity(
        Intent(context, MediaCatalogActivity::class.java)
            .putExtra("PROFILE_ID", profileId)
    )
}

class MediaCatalogActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                BlueHiveApplication.playBackOutSound()
                // Aggressive cleanup BEFORE finish so references are gone
                // by the time the home screen starts composing.
                releaseHeavyResources()
                finish()
            }
        })

        val profileId = intent.getIntExtra("PROFILE_ID", -1)
        setContent {
            MediaCatalogScreen(profileId = profileId)
        }
    }

    /**
     * Drop everything heavy: Coil's in-memory bitmap cache, then nudge ART
     * to actually run a GC pass so the released memory is reflected in the
     * heap immediately rather than at some unspecified later time.
     *
     * System.gc() is a hint, not a guarantee, but ART on modern Android
     * (API 28+) honors it reliably for explicit user-driven transitions
     * like this. The 50-100ms cost is acceptable because it happens during
     * a screen transition where the user already expects a brief pause.
     *
     * NOTE: Coil's disk cache is intentionally NOT cleared here. The disk
     * cache is shared across the whole app and clearing it forces every
     * subsequent screen to re-download posters from TMDB.
     */
    private fun releaseHeavyResources() {
        try {
            BlueHiveApplication.coilImageLoader.memoryCache?.clear()
            android.util.Log.d("CACHE", "🧹 Cleared Coil memory cache on catalog back-press")
        } catch (e: Exception) {
            android.util.Log.w("CACHE", "Failed to clear Coil cache: ${e.message}")
        }

        // Suggest a GC. ART will typically run one within ~1 frame.
        // We call it twice because the first pass marks objects as eligible
        // and the second pass actually compacts. This is a known idiom for
        // user-driven cleanup points.
        System.gc()
        System.runFinalization()
        System.gc()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Belt-and-suspenders: if the activity is destroyed via some path
        // other than back-press (e.g. system kill, low memory), still try
        // to clean up. releaseHeavyResources is idempotent.
        releaseHeavyResources()
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  Constants
// ─────────────────────────────────────────────────────────────────────────────

private const val ASSORTED_OPTION = "Assorted"
private const val ANIME_OPTION    = "Anime"    // cross-type: Animation genre + Japanese language
private const val PAGE_SIZE      = 56          // 8 rows × 7 cards
private const val WINDOW_PAGES   = 7           // pages kept in memory around focus (centered)
private const val PREFETCH_AHEAD = 3           // pages to fetch ahead of focus
private const val PREFETCH_BEHIND = 3          // pages to fetch behind focus

// ONE GENRE LIST PER TAB (2026-11-23). TMDB names movie and TV genres
// differently, and the single shared list left 8 genres always empty under
// Movies (Kids, News, Reality, Soap, Talk and the "X & Y" TV names) and 9 under
// TV Shows (Action, Adventure, Fantasy, Horror, Music, Science Fiction, Thriller,
// TV Movie, War). Measured on the test server; History has 9 shows, so it is
// left off the TV list too. Anime is cross-type and stays on both.
private val MOVIE_GENRE_OPTIONS = listOf(
    ASSORTED_OPTION,
    "Action", ANIME_OPTION, "Adventure", "Animation", "Comedy", "Crime",
    "Documentary", "Drama", "Family", "Fantasy", "History",
    "Horror", "Music", "Mystery", "Romance", "Science Fiction",
    "TV Movie", "Thriller", "War", "Western",
)
private val TV_GENRE_OPTIONS = listOf(
    ASSORTED_OPTION,
    "Action & Adventure", ANIME_OPTION, "Animation", "Comedy", "Crime",
    "Documentary", "Drama", "Family", "Kids", "Mystery", "News", "Reality",
    "Romance", "Sci-Fi & Fantasy", "Soap", "Talk", "War & Politics", "Western",
)

private fun genreOptionsFor(mediaType: String): List<String> =
    if (mediaType == "tv") TV_GENRE_OPTIONS else MOVIE_GENRE_OPTIONS

/**
 * The genre to keep when the tab changes: the same one if the new tab has it,
 * else its nearest equivalent there (Action -> Action & Adventure and back,
 * Kids -> Family), else Assorted -- never a genre that is empty on that tab.
 */
private fun genreForTab(genre: String, mediaType: String): String {
    val options = genreOptionsFor(mediaType)
    if (genre in options) return genre
    val nearest = if (mediaType == "tv") when (genre) {
        "Action", "Adventure"         -> "Action & Adventure"
        "Science Fiction", "Fantasy"   -> "Sci-Fi & Fantasy"
        "War"                         -> "War & Politics"
        else                          -> null
    } else when (genre) {
        "Action & Adventure"          -> "Action"
        "Sci-Fi & Fantasy"            -> "Science Fiction"
        "War & Politics"              -> "War"
        "Kids"                        -> "Family"
        else                          -> null
    }
    return nearest?.takeIf { it in options } ?: ASSORTED_OPTION
}

private val SORT_OPTIONS = listOf("Most Popular", "By Release Date", "A–Z", "Z–A", "Highest Rated", "Lowest Rated")
// What the catalog opens on, for Movies and TV Shows alike (owner, 2026-11-26).
private const val DEFAULT_SORT = "Highest Rated"
// Single years from 2000 up, then the 1990s, 1980s and 1970s (2026-11-23; the
// owner: "the most it should go back to is 1970s"). The list used to stop at 1999.
/** No year filter. Was "Assorted" (2026-11-26: the owner's design A says "Any year"). */
private const val ANY_YEAR = "Any year"
private val YEAR_OPTIONS: List<String> = listOf(ANY_YEAR) +
    (2026 downTo 2000).map { it.toString() } +
    listOf("1990s", "1980s", "1970s")

/** The inclusive (from, to) years for a decade option, or null for a single year / Assorted. */
private fun decadeRange(option: String): Pair<Int, Int>? = when {
    option.length == 5 && option.endsWith("s") ->
        option.dropLast(1).toIntOrNull()?.let { it to it + 9 }
    else -> null
}

// ── Control bar layout (shared by screen + preview) ───────────────────────────
// Design A (owner's pick 2026-11-26, docs/mockups/catalog-header): ONE row --
// search, Movies | TV Shows side by side (as on Favorites / Watch History),
// Sort, Year -- and the genres as a row of chips under it instead of a Genre
// dropdown. Mock-up px = dp (its TV is 960x540). No summary line (owner).
private val CONTROLS_ROW_Y      = 65.dp   // header up 5 dp (2026-11-26)
private val SEARCH_BAR_X        = 55.dp
private val SEARCH_BAR_W        = 196.dp
private val MEDIA_TYPE_BUTTON_W = 84.dp
private val MEDIA_TYPE_BUTTON_X = 263.dp
/** The 3D buttons sit 10 dp above the dropdowns' y so the faces line up (as Favorites). */
private val MEDIA_TYPE_BUTTON_Y = CONTROLS_ROW_Y - 10.dp
private val MEDIA_TYPE_SPACING_X = MEDIA_TYPE_BUTTON_W + 6.dp
private val SORT_DROPDOWN_X     = MEDIA_TYPE_BUTTON_X + MEDIA_TYPE_SPACING_X * 2 + 16.dp
private val SORT_DROPDOWN_W     = 150.dp
private val YEAR_DROPDOWN_X     = SORT_DROPDOWN_X + SORT_DROPDOWN_W + 8.dp
private val YEAR_DROPDOWN_W     = 120.dp

// The genre chips row.
private val CHIPS_Y             = 99.dp    // 24 dp tapes + 6 dp padding: same centre line (117) as before
private val CHIPS_W             = 824.dp       // to x 879; the "›" hint sits after it
private val CHIP_HEIGHT         = 22.dp
private val CHIP_FILL           = Color(0xFF151925)
private val CHIP_EDGE           = Color(0xFF262C3D)
private const val ALL_GENRES_LABEL = "All genres"


// ─────────────────────────────────────────────────────────────────────────────
//  Main composable
// ─────────────────────────────────────────────────────────────────────────────

@SuppressLint("RememberInComposition")
@Composable
fun MediaCatalogScreen(profileId: Int = -1) {

    val scrimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
        )
    }

    // ── Layout config ─────────────────────────────────────────────────────────
    val cardsPerRow           = 7
    val cardHorizontalSpacing = 8.dp
    val rowSpacing            = 0.dp     // card padding alone gives a ~20 dp row gap, same as the columns; third row peeks in
    // Under the genre chips (design A): was 118 / 430; the bottom stays at 548.
    val gridOffsetY           = 143.dp
    val gridHeight            = 405.dp
    val navigationCooldownMs  = 80L

    // ── Header config ─────────────────────────────────────────────────────────
    val headerText     = "Media Catalog"
    val headerFontSize = 29f
    val headerOpacity  = 0.95f
    val headerOffsetX  = 55.dp
    val headerOffsetY  = 18.dp


    // ── Virtualized data state ────────────────────────────────────────────────
    // itemsByIndex holds ONLY the currently-loaded items, keyed by absolute index.
    // The grid sees totalCount slots; missing indices render as placeholders.
    val itemsByIndex    = remember { mutableStateMapOf<Int, MediaItem>() }
    val displayDataByIndex = remember { mutableStateMapOf<Int, CardDisplayData>() }
    var totalCount   by remember { mutableIntStateOf(0) }
    var isLoading    by remember { mutableStateOf(true) }
    var loadError    by remember { mutableStateOf<String?>(null) }
    var isNavigating by remember { mutableStateOf(false) }


    // Pages currently loaded OR in-flight. Prevents duplicate fetches.
    val loadedPages   = remember { mutableMapOf<Int, Boolean>() }
    val inFlightPages = remember { mutableMapOf<Int, Boolean>() }
    val fetchMutex    = remember { Mutex() }

    // Genre name → genre_id
    val genreNameToId = remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    val context        = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ── Filter / sort state ───────────────────────────────────────────────────
    var selectedGenre by remember { mutableStateOf(ASSORTED_OPTION) }
    var selectedSort by remember { mutableStateOf(DEFAULT_SORT) }
    var selectedYear      by remember { mutableStateOf(ANY_YEAR) }
    var selectedMediaType by remember { mutableStateOf("movie") }

    var isAnyDropdownExpanded by remember { mutableStateOf(false) }
    var suppressNextHover     by remember { mutableStateOf(false) }

    // ── Search state ──────────────────────────────────────────────────────────
    // The search bar is a button. It pops the honeycomb keyboard up over the
    // catalog, blurred behind it, the same way the home sidebar does; Search
    // (or a finished Voice search) then opens the search page with the text.
    var isSearchBarFocused   by remember { mutableStateOf(false) }
    var showSearchKeyboard   by remember { mutableStateOf(false) }
    var hadSearchKeyboard    by remember { mutableStateOf(false) }

    // ── Focus requesters — control bar ────────────────────────────────────────
    val sortDropdownFocus   = remember { FocusRequester() }
    val yearDropdownFocus   = remember { FocusRequester() }
    val searchBarFocus      = remember { FocusRequester() }
    val moviesFocus         = remember { FocusRequester() }
    val tvShowsFocus        = remember { FocusRequester() }
    // One per genre chip of the current tab.
    val chipFocus = remember(selectedMediaType) {
        genreOptionsFor(selectedMediaType).associateWith { FocusRequester() }
    }
    /** Focus the picked genre's chip (else the first); false if none is laid out yet. */
    fun focusSelectedChip(): Boolean {
        val fr = chipFocus[selectedGenre] ?: chipFocus.values.firstOrNull() ?: return false
        return try { fr.requestFocus(); true } catch (e: IllegalStateException) { false }
    }

    // Closing the search keyboard hands the focus back to the search bar.
    LaunchedEffect(showSearchKeyboard) {
        if (showSearchKeyboard) {
            hadSearchKeyboard = true
        } else if (hadSearchKeyboard) {
            kotlinx.coroutines.android.awaitFrame()
            runCatching { searchBarFocus.requestFocus() }
        }
    }

    // ── Grid focus state (ABSOLUTE INDEX) ─────────────────────────────────────
    var hasGridFocus     by remember { mutableStateOf(false) }
    var focusedAbsIndex  by remember { mutableIntStateOf(-1) }
    /** Back from the grid asked Close Page / Top of Page (owner, v799). */
    var showLeave        by remember { mutableStateOf(false) }
    var lastNavTime      by remember { mutableLongStateOf(0L) }

    val gridState = rememberLazyGridState()

    // Sparse map of FocusRequesters keyed by absolute index.
    // Only alive for currently-composed (visible) cards — ~56 at a time.
    val gridFocusRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }


    DisposableEffect(Unit) {
        onDispose {
            itemsByIndex.clear()
            displayDataByIndex.clear()
            loadedPages.clear()
            inFlightPages.clear()
            gridFocusRequesters.clear()
            totalCount = 0
            isLoading = true
            isNavigating = false
            loadError = null
            selectedGenre = ASSORTED_OPTION
            selectedSort = DEFAULT_SORT
            selectedYear = ANY_YEAR
            selectedMediaType = "movie"
            isAnyDropdownExpanded = false
            suppressNextHover = false
            hasGridFocus = false
            focusedAbsIndex = -1
            lastNavTime = 0L
        }
    }

    // ── Painters ──────────────────────────────────────────────────────────────
    val backgroundPainter = painterResource(id = R.drawable.titlecard_base)
    val focusedPainter    = painterResource(id = R.drawable.titlecard_focused)
    val shadowPainter     = painterResource(id = R.drawable.titlecard_shadow)

    // ── Genre map: load once ──────────────────────────────────────────────────
    LaunchedEffect(Unit) {
        try {
            val genres = ApiClient.trailerApi.getGenres()
            genreNameToId.value = genres.associate { it.name to it.genre_id }
        } catch (e: Exception) {
            android.util.Log.e("MediaCatalog", "Failed to load genres: ${e.message}")
        }
    }

    // ── Sort key mapper ───────────────────────────────────────────────────────
    fun sortKey(): String = when (selectedSort) {
        "Most Popular"    -> "popularity"
        "By Release Date" -> "release_date"
        "A–Z"             -> "title_asc"
        "Z–A"             -> "title_desc"
        "Highest Rated"   -> "rating"
        "Lowest Rated"    -> "rating_asc"   // was "rating": the same list as Highest Rated
        else              -> "popularity"
    }

    // ── Core: fetch a single page by page number ─────────────────────────────
    // Returns the fetched items; updates state as a side effect.
    // Safe to call concurrently — uses inFlightPages + mutex to dedupe.
    suspend fun fetchPage(page: Int): Boolean {
        if (page < 0) return false
        if (loadedPages[page] == true) return true
        if (inFlightPages[page] == true) return true

        fetchMutex.withLock {
            // Double-check under lock
            if (loadedPages[page] == true) return true
            if (inFlightPages[page] == true) return true
            inFlightPages[page] = true
        }

        try {
            val isAnime = selectedGenre == ANIME_OPTION

            // "Anime" is a composite filter, not a real TMDB genre: it means
            // the Animation genre AND Japanese language, spanning BOTH movies
            // and TV. So we resolve "Animation" for genre_id, pass null for
            // media_type (backend treats null as "both"), and constrain the
            // language. Every other filter keeps the existing Movies/TV toggle.
            val genreId = when {
                selectedGenre == ASSORTED_OPTION -> null
                isAnime                          -> genreNameToId.value["Animation"]
                else                             -> genreNameToId.value[selectedGenre]
            }

            // Defensive: if the genre map hasn't loaded yet, don't fire a query
            // that would silently drop the Animation constraint and return every
            // Japanese-language title. The reload guard already prevents this in
            // practice, but bail cleanly if we somehow get here.
            if (isAnime && genreId == null) {
                android.util.Log.w("MediaCatalog", "Anime selected but Animation genre id not loaded yet")
                return false
            }

            // The ingester stores original_language as a display name via
            // format_language() ("ja" → "Japanese"), so we must match the
            // stored string, not the ISO code.
            val originalLanguageParam = if (isAnime) "Japanese" else null

            // Anime respects the Movies/TV toggle: it's just an extra constraint
            // (Animation genre + Japanese language) on top of the selected
            // media_type. Press Movies → anime movies, press TV → anime TV.
            val yearInt = selectedYear.toIntOrNull()
            val decade = decadeRange(selectedYear)
            val response = ApiClient.trailerApi.browseMedia(
                mediaType        = selectedMediaType,
                listType         = null,
                genreId          = genreId,
                year             = yearInt,
                yearFrom         = decade?.first,
                yearTo           = decade?.second,
                limit            = PAGE_SIZE,
                offset           = page * PAGE_SIZE,
                sortBy           = sortKey(),
                watchProvider    = null,
                originalLanguage = originalLanguageParam,
            )
            // Update totalCount only on the first successful fetch of a reset
            if (totalCount == 0) totalCount = response.totalCount

            val baseIndex = page * PAGE_SIZE
            response.items.forEachIndexed { i, item ->
                itemsByIndex[baseIndex + i] = item
                displayDataByIndex[baseIndex + i] = item.toCardDisplayData()
            }
            loadedPages[page] = true
            return true
        } catch (e: Exception) {
            android.util.Log.e("MediaCatalog", "fetchPage($page) failed: ${e.message}")
            loadError = e.message ?: "Failed to load"
            return false
        } finally {
            inFlightPages.remove(page)
        }
    }

    // ── Reset: clear everything and fetch page 0 ─────────────────────────────
    suspend fun resetAndLoadFirstPage() {
        itemsByIndex.clear()
        displayDataByIndex.clear()
        loadedPages.clear()
        inFlightPages.clear()
        gridFocusRequesters.clear()
        totalCount = 0
        focusedAbsIndex = -1
        loadError = null
        isLoading = true
        gridState.scrollToItem(0)

        fetchPage(0)
        isLoading = false
    }

    // ── Window management: load window around focus, evict far-away pages ───
    fun updateWindow(centerAbsIndex: Int) {
        if (totalCount == 0) return
        val totalPages = (totalCount + PAGE_SIZE - 1) / PAGE_SIZE
        val centerPage = (centerAbsIndex / PAGE_SIZE).coerceIn(0, totalPages - 1)

        // Pages we want loaded
        val wantedPages = mutableSetOf<Int>()
        for (offset in -PREFETCH_BEHIND..PREFETCH_AHEAD) {
            val p = centerPage + offset
            if (p in 0 until totalPages) wantedPages.add(p)
        }

        // Fetch missing pages concurrently
        val toFetch = wantedPages.filter { loadedPages[it] != true && inFlightPages[it] != true }
        if (toFetch.isNotEmpty()) {
            coroutineScope.launch {
                toFetch.map { page ->
                    async { fetchPage(page) }
                }.forEach { it.await() }
            }
        }

        // Evict pages outside the window
        val halfWindow = WINDOW_PAGES / 2
        val keepMin = (centerPage - halfWindow).coerceAtLeast(0)
        val keepMax = (centerPage + halfWindow).coerceAtMost(totalPages - 1)
        val toEvict = loadedPages.keys.filter { it < keepMin || it > keepMax }.toList()
        toEvict.forEach { page ->
            val baseIndex = page * PAGE_SIZE
            for (i in 0 until PAGE_SIZE) {
                itemsByIndex.remove(baseIndex + i)
                displayDataByIndex.remove(baseIndex + i)
                gridFocusRequesters.remove(baseIndex + i)
            }
            loadedPages.remove(page)
        }
    }

    // ── Reload on filter/sort/year/mediaType changes ──────────────────────────
    LaunchedEffect(selectedGenre, selectedSort, selectedYear, selectedMediaType, genreNameToId.value) {
        if (genreNameToId.value.isEmpty() && selectedGenre != ASSORTED_OPTION) return@LaunchedEffect
        resetAndLoadFirstPage()
    }

    // ── Auto-land on first card after first load ──────────────────────────────
    LaunchedEffect(isLoading, itemsByIndex.size) {
        if (!isLoading && itemsByIndex.isNotEmpty() && focusedAbsIndex == -1 && hasGridFocus) {
            kotlinx.coroutines.android.awaitFrame()
            focusedAbsIndex = 0
            gridFocusRequesters[0]?.requestFocus()
        }
    }

    // ── Window update trigger (debounced via snapshotFlow) ────────────────────
    LaunchedEffect(Unit) {
        snapshotFlow { focusedAbsIndex }
            .collect { idx ->
                if (idx < 0) return@collect
                updateWindow(idx)
            }
    }

    // ── Helper: get or create a FocusRequester for an absolute index ─────────
    fun requesterFor(absIndex: Int): FocusRequester {
        return gridFocusRequesters.getOrPut(absIndex) { FocusRequester() }
    }

    // ── focusGridItem — now operates on ABSOLUTE index ───────────────────────
    fun focusGridItem(absIndex: Int, scroll: Boolean = true) {
        if (absIndex < 0 || absIndex >= totalCount) return
        focusedAbsIndex = absIndex
        gridFocusRequesters[absIndex]?.requestFocus()
        if (scroll) {
            coroutineScope.launch {
                val scrollSpec = spring<Float>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness    = Spring.StiffnessHigh
                )
                val layoutInfo = gridState.layoutInfo
                val viewportTop = layoutInfo.viewportStartOffset
                val viewportBottom = layoutInfo.viewportEndOffset
                val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == absIndex }

                if (targetItem != null) {
                    val scrollMargin = 40
                    val itemTop = targetItem.offset.y
                    val itemBottom = itemTop + targetItem.size.height
                    when {
                        itemBottom + scrollMargin > viewportBottom -> {
                            gridState.animateScrollBy(
                                (itemBottom + scrollMargin - viewportBottom).toFloat(),
                                animationSpec = scrollSpec
                            )
                        }
                        itemTop - scrollMargin < viewportTop -> {
                            gridState.animateScrollBy(
                                (itemTop - scrollMargin - viewportTop).toFloat(),
                                animationSpec = scrollSpec
                            )
                        }
                    }
                } else {
                    gridState.scrollToItem(
                        index = absIndex,
                        scrollOffset = -40
                    )
                }

                kotlinx.coroutines.android.awaitFrame()
                gridFocusRequesters[absIndex]?.requestFocus()
            }
        }
    }

    // ── Navigate to details ──────────────────────────────────────────────────
    fun navigateToDetails(item: MediaItem) {
        if (isNavigating) return
        isNavigating = true
        coroutineScope.launch {
            try {
                val tmdbId = item.tmdbId
                val mediaType = item.mediaType

                val detailsDeferred = async {
                    ApiClient.trailerApi.getMediaDetails(tmdbId = tmdbId, mediaType = mediaType)
                }
                val episodesDeferred = if (mediaType == "tv") {
                    async {
                        try { EpisodesRepository().getSeasonEpisodes(tmdbId = tmdbId, seasonNumber = 1).episodes }
                        catch (_: Exception) { null }
                    }
                } else null
                val recsDeferred = async {
                    try { RecommendationsRepository().getRecommendations(tmdbId, mediaType) }
                    catch (_: Exception) { emptyList() }
                }

                delay(600)

                val details = detailsDeferred.await()
                val app = context.applicationContext as? BlueHiveApplication
                app?.storePrefetch(
                    BlueHiveApplication.MediaPrefetchData(
                        tmdbId          = tmdbId,
                        mediaType       = mediaType,
                        episodes        = episodesDeferred?.await(),
                        recommendations = recsDeferred.await(),
                    )
                )

                val logoUrl = (details.logos as? String)?.takeIf { it.isNotBlank() } ?: ""
                val genresString = item.genres?.joinToString(", ")?.ifBlank { "N/A" } ?: "N/A"

                val intent = if (mediaType == "movie") {
                    Intent(context, MoviesDetailsScreenCompose::class.java).apply {
                        putExtra("media_type",          details.media_type)
                        putExtra("media_id",            details.tmdb_id)
                        putExtra("media_title",         details.title ?: "")
                        putExtra("poster_url",          details.poster_path ?: "")
                        putExtra("backdrop_url",        details.backdrop_path ?: "")
                        putExtra("youtube_trailer_url", details.youtube_trailer_url ?: "")
                        putExtra("overview",            details.overview ?: "")
                        putExtra("vote_average",        details.vote_average ?: 0.0)
                        putExtra("contentRating",       details.content_rating ?: "N/A")
                        putExtra("original_language",   details.original_language ?: "N/A")
                        putExtra("release_date",        details.release_date ?: "N/A")
                        putExtra("on_streaming",        item.onStreaming == true)
                        putExtra("logo_url",            logoUrl)
                        putExtra("genres",              genresString)
                        putExtra("PROFILE_ID",          profileId)
                    }
                } else {
                    Intent(context, TVShowsDetailsScreenCompose::class.java).apply {
                        putExtra("media_type",          details.media_type)
                        putExtra("media_id",            details.tmdb_id)
                        putExtra("media_title",         details.title ?: "")
                        putExtra("poster_url",          details.poster_path ?: "")
                        putExtra("backdrop_url",        details.backdrop_path ?: "")
                        putExtra("youtube_trailer_url", details.youtube_trailer_url ?: "")
                        putExtra("overview",            details.overview ?: "")
                        putExtra("vote_average",        details.vote_average ?: 0.0)
                        putExtra("contentRating",       details.content_rating ?: "N/A")
                        putExtra("original_language",   details.original_language ?: "N/A")
                        putExtra("release_date",        details.release_date ?: "N/A")
                        putExtra("logo_url",            logoUrl)
                        putExtra("genres",              genresString)
                        putExtra("number_of_seasons",   details.number_of_seasons ?: 0)
                        putExtra("status",              details.status ?: "N/A")
                        putExtra("PROFILE_ID",          profileId)
                    }
                }

                isNavigating = false
                context.startActivity(intent)
            } catch (e: Exception) {
                android.util.Log.e("MediaCatalog", "Navigation failed: ${e.message}")
                isNavigating = false
            }
        }
    }

    // ── Shared button colors ──────────────────────────────────────────────────
    // Movies / TV Shows: the SAME colours as the home page's Movies / TV Shows /
    // Anime tabs (home/HomeStyle.kt RADIO_COLORS), Favorites and Watch History;
    // owner, 2026-11-26. Copies: change all of them together. Was a navy set:
    // 192C6F / 4C63AC / 101628.
    val mainDefault          = Color(0xFF2840AE)   // Home Spotlight (owner's pick A, 2026-12-04); was 1660F3
    val mainFocused          = Color(0xFF3352DF)   // was 5A8EF6
    val mainToggled          = Color(0xFF141729)
    val secondDefault        = Color(0xFF0F1A4D)   // was 072E7E
    val secondFocused        = Color(0xFF16246A)   // was 093DA6
    val secondToggled        = Color(0xFF1C1F36)
    val textUnfocused        = Color.White
    val textFocused          = Color.White
    val textUnfocusedToggled = Color(0xFF41445A)   // was 5C607A
    val textToggledFocus     = Color.White
    val gridAlpha by remember { derivedStateOf { if (isAnyDropdownExpanded) 0.08f else 1f } }

    // ─────────────────────────────────────────────────────────────────────────
    //  UI
    // ─────────────────────────────────────────────────────────────────────────

    // With the search keyboard up, the catalog blurs behind it -- the same GPU
    // blur home puts behind the sidebar (API 31+; older boxes go without).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .hiveBackdropBlur(showSearchKeyboard)
    ) {

        Image(
            painter            = homeBackdropPainter(),
            contentDescription = null,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
        )

        // ── Header ────────────────────────────────────────────────────────────
        Text(
            text       = headerText,
            fontSize   = headerFontSize.sp,
            fontFamily = AppTypography.lalezarRegular,
            color      = Color.White.copy(alpha = headerOpacity),
            modifier   = Modifier
                .align(Alignment.TopStart)
                .offset(x = headerOffsetX, y = headerOffsetY),
        )



        // ── Control bar — DirectionDown goes to the genre chips ──────────────
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .wrapContentHeight(unbounded = true)
                .zIndex(10f)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.DirectionDown &&
                        !isAnyDropdownExpanded
                    ) {
                        if (focusSelectedChip()) BlueHiveApplication.playHoverSound()
                        true
                    } else false
                }
        ) {

            // ── Search bar ────────────────────────────────────────────────────────
            CatalogSearchBar(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = SEARCH_BAR_X, y = CONTROLS_ROW_Y + 4.dp)
                    .zIndex(1f),
                // No glow while the keyboard is up -- it has the focus, the
                // same rule as the home sidebar behind its keyboard.
                isFocused = isSearchBarFocused && !showSearchKeyboard,
                onFocusChange = { isSearchBarFocused = it },
                barFocusRequester = searchBarFocus,
                onOpen = { showSearchKeyboard = true },
            )

            // Always called: it builds itself hidden once the catalog
            // settles, so a press only has to show it (v627).
            run {
                HoneycombKeyboardPopup(
                    visible = showSearchKeyboard,
                    onSearch = { query ->
                        showSearchKeyboard = false
                        openSearchScreen(context, profileId, query)
                    },
                    onDismiss = { showSearchKeyboard = false },
                )
            }

            // ── Movies button ─────────────────────────────────────────────────────
            ModularButton(
                textConfig = ModularButtonTextConfig(text = "Movies", fontSize = 10f),
                isToggleable = true,
                externalToggled = selectedMediaType == "movie",
                isFocusable = selectedMediaType != "movie",
                fontFamily = AppTypography.interBold,
                focusRequester = moviesFocus,
                onClick = {
                    selectedGenre = genreForTab(selectedGenre, "movie")
                    selectedMediaType = "movie"
                    suppressNextHover = true
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        tvShowsFocus.requestFocus()
                    }, 50)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = MEDIA_TYPE_BUTTON_X, y = MEDIA_TYPE_BUTTON_Y)
                    .onFocusChanged {
                        if (it.isFocused) {
                            if (!suppressNextHover) BlueHiveApplication.playHoverSound()
                            else suppressNextHover = false
                        }
                    }
                    .onKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                        when (event.key) {
                            Key.DirectionLeft -> { searchBarFocus.requestFocus(); true }
                            // TV Shows is the picked one (not focusable) whenever
                            // Movies has the focus: on to Sort.
                            Key.DirectionRight -> { sortDropdownFocus.requestFocus(); true }
                            Key.DirectionUp -> true
                            else -> false
                        }
                    },
                dimensions = catalogButtonDimensions(MEDIA_TYPE_BUTTON_W),
                colors = catalogButtonColors(
                    mainDefault,
                    mainFocused,
                    mainToggled,
                    secondDefault,
                    secondFocused,
                    secondToggled,
                    textFocused,
                    textUnfocused,
                    textUnfocusedToggled,
                    textToggledFocus
                ),
                glowConfig = catalogButtonGlowConfig(),
                animationConfig = catalogButtonAnimationConfig(),
            )

            // ── TV Shows button ───────────────────────────────────────────────────
            ModularButton(
                textConfig = ModularButtonTextConfig(text = "TV Shows", fontSize = 10f),
                isToggleable = true,
                externalToggled = selectedMediaType == "tv",
                isFocusable = selectedMediaType != "tv",
                fontFamily = AppTypography.interBold,
                focusRequester = tvShowsFocus,
                onClick = {
                    selectedGenre = genreForTab(selectedGenre, "tv")
                    selectedMediaType = "tv"
                    suppressNextHover = true
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        moviesFocus.requestFocus()
                    }, 50)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = MEDIA_TYPE_BUTTON_X + MEDIA_TYPE_SPACING_X, y = MEDIA_TYPE_BUTTON_Y)
                    .onFocusChanged {
                        if (it.isFocused) {
                            if (!suppressNextHover) BlueHiveApplication.playHoverSound()
                            else suppressNextHover = false
                        }
                    }
                    .onKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                        when (event.key) {
                            // Movies is the picked one whenever TV Shows has the
                            // focus: back to the search bar.
                            Key.DirectionLeft -> { searchBarFocus.requestFocus(); true }
                            Key.DirectionRight -> { sortDropdownFocus.requestFocus(); true }
                            Key.DirectionUp -> true
                            else -> false
                        }
                    },
                dimensions = catalogButtonDimensions(MEDIA_TYPE_BUTTON_W),
                colors = catalogButtonColors(
                    mainDefault,
                    mainFocused,
                    mainToggled,
                    secondDefault,
                    secondFocused,
                    secondToggled,
                    textFocused,
                    textUnfocused,
                    textUnfocusedToggled,
                    textToggledFocus
                ),
                glowConfig = catalogButtonGlowConfig(),
                animationConfig = catalogButtonAnimationConfig(),
            )

            // ── Sort dropdown ─────────────────────────────────────────────────────
            HistoryDropdown(
                label = "Sort",
                options = SORT_OPTIONS,
                selectedOption = selectedSort,
                onOptionSelected = { selectedSort = it },
                buttonWidth = SORT_DROPDOWN_W,
                externalFocusRequester = sortDropdownFocus,
                onExpandedChanged = { isAnyDropdownExpanded = it },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = SORT_DROPDOWN_X, y = CONTROLS_ROW_Y)
                    .zIndex(1f),
            )

            // ── Year dropdown ─────────────────────────────────────────────────────
            HistoryDropdown(
                label = "Year",
                options = YEAR_OPTIONS,
                selectedOption = selectedYear,
                onOptionSelected = { selectedYear = it },
                buttonWidth = YEAR_DROPDOWN_W,
                dropdownMaxHeight = 237.dp,
                externalFocusRequester = yearDropdownFocus,
                onExpandedChanged = { isAnyDropdownExpanded = it },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = YEAR_DROPDOWN_X, y = CONTROLS_ROW_Y)
                    .zIndex(1f),
            )
        }

        // ── Genre chips (design A) — Down into the grid, Up to the control row ──
        CatalogGenreChips(
            options   = genreOptionsFor(selectedMediaType),
            selected  = selectedGenre,
            chipFocus = chipFocus,
            onSelect  = { selectedGenre = it },
            modifier  = Modifier
                .align(Alignment.TopStart)
                .offset(x = SEARCH_BAR_X - 5.dp, y = CHIPS_Y)
                .zIndex(5f)
                .graphicsLayer { alpha = gridAlpha }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> {
                            if (totalCount > 0) {
                                coroutineScope.launch {
                                    val target = if (focusedAbsIndex >= 0) focusedAbsIndex else 0
                                    if (target == 0) gridState.scrollToItem(0)
                                    repeat(3) { kotlinx.coroutines.android.awaitFrame() }
                                    focusedAbsIndex = target
                                    gridFocusRequesters[target]?.requestFocus()
                                }
                            }
                            true
                        }
                        Key.DirectionUp -> {
                            BlueHiveApplication.playHoverSound()
                            when {
                                selectedMediaType != "movie" -> moviesFocus.requestFocus()
                                else -> tvShowsFocus.requestFocus()
                            }
                            true
                        }
                        else -> false
                    }
                },
        )

        // ── Grid ──────────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = gridOffsetY)
                .width(860.dp)
                .height(gridHeight)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                        // Asks Close Page / Top of Page (owner, v799); was straight to the top.
                        showLeave = true
                        true
                    } else false
                },
        ) {
            if (!isLoading && totalCount == 0 && loadError == null) {
                CatalogEmptyState(
                    title = "No content found",
                    body  = "Try changing the filter, year, or switching between Movies and TV Shows.",
                )
            } else if (loadError != null && itemsByIndex.isEmpty()) {
                CatalogEmptyState(
                    title = "Failed to load catalog",
                    body  = loadError ?: "",
                )
            } else {
                // Grid has totalCount slots. items() gives us (0 until totalCount) indices.
                LazyVerticalGrid(
                    columns               = GridCells.Fixed(cardsPerRow),
                    state                 = gridState,
                    userScrollEnabled     = false,
                    modifier              = Modifier
                        .fillMaxSize()
                        // Cards scrolled up under the chips fade out (owner, 2026-11-29: as on Themed Content).
                        .topFade { if (gridState.firstVisibleItemIndex >= cardsPerRow) Float.MAX_VALUE else gridState.firstVisibleItemScrollOffset.toFloat() }
                        .graphicsLayer { alpha = gridAlpha }
                        .focusGroup()
                        .onFocusChanged { fs -> hasGridFocus = fs.hasFocus },
                    contentPadding        = PaddingValues(bottom = 50.dp),
                    horizontalArrangement = Arrangement.spacedBy(cardHorizontalSpacing),
                    verticalArrangement   = Arrangement.spacedBy(rowSpacing),
                ) {
                    items(
                        count = totalCount,
                        key   = { absIndex -> "slot-$absIndex" },
                    ) { absIndex ->

                        val item = itemsByIndex[absIndex]
                        val isItemFocused by remember(absIndex) {
                            derivedStateOf { hasGridFocus && focusedAbsIndex == absIndex }
                        }
                        val requester = requesterFor(absIndex)

                        val displayData     = displayDataByIndex[absIndex]
                        val releaseDateText = displayData?.releaseDateText
                        val runTimeText     = displayData?.runTimeText

                        // MutableState, not a delegated var: runTitleCardPress flips
                        // these from a coroutine after this composition.
                        val isPressed = remember { mutableStateOf(false) }
                        val pressBusy = remember { mutableStateOf(false) }
                        val cardScale by animateFloatAsState(
                            targetValue   = if (isPressed.value) TitleCardPress.SCALE else 1f,
                            animationSpec = tween(
                                if (isPressed.value) TitleCardPress.SHRINK_MS else TitleCardPress.REGROW_MS
                            ),
                            label         = "cardScale",
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(112.dp)
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                },
                        ) {
                            // If item is loaded, render real MediaCard.
                            // Otherwise render a placeholder that's still focusable so
                            // D-pad navigation works through unloaded regions.
                            MediaCard(
                                mediaItem         = item ?: PLACEHOLDER_MEDIA,
                                isFocused         = isItemFocused,
                                backgroundPainter = backgroundPainter,
                                focusedPainter    = focusedPainter,
                                shadowPainter     = shadowPainter,
                                releaseDateText   = releaseDateText,
                                runTimeText       = runTimeText,
                                rating            = item?.voteAverage?.takeIf { it > 0.0 },
                                allowHardwareBitmaps = true,
                                modifier          = Modifier
                                    .focusable()
                                    .wrapContentSize(unbounded = true)
                                    .focusRequester(requester)
                                    .onFocusChanged { fs ->
                                        if (fs.isFocused) {
                                            focusedAbsIndex = absIndex
                                            if (item != null) BlueHiveApplication.playHoverSound()
                                        }
                                    }
                                    .onKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyUp) {
                                            // Release no longer ends the dip — runTitleCardPress
                                            // owns the whole sequence, so a quick tap animates
                                            // identically to a long hold.
                                            return@onKeyEvent false
                                        }
                                        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                        val now = System.currentTimeMillis()

                                        when (event.key) {
                                            Key.DirectionLeft -> {
                                                if (now - lastNavTime < navigationCooldownMs) return@onKeyEvent true
                                                lastNavTime = now
                                                if (focusedAbsIndex > 0) focusGridItem(focusedAbsIndex - 1)
                                                true
                                            }
                                            Key.DirectionRight -> {
                                                if (now - lastNavTime < navigationCooldownMs) return@onKeyEvent true
                                                lastNavTime = now
                                                if (focusedAbsIndex < totalCount - 1) focusGridItem(focusedAbsIndex + 1)
                                                true
                                            }
                                            Key.DirectionUp -> {
                                                if (now - lastNavTime < navigationCooldownMs) return@onKeyEvent true
                                                lastNavTime = now
                                                val target = focusedAbsIndex - cardsPerRow
                                                if (target >= 0) {
                                                    focusGridItem(target)
                                                } else {
                                                    // Top row: up to the genre chips (design A).
                                                    if (!focusSelectedChip()) searchBarFocus.requestFocus()
                                                    BlueHiveApplication.playHoverSound()
                                                }
                                                true
                                            }
                                            Key.DirectionDown -> {
                                                if (now - lastNavTime < navigationCooldownMs) return@onKeyEvent true
                                                lastNavTime = now
                                                val target = focusedAbsIndex + cardsPerRow
                                                if (target < totalCount) {
                                                    focusGridItem(target)
                                                    BlueHiveApplication.playTitleCardNavigation()
                                                } else {
                                                    val lastIndex = totalCount - 1
                                                    val lastRowStart = (lastIndex / cardsPerRow) * cardsPerRow
                                                    if (focusedAbsIndex < lastRowStart) {
                                                        focusGridItem(lastIndex)
                                                        BlueHiveApplication.playTitleCardNavigation()
                                                    }
                                                }
                                                true
                                            }
                                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                                if (item != null) {
                                                    // Sound now, navigation after the
                                                    // animation — see TitleCardPress.
                                                    BlueHiveApplication.playClickSound()
                                                    coroutineScope.runTitleCardPress(isPressed, pressBusy) {
                                                        navigateToDetails(item)
                                                    }
                                                }
                                                true
                                            }
                                            else -> false
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }

        // ── Bottom fade scrim ─────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(65.dp)
                .background(scrimBrush)
        )

        // No scroll bar here (owner, v823): it came in v820 with Favorites and
        // Themed Content and was taken out again.

        // ── Back from the grid: Close Page / Top of Page (owner, v799) ───────
        if (showLeave) {
            com.example.bluehive.utilities.LeavePageOverlay(
                pageName = "Media Catalog",
                onTop    = { showLeave = false; searchBarFocus.requestFocus() },
                onStay   = { showLeave = false; gridFocusRequesters[focusedAbsIndex]?.requestFocus() },
            )
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  Placeholder media item used for empty (unloaded) grid slots
// ─────────────────────────────────────────────────────────────────────────────

private val PLACEHOLDER_MEDIA = MediaItem(
    tmdbId           = -1,
    mediaId          = -1,
    title            = "",
    mediaType        = "",
    posterUrl        = null,
    backdropUrl      = null,
    logoUrl          = null,
    overview         = null,
    releaseDate      = null,
    status           = null,
    voteAverage      = null,
    voteCount        = null,
    popularity       = null,
    popularityRank   = null,
    originalLanguage = null,
    numberOfSeasons  = null,
    numberOfEpisodes = null,
    contentRating    = null,
    runtime          = null,
    budget           = null,
    revenue          = null,
    trailerUrl       = null,
    genres           = null,
    similarItems     = null,
    whereToWatch     = null,
)


private data class CardDisplayData(
    val releaseDateText: String?,
    val runTimeText: String?,
)

private fun MediaItem.toCardDisplayData(): CardDisplayData {
    // Both strings come from TitleCardFormat so every row in the app agrees —
    // see that file for what the four hand-written copies had drifted into.
    val releaseDateText = com.example.bluehive.utilities.TitleCardFormat
        .releaseDate(releaseDate)
    val runTimeText = com.example.bluehive.utilities.TitleCardFormat
        .meta(mediaType, runtime, numberOfSeasons)
    return CardDisplayData(releaseDateText, runTimeText)
}


// ─────────────────────────────────────────────────────────────────────────────
//  Search bar — a button into the honeycomb search screen
// ─────────────────────────────────────────────────────────────────────────────

// It used to be a text field on the system keyboard. The honeycomb keyboard
// has its own keys and voice, so this only has to bring it up.
@Composable
private fun CatalogSearchBar(
    modifier: Modifier = Modifier,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    barFocusRequester: FocusRequester,
    onOpen: () -> Unit,
) {
    Box(
        modifier = modifier
            .focusRequester(barFocusRequester)
            .onFocusChanged { onFocusChange(it.isFocused) }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        BlueHiveApplication.playClickSound()
                        onOpen()
                        true
                    }
                    Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown -> {
                        BlueHiveApplication.playHoverSound()
                        false
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onOpen() }
    ) {
        // Design A: the sidebar's search look -- rounded, dark, a light-blue
        // edge on deep blue when focused (was a flat box with a glow picture).
        val shape = RoundedCornerShape(7.dp)
        Box(
            modifier = Modifier
                .width(SEARCH_BAR_W)
                .height(26.dp)
                .offset(y = (-4).dp)
                .clip(shape)
                .background(if (isFocused) Color(0xFF1E3A8A) else CHIP_FILL)
                .border(if (isFocused) 1.5.dp else 1.dp, if (isFocused) Color(0xFF60A5FA) else CHIP_EDGE, shape)
        ) {
            Image(
                painter = painterResource(R.drawable.magnifying_glass_raw_image),
                contentDescription = "Search",
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 9.dp)
                    .size(13.dp)
                    .graphicsLayer(alpha = if (isFocused) 1f else 0.7f)
            )

            Text(
                text = "Search catalog…",
                color = if (isFocused) Color.White else Color(0xFF9A9AA4),
                fontSize = 10.5.sp,
                fontFamily = AppTypography.interRegular,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 29.dp)
            )
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  Genre chips (design A, 2026-11-26)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The genres of the current tab as a row of masking-tape labels (GenreTapes.kt),
 * scrolled sideways by the focus (a focused tape brings itself into view).
 * The picked one is fresh tape in blue marker; the focused one bright and tilted. The row fades at an edge
 * that has more chips beyond it, and a "›" shows while there are more to the right.
 */
@Composable
private fun CatalogGenreChips(
    options: List<String>,
    selected: String,
    chipFocus: Map<String, FocusRequester>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    Box(modifier) {
        Row(
            modifier = Modifier
                .width(CHIPS_W)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fade = 28.dp.toPx() / size.width
                    val left = scroll.value > 0
                    val right = scroll.value < scroll.maxValue
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to (if (left) Color.Transparent else Color.Black),
                            fade to Color.Black,
                            1f - fade to Color.Black,
                            1f to (if (right) Color.Transparent else Color.Black),
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .horizontalScroll(scroll)
                // Room for a tilted, enlarged tape; the row is moved left by
                // the extra so the first tape still starts at x 58.
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(TAPE_GAP),
        ) {
            options.forEachIndexed { index, genre ->
                val fr = chipFocus[genre] ?: remember(genre) { FocusRequester() }
                GenreTape(
                    index          = index,
                    text           = if (genre == ASSORTED_OPTION) ALL_GENRES_LABEL else genre,
                    selected       = genre == selected,
                    focusRequester = fr,
                    onSelect       = { onSelect(genre) },
                )
            }
        }
        if (scroll.value < scroll.maxValue) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = CHIPS_W + 2.dp, y = 6.dp + (TAPE_HEIGHT - CHIP_HEIGHT) / 2)
                    .size(CHIP_HEIGHT)
                    .clip(CircleShape)
                    .background(CHIP_FILL)
                    .border(1.dp, CHIP_EDGE, CircleShape),
            ) {
                Text("›", color = Color(0xFFCBD2E0), fontSize = 13.sp, fontFamily = AppTypography.interBold)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Empty state (unchanged)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CatalogEmptyState(title: String, body: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(Color(0xFF121213), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF3A3737), RoundedCornerShape(12.dp))
                .padding(horizontal = 40.dp, vertical = 32.dp)
                .height(130.dp)
                .width(520.dp),
        ) {
            Text(
                text       = title,
                color      = Color.White,
                fontFamily = AppTypography.interBold,
                fontWeight = FontWeight.Bold,
                fontSize   = 20.sp,
                textAlign  = TextAlign.Center,
                modifier   = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            Text(
                text       = body,
                color      = Color(0xFFAAAAAA),
                fontFamily = AppTypography.interSemiBold,
                fontWeight = FontWeight.Normal,
                fontSize   = 13.sp,
                textAlign  = TextAlign.Center,
                modifier   = Modifier.fillMaxWidth().offset(y = 8.dp),
            )
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  Shared button helpers (unchanged)
// ─────────────────────────────────────────────────────────────────────────────

internal fun catalogButtonDimensions(buttonWidth: androidx.compose.ui.unit.Dp) =
    ModularButtonDimensions(
        mainWidth          = buttonWidth,
        mainHeight         = 27.dp,
        mainYOffset        = 6.5.dp,
        secondWidth        = buttonWidth,
        secondHeight       = 12.dp,
        secondYOffset      = 26.dp,
        mainCornerRadius   = 7f,
        secondCornerRadius = 8f,
        shadowHeight       = 12.dp,
        glowWidth          = buttonWidth + 14.2.dp,
        glowHeight         = 41.dp,
    )

internal fun catalogButtonColors(
    mainDefault: Color, mainFocused: Color, mainToggled: Color,
    secondDefault: Color, secondFocused: Color, secondToggled: Color,
    textFocused: Color, textUnfocused: Color,
    textUnfocusedToggled: Color, textToggledFocus: Color,
) = ModularButtonColors(
    mainDefault          = mainDefault,
    mainToggled          = mainToggled,
    mainFocused          = mainFocused,
    secondDefault        = secondDefault,
    secondToggled        = secondToggled,
    secondFocused        = secondFocused,
    textFocused          = textFocused,
    textUnfocused        = textUnfocused,
    textUnfocusedToggled = textUnfocusedToggled,
    // The picked tab's text: the home tabs' grey (RADIO_COLORS.textToggled).
    textToggled          = Color(0xFF41445A),
    textToggledFocus     = textToggledFocus,
    // HOME SPOTLIGHT (owner's pick A, 2026-12-04, docs/mockups/type-tabs): the
    // home tabs' S4 light from the top left + soft white edge (home/HomeStyle.kt
    // RADIO_COLORS; a copy, catalog may not use home).
    spot                 = listOf(Color(0xFF5571E6), Color(0xFF2840AE), Color(0xFF15226A)),
    spotFocused          = listOf(Color(0xFF7A92F0), Color(0xFF3352DF), Color(0xFF1B2C88)),
    spotToggled          = listOf(Color(0xFF303343), Color(0xFF141729), Color(0xFF0C0E19)),
    outline              = Color(0x24FFFFFF),   // 14% white
    outlineFocused       = Color(0x38FFFFFF),   // 22% white
)

internal fun catalogButtonGlowConfig() =
    ModularButtonGlowConfig(
        enabled               = true,
        defaultRes            = R.drawable.button_focus_wide_glow,
        offsetX               = (-6.85).dp,
        offsetY               = 7.dp,
        cornerRadius          = 100.dp,
        fadeOutDurationMillis = 200,
        fadeInDurationMillis  = 400,
    )

internal fun catalogButtonAnimationConfig() =
    ModularButtonAnimationConfig(
        pressOffset           = 3.5.dp,
        textOffsetDefault     = 7.9.dp,
        textOffsetPressed     = 9.9.dp,
        durationMillis        = 110,
        bounceBackDelayMillis = 200,
    )





@androidx.compose.ui.tooling.preview.Preview(
    showBackground = true,
    widthDp = 960,
    heightDp = 540,
    name = "Catalog Control Bar"
)
@Composable
private fun PreviewCatalogControlBar() {
    // Movies / TV Shows: the SAME colours as the home page's Movies / TV Shows /
    // Anime tabs (home/HomeStyle.kt RADIO_COLORS), Favorites and Watch History;
    // owner, 2026-11-26. Copies: change all of them together. Was a navy set:
    // 192C6F / 4C63AC / 101628.
    val mainDefault          = Color(0xFF2840AE)   // Home Spotlight (owner's pick A, 2026-12-04); was 1660F3
    val mainFocused          = Color(0xFF3352DF)   // was 5A8EF6
    val mainToggled          = Color(0xFF141729)
    val secondDefault        = Color(0xFF0F1A4D)   // was 072E7E
    val secondFocused        = Color(0xFF16246A)   // was 093DA6
    val secondToggled        = Color(0xFF1C1F36)
    val textUnfocused        = Color.White
    val textFocused          = Color.White
    val textUnfocusedToggled = Color(0xFF41445A)   // was 5C607A
    val textToggledFocus     = Color.White

    var selectedGenre        by remember { mutableStateOf(ASSORTED_OPTION) }
    var selectedSort         by remember { mutableStateOf(DEFAULT_SORT) }
    var selectedYear         by remember { mutableStateOf(ANY_YEAR) }
    var selectedMediaType    by remember { mutableStateOf("movie") }
    var isSearchBarFocused   by remember { mutableStateOf(true) }

    val sortFR      = remember { FocusRequester() }
    val yearFR      = remember { FocusRequester() }
    val searchBarFR = remember { FocusRequester() }
    val moviesFR    = remember { FocusRequester() }
    val tvFR        = remember { FocusRequester() }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0E1A))) {

        HistoryDropdown(
            label = "Sort", options = SORT_OPTIONS,
            selectedOption = selectedSort, onOptionSelected = { selectedSort = it },
            buttonWidth = SORT_DROPDOWN_W, dropdownMaxHeight = 437.dp,
            externalFocusRequester = sortFR,
            modifier = Modifier.align(Alignment.TopStart).offset(x = SORT_DROPDOWN_X, y = CONTROLS_ROW_Y).zIndex(1f),
        )
        HistoryDropdown(
            label = "Year", options = YEAR_OPTIONS,
            selectedOption = selectedYear, onOptionSelected = { selectedYear = it },
            buttonWidth = YEAR_DROPDOWN_W, dropdownMaxHeight = 237.dp, externalFocusRequester = yearFR,
            modifier = Modifier.align(Alignment.TopStart).offset(x = YEAR_DROPDOWN_X, y = CONTROLS_ROW_Y).zIndex(1f),
        )
        CatalogGenreChips(
            options = genreOptionsFor(selectedMediaType), selected = selectedGenre,
            chipFocus = remember(selectedMediaType) { genreOptionsFor(selectedMediaType).associateWith { FocusRequester() } },
            onSelect = { selectedGenre = it },
            modifier = Modifier.align(Alignment.TopStart).offset(x = SEARCH_BAR_X - 5.dp, y = CHIPS_Y),
        )
        CatalogSearchBar(
            modifier = Modifier.align(Alignment.TopStart).offset(x = SEARCH_BAR_X, y = CONTROLS_ROW_Y + 4.dp).zIndex(1f),
            isFocused = isSearchBarFocused,
            onFocusChange = { isSearchBarFocused = it },
            barFocusRequester = searchBarFR,
            onOpen = {},
        )
        ModularButton(
            textConfig = ModularButtonTextConfig(text = "Movies", fontSize = 10f),
            isToggleable = true, externalToggled = selectedMediaType == "movie",
            isFocusable = selectedMediaType != "movie", fontFamily = AppTypography.interBold,
            focusRequester = moviesFR, onClick = { selectedMediaType = "movie" },
            modifier = Modifier.align(Alignment.TopStart).offset(x = MEDIA_TYPE_BUTTON_X, y = MEDIA_TYPE_BUTTON_Y),
            dimensions = catalogButtonDimensions(MEDIA_TYPE_BUTTON_W),
            colors = catalogButtonColors(mainDefault, mainFocused, mainToggled, secondDefault, secondFocused, secondToggled, textFocused, textUnfocused, textUnfocusedToggled, textToggledFocus),
            glowConfig = catalogButtonGlowConfig(), animationConfig = catalogButtonAnimationConfig(),
        )
        ModularButton(
            textConfig = ModularButtonTextConfig(text = "TV Shows", fontSize = 10f),
            isToggleable = true, externalToggled = selectedMediaType == "tv",
            isFocusable = selectedMediaType != "tv", fontFamily = AppTypography.interBold,
            focusRequester = tvFR, onClick = { selectedMediaType = "tv" },
            modifier = Modifier.align(Alignment.TopStart).offset(x = MEDIA_TYPE_BUTTON_X + MEDIA_TYPE_SPACING_X, y = MEDIA_TYPE_BUTTON_Y),
            dimensions = catalogButtonDimensions(MEDIA_TYPE_BUTTON_W),
            colors = catalogButtonColors(mainDefault, mainFocused, mainToggled, secondDefault, secondFocused, secondToggled, textFocused, textUnfocused, textUnfocusedToggled, textToggledFocus),
            glowConfig = catalogButtonGlowConfig(), animationConfig = catalogButtonAnimationConfig(),
        )
    }
}