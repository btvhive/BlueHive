package com.example.bluehive.sidebarComponents

import android.app.Activity
import android.util.Log
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.em
import com.example.bluehive.BuildConfig
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.versionLine
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R
import com.example.bluehive.searchBarComponent.HoneycombKeyboardPopup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

// Sidebar menu item data class
data class SidebarMenuItem(
    val id: String,
    val iconRes: Int,
    val label: String,
    val onClick: () -> Unit,
    val customXOffset: Dp = 0.dp,
    val customIconYOffset: Dp = 0.dp,
)


// ── Sidebar profile avatar config ─────────────────────────────────────────────
private val SIDEBAR_AVATAR_WIDTH: Dp  = 20.dp
private val SIDEBAR_AVATAR_HEIGHT: Dp = 20.dp


@Composable
fun HomeScreenSidebarCompose(
    focusRequester:   FocusRequester,
    // Read when focus asks, not when this composes (v826): Back's "Open Sidebar"
    // moves focus here in the same key press that makes the sidebar focusable,
    // before any recomposition. See HomeScreen's onOpenSidebar.
    canFocus:         () -> Boolean,
    profileAvatarRes: Int = R.drawable.avatar1,
    profileName:      String = "",
    onFocusChanged:   (Boolean) -> Unit,
    onExitToRight:    () -> Unit,
    onProfileClick:      () -> Unit = {},
    onSearchSubmit:      (String) -> Unit = {},
    onMediaCatalogClick: () -> Unit = {},
    onSettingsClick:     () -> Unit = {},
    onFavoritesClick:    () -> Unit = {},
    onLiveTvClick:       () -> Unit = {},
    onThemedContentClick: () -> Unit = {},
    onChangelogClick:    () -> Unit = {},   // kept for caller compatibility (Movies/TV Shows removed)
    onHistoryClick:      () -> Unit = {},
) {
    val sidebarInteraction = remember { MutableInteractionSource() }
    var isSidebarFocused by remember { mutableStateOf(false) }
    var hasEverBeenFocused by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    // ── Inline search overlay state ─────────────────────────────────────────
    var isSearchActive      by remember { mutableStateOf(false) }
    var hasSearchBeenActive by remember { mutableStateOf(false) }

    // When the overlay closes, hand focus back to the sidebar Image.
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            hasSearchBeenActive = true
        } else if (hasSearchBeenActive) {
            kotlinx.coroutines.android.awaitFrame()
            focusRequester.requestFocus()
        }
    }

    // Get activity from context
    val context = LocalContext.current
    val activity = context as? Activity

    if (activity == null) {
        Log.e("SIDEBAR", "❌ Activity is null!")
    }

    val baseW = 25.5.dp
    val expandedW = PANEL_WIDTH

    // Define menu items — NEW ORDER (Movies & TV Shows removed)
    val menuItems = remember {
        listOf(
            SidebarMenuItem(
                id = "profiles",
                iconRes = profileAvatarRes,
                label = "Profiles",
                onClick = onProfileClick,
                customXOffset = (-2).dp,
            ),
            SidebarMenuItem(
                id = "search",
                iconRes = R.drawable.magnifying_glass_raw_image,
                label = "Search Bar",
                onClick = {},  // activation handled in onKeyEvent — opens inline overlay
                customIconYOffset = 0.7.dp,
            ),
            SidebarMenuItem(
                id = "mediacatalog",
                iconRes = R.drawable.media_catalog,
                label = "Media Catalog",
                onClick = onMediaCatalogClick,
                customIconYOffset = 0.7.dp,
            ),
            SidebarMenuItem(
                id = "livetv",
                iconRes = R.drawable.livetv,
                label = "Live TV",
                onClick = onLiveTvClick,
            ),
            // Themed rows (Lifetime, Nostalgia, ...), 2026-11-28: under WATCH.
            SidebarMenuItem(
                id = "themedcontent",
                iconRes = R.drawable.themed_content,
                label = "Themed Content",
                onClick = onThemedContentClick,
            ),
            SidebarMenuItem(
                id = "favorites",
                iconRes = R.drawable.favourite,
                label = "Favorites",
                onClick = onFavoritesClick,
                customIconYOffset = 0.7.dp,
            ),
            SidebarMenuItem(
                id = "history",
                iconRes = R.drawable.history,
                label = "Watch History",
                onClick = onHistoryClick,
                customIconYOffset = 0.7.dp,
            ),
            SidebarMenuItem(
                id = "settings",
                iconRes = R.drawable.settings,
                label = "Settings",
                onClick = onSettingsClick,
                customIconYOffset = 0.7.dp,
            ),
            SidebarMenuItem(
                id = "reboot",
                iconRes = R.drawable.reboot,
                label = "Reboot",
                onClick = {
                    activity?.let {
                        Log.d("SIDEBAR", "🔴 Reboot button clicked")
                        SidebarReboot.performReboot(it, showConfirmation = true)
                    } ?: Log.e("SIDEBAR", "❌ Activity null on click")
                },
                customIconYOffset = 0.8.dp,
            )
        )
    }

    Box {
        // ========================================
        // BASE LAYER (always visible)
        // ========================================
        Image(
            painter = painterResource(id = R.drawable.sidebar),
            contentDescription = "Sidebar",
            modifier = Modifier
                .offset(x = 0.dp, y = 0.dp)
                .width(baseW)
                .fillMaxHeight()
                .focusRequester(focusRequester)
                .focusProperties { this.canFocus = canFocus() }
                .onFocusChanged { state ->
                    isSidebarFocused = state.isFocused
                    if (state.isFocused || !isSearchActive) {
                        onFocusChanged(state.isFocused)
                    }

                    if (state.isFocused && !hasEverBeenFocused) {
                        hasEverBeenFocused = true
                        selectedIndex = 0
                        Log.d("SIDEBAR", "✅ First time focused - enabling panel rendering")
                    }
                }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionLeft -> true

                            Key.DirectionRight -> {
                                if (isSidebarFocused) {
                                    BlueHiveApplication.playHoverSound()
                                    onExitToRight()
                                    Log.d("SIDEBAR", "➡️ RIGHT - leaving sidebar")
                                    true
                                } else false
                            }

                            Key.DirectionUp -> {
                                if (isSidebarFocused && selectedIndex > 0) {
                                    selectedIndex--
                                    BlueHiveApplication.playHoverSound()
                                    Log.d("SIDEBAR", "⬆️ UP - selected: ${menuItems[selectedIndex].label}")
                                }
                                true
                            }

                            Key.DirectionDown -> {
                                if (isSidebarFocused && selectedIndex < menuItems.lastIndex) {
                                    selectedIndex++
                                    BlueHiveApplication.playHoverSound()
                                    Log.d("SIDEBAR", "⬇️ DOWN - selected: ${menuItems[selectedIndex].label}")
                                }
                                true
                            }

                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (isSidebarFocused) {
                                    BlueHiveApplication.playClickSound()
                                    if (menuItems[selectedIndex].id == "search") {
                                        isSearchActive = true
                                    } else {
                                        menuItems[selectedIndex].onClick()
                                    }
                                    Log.d("SIDEBAR", "✅ Selected: ${menuItems[selectedIndex].label}")
                                }
                                true
                            }

                            else -> false
                        }
                    } else false
                }
                .focusable(interactionSource = sidebarInteraction),
            contentScale = ContentScale.FillBounds
        )


        // ========================================
        // EXPANDED PANEL (visible when focused OR searching)
        // ========================================
        // A profile header and a search field on top, then the menu rows
        // (the owner's design, 2026-10-31). While the search keyboard is up
        // the panel stays open behind it but shows no selection: the keyboard
        // has the focus (the user's call, 2026-10-16).
        if ((isSidebarFocused || isSearchActive) && hasEverBeenFocused) {
            SidebarExpandedPanel(
                menuItems     = menuItems,
                selectedIndex = if (isSearchActive) -1 else selectedIndex,
                profileName   = profileName,
                width         = expandedW,
            )
        } else {
            // ========================================
            // RAIL ICONS (the collapsed sidebar)
            // ========================================
            SidebarRailIcons(menuItems = menuItems, width = baseW)
        }


        // ========================================
        // COVER LAYER (visible when NOT focused AND not searching)
        // ========================================
        if (!isSidebarFocused && !isSearchActive) {
            Image(
                painter = painterResource(id = R.drawable.sidebar_cover),
                contentDescription = "Sidebar Cover",
                modifier = Modifier
                    .offset(x = 0.dp, y = 0.dp)
                    .width(baseW)
                    .fillMaxHeight(),
                contentScale = ContentScale.FillBounds
            )
        }

        // ========================================
        // INLINE SEARCH KEYBOARD (honeycomb, centered over the blurred home)
        // ========================================
        // Search -- or a finished Voice search -- hands the text to the search
        // page, which runs it; BACK just closes the keyboard.
        // Always called: it builds itself hidden once home settles, so a
        // press only has to show it (v627).
        run {
            HoneycombKeyboardPopup(
                visible = isSearchActive && hasEverBeenFocused,
                onSearch = { query ->
                    val q = query.trim()
                    isSearchActive = false
                    if (q.isNotEmpty()) onSearchSubmit(q)
                },
                onDismiss = { isSearchActive = false },
            )
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  The expanded panel: design #9 "Profile Hero" with #10's groups (owner's
//  pick, 2026-11-26, docs/mockups/sidebar-designs/sidebar-12-designs.html):
//  a big round avatar on a colour wash taken from the profile picture, the
//  search field, the rows under WATCH / MINE / SYSTEM, the version at the
//  bottom. No counts (the owner's call). Mock-up px = dp (its TV is 960x540).
// ─────────────────────────────────────────────────────────────────────────────

internal val PANEL_WIDTH         = 190.dp
private val PANEL_BG             = Color(0xFF0B0D13)
private val PANEL_EDGE           = Color(0xFF1D2230)

// The hero: avatar 44 dp in a 3 dp dark gap and a 2 dp ring (white; blue on focus).
private val HERO_AVATAR          = 44.dp
private val HERO_GAP             = 3.dp
private val HERO_RING            = 2.dp
private val HERO_RING_OFF        = Color.White
private val HERO_RING_ON         = Color(0xFF60A5FA)
private val HERO_SUB             = Color(0xFFE5E7EB)
private val SWITCH_FILL_OFF      = Color(0x40000000)   // the button, unfocused: dark glass
private val SWITCH_EDGE_OFF      = Color(0x59FFFFFF)   // white at 35 %
private val HERO_NAME_SIZE       = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 15.sp, stepSize = 0.5.sp)
/** No usable picture: the mock-up's own wash. */
private val HERO_WASH_FALLBACK   = Brush.linearGradient(listOf(Color(0xFFFB923C), Color(0xFFDC2626), Color(0xFF334155)))

