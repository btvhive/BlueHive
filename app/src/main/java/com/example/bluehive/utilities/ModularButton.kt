package com.example.bluehive.utilities

import android.util.Log
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.BoxScope
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer

private const val TAG = "ModularButton"

@Immutable
data class ModularButtonDimensions(
    val mainWidth: Dp = 162.dp,
    val mainHeight: Dp = 23.5.dp,
    val mainYOffset: Dp = 0.dp,
    val secondWidth: Dp = 162.dp,
    val secondHeight: Dp = 22.dp,
    val secondYOffset: Dp = 7.dp,
    val shadowHeight: Dp = 6.dp,
    val glowWidth: Dp = 203.dp,
    val glowHeight: Dp = 58.5.dp,
    val mainCornerRadius: Float = 8f,
    val secondCornerRadius: Float = 6f,
    val shadowOffset: Dp = 0.dp,
    /** The soft drop shadow under an unfocused button; home's radio tabs go without (v634). */
    val dropShadow: Boolean = true,
)

@Stable
data class ModularButtonColors(
    val mainDefault: Color = Color(0xFF6C6C6C),
    val mainToggled: Color = Color(0xFF535C67),
    val mainFocused: Color = Color(0xFF535C67),
    val secondDefault: Color = Color(0xFF2E2C37),
    val secondFocused: Color = Color(0xFF52505A),
    val secondToggled: Color = Color(0xFF372B67),
    val textFocused: Color = Color.White,
    val textUnfocused: Color = Color(0xFF8A8F97),
    val textUnfocusedToggled: Color = Color(0xFF918181),
    // Used when toggleable & toggled (unfocused)
    val textToggled: Color = Color(0xFF8A8F97),
    // ⭐ NEW: used when toggleable & toggled & focused (glow on it)
    val textToggledFocus: Color = Color(0xFFCDCDCD),
    /**
     * The split face (source buttons, v613): a band of its own colour across
     * the lower [BAND_FRACTION] of the face, and a 1 dp edge around it, each
     * with an idle, focused and pressed colour. Unset draws neither.
     */
    val band: Color = Color.Unspecified,
    val bandFocused: Color = Color.Unspecified,
    val bandToggled: Color = Color.Unspecified,
    val outline: Color = Color.Unspecified,
    val outlineFocused: Color = Color.Unspecified,
    /** The shadow the face casts onto the strip just under it (drawSecond); unset casts none. */
    val faceShadow: Color = Color.Unspecified,
    /**
     * A top-to-bottom fade on the face (Midnight + gold rim, v750): the face
     * colour at the top, this colour at the bottom. Unset keeps a flat face.
     */
    val faceBottom: Color = Color.Unspecified,
    val faceBottomFocused: Color = Color.Unspecified,
    /** The edge's width; the source buttons' gold rim is 1.2 dp. */
    val outlineWidth: Dp = 1.dp,
    /**
     * Spotlight face (mock-up 6, v751): an oval pool of light from the top
     * left, these colours from its centre outwards (0, 45%, 100%). Null keeps
     * the face flat (or [faceBottom]'s fade).
     */
    val spot: List<Color>? = null,
    val spotFocused: List<Color>? = null,
    /** The spotlight on a picked (toggled) face; null keeps it flat (Home tabs S4, v762). */
    val spotToggled: List<Color>? = null,
    /** A faint honeycomb fading in toward the right of the face (mock-up A, v752). */
    val honeycomb: Boolean = false,
    /**
     * How white the honeycomb gets at the right edge. 16% reads on the blue
     * and graphite faces; the bright red and purple swallow it (owner, v753),
     * so they draw it stronger and start the fade earlier.
     */
    val honeycombAlpha: Float = 0.16f,
    /** Where across the face (0..1) the honeycomb starts to fade in. */
    val honeycombFrom: Float = 0.35f,
)

// ── The "watch" button palettes ─────────────────────────────────────────────
//
// WHAT EACH LAYER IS, looking at one button:
//
//   main    the face of the button, the part carrying the label
//   second  the thin strip peeking out underneath it
//   shadow  the soft drop under the whole thing
//   text    the label
//
// and each has a Default (idle) and a Focused (D-pad on it) value. Toggled is
// unused by these three — none of them is a toggle.
//
// ALL THREE SHARED ONE BUG. Every call site set mainDefault and none set
// mainFocused, so focusing any of them fell back to this file's neutral default
// (0xFF535C67) and a blue, red or gold button turned GREY under the cursor.
//
// FOCUS NOW BRIGHTENS RATHER THAN DULLING. Each focused value is its own idle
// hue lifted in lightness, so focus reads as the button lighting up rather than
// becoming a different button. Several secondFocused values previously went
// DARKER than their idle counterpart, fighting the glow instead of supporting it.

/**
 * "Watch in English" -- the red anime button, on both details pages and on
 * Default server after English.
 *
 * THE ROYAL SPLIT IN RED (the user's pick, v622, mock-up A2): the source
 * buttons' recipe -- a deep top, a brighter band across the lower part, a
 * 1 dp edge, the face's shadow on the strip -- at hue 0. Each part keeps the
 * royal split's lightness (+4%, since red reads darker than purple at equal
 * lightness) at FULL saturation; royal's own saturation made a brownish red
 * next to the purple. Focus lifts every part toward white (top 18%, band
 * 20%, edge 35%, strip 10%), as on the source buttons. It replaced a flat
 * 0xFFCC0000 face over a 0xFF7A0000 strip.
 */
val AnimeDubButtonColors = ModularButtonColors(
    // SPOTLIGHT + HONEYCOMB IN RED (TRIAL, v753, mock-up A1 of
    // docs/mockups/source-buttons-depth/anime-button-spotlight-honeycomb.html):
    // the Website buttons' style A at hue 0 -- light FF5C5C from the top left,
    // D00000 at 45%, 6E0000 at the far corner, honeycomb on the right. Focus
    // brightens the face ~28%, lifts the edge 35% toward white, strip 15%.
    // Before (v622-v752): red split top AE0000, band EA0000, edge FF4949,
    // strip 800000. v754: honeycomb 34% from 20% across (16% from 35% was
    // lost in the bright red, owner 2026-12-03).
    // v755: every red at 75% saturation, same lightness ("a bit less
    // saturated", owner 2026-12-03). v753-v754 at 100%: spot FF5C5C /
    // D00000 / 6E0000, focused FF7676 / FF0000 / 8D0000, edge E83A3A,
    // strip 4A0000.
    honeycomb     = true,
    honeycombAlpha = 0.22f, // v758 (H2): 22% from 25%; v757 H3 18% from 30%; v756 H4 14% from 35%; v754-v755 34% from 20%
    honeycombFrom = 0.25f,
    mainDefault   = Color(0xFFB71A1A),
    mainFocused   = Color(0xFFDF2020),
    mainToggled   = Color(0xFF600E0E),
    spot          = listOf(Color(0xFFEB7070), Color(0xFFB71A1A), Color(0xFF600E0E)),
    spotFocused   = listOf(Color(0xFFEE8787), Color(0xFFDF2020), Color(0xFF7B1212)),
    outline       = Color(0xFFD84848),
    outlineFocused = Color(0xFFE89090),
    // The strip under the face.
    secondDefault = Color(0xFF420808),
    secondFocused = Color(0xFF4C0A0A),
    // Selected/pressed strip. Without one every palette here fell back to
    // ModularButtonColors' default 0xFF372B67 -- a PURPLE strip under a red,
    // green or blue button the moment it was toggled.
    secondToggled = Color(0xFF300606),
    faceShadow    = Color(0x99000000),
    textUnfocusedToggled = Color(0xFF9E3939),
    textFocused   = Color.White,
    textUnfocused = Color(0xFFD6D6D6),
)

