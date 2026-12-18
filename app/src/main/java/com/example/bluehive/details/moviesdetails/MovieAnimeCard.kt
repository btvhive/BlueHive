package com.example.bluehive.details.moviesdetails

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R
import com.example.bluehive.details.shared.anime.AnimeCardStep
import com.example.bluehive.details.shared.anime.AnimeDubChooseColors
import com.example.bluehive.details.shared.anime.AnimeInlineServerList
import com.example.bluehive.details.shared.anime.AnimeServerStepLabel
import com.example.bluehive.details.shared.anime.AnimeSubChooseColors
import com.example.bluehive.details.shared.anime.EpisodeSnapRenderer
import com.example.bluehive.details.shared.anime.EpisodeSnapState
import com.example.bluehive.details.shared.anime.SERVER_PAIR_FADE_MS
import com.example.bluehive.details.shared.anime.animeCardStep
import com.example.bluehive.details.shared.anime.episodeSnapCard
import com.example.bluehive.details.shared.layout.DETAILS_CARD_EDGE
import com.example.bluehive.details.shared.layout.DETAILS_CARD_FACE
import com.example.bluehive.details.shared.layout.DETAILS_CARD_SCALE
import com.example.bluehive.details.shared.layout.DETAILS_CARD_SHAPE
import com.example.bluehive.details.shared.layout.DETAILS_CARD_WIDTH
import com.example.bluehive.details.shared.layout.DetailsCardHeader
import com.example.bluehive.details.shared.playback.AnimePlaybackController
import com.example.bluehive.utilities.AnimeDubButtonColors
import com.example.bluehive.utilities.AnimeSubButtonColors
import com.example.bluehive.utilities.AppTypography
import com.example.bluehive.utilities.ButtonLabelShadow
import com.example.bluehive.utilities.ModularButton
import com.example.bluehive.utilities.ModularButtonColors
import com.example.bluehive.utilities.ModularButtonDimensions
import com.example.bluehive.utilities.ModularButtonGlowConfig
import com.example.bluehive.utilities.ModularButtonTextConfig
import com.example.bluehive.utilities.SOURCE_BUTTON_EXTRA_HEIGHT
import com.example.bluehive.utilities.WatchButtonAnimation
import com.example.bluehive.utilities.overlayScrimColor
import kotlinx.coroutines.delay

/*
 * An anime film's server choice, in a card like the TV page's episode card
 * (v830). Watch in English / Japanese on the page opens it over the page,
 * which blurs (API 31+) or dims behind it: the film's backdrop across the
 * top, the title and "Movie · release date", the overview, then
 * "● English · which server?" over Default server / Choose a server and
 * "BACK: change language". Choose a server puts the list in the card in the
 * overview's place; Default server or a picked server turns the card to
 * dust before the loading screen (EpisodeSnapState). BACK walks back a step;
 * from the pair it closes the card, focus back on the pressed button.
 *
 * Replaced the popup ("Watch on the default server, or choose one
 * yourself?") and v828-v829's choice in place on the page.
 */

/** The card's two buttons: 162 dp, 14 dp apart, as on the episode card. */
private val CARD_BUTTON_WIDTH = 162.dp
private val CARD_COLUMN_STEP = 176.dp
private val CARD_GRID_WIDTH = CARD_COLUMN_STEP + CARD_BUTTON_WIDTH
/** A button's own box is its glow's height (ModularButton). */
private val CARD_BUTTON_ROOM = 55.8.dp
private val CARD_BUTTON_HEIGHT = 40.dp
private val CARD_GRID_HEIGHT = CARD_BUTTON_ROOM + SOURCE_BUTTON_EXTRA_HEIGHT

/** The anime step this film shows. */
internal fun movieAnimeStep(isAnime: Boolean, anime: AnimePlaybackController): AnimeCardStep =
    animeCardStep(
        isAnime           = isAnime,
        showServerPicker  = anime.showServerPicker,
        hasServers        = anime.serverOptions.isNotEmpty(),
        showDefaultPrompt = anime.showDefaultPrompt,
        checkingServers   = anime.isCheckingServers,
    )

/** The card is up: a server choice, or the snap and playback it started. */
internal fun movieAnimeCardOpen(anime: AnimePlaybackController, snap: EpisodeSnapState): Boolean =
    movieAnimeStep(true, anime) != AnimeCardStep.Language || snap.phase != EpisodeSnapState.Phase.Idle

/** "Movie  ·  10/01/2006" from TMDB's 2006-10-01; "Movie" without a date. */
internal fun movieCardMeta(releaseDate: String?): String {
    val s = releaseDate?.trim().orEmpty()
    val ok = s.length >= 10 && s[4] == '-' && s[7] == '-' &&
        s.substring(0, 4).all(Char::isDigit) && s.substring(5, 7).all(Char::isDigit) && s.substring(8, 10).all(Char::isDigit)
    return if (ok) "Movie  ·  ${s.substring(5, 7)}/${s.substring(8, 10)}/${s.substring(0, 4)}" else "Movie"
}

/**
 * The card, in the screen's overlays under the loading and server overlays.
 * [landing] is the language button that opened it: focus goes back there
 * when it closes, and while it snaps (see EpisodeSnapState.pageLanding).
 */
