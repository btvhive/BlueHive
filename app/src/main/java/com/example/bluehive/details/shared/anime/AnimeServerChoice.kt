package com.example.bluehive.details.shared.anime

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R
import com.example.bluehive.utilities.AnimeDubButtonColors
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.ServerOption
import com.example.bluehive.utilities.heldPainter
import kotlinx.coroutines.android.awaitFrame

// ====================================================================================================================>  The anime server choice, in place (v585; shared since v828)
//
// English or Japanese opens no popup. The row turns to dust (RowSnapState)
// and Default server / Choose a server fade in in its place -- the same
// buttons, the same size, the same focus glow -- with "Default server" in the
// language's own colour and "Choose a server" graphite. Choose a server opens
// the list where the overview was (AnimeInlineServerList). BACK walks back a
// step. The TV page's episode card had it first; the movie page uses the same
// pieces in a card of its own since v830, each with its own buttons
// (AnimeServerChoiceButtons in tvshowdetails, MovieAnimeCard in moviesdetails).

/** Which step of the anime flow is shown (v585): the server choice lives on the page. */
internal enum class AnimeCardStep { Language, Pair, List }

/**
 * The step the anime flow asks for. The pair stays while "Visiting the site
 * to list its servers…" runs, so the language row does not flash up behind
 * the loading screen.
 */
internal fun animeCardStep(
    isAnime: Boolean,
    showServerPicker: Boolean,
    hasServers: Boolean,
    showDefaultPrompt: Boolean,
    checkingServers: Boolean,
): AnimeCardStep = when {
    !isAnime -> AnimeCardStep.Language
    showServerPicker && hasServers -> AnimeCardStep.List
    showDefaultPrompt || checkingServers -> AnimeCardStep.Pair
    else -> AnimeCardStep.Language
}

/**
 * "Choose a server", after English and after Japanese alike: GRAPHITE (TRIAL,
 * mock-up C2 of docs/mockups/source-buttons-depth/anime-choose-server-colours.html).
 * A neutral grey Spotlight + honeycomb, so it no longer reads as a darker
 * copy of Default server. v753 had a 1.4 dp red / purple edge; the owner
 * wanted it gone (2026-12-03), so v754 has a plain grey 1 dp edge. Before
 * (v622-v752): the language's split, darker (red top 680000, band 8C0000,
 * edge B23333, strip 4D0000; purple top 33104D, band 471868, edge 734097,
 * strip 240B36).
 */
internal val AnimeChooseColors = AnimeDubButtonColors.copy(
    mainDefault    = Color(0xFF3A3E4C),
    mainFocused    = Color(0xFF4A4F61),
    mainToggled    = Color(0xFF1C1E26),
    spot           = listOf(Color(0xFF6A6F80), Color(0xFF3A3E4C), Color(0xFF1C1E26)),
    spotFocused    = listOf(Color(0xFF888EA4), Color(0xFF4A4F61), Color(0xFF242631)),
    honeycombAlpha = 0.11f,   // v758: fainter (owner); v757 18% from 30%, v753-v756 16% from 35%
    honeycombFrom  = 0.4f,
    outline        = Color(0xFF555A6A),
    outlineFocused = Color(0xFF8E92A0),
    secondDefault  = Color(0xFF121318),
    secondFocused  = Color(0xFF15161C),
    secondToggled  = Color(0xFF0C0D10),
    textUnfocusedToggled = Color(0xFF5A5E6A),
)
internal val AnimeDubChooseColors = AnimeChooseColors
internal val AnimeSubChooseColors = AnimeChooseColors

/** The language's dot: the dub red or the sub purple. */
internal fun animeAccent(dub: Boolean): Color = if (dub) Color(0xFFFF2020) else Color(0xFFAE50F1)

/** "● English  ·  which server?" -- the step's question, over the pair or the list. */
@Composable
internal fun AnimeServerStepLabel(dub: Boolean, text: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Box(Modifier.size(6.dp).background(animeAccent(dub), CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (dub) "English" else "Japanese",
            color = Color.White,
            fontFamily = AppTypography.interBold,
            fontSize = 9.5.sp,
        )
        Text(
            text = "  ·  $text",
            color = Color(0xFFBEC0CD),
            fontFamily = AppTypography.interSemiBold,
            fontSize = 9.5.sp,
        )
    }
}

