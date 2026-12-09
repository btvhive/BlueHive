package com.example.bluehive.themed.rows

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R
import com.example.bluehive.models.MediaItem
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.TitleCardPress
import com.example.bluehive.utilities.runTitleCardPress
import kotlinx.coroutines.CoroutineScope

// ─────────────────────────────────────────────────────────────────────────────
//  WIDE CARD, design 6 "Hive bevel" (owner's pick, 2026-11-28; mock-up
//  docs/mockups/wide-cards/design6-full-width.html). A title's backdrop in a
//  raised frame built like the Movies / TV Shows buttons: dark and pressed at
//  rest, BlueHive blue with its deep-blue base and the buttons' glow when the
//  remote is on it. The backdrop is the ENGLISH one when TMDB has it (the
//  title is on the art, owner's call), else the plain backdrop with the logo.
// ─────────────────────────────────────────────────────────────────────────────

internal val WIDE_CARD_W   = 200.dp          // 204 until the gaps went to 17 dp (owner, 2026-11-28)
internal val WIDE_CARD_H   = 116.dp          // face; the base shows 5 dp under it
internal val WIDE_BASE_DROP = 5.dp
private val ART_W          = 192.dp
private val ART_H          = 108.dp
private const val UNFOCUSED_DIM = 0.30f        // black over the art of cards the remote is not on (15 % until the owner's "30 % darker", 2026-11-29)
private val FACE_RADIUS    = 10.dp
private val FACE_SHAPE     = RoundedCornerShape(FACE_RADIUS)
// The lit top edge on the face (owner picked the soft one, 2026-11-29).
private val TOP_EDGE       = 1.dp
private const val TOP_EDGE_ALPHA = 0.20f
private val ART_SHAPE      = RoundedCornerShape(7.dp)

// The 3D card's colours (the Movies / TV Shows buttons' dark set). They never
// change with focus: since 2026-11-29 (owner, mock-up G in
// docs/mockups/wide-cards/white-glow.html) focus is shown the poster cards'
// way -- a white glow IMAGE behind the card -- not by turning the card blue.
// Lifted ~2x on 2026-11-29 (owner: "too dark", idea 1) from 141729 / 1C1F36.
private val FACE           = Color(0xFF2A3152)
private val BASE           = Color(0xFF3A4270)

// The white glow: episode_focus_glow (413 x 258 px, its solid plate at
// 26..386 x 26..231), stretched so the plate is the card grown GLOW_GROW on
// every side -- a thicker white edge than titlecard_focused shows round a poster.
private val GLOW_GROW      = 3.dp            // 2 too thin, 5 "way too thick", 3.5 "very very slightly" too thick (owner, 2026-11-29)
private val GLOW_PLATE_W   = WIDE_CARD_W + GLOW_GROW * 2
private val GLOW_PLATE_H   = WIDE_CARD_H + WIDE_BASE_DROP + GLOW_GROW * 2
internal val GLOW_W        = GLOW_PLATE_W * (413f / 361f)
internal val GLOW_H        = GLOW_PLATE_H * (258f / 206f)
// At rest: titlecard_shadow behind, as the poster cards have it (their 102 x
// 161 card sits on a 133 x 195 shadow, 2.5 dp low).
private val SHADOW_W       = WIDE_CARD_W + 30.dp
private val SHADOW_H       = WIDE_CARD_H + WIDE_BASE_DROP + 32.dp

/** The backdrop to draw, and whether it already carries the title. */
internal fun MediaItem.wideArt(): Pair<String?, Boolean> =
    if (!wideBackdrop.isNullOrBlank()) wideBackdrop to true
    else backdropUrl?.replace("/w1280/", "/w780/") to false

