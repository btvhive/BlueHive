package com.example.bluehive.themed.rows

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.bluehive.R
import com.example.bluehive.models.MediaItem
import kotlinx.coroutines.CoroutineScope

/**
 * One theme as a wide-card shelf at [headerY] (stack coordinates): its title,
 * the frame pieces (TvWideLazyRow's, cut to the wide card) and the cards
 * clipped between them.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ThemeShelf(
    row: RowState,
    headerFocused: Boolean,
    cardFocused: (Int) -> Boolean,
    scope: CoroutineScope,
    headerY: Dp,
    onHeaderKey: (Key) -> Boolean,
    onCardFocused: (Int) -> Unit,
    onCardKey: (Int, Key) -> Boolean,
    onOpen: (MediaItem) -> Unit,
) {
    val cardsTop = headerY + CARDS_BELOW_HEAD
    Box(Modifier.fillMaxSize()) {
        ThemeHeader(
            theme = row.theme,
            focused = headerFocused,
            requester = row.headRequester,
            onKey = onHeaderKey,
            modifier = Modifier.offset(x = ROWS_TITLE_X - 6.dp, y = headerY - 3.dp),
        )
        // The lower body pieces, behind the cards.
        Image(painterResource(R.drawable.left_lower_body), null, contentScale = ContentScale.FillBounds,
              modifier = Modifier.offset(x = LINE_L_X, y = cardsTop - FRAME_UP + LINE_TOP).width(LINE_W).height(LINE_H))
        Image(painterResource(R.drawable.right_lower_body), null, contentScale = ContentScale.FillBounds,
              modifier = Modifier.offset(x = LINE_R_X, y = cardsTop - FRAME_UP + LINE_TOP).width(LINE_W).height(LINE_H))

        Box(
            Modifier
                .offset(x = STRIP_X, y = cardsTop - STRIP_PAD_Y)
                .width(STRIP_W)
                .height(WIDE_CARD_H + WIDE_BASE_DROP + STRIP_PAD_Y * 2)
        ) {
            // NO AUTOMATIC FOCUS SCROLLING. On Android TV, Compose slides a
            // focused item to ~30% across its list by itself; on top of
            // focusCard's own whole-card scroll that left the row stopped
            // part-way between cards, the focused one second in (.225, v691-693:
            // the focused card always landed at x ~297 = 28 + 0.3 x 904). The
            // row moves only where focusCard puts it.
            CompositionLocalProvider(LocalBringIntoViewSpec provides NoFocusScroll) {
                LazyRow(
                    state = row.listState,
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(WIDE_GAP),
                    contentPadding = PaddingValues(start = FIRST_CARD_PAD, top = STRIP_PAD_Y, bottom = STRIP_PAD_Y),
                    modifier = Modifier.fillMaxSize().focusGroup(),
                ) {
                    itemsIndexed(row.items, key = { _, it -> "${it.mediaType}-${it.tmdbId}" }) { ci, item ->
                        WideCard(
                            item = item,
                            focused = cardFocused(ci),
                            requester = row.requester(ci),
                            scope = scope,
                            onFocused = { onCardFocused(ci) },
                            onKey = { key -> onCardKey(ci, key) },
                            onOpen = { onOpen(item) },
                        )
                    }
                }
            }
        }

        // The upper frame pieces, in front of the cards' ends.
        Image(painterResource(R.drawable.left_upper_body), null, contentScale = ContentScale.FillBounds,
              modifier = Modifier.offset(x = FRAME_L_X, y = cardsTop - FRAME_UP).width(FRAME_W).height(FRAME_H))
        Image(painterResource(R.drawable.right_upper_body), null, contentScale = ContentScale.FillBounds,
              modifier = Modifier.offset(x = FRAME_R_X, y = cardsTop - FRAME_UP).width(FRAME_W).height(FRAME_H))
    }
}