/**
 * The list's rows: this many show before it scrolls. 7 since v588 (was 4):
 * the card grows to about 400 of the screen's 540 dp, and most episodes'
 * servers all show at once. The movie page's card shows as many.
 */
internal const val INLINE_SERVER_ROWS_SHOWN = 7
private val INLINE_SERVER_ROW_HEIGHT = 26.dp
private val INLINE_SERVER_ROW_GAP = 6.dp

/**
 * The server list, where the overview and the buttons were. The language's
 * colour lights the focused row; the site's default is tagged. Up / Down
 * move (no wrapping, no wandering off the list), OK picks, BACK returns to
 * Default server / Choose a server.
 */
@Composable
internal fun AnimeInlineServerList(
    servers: List<ServerOption>,
    defaultIndex: Int,
    dub: Boolean,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onFocusTaken: () -> Unit = {},
    /** Rows shown before the list scrolls. */
    rowsShown: Int = INLINE_SERVER_ROWS_SHOWN,
) {
    val focusRequesters = remember(servers) { List(servers.size) { FocusRequester() } }
    LaunchedEffect(servers) {
        if (servers.isNotEmpty()) {
            awaitFrame()
            awaitFrame()   // let the rows lay out before grabbing focus
            try { focusRequesters[0].requestFocus() } catch (_: Exception) {}
            onFocusTaken()
        }
    }
    Column(modifier) {
        AnimeServerStepLabel(dub, "pick a server")
        Spacer(Modifier.height(8.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(INLINE_SERVER_ROW_GAP),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = INLINE_SERVER_ROW_HEIGHT * rowsShown +
                                INLINE_SERVER_ROW_GAP * (rowsShown - 1))
                .verticalScroll(rememberScrollState()),
        ) {
            servers.forEachIndexed { i, server ->
                InlineServerRow(
                    name = server.name,
                    tag = if (i == defaultIndex) "Default" else null,
                    accent = animeAccent(dub),
                    focusRequester = focusRequesters[i],
                    up = focusRequesters.getOrNull(i - 1),
                    down = focusRequesters.getOrNull(i + 1),
                    onSelect = { onSelect(server.name) },
                    onBack = onBack,
                )
            }
        }
    }
}

@Composable
private fun InlineServerRow(
    name: String,
    tag: String?,
    accent: Color,
    focusRequester: FocusRequester,
    up: FocusRequester?,
    down: FocusRequester?,
    onSelect: () -> Unit,
    onBack: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(7.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(INLINE_SERVER_ROW_HEIGHT)
            .background(if (focused) accent else Color(0x12FFFFFF), shape)
            .border(1.5.dp, if (focused) Color.White else Color.Transparent, shape)
            .padding(horizontal = 12.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp, Key.DirectionDown -> {
                        val target = if (event.key == Key.DirectionUp) up else down
                        target?.let {
                            it.requestFocus()
                            BlueHiveApplication.playHoverSound()
                        }
                        true    // an edge goes nowhere, like the buttons
                    }
                    Key.DirectionLeft, Key.DirectionRight -> true
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        BlueHiveApplication.playClickSound()
                        onSelect()
                        true
                    }
                    Key.Back -> { onBack(); true }
                    else -> false
                }
            }
            .focusable(),
    ) {
        // The server icon beside the name, as in the old picker (v588).
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
            Image(
                painter = heldPainter(R.drawable.server),
                contentDescription = null,      // the name beside it already says it
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = name,
                color = if (focused) Color.White else Color(0xFFD6D6D6),
                fontFamily = AppTypography.interBold,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (tag != null) {
            Text(
                text = tag,
                color = if (focused) Color(0xFFFFE4E4) else Color(0xFF8B8B8B),
                fontFamily = AppTypography.interSemiBold,
                fontSize = 8.5.sp,
            )
        }
    }
}