/**
 * "Watch in Japanese" -- the purple anime button, on both details pages and
 * on Default server after Japanese.
 *
 * THE ROYAL SPLIT IN PURPLE (the user's pick, v622, mock-up A): every part
 * at the royal split's own saturation and lightness, moved to hue 275. It
 * replaced a flat 0xFF8A1FD6 face over a 0xFF50127D strip.
 */
val AnimeSubButtonColors = ModularButtonColors(
    // SPOTLIGHT + HONEYCOMB IN PURPLE (TRIAL, v753, mock-up A1): light A872F0,
    // 7628AE at 45%, 3A1263 at the far corner, honeycomb on the right; focus
    // as on the red one. Before (v622-v752): purple split top 551A80, band
    // 7628AE, edge A45CD8, strip 3C125A. v754: honeycomb 26% from 20% across.
    honeycomb     = true,
    honeycombAlpha = 0.14f, // v756 (H4): 14% from 35%; v754-v755 had 26% from 20%
    honeycombFrom = 0.35f,
    mainDefault   = Color(0xFF7628AE),
    mainFocused   = Color(0xFF9733DF),
    mainToggled   = Color(0xFF3A1263),
    spot          = listOf(Color(0xFFA872F0), Color(0xFF7628AE), Color(0xFF3A1263)),
    spotFocused   = listOf(Color(0xFFD792FF), Color(0xFF9733DF), Color(0xFF4A177F)),
    outline       = Color(0xFF9256CC),
    outlineFocused = Color(0xFFB891DE),
    secondDefault = Color(0xFF260B40),
    secondFocused = Color(0xFF2C0D4A),
    secondToggled = Color(0xFF1A072C),
    faceShadow    = Color(0x99000000),
    textUnfocusedToggled = Color(0xFF5F3C78),
    textFocused   = Color.White,
    textUnfocused = Color(0xFFD6D6D6),
)

/**
 * The source buttons, "Play / from Website 1" ... "Website 4".
 *
 * ONE PLACE, because there were three: the same colour block was pasted into
 * MoviesDetailsScreenCompose and twice into TVShowsDetailsScreenCompose, each
 * carrying its own copy of the missing-mainFocused bug. Fixing that in three
 * copies is how two of them drift.
 */
/**
 * The shadow behind the movie page's button labels -- "Watch on ...", Play
 * Trailer and Add to Favorites (the user's calls, 2026-10-26): dark, a little
 * below the text, so the label lifts off the face. In px: 3 down, 5 of blur
 * (1.5 dp and 2.5 dp on the onn box); v440 had 60% black, 2 down, 4 of blur.
 */
val ButtonLabelShadow = Shadow(
    color = Color(0xCC000000),
    offset = androidx.compose.ui.geometry.Offset(0f, 3f),
    blurRadius = 5f,
)

/**
 * The colour of the source buttons' "from Website N" line: butter (the
 * user's pick, v596; silver 0xFFC9CEE8 was tried in v598 and dropped, gold
 * 0xFFF0B44C before both).
 */
val SOURCE_LABEL_COLOR = Color(0xFFFFE58A)

val StreamSourceButtonColors = ModularButtonColors(
    // SPOTLIGHT + HONEYCOMB (TRIAL, v752, mock-up A of
    // docs/mockups/source-buttons-depth/website-button-spotlight-honeycomb.html):
    // a soft pool of light from the top left (5571E6 -> 2840AE at 45% ->
    // 15226A), a faint honeycomb fading in on the right, a 1 dp blue edge, a
    // dark strip. Focus brightens every part by about 28% (strip 15%), as the
    // mock-up's focused button does. v751 was the same without the honeycomb.
    honeycomb     = true,
    mainDefault   = Color(0xFF2840AE),
    mainFocused   = Color(0xFF3352DF),
    mainToggled   = Color(0xFF15226A),
    spot          = listOf(Color(0xFF5571E6), Color(0xFF2840AE), Color(0xFF15226A)),
    spotFocused   = listOf(Color(0xFF6D91FF), Color(0xFF3352DF), Color(0xFF1B2C88)),
    outline       = Color(0xFF4F68CF),
    outlineFocused = Color(0xFF8FA3F0),
    secondDefault = Color(0xFF0F1A4D),
    secondFocused = Color(0xFF111E59),
    secondToggled = Color(0xFF0A1238),
    faceShadow    = Color(0x99000000),
    textUnfocusedToggled = Color(0xFF3C4A78),
    textFocused   = Color.White,
    textUnfocused = Color(0xFFD6D6D6),
)

/** Midnight + gold rim, tried in v750 (2026-12-03), kept to switch back. */
@Suppress("unused")
val StreamSourceButtonColorsMidnight = ModularButtonColors(
    // MIDNIGHT + GOLD RIM (TRIAL, v750, mock-up 7 of
    // docs/mockups/source-buttons-depth): dark navy fading down to deeper
    // navy, a 1.2 dp gold edge, a near-black strip. Focus brightens every part
    // by about 28% (strip 15%), as the mock-up's focused button does.
    mainDefault   = Color(0xFF18235E),
    faceBottom    = Color(0xFF0D1440),
    mainFocused   = Color(0xFF1F2D79),
    faceBottomFocused = Color(0xFF111A52),
    mainToggled   = Color(0xFF111A48),
    outline       = Color(0xFFC9A84E),
    outlineFocused = Color(0xFFFFD764),
    outlineWidth  = 1.2.dp,
    secondDefault = Color(0xFF070B26),
    secondFocused = Color(0xFF080D2C),
    secondToggled = Color(0xFF05081C),
    faceShadow    = Color(0x99000000),
    textUnfocusedToggled = Color(0xFF3C4A78),
    textFocused   = Color.White,
    textUnfocused = Color(0xFFD6D6D6),
)