@Composable
internal fun WideCard(
    item: MediaItem,
    focused: Boolean,
    requester: FocusRequester,
    scope: CoroutineScope,
    onFocused: () -> Unit,
    onKey: (Key) -> Boolean,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pressed: MutableState<Boolean> = remember { mutableStateOf(false) }
    val busy: MutableState<Boolean> = remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed.value) TitleCardPress.SCALE else 1f,
        animationSpec = tween(if (pressed.value) TitleCardPress.SHRINK_MS else TitleCardPress.REGROW_MS),
        label = "wideCardScale",
    )
    val glow by animateFloatAsState(if (focused) 1f else 0f, tween(if (focused) 300 else 150), label = "wideGlow")
    val (art, hasTitle) = remember(item) { item.wideArt() }
    val artPx = remember(density) { with(density) { ART_W.roundToPx() to ART_H.roundToPx() } }
    val request = remember(art) {
        ImageRequest.Builder(context)
            .data(art)
            .crossfade(200)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .size(artPx.first, artPx.second)
            .allowRgb565(true)
            .precision(Precision.INEXACT)
            .build()
    }

    Box(
        modifier = Modifier
            .zIndex(if (focused) 1f else 0f)      // its glow over the neighbours' shadows
            .size(WIDE_CARD_W, WIDE_CARD_H + WIDE_BASE_DROP)
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        // BEHIND THE CARD, as MediaCard does it: the shadow at rest, the white
        // glow when focused (cross-faded). requiredSize lets them spill past the
        // card and keeps them centred on it.
        if (glow < 1f) {
            Image(
                painter = painterResource(R.drawable.titlecard_shadow),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 2.5.dp)
                    .requiredSize(SHADOW_W, SHADOW_H)
                    .graphicsLayer { alpha = 1f - glow },
            )
        }
        if (glow > 0f) {
            Image(
                painter = painterResource(R.drawable.episode_focus_glow),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(GLOW_W, GLOW_H)
                    .graphicsLayer { alpha = glow },
            )
        }
        // The base: the 3D card's lower layer, 5 dp under the face.
        Box(
            Modifier
                .offset(y = WIDE_BASE_DROP)
                .size(WIDE_CARD_W, WIDE_CARD_H)
                .background(BASE, FACE_SHAPE)
        )
        // The face, holding the backdrop.
        Box(
            Modifier
                .size(WIDE_CARD_W, WIDE_CARD_H)
                .drawBehind {
                    // The face, with a lit top edge: the face drawn white at
                    // TOP_EDGE_ALPHA, then the face colour 1 dp lower on top, so
                    // a 1 dp line shows along the top and thins out round the
                    // corners (mock-up docs/mockups/wide-cards/lit-edge.html).
                    val r = CornerRadius(FACE_RADIUS.toPx(), FACE_RADIUS.toPx())
                    val edge = TOP_EDGE.toPx()
                    drawRoundRect(FACE, cornerRadius = r)   // under the white, or the line is white over the page (grey)
                    drawRoundRect(Color.White.copy(alpha = TOP_EDGE_ALPHA), cornerRadius = r)
                    drawRoundRect(FACE, Offset(0f, edge), Size(size.width, size.height - edge), r)
                }
                .padding(4.dp)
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
                }
                .focusable(),
        ) {
            Box(Modifier.fillMaxSize().clip(ART_SHAPE).background(Color(0xFF0B0D13))) {
                AsyncImage(
                    model = request,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (!hasTitle) {
                    // A plain backdrop: shade the bottom and put the logo (else the name) on it.
                    Box(Modifier.fillMaxSize().background(
                        Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))))
                    if (!item.logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.logoUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomStart,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 9.dp, bottom = 8.dp)
                                .widthIn(max = 114.dp)
                                .heightIn(max = 34.dp),
                        )
                    } else {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontFamily = AppTypography.interBold,
                            maxLines = 2,
                            modifier = Modifier.align(Alignment.BottomStart).padding(start = 9.dp, end = 9.dp, bottom = 7.dp),
                        )
                    }
                }
                // Cards the remote is not on are dimmed UNFOCUSED_DIM (owner, 2026-11-29);
                // the dim fades out with the glow fading in.
                if (glow < 1f) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = UNFOCUSED_DIM * (1f - glow))))
                }
            }
        }
    }
}