@Composable
internal fun BoxScope.MovieAnimeCard(
    anime: AnimePlaybackController,
    snap: EpisodeSnapState,
    title: String,
    backdropUrl: String?,
    releaseDate: String?,
    overview: String?,
    passionFont: FontFamily,
    dongleRegular: FontFamily,
    landing: () -> FocusRequester?,
) {
    // Default server and a picked server snap the card first; the flow's own
    // failure notices give it back -- as on the episode card.
    DisposableEffect(anime, snap) {
        anime.launchGate = { start -> snap.snapThenOrNow(start) }
        snap.flowFailed = { anime.showServerError || anime.showNoDub }
        snap.pageLanding = landing
        onDispose {
            anime.launchGate = null
            snap.flowFailed = { false }
            snap.pageLanding = { null }
        }
    }

    // The step, HELD while the card snaps and plays: Default server closes the
    // flow's state in the frame the snap starts, and the dust should be the
    // pair that was pressed.
    val wanted = movieAnimeStep(true, anime)
    val cardIdle by remember(snap) { derivedStateOf { snap.phase == EpisodeSnapState.Phase.Idle } }
    val held = remember { arrayOf(AnimeCardStep.Pair) }
    val fromList = remember { booleanArrayOf(false) }
    val step = if (!cardIdle && wanted == AnimeCardStep.Language) held[0] else wanted
    SideEffect {
        if (wanted != AnimeCardStep.Language) held[0] = wanted
        when (step) {
            AnimeCardStep.List -> fromList[0] = true
            AnimeCardStep.Language -> fromList[0] = false
            AnimeCardStep.Pair -> Unit
        }
    }
    val open = step != AnimeCardStep.Language

    // Older boxes (no RenderEffect blur) dim the page instead, as for the
    // episode card.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        val dim = animateFloatAsState(
            targetValue = if (open) 1f else 0f,
            animationSpec = tween(durationMillis = 200),
            label = "movieAnimeCardDim",
        )
        val dimShows by remember { derivedStateOf { dim.value > 0f } }
        if (dimShows) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = dim.value }
                    .background(overlayScrimColor())
            )
        }
    }

    if (open) {
        MovieAnimeCardBody(
            anime = anime,
            snap = snap,
            step = step,
            startOn = if (fromList[0]) 1 else 0,
            title = title,
            backdropUrl = backdropUrl,
            releaseDate = releaseDate,
            overview = overview,
            passionFont = passionFont,
            dongleRegular = dongleRegular,
            landing = landing,
        )
    }

    // The dust's surface, only from a press until the dust is gone.
    MovieCardRendererWhenWanted(snap)
}

@Composable
private fun MovieCardRendererWhenWanted(snap: EpisodeSnapState) {
    if (snap.rendererWanted) EpisodeSnapRenderer(snap)
}

/** The card itself, at DETAILS_CARD_SCALE like the episode card. */
@Composable
private fun BoxScope.MovieAnimeCardBody(
    anime: AnimePlaybackController,
    snap: EpisodeSnapState,
    step: AnimeCardStep,
    startOn: Int,
    title: String,
    backdropUrl: String?,
    releaseDate: String?,
    overview: String?,
    passionFont: FontFamily,
    dongleRegular: FontFamily,
    landing: () -> FocusRequester?,
) {
    val density = LocalDensity.current
    val scaled = remember(density) { Density(density.density * DETAILS_CARD_SCALE, density.fontScale) }
    CompositionLocalProvider(LocalDensity provides scaled) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .episodeSnapCard(snap)
                .width(DETAILS_CARD_WIDTH)
                .clip(DETAILS_CARD_SHAPE)
                .background(DETAILS_CARD_FACE)
                .border(1.dp, DETAILS_CARD_EDGE, DETAILS_CARD_SHAPE)
        ) {
            DetailsCardHeader(
                imageUrl = backdropUrl,
                title = title,
                meta = remember(releaseDate) { movieCardMeta(releaseDate) },
                passionFont = passionFont,
            )

            // The server list takes the overview's place as well as the buttons'.
            val text = overview.orEmpty()
            if (text.isNotBlank() && step != AnimeCardStep.List) {
                Text(
                    text = text,
                    fontFamily = dongleRegular,
                    fontSize = 16.sp,
                    lineHeight = 11.5.sp,
                    color = Color(0xFFE7E3E3),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                )
            }

            if (step == AnimeCardStep.List) {
                AnimeInlineServerList(
                    servers      = anime.serverOptions,
                    defaultIndex = anime.serverDefaultIdx,
                    dub          = anime.pendingDub,
                    onSelect     = { name -> anime.onServerPicked(name) },
                    // Held from BEFORE the list goes, so focus never drops onto
                    // the page behind the card (v587).
                    onBack       = { snap.holdFocusForStep(); anime.onPromptBack() },
                    onFocusTaken = { snap.stepFocused() },
                    modifier     = Modifier
                        .padding(top = 14.dp, bottom = 24.dp)
                        .padding(horizontal = 31.dp)
                        .width(CARD_GRID_WIDTH)
                        .focusGroup(),
                )
            } else Box(
                // As on the episode card: 30 dp under the overview, 36 dp above
                // the edge (20.2 dp under the glow room, which holds the rest).
                modifier = Modifier
                    .padding(top = 30.dp, bottom = 36.dp - (CARD_BUTTON_ROOM - CARD_BUTTON_HEIGHT))
                    .padding(horizontal = 31.dp)
                    .size(width = CARD_GRID_WIDTH, height = CARD_GRID_HEIGHT)
                    .focusGroup()
            ) {
                AnimeServerStepLabel(
                    dub = anime.pendingDub,
                    text = "which server?",
                    modifier = Modifier.offset(y = (-22).dp),
                )
                MovieCardServerPair(
                    dub          = anime.pendingDub,
                    passionFont  = passionFont,
                    startOn      = startOn,
                    onDefault    = { anime.onDefaultServer() },
                    onChoose     = { snap.holdFocusForStep(); anime.onChooseServer() },
                    // The card closes: focus lands on the pressed language button.
                    onBack       = { snap.holdFocusForStep(landing()); anime.onPromptBack() },
                    onFocusTaken = { snap.stepFocused() },
                )
                Text(
                    text = "BACK: change language",
                    color = Color(0xFF8B8D9A),
                    fontFamily = AppTypography.interSemiBold,
                    fontSize = 8.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = 10.dp),
                )
            }
        }
    }
}