/** The look before the Midnight trial (v749 and earlier), kept to switch back. */
@Suppress("unused")
val StreamSourceButtonColorsRoyal = ModularButtonColors(
    // ONE COLOUR, BRIGHTER (the user's pick 2026-11-20, mock-up 10 of
    // docs/mockups/source-buttons): the whole face one royal blue, a notch
    // lighter than the old split's band, with a light 1 dp edge and the strip
    // underneath. The split (dark top over a brighter band) looked jarring on
    // TVs with poorly set-up colour. No band, so drawSplit draws only the edge.
    // Focus lifts every part toward white (face 20%, edge 35%, strip 10%).
    // Before: ROYAL SPLIT (v613/v621) top 1A2C80, band 2840AE, edge 5C74D8,
    // strip 121F5A; earlier tries: charcoal + blue band (v617), midnight +
    // teal band (v618), halfway royal/charcoal (v619), darker royal (v620).
    mainDefault   = Color(0xFF3150C4),
    mainFocused   = Color(0xFF5A73D0),
    // Pressed: the same face, darker.
    mainToggled   = Color(0xFF213685),
    outline       = Color(0xFF6C84E0),
    outlineFocused = Color(0xFF9FAFEB),
    // The strip under the face.
    secondDefault = Color(0xFF16246A),
    secondFocused = Color(0xFF2D3A79),
    secondToggled = Color(0xFF0F1848),
    // The face's shadow on the strip (v616): black at 60%, fading out.
    faceShadow    = Color(0x99000000),
    textUnfocusedToggled = Color(0xFF3C4A78),
    textFocused   = Color.White,
    textUnfocused = Color(0xFFD6D6D6),
)

/**
 * How much taller the two-line buttons' face is than the other watch buttons'
 * 33 dp: 36 dp (the user's pick from the 33/36/38 mock-ups, v611) -- the
 * source buttons and, since v622, Watch in English / Japanese and the server
 * pair after them. Both details pages add it to the face, the strip's offset,
 * the glow and the row step, so the gaps between buttons do not change.
 */
val SOURCE_BUTTON_EXTRA_HEIGHT = 3.dp

/**
 * The source buttons' label (option B, v609): a rounded play symbol, then a
 * small "Play from" (Inter Bold, 8 sp, the label's colour) over a big
 * "Website N" (Passion One, 15 sp, butter), the group centred on the face.
 * The website is the line people need to read and say, so it is the big one:
 * "from Website N" at 6.5 sp under "Play" was unreadable (v606), and taller
 * buttons for a 10 sp line (option E, v607-v608) were dropped for this.
 * One place for both details pages, like StreamSourceButtonColors.
 */
fun streamSourceLabel(coverName: String, fontSize: Float = 15f) = ModularButtonTextConfig(
    text = coverName,
    fontSize = fontSize,
    shadow = ButtonLabelShadow,
    mainColor = SOURCE_LABEL_COLOR,
    subText = "Play from",
    subFontSize = 8f,
    subAbove = true,
    leadingIconRes = com.example.bluehive.R.drawable.ic_play_rounded,
    leadingIconSize = 16.dp,
)

/**
 * Watch in English / Japanese, in the source buttons' two lines (v622): a
 * small "Watch in" over the language, with the same play icon.
 */
fun animeLanguageLabel(language: String) = streamSourceLabel(language).copy(subText = "Watch in")

/**
 * Play Trailer and the two episode arrows on both detail screens.
 *
 * RED, WHERE THEY USED TO BE GREY. These are the page's playback controls and
 * were sharing one neutral grey with Add to Favorites and Extras -- five
 * identical buttons in a row, none of which looked like it did anything
 * different from its neighbour.
 *
 * They carried the same hole as every other palette here: mainDefault was set,
 * mainFocused was not, so focusing one fell through to this file's neutral
 * default (0xFF535C67) -- very slightly DARKER and bluer than their idle grey.
 * The button dulled under the cursor rather than lighting up, which is why the
 * focus state read as nothing happening at all.
 *
 * Muted rather than vivid on purpose. These sit beside the anime dub button's
 * 0xFFCC0000, and a second saturated red in the same app would read as the same
 * control. This one is desaturated and darker: clearly red, clearly secondary.
 */
val TrailerControlButtonColors = ModularButtonColors(
    // ONE SATURATED COLOUR (the user's pick 2026-11-20, docs/mockups/
    // top-row-buttons, saturated variant 2): the old split's lighter band,
    // +20 points saturation and 5% darker, fills the face; edge = face +30%
    // white, strip = face 46% darker. FOCUS = the face 15% LIGHTER AT FULL
    // SATURATION (user 2026-11-20: mixing with white, 20% or 12%, washed it out
    // or barely showed). Design 1 (same day) was the plain band C23A3A, too pale;
    // before that a split, top 9E2B2B over band C23A3A.
    mainDefault   = Color(0xFFC51D1D),
    mainFocused   = Color(0xFFE44A4A),
    mainToggled   = Color(0xFF861414),
    outline       = Color(0xFFD66161),
    outlineFocused = Color(0xFFE49898),
    secondDefault = Color(0xFF6A1010),
    secondFocused = Color(0xFF792828),
    secondToggled = Color(0xFF4A0B0B),
    faceShadow    = Color(0x99000000),
    textUnfocusedToggled = Color(0xFF804444),
    textFocused   = Color.White,
    textUnfocused = Color(0xFFF0F0F0),
)

/**
 * The details pages' Search button (v624): amethyst, the split recipe at a
 * jewel's saturation (hue 278, 55%), next to the azure Favorites and the
 * trailer red. Hot pink (v623) read as candy.
 */
val SearchButtonColors = ModularButtonColors(
    // ONE SATURATED COLOUR (the user's pick 2026-11-20, docs/mockups/
    // top-row-buttons, saturated variant 2): the old split's lighter band,
    // +20 points saturation and 5% darker, fills the face; edge = face +30%
    // white, strip = face 46% darker. FOCUS = the face 15% LIGHTER AT FULL
    // SATURATION (user 2026-11-20: mixing with white, 20% or 12%, washed it out
    // or barely showed). Design 1 (same day) was the plain band 7B30A6, too pale;
    // before that a split, top 582277 over band 7B30A6.
    mainDefault   = Color(0xFF7117A5),
    mainFocused   = Color(0xFF9D28E1),
    mainToggled   = Color(0xFF4D1070),
    outline       = Color(0xFF9C5DC0),
    outlineFocused = Color(0xFFBF96D6),
    secondDefault = Color(0xFF3D0C59),
    secondFocused = Color(0xFF50246A),
    secondToggled = Color(0xFF2B083E),
    faceShadow    = Color(0x99000000),
    textFocused   = Color.White,
    textUnfocused = Color.White,
)

/**
 * Add to Favorites on both details pages (v624, the user's pick "azure"):
 * a bright sky blue in the split recipe (hue 210, 85%), white words and a
 * filled star. Lime (v623) read as candy; gold and bronze before that.
 */