// The clock bar across the top of the hero (design 7, the owner's pick 2026-12-16,
// docs/mockups/sidebar-clock/sidebar-clock-designs.html): 22 dp of black at 28 %
// with a 1 dp white-at-12 % line under it; the time left, the date right.
private val CLOCK_BAR_HEIGHT     = 22.dp
private val CLOCK_BAR_FILL       = Color(0x47000000)
private val CLOCK_BAR_LINE       = Color(0x1FFFFFFF)

// Search and rows: one focus look -- deep blue with a 1.5 dp light-blue edge.
private val ROW_FILL_ON          = Color(0xFF1E3A8A)
private val ROW_EDGE_ON          = Color(0xFF60A5FA)
private val ROW_TEXT_OFF         = Color(0xFF9AA2B6)
private val ROW_SHAPE            = RoundedCornerShape(7.dp)
private val ROW_HEIGHT           = 28.dp
private val SEARCH_FILL          = Color(0xFF151925)
private val SEARCH_EDGE          = Color(0xFF262C3D)
private val SEARCH_HINT          = Color(0xFF9A9AA4)

// The group headings (#10): small, bold, spaced capitals.
private val HEAD_COLOR           = Color(0xFF5D6680)
private val GROUP_OF             = mapOf("mediacatalog" to "WATCH", "favorites" to "MY CONTENT", "settings" to "SYSTEM")
/** Extra room above the 2nd and 3rd groups (owner, 2026-11-26: "like 5px"). */
private val GROUP_GAP            = 5.dp

