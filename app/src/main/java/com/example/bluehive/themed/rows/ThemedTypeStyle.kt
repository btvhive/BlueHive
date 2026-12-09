package com.example.bluehive.themed.rows

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.bluehive.R
import com.example.bluehive.utilities.ModularButtonAnimationConfig
import com.example.bluehive.utilities.ModularButtonColors
import com.example.bluehive.utilities.ModularButtonDimensions
import com.example.bluehive.utilities.ModularButtonGlowConfig

/*
 * ALL MEDIA / MOVIES / TV SHOWS: the home page's MOVIES / TV SHOWS / ANIME tabs
 * exactly (home/HomeStyle.kt RADIO_COLORS, RADIO_DIMENSIONS, RADIO_ANIMATION,
 * RADIO_GLOW; owner, 2026-11-29: "use the same colors as the radio buttons on
 * the home page"). A COPY, not a reference: code outside home may not use the
 * home package (checkDetailsBoundaries). Favorites and Watch History hold the
 * other copies of the colours (favorites/FavoritesStyle.kt filterTabColors,
 * sidebarComponents/sidebarhistory.kt BTN_*). Change them together.
 */
private val TAB_W  = 58.7.dp
private val TAB_GLOW_W = 68.8.dp

// HOME SPOTLIGHT (owner's pick A, 2026-12-04, docs/mockups/type-tabs): the home
// tabs' S4 royal-blue Spotlight + soft white edge, like Favorites, Watch History
// and the Media Catalog. Was flat: face 1660F3, focus 5A8EF6, layer 072E7E / 093DA6.
internal val TYPE_COLORS = ModularButtonColors(
    mainDefault          = Color(0xFF2840AE),
    mainFocused          = Color(0xFF3352DF),
    mainToggled          = Color(0xFF141729),
    secondDefault        = Color(0xFF0F1A4D),
    secondFocused        = Color(0xFF16246A),
    secondToggled        = Color(0xFF1C1F36),
    spot                 = listOf(Color(0xFF5571E6), Color(0xFF2840AE), Color(0xFF15226A)),
    spotFocused          = listOf(Color(0xFF7A92F0), Color(0xFF3352DF), Color(0xFF1B2C88)),
    spotToggled          = listOf(Color(0xFF303343), Color(0xFF141729), Color(0xFF0C0E19)),
    outline              = Color(0x24FFFFFF),   // 14% white
    outlineFocused       = Color(0x38FFFFFF),   // 22% white
    textFocused          = Color.White,
    textUnfocused        = Color.White,
    textUnfocusedToggled = Color(0xFF41445A),
    textToggled          = Color(0xFF41445A),
    textToggledFocus     = Color.White,
)

internal val TYPE_DIMENSIONS = ModularButtonDimensions(
    mainWidth          = TAB_W,
    mainHeight         = 21.dp,
    mainYOffset        = (-2.2).dp,
    secondWidth        = TAB_W,
    secondHeight       = 10.dp,
    secondYOffset      = 13.dp,
    shadowHeight       = 4.dp,
    glowWidth          = TAB_GLOW_W,
    glowHeight         = 32.5.dp,
    mainCornerRadius   = 5f,
    secondCornerRadius = 5f,
    dropShadow         = false,
)

// The words CENTRED on the top layer (owner, 2026-11-29: "it looks a bit off
// centered"): measured on .225 at the home tabs' -0.3 / 1.9 the Inter text sat
// 1.5 dp low (16 px above the letters, 10 below). Raised, and when pressed the
// words now move exactly as far as the top layer (pressOffset), so a pressed
// button is centred too (the home tabs' 2.2 left it 0.3 dp off).
private val TEXT_UP = (-2.25).dp   // -1.5 left the 8 sp words 1.5 px low (16 above, 13 below; v718)
private val PRESS   = 2.5.dp

internal val TYPE_ANIMATION = ModularButtonAnimationConfig(
    pressOffset           = PRESS,
    textOffsetDefault     = TEXT_UP,
    textOffsetPressed     = TEXT_UP + PRESS,
    durationMillis        = 180,
    bounceBackDelayMillis = 220,
)

internal val TYPE_GLOW = ModularButtonGlowConfig(
    enabled    = true,
    defaultRes = R.drawable.button_focus_wide_glow,
    toggledRes = R.drawable.button_focus_wide_nonglow,
    offsetX    = (TAB_W - TAB_GLOW_W) / 2,
    offsetY    = (-1.5).dp,
)