val FavoriteButtonColors = ModularButtonColors(
    // ONE SATURATED COLOUR (the user's pick 2026-11-20, docs/mockups/
    // top-row-buttons, saturated variant 2): the old split's lighter band,
    // +20 points saturation and 5% darker, fills the face; edge = face +30%
    // white, strip = face 46% darker. FOCUS = the face 15% LIGHTER AT FULL
    // SATURATION (user 2026-11-20: mixing with white, 20% or 12%, washed it out
    // or barely showed). Design 1 (same day) was the plain band 3491EF, too pale;
    // before that a split, top 1278DE over band 3491EF.
    mainDefault   = Color(0xFF0A84FF),
    mainFocused   = Color(0xFF57AAFF),
    mainToggled   = Color(0xFF075AAD),
    outline       = Color(0xFF54A9FF),
    outlineFocused = Color(0xFF90C7FF),
    secondDefault = Color(0xFF05478A),
    secondFocused = Color(0xFF1E5996),
    secondToggled = Color(0xFF043261),
    faceShadow    = Color(0x99000000),
    textFocused   = Color.White,
    textUnfocused = Color.White,
)

/**
 * Remove from Favorites, once the title is saved (v624, mock-up A): the
 * azure dropped to a deep navy-azure, the words and star in pale ice blue.
 */
val FavoriteSavedButtonColors = ModularButtonColors(
    // ONE SATURATED COLOUR (the user's pick 2026-11-20, docs/mockups/
    // top-row-buttons, saturated variant 2): the old split's lighter band,
    // +20 points saturation and 5% darker, fills the face; edge = face +30%
    // white, strip = face 46% darker. FOCUS = the face 15% LIGHTER AT FULL
    // SATURATION (user 2026-11-20: mixing with white, 20% or 12%, washed it out
    // or barely showed). Design 1 (same day) was the plain band 1461B8, too pale;
    // before that a split, top 0F488A over band 1461B8.
    mainDefault   = Color(0xFF0054B3),
    mainFocused   = Color(0xFF0078FF),
    mainToggled   = Color(0xFF00397A),
    outline       = Color(0xFF4D87CA),
    outlineFocused = Color(0xFF8BB1DD),
    secondDefault = Color(0xFF002D61),
    secondFocused = Color(0xFF1A4271),
    secondToggled = Color(0xFF001F44),
    faceShadow    = Color(0x99000000),
    textFocused   = Color(0xFFA9D3FF),
    textUnfocused = Color(0xFFA9D3FF),
)

@Immutable
data class ModularButtonTextConfig(
    val text: String,
    val toggledText: String? = null,
    val fontSize: Float = 12f,
    val offsetX: Dp = 0.dp,

    /**
     * A shadow behind the label; null draws none, as every button did before.
     * An icon gets it too: a copy in the shadow's colour, offset and blurred
     * (the blur needs API 31; older boxes get a sharp copy).
     */
    val shadow: Shadow? = null,

    /**
     * Draw this drawable instead of [text].
     *
     * Added for symbols no font can be trusted with. A play triangle is a glyph
     * every font has; a pause that reads correctly at 11sp is not -- U+25AE
     * doubled looked like a snout, U+2016 merged into one bar, and spacing them
     * apart needed the button widened around the workaround.
     *
     * It renders in the SAME box as the text, so it inherits the press offset
     * and the focus colour: an icon overlaid on the button from outside would
     * sit still while the button moved under it.
     *
     * TINTED WITH THE LABEL COLOUR, so an icon button and a text button light up
     * identically on focus. Supply a white or single-colour asset.
     */
    val iconRes: Int? = null,
    val iconSize: Dp = 12.dp,

    /**
     * A second, smaller line in Inter Bold, under [text] or above it with
     * [subAbove] ("Play from" over "Website 1"), in [subColor] when set, else
     * the label's focus colour. With it the label is [leadingIconRes] with the
     * two lines beside it, the group centred on the button. Null keeps the one
     * centred line every other button has.
     */
    val subText: String? = null,
    val subFontSize: Float = 10f,
    val subColor: Color = Color.Unspecified,
    val subAbove: Boolean = false,
    /** [text]'s colour whatever the focus, for a stacked label; unset follows the focus colour. */
    val mainColor: Color = Color.Unspecified,
    /** Tinted with the label colour, like [iconRes]. */
    val leadingIconRes: Int? = null,
    val leadingIconSize: Dp = 16.dp,
)

@Immutable
data class ModularButtonGlowConfig(
    val enabled: Boolean = true,
    val defaultRes: Int? = null,
    val toggledRes: Int? = null,
    val offsetX: Dp = 0.dp,
    val offsetY: Dp = (-10).dp,

    // The glow PNGs are soft blooms, so this clip only shows on a glow with
    // hard edges; on the current ones it changes nothing visible.
    val cornerRadius: Dp = 0.dp,          // controls glow roundness
    val fadeOutDurationMillis: Int = 80,   // how fast glow fades out on press/toggle
    val fadeInDurationMillis: Int = 150,   // how fast glow fades back in on release
)

@Immutable
data class ModularButtonAnimationConfig(
    val pressOffset: Dp = 4.dp,
    val textOffsetDefault: Dp = 1.dp,
    val textOffsetPressed: Dp = 2.4.dp,
    // How long the button takes to travel, each way.
    val durationMillis: Int = 110,
    // How long it stays down before starting back up. The full press therefore
    // lasts bounceBackDelayMillis + durationMillis, not twice the duration —
    // the downward tween is cut short when the bounce begins.
    val bounceBackDelayMillis: Int = 80,
    /**
     * How long after the press to actually run onClick. 0 = immediately.
     *
     * WHY THIS IS NOT JUST A SLOWER ANIMATION. onClick used to fire on the same
     * frame as the press, so whatever it opened — the server-choice overlay, the
     * player — appeared while the button was still travelling downward. The
     * animation was never seen; it was covered by its own result, which read as
     * the button stuttering rather than pressing.
     *
     * Set this a little longer than bounceBackDelayMillis + durationMillis and
     * the button completes its press, settles, and THEN the overlay arrives.
     *
     * The click SOUND still plays immediately — feedback has to be instant even
     * when the action is not, or the button feels unresponsive rather than
     * deliberate.
     *
     * Defaults to 0, so every existing button behaves exactly as before.
     */
    val clickDelayMillis: Int = 0
)

/**
 * Press timing for every "watch" button — the four stream sources and the two
 * anime dub/sub buttons — on both detail screens.
 *
 * The two screens had drifted to different feels (movies 180/140, TV 110/80)
 * for the same control. This is the single timing; each screen still overrides
 * pressOffset and the text offsets, which are tuned to its own button size.
 *
 * Full press = 150 down-and-hold + 190 travel = 340ms, then a 60ms breath before
 * the overlay. Tune the weight of the press with the first two and how long the
 * pause afterwards feels with clickDelayMillis.
 */
val WatchButtonAnimation = ModularButtonAnimationConfig(
    pressOffset = 2.5.dp,
    textOffsetDefault = 1.dp,
    textOffsetPressed = 2.4.dp,
    durationMillis = 190,
    bounceBackDelayMillis = 150,
    clickDelayMillis = 400,
)