private val VERSION_NAME_COLOR   = Color(0xFF9AA2B6)
private val VERSION_COLOR        = Color(0xFF6B7280)

@Composable
private fun SidebarExpandedPanel(
    menuItems: List<SidebarMenuItem>,
    selectedIndex: Int,
    profileName: String,
    width: Dp,
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(PANEL_BG)
    ) {
        Column(Modifier.fillMaxHeight()) {
            SidebarProfileHero(item = menuItems[0], selected = selectedIndex == 0, profileName = profileName)
            SidebarSearchField(item = menuItems[1], selected = selectedIndex == 1)
            Spacer(Modifier.height(4.dp))
            for (index in 2..menuItems.lastIndex) {
                GROUP_OF[menuItems[index].id]?.let {
                    if (index > 2) Spacer(Modifier.height(GROUP_GAP))
                    SidebarGroupHeading(it)
                }
                SidebarMenuRow(item = menuItems[index], selected = index == selectedIndex)
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.weight(1f))
            SidebarVersion()
        }
        // The panel's right edge.
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(1.dp)
                .fillMaxHeight()
                .background(PANEL_EDGE)
        )
    }
}

/** The profile picture shrunk to 3x3 and drawn stretched: a soft wash of its
 *  colours, without a blur (old Fire TVs, see animations-need-own-layer). */
