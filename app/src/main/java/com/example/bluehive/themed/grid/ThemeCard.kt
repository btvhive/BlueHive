package com.example.bluehive.themed.grid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.models.MediaItem
import com.example.bluehive.themed.data.cardDate
import com.example.bluehive.themed.data.cardMeta
import com.example.bluehive.themed.shared.CARD_COLUMN_W
import com.example.bluehive.utilities.MediaCard
import com.example.bluehive.utilities.TitleCardPress
import com.example.bluehive.utilities.runTitleCardPress
import kotlinx.coroutines.CoroutineScope

/**
 * One poster card in the grid: the Media Catalog's card, press animation and
 * sounds. (The rows' cards are WideCard; the title that faded in under a
 * focused card went with the poster rows on 2026-11-28.)
 */
@Composable
internal fun ThemeCard(
    item: MediaItem,
    focused: Boolean,
    requester: FocusRequester,
    background: Painter,
    focusedPainter: Painter,
    shadow: Painter,
    scope: CoroutineScope,
    onFocused: () -> Unit,
    onKey: (Key) -> Boolean,
    onOpen: () -> Unit,
) {
    val pressed: MutableState<Boolean> = remember { mutableStateOf(false) }
    val busy: MutableState<Boolean> = remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed.value) TitleCardPress.SCALE else 1f,
        animationSpec = tween(if (pressed.value) TitleCardPress.SHRINK_MS else TitleCardPress.REGROW_MS),
        label = "themeCardScale",
    )
    val date = remember(item) { item.cardDate() }
    val meta = remember(item) { item.cardMeta() }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(CARD_COLUMN_W)) {
      Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        MediaCard(
            mediaItem = item,
            isFocused = focused,
            backgroundPainter = background,
            focusedPainter = focusedPainter,
            shadowPainter = shadow,
            releaseDateText = date,
            runTimeText = meta,
            rating = item.voteAverage?.takeIf { it > 0.0 },
            allowHardwareBitmaps = true,
            modifier = Modifier
                .focusable()
                .wrapContentSize(unbounded = true)
                .focusRequester(requester)
                .onFocusChanged { if (it.isFocused) onFocused() }
                .onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (e.key) {
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            BlueHiveApplication.playClickSound()
                            scope.runTitleCardPress(pressed, busy) { onOpen() }
                            true
                        }
                        else -> onKey(e.key)
                    }
                },
        )
      }
    }
}
