package com.example.bluehive.themed.rows

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.ModularButton
import com.example.bluehive.utilities.ModularButtonTextConfig

/** The page's media-type choices, left to right; "all" is picked when the page opens. */
internal val TYPE_OPTIONS = listOf(
    "all" to ModularButtonTextConfig(text = "All Media", fontSize = 8f),
    "movie" to ModularButtonTextConfig(text = "Movies", fontSize = 8f),
    "tv" to ModularButtonTextConfig(text = "TV Shows", fontSize = 8f),
)
private val TYPE_X = 252.dp           // right of the "Themed Content" title
private val TYPE_STEP = 66.dp         // the home tabs' spacing (228 / 294 / 360)
private val TYPE_Y = 24.dp            // centred on the title's line

/**
 * ALL MEDIA / MOVIES / TV SHOWS beside the page title (owner, 2026-11-29),
 * the home screen's MOVIES / TV SHOWS / ANIME tabs exactly: same colours,
 * size, glow, press and font (a copy in ThemedTypeStyle.kt). The picked one sits pressed
 * in and cannot take focus, as on the home page. Left / Right move between the
 * two not picked; Down goes to the rows ([onDown]).
 */
@Composable
internal fun BoxScope.ThemedTypeButtons(
    show: String,
    requesters: Map<String, FocusRequester>,
    onPick: (String) -> Unit,
    onFocused: () -> Unit,
    onDown: () -> Unit,
) {
    TYPE_OPTIONS.forEachIndexed { idx, (key, text) ->
        val picked = show == key
        ModularButton(
            textConfig = text,
            isToggleable = true,
            toggled = picked,
            externalToggled = picked,
            isFocusable = !picked,
            fontFamily = AppTypography.interBold,   // the Favorites page's All Media / Movies / TV Shows font (owner, 2026-11-29: "thinner ... more sleek")
            focusRequester = requesters.getValue(key),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = TYPE_X + TYPE_STEP * idx, y = TYPE_Y)
                .onFocusChanged { if (it.isFocused) onFocused() }
                .onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val others = TYPE_OPTIONS.map { it.first }.filter { it != show }
                    val at = others.indexOf(key)
                    when (e.key) {
                        Key.DirectionLeft -> {
                            others.getOrNull(at - 1)?.let { BlueHiveApplication.playHoverSound(); requesters[it]?.requestFocus() }
                            true
                        }
                        Key.DirectionRight -> {
                            others.getOrNull(at + 1)?.let { BlueHiveApplication.playHoverSound(); requesters[it]?.requestFocus() }
                            true
                        }
                        Key.DirectionUp -> true
                        Key.DirectionDown -> { BlueHiveApplication.playNavClickSound(); onDown(); true }
                        else -> false
                    }
                },
            dimensions = TYPE_DIMENSIONS,
            colors = TYPE_COLORS,
            glowConfig = TYPE_GLOW,
            animationConfig = TYPE_ANIMATION,
            playClickSound = false,
            onClick = {
                if (!picked) {
                    BlueHiveApplication.playClickSound()
                    onPick(key)
                }
            },
        )
    }
}