@Composable
private fun rememberAvatarWash(res: Int): ImageBitmap? {
    val context = LocalContext.current
    return remember(res) {
        try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            BitmapFactory.decodeResource(context.resources, res, opts)?.let { full ->
                val tiny = Bitmap.createScaledBitmap(full, 3, 3, true)
                if (tiny !== full) full.recycle()
                tiny.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }
}

@Composable
private fun SidebarProfileHero(item: SidebarMenuItem, selected: Boolean, profileName: String) {
    val wash = rememberAvatarWash(item.iconRes)
    Box(Modifier.fillMaxWidth()) {
        if (wash != null) {
            Image(
                bitmap             = wash,
                contentDescription = null,
                contentScale       = ContentScale.FillBounds,
                filterQuality      = FilterQuality.Low,      // bilinear: the 3x3 becomes a smooth wash
                modifier           = Modifier.matchParentSize(),
            )
        } else {
            Box(Modifier.matchParentSize().background(HERO_WASH_FALLBACK))
        }
        // Fades into the panel, so the name sits on dark.
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(PANEL_BG.copy(alpha = 0f), PANEL_BG))))

        Column {
            // Design 7 (2026-12-16): the clock bar on top; the row below moves
            // up 8 dp (22 -> 14), so the hero grows 14 dp in all (88 -> 102).
            SidebarClockBar()

            // Design 2 (2026-11-28, docs/mockups/switch-profile/switch-profile-designs.html):
            // the picture sits lower, with the name and an outlined Switch profile
            // button to its right; focus fills the button with the row look.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 7.dp, end = 10.dp, top = 14.dp, bottom = 12.dp),
            ) {
                // Ring, dark gap, avatar: 44 + 2 x (3 + 2) = 54 dp.
                Box(
                    modifier = Modifier
                        .size(HERO_AVATAR + (HERO_GAP + HERO_RING) * 2)
                        .clip(CircleShape)
                        .background(if (selected) HERO_RING_ON else HERO_RING_OFF)
                        .padding(HERO_RING)
                        .clip(CircleShape)
                        .background(PANEL_BG)
                        .padding(HERO_GAP),
                ) {
                    Image(
                        painter            = painterResource(id = item.iconRes),
                        contentDescription = item.label,
                        modifier           = Modifier.size(HERO_AVATAR).clip(CircleShape),
                        contentScale       = ContentScale.Crop,
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column {
                    BasicText(
                        text     = profileName.ifBlank { item.label },
                        style    = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = AppTypography.interBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = HERO_NAME_SIZE,
                    )
                    Spacer(Modifier.height(4.dp))
                    SwitchProfileButton(selected)
                }
            }
        }
    }
}