/**
 * ModularButton's default palette, built once. As an inline default
 * (`= ModularButtonColors()`) its constructor and every field's default ran
 * inside ModularButton, which is held to 2,500 units / 100 registers
 * (checkMethodSizes); the split-face fields (v613) took it to 2,490 / 96.
 */
private val DefaultButtonColors = ModularButtonColors()

@Composable
fun ModularButton(
    modifier: Modifier = Modifier,
    textConfig: ModularButtonTextConfig,
    isToggleable: Boolean,
    toggled: Boolean = false,
    isFocusable: Boolean = true,
    onClick: () -> Unit,
    fontFamily: FontFamily,
    focusRequester: FocusRequester,
    dimensions: ModularButtonDimensions = ModularButtonDimensions(),
    colors: ModularButtonColors = DefaultButtonColors,
    glowConfig: ModularButtonGlowConfig = ModularButtonGlowConfig(),
    animationConfig: ModularButtonAnimationConfig = ModularButtonAnimationConfig(),
    externalToggled: Boolean? = null,       // parent-controlled toggle (for radio-style groups)
    playClickSound: Boolean = true,
    // Fired only when this button GAINS focus, never on a loss and never
    // on a recomposition reporting the same state. Default does nothing,
    // so every existing call site is unaffected.
    onFocusGained: () -> Unit = {},
) {
    var isFocused by remember { mutableStateOf(false) }
    var keepGlow by remember { mutableStateOf(false) }
    var internalToggled by remember(isToggleable, toggled) {
        mutableStateOf(if (isToggleable) toggled else false)
    }
    var pressWave by remember { mutableIntStateOf(0) }

    val interactionSource = remember { MutableInteractionSource() }
    val currentOnClick by rememberUpdatedState(newValue = onClick)

    // Drives the deferred onClick — see ModularButtonAnimationConfig.clickDelayMillis.
    // Scoped to the composition, so a button that leaves the screen mid-press
    // drops its pending action rather than firing into a dead tree.
    val scope = rememberCoroutineScope()
    var clickPending by remember { mutableStateOf(false) }

    // ✅ single source-of-truth for toggle state
    val effectiveToggled = externalToggled ?: internalToggled

    val faceYOffset = animateDpAsState(
        targetValue = if ((isToggleable && effectiveToggled) || (!isToggleable && pressWave % 2 == 1))
            animationConfig.pressOffset else 0.dp,
        animationSpec = tween(durationMillis = animationConfig.durationMillis),
        label = "mainYOffset"
    )
    val mainYOffset by faceYOffset

    // Read while placing (offsetWithY), never while composing: a press
    // re-placed the label but recomposed the whole button every frame (v515).
    val textYOffset = animateDpAsState(
        targetValue = if ((isToggleable && effectiveToggled) || (!isToggleable && pressWave % 2 == 1))
            animationConfig.textOffsetPressed else animationConfig.textOffsetDefault,
        animationSpec = tween(durationMillis = animationConfig.durationMillis),
        label = "textYOffset"
    )


    // Read only in the glow's layer (ModularButtonGlow).
    val glowAlpha = animateFloatAsState(
        targetValue = when {
            !isFocusable                                  -> 0f
            !isFocused                                    -> 0f
            !isToggleable && pressWave % 2 == 1           -> 0f
            isToggleable && effectiveToggled && isFocused -> 0.6f
            else                                          -> 1f
        },
        animationSpec = tween(
            durationMillis = if (!isToggleable && pressWave % 2 == 1)
                glowConfig.fadeOutDurationMillis
            else
                glowConfig.fadeInDurationMillis
        ),
        label = "glowAlpha"
    )

    LaunchedEffect(pressWave) {
        if (!isToggleable && pressWave % 2 == 1) {
            delay(animationConfig.bounceBackDelayMillis.toLong())
            pressWave++
        }
    }

    fun handleButtonClick() {
        if (isToggleable && externalToggled == null) {
            // Only manage state locally if parent isn't controlling it
            internalToggled = !internalToggled
        } else if (!isToggleable) {
            pressWave++
        }

        // ALWAYS IMMEDIATE, even when the action is deferred below. A press that
        // is silent until its overlay appears reads as a missed input, and the
        // viewer presses again.
        if (playClickSound) {
            BlueHiveApplication.playClickSound()
        }

        // Unchanged for every button that has not asked for a delay.
        if (animationConfig.clickDelayMillis <= 0) {
            currentOnClick()
            return
        }

        // A second press while one is already in flight still animates and still
        // clicks audibly, but must not run the action twice — that is how one
        // press on a stream button opens two players.
        if (clickPending) return
        clickPending = true
        scope.launch {
            delay(animationConfig.clickDelayMillis.toLong())
            clickPending = false
            currentOnClick()
        }
    }

    val isPressed = !isToggleable && pressWave % 2 == 1

    val mainColor = when {
        isToggleable && effectiveToggled -> colors.mainToggled
        isPressed -> colors.mainToggled
        isFocused -> colors.mainFocused
        else -> colors.mainDefault
    }

    val totalButtonHeight = dimensions.secondYOffset + dimensions.secondHeight + dimensions.shadowHeight





    Box(
        contentAlignment = Alignment.TopStart,
        modifier = modifier.size(
            width = dimensions.glowWidth,
            height = dimensions.glowHeight
        )
    ) {
        // 🔹 Glow image behind the button
        if (glowConfig.enabled && isFocusable) {

            val glowRes =
                if (isToggleable && effectiveToggled)
                    glowConfig.toggledRes ?: glowConfig.defaultRes
                else
                    glowConfig.defaultRes

            glowRes?.let { ModularButtonGlow(it, dimensions, glowConfig, glowAlpha) }
        }

        // 🔹 Main button body + shadow
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .size(width = dimensions.mainWidth, height = totalButtonHeight)
                .align(Alignment.TopStart)
                .drawBehind {
                    // Shadow stack (only when unfocused)
                    if (!isFocused && dimensions.dropShadow) {
                        val shadowBaseY =
                            dimensions.mainHeight.toPx() + dimensions.shadowOffset.toPx()

                        for (i in 0..2) {
                            val expansion = i * 2f
                            drawRoundRect(
                                color = Color(0xFF040404).copy(alpha = 0.3f - (i * 0.05f)),
                                topLeft = Offset(
                                    -expansion / 2f,
                                    shadowBaseY + i
                                ),
                                size = Size(
                                    dimensions.mainWidth.toPx() + expansion,
                                    dimensions.shadowHeight.toPx()
                                ),
                                cornerRadius = CornerRadius(
                                    dimensions.secondCornerRadius,
                                    dimensions.secondCornerRadius
                                )
                            )
                        }
                        for (i in 3..5) {
                            val expansion = i * 3f
                            drawRoundRect(
                                color = Color(0xFF040404).copy(alpha = 0.15f - (i * 0.02f)),
                                topLeft = Offset(
                                    -expansion / 2f,
                                    shadowBaseY + (i * 1.5f)
                                ),
                                size = Size(
                                    dimensions.mainWidth.toPx() + expansion,
                                    dimensions.shadowHeight.toPx() + (i * 0.8f)
                                ),
                                cornerRadius = CornerRadius(
                                    dimensions.secondCornerRadius + (i * 0.5f),
                                    dimensions.secondCornerRadius + (i * 0.5f)
                                )
                            )
                        }
                        for (i in 6..8) {
                            val expansion = i * 4f
                            drawRoundRect(
                                color = Color(0xFF040404).copy(alpha = 0.08f - (i * 0.01f)),
                                topLeft = Offset(
                                    -expansion / 2f,
                                    shadowBaseY + (i * 2f)
                                ),
                                size = Size(
                                    dimensions.mainWidth.toPx() + expansion,
                                    dimensions.shadowHeight.toPx() + (i * 1.2f)
                                ),
                                cornerRadius = CornerRadius(
                                    dimensions.secondCornerRadius + i,
                                    dimensions.secondCornerRadius + i
                                )
                            )
                        }
                    }

                    // Second (middle) surface
                    drawSecond(colors, isFocused, isToggleable && effectiveToggled, dimensions, mainYOffset)


                    // Main top surface
                    drawRoundRect(
                        color = mainColor,
                        topLeft = Offset(
                            0f,
                            (dimensions.mainYOffset + mainYOffset).toPx()
                        ),
                        size = Size(
                            dimensions.mainWidth.toPx(),
                            dimensions.mainHeight.toPx()
                        ),
                        cornerRadius = CornerRadius(
                            dimensions.mainCornerRadius,
                            dimensions.mainCornerRadius
                        )
                    )
                    drawSplit(colors, isFocused, (isToggleable && effectiveToggled) || isPressed, dimensions, mainYOffset)
                }
        ) {
            val labelText =
                if (isToggleable && effectiveToggled && textConfig.toggledText != null)
                    textConfig.toggledText
                else
                    textConfig.text

            val isGlowActive = isFocusable && (isFocused || keepGlow)

            val labelColor = when {
                // focused + toggled
                isToggleable && effectiveToggled && isGlowActive -> colors.textToggledFocus

                // focused (not toggled)
                isGlowActive -> colors.textFocused

                // ✅ toggled but NOT focused
                isToggleable && effectiveToggled -> colors.textUnfocusedToggled

                // normal unfocused
                else -> colors.textUnfocused
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(
                        width = dimensions.mainWidth,
                        height = dimensions.mainHeight
                    )
                    .align(Alignment.TopCenter)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        val next = if (isFocusable) focusState.isFocused else false
                        // Compared BEFORE assigning: onFocusChanged also fires on
                        // recompositions carrying the same state, so a plain
                        // "if (isFocused)" would re-fire on each of them while the
                        // button simply sat there holding focus.
                        val gained = next && !isFocused
                        isFocused = next
                        Log.d(TAG, "FOCUS STATE (${textConfig.text}): $isFocused")
                        if (gained) onFocusGained()
                    }
                    .focusable(enabled = isFocusable, interactionSource = interactionSource)
                    .onKeyEvent { keyEvent ->
                        if (!isFocusable) return@onKeyEvent false

                        if (keyEvent.type == KeyEventType.KeyDown) {
                            when (keyEvent.key) {
                                Key.DirectionCenter,
                                Key.Enter,
                                Key.NumPadEnter -> {
                                    Log.d(TAG, "CENTER PRESSED on ${textConfig.text}")
                                    handleButtonClick()
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .clickable(
                        enabled = isFocusable,
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        handleButtonClick()
                    }
            ) {
                ModularButtonLabel(
                    textConfig, labelText, labelColor, fontFamily, textYOffset,
                    // The face's own press, from the label's resting offset.
                    stackedY = { animationConfig.textOffsetDefault + faceYOffset.value },
                )
            }
        }
    }
}

/*
 * ModularButton's pieces, each its own restartable composable (v524): Box is
 * inline, so everything drawn inside the button compiled into ModularButton's
 * own method -- 2,926 dex units and 97 registers, close to the 100 at which
 * R8 miscompiled the TV details screen (v371-v375). Every button on every
 * screen runs through it, so checkMethodSizes now holds it to the same budget
 * as the details screens. A child composable is a method of its own that R8
 * does not fold back in.
 */

/** The focus glow behind the button; [alpha] is read only in its layer. */
@Composable
private fun BoxScope.ModularButtonGlow(
    @DrawableRes res: Int,
    dimensions: ModularButtonDimensions,
    glowConfig: ModularButtonGlowConfig,
    alpha: State<Float>,
) {
    Image(
        painter = heldPainter(res),
        contentDescription = null,
        modifier = Modifier
            .size(
                width = dimensions.glowWidth,
                height = dimensions.glowHeight
            )
            .align(Alignment.TopStart)
            .offset(x = glowConfig.offsetX, y = glowConfig.offsetY)
            .graphicsLayer {
                clip = true
                shape = RoundedCornerShape(glowConfig.cornerRadius)
                this.alpha = alpha.value
            },
        contentScale = ContentScale.FillBounds
    )
}

/**
 * The button's label: an icon (with its blurred shadow) or text. [textYOffset]
 * is the press-in, read while placing (offsetWithY). A stacked label rides
 * [stackedY] instead -- see StackedLabel.
 */
@Composable
private fun ModularButtonLabel(
    textConfig: ModularButtonTextConfig,
    labelText: String,
    labelColor: Color,
    fontFamily: FontFamily,
    textYOffset: State<Dp>,
    stackedY: () -> Dp,
) {
    if (textConfig.subText != null) {
        StackedLabel(textConfig, labelText, labelColor, fontFamily, stackedY)
    } else if (textConfig.leadingIconRes != null) {
        IconTextLabel(textConfig, labelText, labelColor, fontFamily, textYOffset)
    } else if (textConfig.iconRes != null) {
        val iconShadow = textConfig.shadow
        if (iconShadow != null) {
            val density = LocalDensity.current
            val dx = with(density) { iconShadow.offset.x.toDp() }
            val dy = with(density) { iconShadow.offset.y.toDp() }
            val blur = with(density) { (iconShadow.blurRadius / 2f).toDp() }
            Image(
                painter = painterResource(id = textConfig.iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(iconShadow.color),
                modifier = Modifier
                    .size(textConfig.iconSize)
                    .offsetWithY(textConfig.offsetX + dx) { textYOffset.value + dy }
                    // Blur needs API 31. Below it Modifier.blur draws nothing but
                    // still adds a layer (Unbounded: no clip either) under each
                    // shadowed icon on the Fire TV sticks -- so it is left off there (v516).
                    .then(if (blurDrawsOn(Build.VERSION.SDK_INT)) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier)
            )
        }
        Image(
            painter = painterResource(id = textConfig.iconRes),
            contentDescription = labelText,
            colorFilter = ColorFilter.tint(labelColor),
            modifier = Modifier
                .size(textConfig.iconSize)
                .offsetWithY(textConfig.offsetX) { textYOffset.value }
        )
    } else {
        Text(
            text = labelText,
            color = labelColor,
            fontSize = textConfig.fontSize.sp,
            fontFamily = fontFamily,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.let { base -> if (textConfig.shadow != null) base.copy(shadow = textConfig.shadow) else base },
            modifier = Modifier
                .offsetWithY(textConfig.offsetX) { textYOffset.value }
                .semantics { contentDescription = labelText }
        )
    }
}

/**
 * One line after a leading icon: Favorites' star (v623). The two ride the
 * label's own press offset together, centred as one group; the icon gets a
 * sharp shadow copy like StackedLabel's.
 */
@Composable
private fun IconTextLabel(
    textConfig: ModularButtonTextConfig,
    labelText: String,
    labelColor: Color,
    fontFamily: FontFamily,
    textYOffset: State<Dp>,
) {
    val shadow = textConfig.shadow
    val res = textConfig.leadingIconRes ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .offsetWithY(textConfig.offsetX) { textYOffset.value }
            .semantics { contentDescription = labelText },
    ) {
        Box {
            if (shadow != null) {
                val density = LocalDensity.current
                Image(
                    painter = painterResource(id = res),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(shadow.color),
                    modifier = Modifier
                        .size(textConfig.leadingIconSize)
                        .offset(
                            x = with(density) { shadow.offset.x.toDp() },
                            y = with(density) { shadow.offset.y.toDp() },
                        ),
                )
            }
            Image(
                painter = painterResource(id = res),
                contentDescription = null,
                colorFilter = ColorFilter.tint(labelColor),
                modifier = Modifier.size(textConfig.leadingIconSize),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = labelText,
            color = labelColor,
            fontSize = textConfig.fontSize.sp,
            fontFamily = fontFamily,
            maxLines = 1,
            style = LocalTextStyle.current.let { base -> if (shadow != null) base.copy(shadow = shadow) else base },
        )
    }
}

/**
 * Two lines beside a leading icon: "Play" over "from Website 1" (see
 * ModularButtonTextConfig.subText). The icon and the lines, as one group, sit
 * dead centre on the button both ways; the lines' leading is trimmed to the
 * glyphs so font padding cannot push the group off centre. The icon and the
 * first line take the focus colour; the second keeps its own.
 *
 * IT RIDES THE FACE'S OWN PRESS ANIMATION, not the label's: the shared label
 * press (WatchButtonAnimation, 1 -> 2.4 dp) travels 1.4 dp while the face
 * drops 2.5 dp, so the words lagged the face on every press (the user's
 * report, v598). One animation, one distance, the same frame.
 * The icon's shadow is a sharp copy, not a blur: a blur on every source
 * button would be four RenderEffect layers on the overlay.
 */
/**
 * Where the stacked label is nudged so the DRAWN group sits dead centre on the
 * face. Layout-centring is not enough: fonts leave uneven empty space above
 * and below their glyphs, and the glyphs' side bearings put the group 1 dp
 * right. Measured from onn box screencaps, glyph pixels against the face:
 * option B (v609, "Play from" over Passion One "Website N") drew 2.5 px high
 * at -0.5 dp -- 8 px of face above, 13 below -- hence +0.75 dp.
 * Re-measure if the fonts, sizes or line order change.
 */
private val STACKED_LABEL_LIFT = 0.75.dp
private val STACKED_LABEL_SHIFT_X = (-1).dp

@Composable
private fun StackedLabel(
    textConfig: ModularButtonTextConfig,
    labelText: String,
    labelColor: Color,
    fontFamily: FontFamily,
    /** The face's press offset plus the label's resting one, read while placing. */
    pressY: () -> Dp,
) {
    val shadow = textConfig.shadow
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .offsetWithY(STACKED_LABEL_SHIFT_X) { pressY() + STACKED_LABEL_LIFT }
            .semantics {
                contentDescription = if (textConfig.subAbove) "${textConfig.subText} $labelText"
                                     else "$labelText ${textConfig.subText}"
            },
    ) {
        textConfig.leadingIconRes?.let { res ->
            Box {
                if (shadow != null) {
                    val density = LocalDensity.current
                    Image(
                        painter = painterResource(id = res),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(shadow.color),
                        modifier = Modifier
                            .size(textConfig.leadingIconSize)
                            .offset(
                                x = with(density) { shadow.offset.x.toDp() },
                                y = with(density) { shadow.offset.y.toDp() },
                            ),
                    )
                }
                Image(
                    painter = painterResource(id = res),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(labelColor),
                    modifier = Modifier.size(textConfig.leadingIconSize),
                )
            }
            Spacer(Modifier.width(7.dp))
        }
        Column {
            val base = LocalTextStyle.current
                .copy(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))
                .let { if (shadow != null) it.copy(shadow = shadow) else it }
            // The small line in Inter Bold (SemiBold thinned out at this
            // size, v594), 1 dp from the main line on whichever side it sits.
            val sub: @Composable () -> Unit = {
                Text(
                    text = textConfig.subText.orEmpty(),
                    color = textConfig.subColor.takeIf { it.isSpecified } ?: labelColor,
                    fontSize = textConfig.subFontSize.sp,
                    lineHeight = (textConfig.subFontSize * 1.2f).sp,
                    fontFamily = AppTypography.interBold,
                    maxLines = 1,
                    style = base,
                    modifier = Modifier.padding(
                        top = if (textConfig.subAbove) 0.dp else 1.dp,
                        bottom = if (textConfig.subAbove) 1.dp else 0.dp,
                    ),
                )
            }
            if (textConfig.subAbove) sub()
            Text(
                text = labelText,
                color = textConfig.mainColor.takeIf { it.isSpecified } ?: labelColor,
                fontSize = textConfig.fontSize.sp,
                lineHeight = (textConfig.fontSize * 1.1f).sp,
                fontFamily = fontFamily,
                maxLines = 1,
                style = base,
            )
            if (!textConfig.subAbove) sub()
        }
    }
}

/**
 * The strip under the face. With a [ModularButtonColors.faceShadow] the face
 * casts a soft shadow onto it (the user's pick, v616, "option 3"): darkest
 * right under the face's bottom edge, gone [FACE_SHADOW_DEPTH] below, so the
 * face reads as resting on a second layer. It follows the face down on a
 * press. Outside ModularButton for the same method budget as drawSplit.
 */
private fun DrawScope.drawSecond(
    colors: ModularButtonColors,
    focused: Boolean,
    pressed: Boolean,
    dimensions: ModularButtonDimensions,
    pressY: Dp,
) {
    val base = when {
        pressed -> colors.secondToggled
        focused -> colors.secondFocused
        else -> colors.secondDefault
    }
    val top = dimensions.secondYOffset.toPx()
    val radius = CornerRadius(dimensions.secondCornerRadius, dimensions.secondCornerRadius)
    val size = Size(dimensions.secondWidth.toPx(), dimensions.secondHeight.toPx())
    drawRoundRect(color = base, topLeft = Offset(0f, top), size = size, cornerRadius = radius)
    if (!colors.faceShadow.isSpecified) return
    val faceBottom = (dimensions.mainYOffset + pressY + dimensions.mainHeight).toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(colors.faceShadow, Color.Transparent),
            startY = faceBottom,
            endY = faceBottom + FACE_SHADOW_DEPTH.toPx(),
        ),
        topLeft = Offset(0f, top),
        size = size,
        cornerRadius = radius,
    )
}

