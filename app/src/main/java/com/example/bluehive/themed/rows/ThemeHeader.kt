package com.example.bluehive.themed.rows

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.singleShelfComponents.SHELF_TITLE_BRUSH
import com.example.bluehive.singleShelfComponents.SHELF_TITLE_SIZE
import com.example.bluehive.themed.data.ThemeRow
import com.example.bluehive.utilities.AppTypography

private val HEAD_GLOW_STEPS   = 5                   // fading white outlines round a focused title's "See all" chip
private val HEAD_GLOW_STEP    = 1.4.dp
private val CHEVRON_OFF       = Color(0xFF7F8AA3)
// The home rows' title: Passion One, white fading to steel grey
// (owner, 2026-11-29: "same color fade style and font as the homescreen").
private val HEAD_TITLE_STYLE  = TextStyle(
    brush      = SHELF_TITLE_BRUSH,
    fontSize   = SHELF_TITLE_SIZE,
    fontFamily = AppTypography.passionRegular,
)

/**
 * A row's title with its ›. Focused (design 9 of docs/mockups/wide-cards/
 * title-focus-designs.html, owner 2026-11-29) the title stays as it is and
 * the › becomes a small white "See all ›" chip with black text and a soft
 * white glow -- what OK does here. The glow is a few fading white outlines,
 * so it shows on every Android version (no blur needed). No tagline under the
 * title (owner, 2026-11-29: "not needed").
 */
@Composable
internal fun ThemeHeader(
    theme: ThemeRow,
    focused: Boolean,
    requester: FocusRequester,
    onKey: (Key) -> Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .focusRequester(requester)
            .onKeyEvent { e -> if (e.type == KeyEventType.KeyDown) onKey(e.key) else false }
            .focusable()
            .padding(start = 6.dp, end = 9.dp, top = 3.dp, bottom = 4.dp),
    ) {
        Text(theme.title, style = HEAD_TITLE_STYLE, maxLines = 1)
        if (focused) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = "See all ›",
                color = Color.Black,
                fontSize = 10.5.sp,
                fontFamily = AppTypography.interBold,
                maxLines = 1,
                modifier = Modifier
                    .drawBehind {
                        val r = size.height / 2
                        for (i in HEAD_GLOW_STEPS downTo 1) {
                            val g = i * HEAD_GLOW_STEP.toPx()
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.5f / (i + 1)),
                                topLeft = Offset(-g, -g),
                                size = Size(size.width + g * 2, size.height + g * 2),
                                cornerRadius = CornerRadius(r + g, r + g),
                            )
                        }
                        drawRoundRect(Color.White, cornerRadius = CornerRadius(r, r))
                    }
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        } else {
            Spacer(Modifier.width(6.dp))
            Text("›", color = CHEVRON_OFF, fontSize = 15.sp,
                 fontFamily = AppTypography.interBold, modifier = Modifier.offset(y = (-1).dp))
        }
    }
}