/** Design 7 (the owner's pick, 2026-12-16): a thin status bar across the top of
 *  the hero, the TV's time on the left and the date on the right. Only this bar
 *  recomposes, once a minute on the minute, and only while the panel is open
 *  and the app is on screen; coming back to the app re-reads the clock at once.
 *  12- or 24-hour follows the TV's own setting. Never focusable. */
@Composable
private fun SidebarClockBar() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val t = System.currentTimeMillis()
                now = t
                delay(60_000L - t % 60_000L + 20L)   // just past the next minute
            }
        }
    }
    val clock = if (android.text.format.DateFormat.is24HourFormat(context)) "H:mm" else "h:mm a"
    val timeText = android.text.format.DateFormat.format(clock, now).toString()
    val dateText = android.text.format.DateFormat.format("EEE, MMM d", now).toString()
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(CLOCK_BAR_HEIGHT)
            .background(CLOCK_BAR_FILL)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(CLOCK_BAR_LINE, topLeft = Offset(0f, size.height - line), size = Size(size.width, line))
            }
            .padding(start = 9.dp, end = 10.dp, bottom = 1.dp),
    ) {
        BasicText(
            text     = timeText,
            style    = TextStyle(color = Color.White, fontSize = 10.5.sp, fontFamily = AppTypography.interBold),
            maxLines = 1,
        )
        BasicText(
            text     = dateText,
            style    = TextStyle(color = HERO_SUB, fontSize = 9.5.sp, fontFamily = AppTypography.interRegular),
            maxLines = 1,
        )
    }
}

/** The always-visible Switch profile button: outlined on the wash, blue on focus.
 *  Same size either way, so nothing moves on focus. */
@Composable
private fun SwitchProfileButton(selected: Boolean) {
    val shape = RoundedCornerShape(6.dp)
    val ink = if (selected) Color.White else HERO_SUB
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) ROW_FILL_ON else SWITCH_FILL_OFF)
            .border(1.dp, if (selected) ROW_EDGE_ON else SWITCH_EDGE_OFF, shape)
            .padding(start = 5.dp, end = 7.dp, top = 2.dp, bottom = 2.dp),
    ) {
        SwapIcon(ink, Modifier.size(10.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text       = "Switch profile",
            color      = ink,
            fontSize   = 9.sp,
            fontFamily = AppTypography.interSemiBold,
            maxLines   = 1,
        )
    }
}

/** Two opposing arrows (the mock-up's 24-unit swap icon), stroked. */
@Composable
private fun SwapIcon(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.width / 24f
        val stroke = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(7 * u, 4 * u); lineTo(3 * u, 8 * u); lineTo(7 * u, 12 * u)
            moveTo(3 * u, 8 * u); lineTo(16 * u, 8 * u)
            quadraticTo(20 * u, 8 * u, 20 * u, 12 * u)
            moveTo(17 * u, 20 * u); lineTo(21 * u, 16 * u); lineTo(17 * u, 12 * u)
            moveTo(21 * u, 16 * u); lineTo(8 * u, 16 * u)
            quadraticTo(4 * u, 16 * u, 4 * u, 12 * u)
        }
        drawPath(path, color, style = stroke)
    }
}