/** How far below the face its shadow on the strip fades out (6 px in the mock-up, ~4 dp on the TV). */
private val FACE_SHADOW_DEPTH = 4.dp

/** How much of the face, from the bottom, the split's band covers (as in the mock-up). */
private const val BAND_FRACTION = 0.43f

/**
 * The split face's band and edge, drawn over the face: the band across its
 * lower [BAND_FRACTION], clipped to the rounded corners, then a 1 dp edge
 * inset half a stroke. Both move with the press like the face. Nothing for a
 * palette without them.
 *
 * THE COLOUR CHOICE LIVES HERE, not in ModularButton: that method is held to
 * 2,500 units / 100 registers (checkMethodSizes, the R8 register bug of
 * v371-v375), and choosing these inline took it to 2,490 / 96.
 */
private fun DrawScope.drawSplit(
    colors: ModularButtonColors,
    focused: Boolean,
    pressed: Boolean,
    dimensions: ModularButtonDimensions,
    pressY: Dp,
) {
    val band = when {
        pressed -> colors.bandToggled
        focused -> colors.bandFocused
        else -> colors.band
    }
    val outline = if (focused && !pressed) colors.outlineFocused else colors.outline
    val bottom = if (focused && !pressed && colors.faceBottomFocused.isSpecified) colors.faceBottomFocused else colors.faceBottom
    val spot = when {
        pressed -> colors.spotToggled
        focused && colors.spotFocused != null -> colors.spotFocused
        else -> colors.spot
    }
    if (!band.isSpecified && !outline.isSpecified && !bottom.isSpecified && spot == null) return
    val top = (dimensions.mainYOffset + pressY).toPx()
    val w = dimensions.mainWidth.toPx()
    val h = dimensions.mainHeight.toPx()
    val radius = CornerRadius(dimensions.mainCornerRadius, dimensions.mainCornerRadius)
    if (spot != null) drawSpot(spot, top, w, h, radius)
    if (colors.honeycomb) drawHoneycomb(top, w, h, radius, colors.honeycombAlpha, colors.honeycombFrom)
    if (bottom.isSpecified) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(bottom.copy(alpha = 0f), bottom), startY = top, endY = top + h),
            topLeft = Offset(0f, top),
            size = Size(w, h),
            cornerRadius = radius,
        )
    }
    if (band.isSpecified) {
        val face = Path().apply { addRoundRect(RoundRect(0f, top, w, top + h, radius)) }
        clipPath(face) {
            drawRect(color = band, topLeft = Offset(0f, top + h * (1f - BAND_FRACTION)), size = Size(w, h * BAND_FRACTION))
        }
    }
    if (outline.isSpecified) {
        val stroke = colors.outlineWidth.toPx()
        drawRoundRect(
            color = outline,
            topLeft = Offset(stroke / 2, top + stroke / 2),
            size = Size(w - stroke, h - stroke),
            cornerRadius = radius,
            style = Stroke(width = stroke),
        )
    }
}

