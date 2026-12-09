package com.example.bluehive.themed.grid

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.catalog.catalogButtonAnimationConfig
import com.example.bluehive.catalog.catalogButtonColors
import com.example.bluehive.catalog.catalogButtonDimensions
import com.example.bluehive.catalog.catalogButtonGlowConfig
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.ModularButton
import com.example.bluehive.utilities.ModularButtonTextConfig

internal val SHOW_OPTIONS = listOf("all" to "All", "movie" to "Movies", "tv" to "TV Shows")
private val BUTTON_W = 84.dp
private val BUTTON_Y = 17.dp          // mock-up button top 28 (ModularButton draws 11 dp down)
private val BUTTON_X = listOf(624.dp, 714.dp, 804.dp)

/**
 * All / Movies / TV Shows at top right, in the Media Catalog's button style;
 * the picked one is pressed dark and cannot take focus. Left / Right move
 * between the two not picked, Down goes into the grid ([onDown]).
 */
@Composable
internal fun BoxScope.ThemeGridButtons(
    show: String,
    buttons: Map<String, FocusRequester>,
    onPick: (String) -> Unit,
    onDown: () -> Unit,
) {
    var suppressHover by remember { mutableStateOf(false) }
    SHOW_OPTIONS.forEachIndexed { idx, (key, label) ->
        ModularButton(
            textConfig = ModularButtonTextConfig(text = label, fontSize = 10f),
            isToggleable = true,
            externalToggled = show == key,
            isFocusable = show != key,
            fontFamily = AppTypography.interBold,
            focusRequester = buttons.getValue(key),
            onClick = {
                onPick(key)
                suppressHover = true
                // The picked button cannot hold the focus: hand it to the next one.
                val next = SHOW_OPTIONS.map { it.first }.first { it != key }
                Handler(Looper.getMainLooper()).postDelayed({
                    runCatching { buttons[next]?.requestFocus() }
                }, 50)
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = BUTTON_X[idx], y = BUTTON_Y)
                .zIndex(10f)
                .onFocusChanged {
                    if (it.isFocused) {
                        if (!suppressHover) BlueHiveApplication.playHoverSound() else suppressHover = false
                    }
                }
                .onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val others = SHOW_OPTIONS.map { it.first }.filter { it != show }
                    val at = others.indexOf(key)
                    when (e.key) {
                        Key.DirectionLeft -> { others.getOrNull(at - 1)?.let { buttons[it]?.requestFocus() }; true }
                        Key.DirectionRight -> { others.getOrNull(at + 1)?.let { buttons[it]?.requestFocus() }; true }
                        Key.DirectionUp -> true
                        Key.DirectionDown -> { onDown(); true }
                        else -> false
                    }
                },
            dimensions = catalogButtonDimensions(BUTTON_W),
            // Home Spotlight (owner's pick A, 2026-12-04): catalogButtonColors adds
            // the spotlight + edge. Was 1660F3 / 5A8EF6, layer 072E7E / 093DA6.
            colors = catalogButtonColors(
                Color(0xFF2840AE), Color(0xFF3352DF), Color(0xFF141729),
                Color(0xFF0F1A4D), Color(0xFF16246A), Color(0xFF1C1F36),
                Color.White, Color.White, Color(0xFF41445A), Color.White,
            ),
            glowConfig = catalogButtonGlowConfig(),
            animationConfig = catalogButtonAnimationConfig(),
        )
    }
}