@Composable
private fun SidebarSearchField(item: SidebarMenuItem, selected: Boolean) {
    Row(
        modifier = Modifier
            .padding(start = 7.dp, end = 7.dp, top = 10.dp)
            .fillMaxWidth()
            .height(27.dp)
            .clip(ROW_SHAPE)
            .background(if (selected) ROW_FILL_ON else SEARCH_FILL)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) ROW_EDGE_ON else SEARCH_EDGE, ROW_SHAPE)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter            = painterResource(id = item.iconRes),
            contentDescription = item.label,
            modifier           = Modifier.size(13.dp).graphicsLayer { alpha = if (selected) 1f else 0.7f },
            contentScale       = ContentScale.Fit,
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text       = "Search titles…",
            color      = if (selected) Color.White else SEARCH_HINT,
            fontSize   = 10.5.sp,
            fontFamily = AppTypography.interRegular,
            maxLines   = 1,
        )
    }
}

@Composable
private fun SidebarGroupHeading(text: String) {
    Text(
        text          = text,
        color         = HEAD_COLOR,
        fontSize      = 8.5.sp,
        fontFamily    = AppTypography.interBold,
        letterSpacing = 0.16.em,
        maxLines      = 1,
        modifier      = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 3.dp),
    )
}

@Composable
private fun SidebarMenuRow(item: SidebarMenuItem, selected: Boolean) {
    Row(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .clip(ROW_SHAPE)
            .then(
                if (selected) Modifier.background(ROW_FILL_ON).border(1.5.dp, ROW_EDGE_ON, ROW_SHAPE)
                else Modifier
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter            = painterResource(id = item.iconRes),
            contentDescription = item.label,
            // No tint: some icons are coloured tiles (Reboot), which a tint
            // flattens into a blank square (seen on the Fire Stick, v685).
            modifier           = Modifier
                .offset(x = item.customXOffset, y = item.customIconYOffset)
                .size(15.dp)
                .graphicsLayer { alpha = if (selected) 1f else 0.6f },
            contentScale       = ContentScale.Fit,
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text       = item.label,
            color      = if (selected) Color.White else ROW_TEXT_OFF,
            fontSize   = 11.5.sp,
            fontFamily = if (selected) AppTypography.interSemiBold else AppTypography.interRegular,
            maxLines   = 1,
        )
    }
}

/** "BlueHive" and "Version 684 · Nov 25, 2026" (the profile screen's line). */
@Composable
private fun SidebarVersion() {
    Column(Modifier.padding(start = 16.dp, bottom = 14.dp)) {
        Text(
            text       = "BlueHive",
            color      = VERSION_NAME_COLOR,
            fontSize   = 10.sp,
            fontFamily = AppTypography.interSemiBold,
            maxLines   = 1,
        )
        Text(
            text       = versionLine(BuildConfig.VERSION_NAME, BuildConfig.BUILD_DATE),
            color      = VERSION_COLOR,
            fontSize   = 9.sp,
            fontFamily = AppTypography.interRegular,
            maxLines   = 1,
        )
    }
}

/** The collapsed rail's icons: the avatar (round, white ring, as #9) and one icon per row, 35 dp apart. */
@Composable
private fun SidebarRailIcons(menuItems: List<SidebarMenuItem>, width: Dp) {
    Box(
        modifier = Modifier
            .offset(x = 0.dp, y = 40.dp)
            .width(width)
            .fillMaxHeight()
    ) {
        menuItems.forEachIndexed { index, item ->
            val yOffset = (index * 35).dp
            if (item.id == "profiles") {
                Image(
                    painter            = painterResource(id = item.iconRes),
                    contentDescription = item.label,
                    modifier           = Modifier
                        .offset(x = 5.dp + item.customXOffset, y = yOffset + item.customIconYOffset)
                        .size(SIDEBAR_AVATAR_WIDTH, SIDEBAR_AVATAR_HEIGHT)
                        .clip(CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentScale       = ContentScale.Crop,
                )
            } else {
                Image(
                    painter            = painterResource(id = item.iconRes),
                    contentDescription = item.label,
                    modifier           = Modifier
                        .offset(x = 5.dp + item.customXOffset, y = yOffset + item.customIconYOffset)
                        .size(15.dp),
                    contentScale       = ContentScale.Fit,
                )
            }
        }
    }
}