/**
 * Default server / Choose a server, as on the episode card: they fade in over
 * SERVER_PAIR_FADE_MS, then take focus -- on [startOn], so coming back from
 * the list lands on Choose a server again.
 */
@Composable
private fun MovieCardServerPair(
    dub: Boolean,
    passionFont: FontFamily,
    startOn: Int,
    onDefault: () -> Unit,
    onChoose: () -> Unit,
    onBack: () -> Unit,
    onFocusTaken: () -> Unit,
) {
    val focus = remember { List(2) { FocusRequester() } }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(SERVER_PAIR_FADE_MS))
    }
    LaunchedEffect(Unit) {
        delay(50)
        try { focus[startOn.coerceIn(0, 1)].requestFocus() } catch (_: Exception) {}
        onFocusTaken()
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
        MovieCardButton(
            text = "Default server",
            colors = if (dub) AnimeDubButtonColors else AnimeSubButtonColors,
            passionFont = passionFont,
            index = 0,
            focus = focus,
            onBack = onBack,
            onClick = onDefault,
        )
        MovieCardButton(
            text = "Choose a server",
            colors = if (dub) AnimeDubChooseColors else AnimeSubChooseColors,
            passionFont = passionFont,
            index = 1,
            focus = focus,
            onBack = onBack,
            onClick = onChoose,
        )
    }
}

/**
 * One of the pair: the episode card's button (OverlayWatchButton) -- size,
 * glow, press and keys. Left / Right move between the two; every other
 * direction is an edge, so focus cannot wander onto the page; BACK walks back.
 */
@Composable
private fun MovieCardButton(
    text: String,
    colors: ModularButtonColors,
    passionFont: FontFamily,
    index: Int,
    focus: List<FocusRequester>,
    onBack: () -> Unit,
    onClick: () -> Unit,
) {
    val extra = SOURCE_BUTTON_EXTRA_HEIGHT
    ModularButton(
        textConfig = ModularButtonTextConfig(text = text, fontSize = 14f, shadow = ButtonLabelShadow),
        isToggleable = false,
        fontFamily = passionFont,
        focusRequester = focus[index],
        modifier = Modifier
            .offset(x = CARD_COLUMN_STEP * index)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val target = when (event.key) {
                    Key.DirectionLeft  -> index - 1
                    Key.DirectionRight -> index + 1
                    Key.DirectionUp, Key.DirectionDown -> -1
                    Key.Back -> { onBack(); return@onPreviewKeyEvent true }   // consume so Activity back doesn't fire
                    else -> return@onPreviewKeyEvent false
                }
                focus.getOrNull(target)?.let {
                    it.requestFocus()
                    BlueHiveApplication.playHoverSound()
                }
                true
            },
        dimensions = ModularButtonDimensions(
            mainWidth = CARD_BUTTON_WIDTH, mainHeight = 33.dp + extra, mainYOffset = 0.7.dp,
            secondWidth = CARD_BUTTON_WIDTH, secondHeight = 22.dp, secondYOffset = 18.dp + extra,
            shadowHeight = 12.dp, glowWidth = CARD_BUTTON_WIDTH + 23.8.dp, glowHeight = 55.8.dp + extra,
            mainCornerRadius = 7f, secondCornerRadius = 8f,
        ),
        colors = colors,
        glowConfig = ModularButtonGlowConfig(
            enabled = true,
            defaultRes = R.drawable.button_focus_wide_glow,
            toggledRes = R.drawable.button_focus_wide_nonglow,
            offsetX = (-11.8).dp,
            offsetY = (-2.5).dp
        ),
        animationConfig = WatchButtonAnimation,
        // ModularButton already plays the click.
        onClick = onClick
    )
}