/**
 * The Spotlight face: an oval radial fade centred a quarter of the way along
 * the top edge, 1.3 face-widths wide and 1.6 face-heights tall (the mock-up's
 * `radial-gradient(130% 160% at 25% 0%, ...)`), clipped to the face. A circle
 * squashed vertically, since Brush.radialGradient is round.
 */
/** One honeycomb cell's width on the source buttons (13 dp, as in mock-up A). */
private val HONEY_CELL = 13.dp

/**
 * Mock-up A's honeycomb: white hexagon outlines (pointy-top, the mock-up's
 * 24 x 41.57 tile scaled to [HONEY_CELL] wide, 1.3-unit lines), invisible on
 * the left 35% of the face and fading up to 16% white at the right edge,
 * clipped to the face. Starts at the face's top-left corner like the CSS
 * background did.
 */
private fun DrawScope.drawHoneycomb(top: Float, w: Float, h: Float, radius: CornerRadius, alpha: Float, from: Float) {
    val s = HONEY_CELL.toPx() / 24f
    val tileW = 24f * s
    val tileH = 41.57f * s
    val path = Path()
    var ty = 0f
    while (ty < h) {
        var tx = 0f
        while (tx < w) {
            val x0 = tx
            val y0 = top + ty
            path.moveTo(x0 + 12f * s, y0)
            path.lineTo(x0 + 24f * s, y0 + 6.93f * s)
            path.lineTo(x0 + 24f * s, y0 + 20.78f * s)
            path.lineTo(x0 + 12f * s, y0 + 27.71f * s)
            path.lineTo(x0, y0 + 20.78f * s)
            path.lineTo(x0, y0 + 6.93f * s)
            path.close()
            path.moveTo(x0 + 12f * s, y0 + 27.71f * s)
            path.lineTo(x0 + 12f * s, y0 + 41.57f * s)
            path.moveTo(x0, y0 + 20.78f * s)
            path.lineTo(x0 - 12f * s, y0 + 27.71f * s)
            path.moveTo(x0 + 24f * s, y0 + 20.78f * s)
            path.lineTo(x0 + 36f * s, y0 + 27.71f * s)
            tx += tileW
        }
        ty += tileH
    }
    val face = Path().apply { addRoundRect(RoundRect(0f, top, w, top + h, radius)) }
    clipPath(face) {
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                from to Color.Transparent,
                1f to Color.White.copy(alpha = alpha),
                startX = 0f,
                endX = w,
            ),
            style = Stroke(width = 1.3f * s),
        )
    }
}

private fun DrawScope.drawSpot(stops: List<Color>, top: Float, w: Float, h: Float, radius: CornerRadius) {
    val rx = w * 1.3f
    val ry = h * 1.6f
    val sy = ry / rx
    val centre = Offset(w * 0.25f, top)
    val face = Path().apply { addRoundRect(RoundRect(0f, top, w, top + h, radius)) }
    clipPath(face) {
        scale(scaleX = 1f, scaleY = sy, pivot = centre) {
            drawRect(
                brush = Brush.radialGradient(
                    0f to stops[0], 0.45f to stops[1], 1f to stops[2],
                    center = centre,
                    radius = rx,
                ),
                topLeft = Offset(0f, top),
                size = Size(w, h / sy),
            )
        }
    }
}

/** Modifier.blur draws from API 31 (RenderEffect); below it, it only adds an empty layer. Pure, so it is tested. */
internal fun blurDrawsOn(sdkInt: Int): Boolean = sdkInt >= Build.VERSION_CODES.S
