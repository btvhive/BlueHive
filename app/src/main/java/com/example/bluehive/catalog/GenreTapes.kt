package com.example.bluehive.catalog

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R

// ─────────────────────────────────────────────────────────────────────────────
//  Genre row as torn masking-tape labels (design 16, 2026-11-26; mock-up
//  docs/mockups/catalog-header/genre-row-designs-2.html). Each genre is a
//  strip of tape with torn ends, written in marker, stuck on at a slight
//  angle like a scrapbook. Picked = fresh tape in blue marker, straight;
//  focused = bright tape, tilted and enlarged.
// ─────────────────────────────────────────────────────────────────────────────

internal val TAPE_HEIGHT = 24.dp
internal val TAPE_GAP    = 7.dp

private val TAPE_IDLE      = Color(0x33D9CFB4)   // see-through tape on the dark page
private val INK_IDLE       = Color(0xFFE8E0C8)
private val TAPE_PICKED    = Color(0xFFF3E7C4)
private val INK_PICKED     = Color(0xFF1660F3)   // blue marker
private val TAPE_FOCUSED   = Color(0xFFFFF7D6)
private val INK_FOCUSED    = Color(0xFF111111)

// Each strip leans a little differently, in a repeating pattern (degrees).
private val TILTS = floatArrayOf(-2f, 1.5f, -1f, 2f, -1.5f, 1f)

// Permanent Marker (Font Diner, Apache 2.0; res/font, 75 KB), as in the mock-up.
private val MARKER_FONT = FontFamily(Font(R.font.permanent_marker_regular))

/** One genre as a strip of tape. [index] picks the strip's tilt. */
@Composable
internal fun GenreTape(
    text: String,
    index: Int,
    selected: Boolean,
    focusRequester: FocusRequester,
    onSelect: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val tape = when { focused -> TAPE_FOCUSED; selected -> TAPE_PICKED; else -> TAPE_IDLE }
    val ink  = when { focused -> INK_FOCUSED;  selected -> INK_PICKED;  else -> INK_IDLE }
    val tilt = when { focused -> -3f; selected -> 0f; else -> TILTS[index % TILTS.size] }
    val scale = if (focused) 1.1f else 1f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(TAPE_HEIGHT)
            .graphicsLayer {
                rotationZ = tilt
                scaleX = scale
                scaleY = scale
            }
            .drawWithCache {
                // Torn ends: a few small zig-zags down each short side.
                val w = size.width
                val h = size.height
                val j = 3.dp.toPx()
                val strip = Path().apply {
                    moveTo(j, 0f)
                    lineTo(w - j, h * 0.06f)
                    lineTo(w, h * 0.30f)
                    lineTo(w - j * 1.2f, h * 0.55f)
                    lineTo(w, h * 0.80f)
                    lineTo(w - j * 0.8f, h)
                    lineTo(j * 1.3f, h * 0.94f)
                    lineTo(0f, h * 0.70f)
                    lineTo(j * 1.2f, h * 0.45f)
                    lineTo(0f, h * 0.20f)
                    close()
                }
                onDrawBehind { drawPath(strip, tape) }
            }
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        BlueHiveApplication.playClickSound()
                        onSelect()
                        true
                    }
                    Key.DirectionLeft, Key.DirectionRight -> {
                        BlueHiveApplication.playHoverSound()
                        false
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(horizontal = 13.dp),
    ) {
        Text(
            text = text,
            color = ink,
            fontSize = 12.sp,
            fontFamily = MARKER_FONT,
            maxLines = 1,
        )
    }
}
