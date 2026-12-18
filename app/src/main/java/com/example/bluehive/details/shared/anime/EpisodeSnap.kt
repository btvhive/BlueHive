package com.example.bluehive.details.shared.anime

import com.example.bluehive.utilities.SnapEffect
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.bluehive.details.shared.playback.PlaybackSession
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import com.exjunk.lib.thanos.vanish.VanishContainer
import com.exjunk.lib.thanos.vanish.VanishGLSurfaceView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** After the press's action, how long to wait for the extraction to begin before giving the card back. */
private const val SNAP_START_WAIT_MS = 3000L

/** After a successful extraction, how long the player may take to cover this screen. */
private const val SNAP_PLAYER_OPEN_WAIT_MS = 3000L

private const val TAG = "EpisodeSnap"

/**
 * The episode overlay's snap: a Watch on ... press turns the card to dust
 * (ThanosEffect's particle renderer) and the press's action -- starting the
 * source chain -- runs only once the dust has finished.
 *
 * ONE PATH, THREE PHASES, and every way out of each is handled:
 *
 *   Idle     -> the card is shown and takes presses.
 *   Snapping -> the card is captured and handed to the particle renderer;
 *               the card hides once the dust covers it; keys are swallowed.
 *               After [SNAP_DURATION_MS] the action runs, exactly once.
 *   Playing  -> the card stays hidden while the extraction runs; when it ends
 *               (an error, a cancel, or -- after the player opened -- the
 *               viewer coming back from it) the renderer is reset and the
 *               card comes back, focus still on the pressed button.
 *
 * What it guards against:
 *   - a second press while snapping or playing: ignored (phase check);
 *   - no renderer yet, a capture that fails or hangs: no dust, the card hides
 *     and the action runs at once -- the snap can delay playback, never block it;
 *   - the action throwing: the card comes back and the phase returns to Idle;
 *   - the screen closing mid-snap: the scope is cancelled with the screen, so
 *     the action never runs for a page that is gone;
 *   - an extraction that never begins: the card returns after [SNAP_START_WAIT_MS].
 *
 * WHY IT CAPTURES THE CARD ITSELF: the library's own capture (VanishEffect's
 * vanishable) replays the card's drawing into an android.graphics.Picture,
 * and a Picture cannot hold layered content -- the still and the focus glow
 * (both drawn on graphics layers) vanished from the card (v463). Recording
 * the card into a Compose GraphicsLayer and taking its bitmap keeps all of
 * it, and the card draws normally the rest of the time.
 */
@Stable
internal class EpisodeSnapState(
    private val scope: CoroutineScope,
    /** Starts the dust; false when there is nothing to animate with. Swapped in tests. */
    private val startDust: suspend (EpisodeSnapState) -> Boolean = { it.startRendererDust() },
    /** android.util.Log outside tests, where it does not exist. */
    private val warn: (String, Throwable) -> Unit = { message, t -> Log.w(TAG, message, t) },
) {

    enum class Phase { Idle, Snapping, Playing }

    var phase by mutableStateOf(Phase.Idle)
        private set

    /** False while the dust (or the loading screen) has the card's place. */
    var cardVisible by mutableStateOf(true)
        private set

    /**
     * The particle renderer's surface is wanted: from a press until the dust
     * is gone. It is NOT kept while the overlay idles or while the player is
     * up -- a live GL surface behind the player has to be rebuilt before this
     * screen can draw its first frame on the way back, which added ~60 ms to
     * every player close (v463-v467: 305 ms average against 246 ms in v462).
     */
    var rendererWanted by mutableStateOf(false)
        private set

    /** The particle renderer, once its surface exists; null otherwise. */
    var renderer by mutableStateOf<VanishGLSurfaceView?>(null)
        internal set

    internal var layer: GraphicsLayer? = null
    internal var bounds: Rect? = null

    /**
     * The anime card's English / Japanese row: snapped on its own, the card
     * staying (v585). Shares this snap's renderer -- see RowSnapState.
     */
    val row = RowSnapState(scope, rendererOf = { renderer }, warn = warn)

    /**
     * The anime card is changing step (v587): the step on screen -- and the
     * button focus was on -- leaves composition a frame or two before the
     * next step's button takes focus, and in that gap Android handed focus to
     * the first focusable thing on the page, Add to Favorites, which lit up
     * behind the card (BACK from the server list). The page refuses focus
     * from [holdFocusForStep] until [stepFocused], or STEP_FOCUS_HOLD_MS at most.
     */
    var stepping by mutableStateOf(false)
        private set
    private var steppingRelease: Job? = null

    /**
     * Where focus that enters the page during a hold goes instead (the movie
     * page, v830): its language button, when the card is closing. Null
     * refuses it, as the TV page always does.
     */
    internal var landing: FocusRequester? = null
        private set

    /**
     * Where focus that enters the page while the card snaps or plays goes
     * instead. The TV page's pressed button is in its card, so it has none
     * (null: refused). The movie page's is on the page: the anime flow
     * hands focus back to it while the card snaps (restoreFocus), and the
     * player's return asks for it before the card is idle again.
     */
    internal var pageLanding: () -> FocusRequester? = { null }

    /** Call BEFORE the state change that swaps the card's step. */
    fun holdFocusForStep(landing: FocusRequester? = null) {
        this.landing = landing
        stepping = true
        steppingRelease?.cancel()
        steppingRelease = scope.launch {
            delay(STEP_FOCUS_HOLD_MS)
            stepping = false
        }
    }

    /** The new step's button has focus: the page may take it again. */
    fun stepFocused() {
        steppingRelease?.cancel()
        steppingRelease = null
        stepping = false
    }

    /**
     * A failure the playback flow reports outside the session -- the anime
     * flow's "couldn't reach" and "no dub" notices. Read in snapshot scope,
     * so it may read Compose state. Set by the episode overlay.
     */
    internal var flowFailed: () -> Boolean = { false }

    /**
     * Snap the card, then run [action]. A press while a snap or its playback
     * is in progress does nothing.
     */
    fun snapThen(action: () -> Unit) {
        if (phase != Phase.Idle) return
        phase = Phase.Snapping
        rendererWanted = true
        scope.launch {
            val dust = try {
                withTimeoutOrNull(SNAP_CAPTURE_TIMEOUT_MS) { startDust(this@EpisodeSnapState) } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                warn("capture failed; playing without the snap", t)
                false
            }
            if (dust) {
                delay(SNAP_HIDE_DELAY_MS)
                cardVisible = false
                delay(SNAP_DURATION_MS - SNAP_HIDE_DELAY_MS)
            } else {
                cardVisible = false
                rendererWanted = false
            }
            phase = Phase.Playing
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                warn("the press's action failed", t)
                finish()
                return@launch
            }
            // The renderer runs longer than the hold (SNAP_RENDER_DURATION_MS):
            // let the last of the dust go, then drop the surface.
            if (dust) {
                delay(SNAP_RENDER_DURATION_MS - SNAP_DURATION_MS + SNAP_HIDE_DELAY_MS)
                rendererWanted = false
            }
        }
    }

    /**
     * As [snapThen], but a press that arrives while a snap or its playback is
     * still in progress runs [action] at once instead of being dropped. For
     * the anime flow's server choice: it comes from a dialog, never twice
     * from the card, and must never be lost.
     */
    fun snapThenOrNow(action: () -> Unit) {
        if (phase == Phase.Idle) snapThen(action) else action()
    }

    /**
     * Playing: wait for the extraction to begin (or fail at once), then to
     * end, and give the card back -- but after a SUCCESSFUL extraction, not
     * until the viewer is back from the player. The player takes a moment to
     * open over this screen, and handing the card back as the extraction
     * ended flashed it between the loading screen and the player (v466). So:
     * an error or a cancel (or [flowFailed]) gives it back at once;
     * otherwise wait for the screen to be covered (stopped) and then resumed.
     * A player that never opens (the launch refused) gives it back after
     * [SNAP_PLAYER_OPEN_WAIT_MS].
     *
     * STOPPED, NOT PAUSED (v481): the anime flow's on-device extractor is an
     * activity of its own, and its result can arrive before this screen is
     * resumed again -- already "paused", so the old check passed at once and
     * the brief resume before the player covered the screen gave the card
     * back for a frame. Only a full-screen activity stops this one.
     */
    suspend fun awaitPlaybackEnd(session: PlaybackSession, lifecycle: Lifecycle) {
        withTimeoutOrNull(SNAP_START_WAIT_MS) {
            snapshotFlow { session.isExtracting || session.extractionError != null || flowFailed() }.first { it }
        }
        snapshotFlow { session.isExtracting }.first { !it }
        val playerOpening = session.extractionError == null && !session.extractCancelled && !flowFailed()
        if (playerOpening) {
            val covered = withTimeoutOrNull(SNAP_PLAYER_OPEN_WAIT_MS) {
                lifecycle.currentStateFlow.first { !it.isAtLeast(Lifecycle.State.STARTED) }
            }
            if (covered != null) {
                lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            }
        }
        finish()
    }

    /**
     * Runs [whilePlaying] each time the phase turns Playing, cancelling it if
     * the phase leaves Playing first. Read in a flow, so the composable that
     * starts it never recomposes on a phase change.
     */
    suspend fun followPlayback(whilePlaying: suspend () -> Unit) {
        snapshotFlow { phase == Phase.Playing }.collectLatest { playing -> if (playing) whilePlaying() }
    }

    /** Back to Idle, the card shown. Internal so a test can end a playback. */
    internal fun finish() {
        try {
            renderer?.resetAnimation()
        } catch (t: Throwable) {
            warn("renderer reset failed", t)
        }
        rendererWanted = false
        cardVisible = true
        phase = Phase.Idle
    }

    /** Hands the card's picture to the renderer; false when there is nothing to animate with. */
    internal suspend fun startRendererDust(): Boolean = startDustOn({ renderer }, layer, bounds)
}

/**
 * The overlay's snap state, and the wait for the playback it started. Held by
 * the screen, not the overlay, so the page can refuse focus while it runs --
 * see blockFocusWhileSnapping.
 */
@Composable
internal fun rememberEpisodeSnap(session: PlaybackSession): EpisodeSnapState {
    val scope = rememberCoroutineScope()
    val snap = remember { EpisodeSnapState(scope) }
    snap.layer = rememberGraphicsLayer()
    snap.row.layer = rememberGraphicsLayer()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Followed in a flow, not read here: this runs in the screen function, and
    // reading the phase recomposed the whole screen three times a press (v515).
    LaunchedEffect(snap) { snap.followPlayback { snap.awaitPlaybackEnd(session, lifecycle) } }
    return snap
}

/**
 * On the card: records its drawing into the snap's layer (and draws that,
 * so the card looks exactly as before), tracks its bounds for the renderer,
 * hides it while the dust has its place, and swallows keys while snapping.
 */
internal fun Modifier.episodeSnapCard(snap: EpisodeSnapState): Modifier = this
    .onPreviewKeyEvent { snap.phase == EpisodeSnapState.Phase.Snapping || snap.row.busy }
    .graphicsLayer { alpha = if (snap.cardVisible) 1f else 0f }
    .onGloballyPositioned { snap.bounds = it.boundsInRoot() }
    .drawWithContent {
        val layer = snap.layer
        if (layer == null) {
            drawContent()
        } else {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
    }

/**
 * On the page (under the overlay): while a snap or its playback runs, focus
 * cannot enter it -- or, on the movie page, only onto its pressed button
 * (EpisodeSnapState.pageLanding, landing). The card hides and the loading screen's trap takes focus a
 * frame after it appears; if focus is dropped anywhere in between, Android
 * hands it back to the first focusable thing on the page -- Add to Favorites,
 * which lit up through the dust (v465). With the page closed to focus there
 * is nothing there for it to land on. Explicit requestFocus() calls (the
 * return to the pressed button, Back to the tile) are not affected.
 */
// focusProperties.enter: experimental in Compose 1.7, stable (as onEnter) later.
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.blockFocusWhileSnapping(snap: EpisodeSnapState): Modifier = this
    .focusProperties {
        enter = {
            when {
                snap.phase != EpisodeSnapState.Phase.Idle || snap.row.busy -> snap.pageLanding() ?: FocusRequester.Cancel
                snap.stepping -> snap.landing ?: FocusRequester.Cancel
                else -> FocusRequester.Default
            }
        }
    }
    .focusGroup()

/**
 * The dust's GL surface (ThanosEffect's VanishContainer, which puts it on top
 * of the window), composed only while [EpisodeSnapState.rendererWanted]. The
 * snap is told about it when it exists and forgets it when it goes.
 */
@Composable
internal fun EpisodeSnapRenderer(snap: EpisodeSnapState) {
    if (!SnapEffect.available()) return
    DisposableEffect(snap) { onDispose { snap.renderer = null } }
    VanishContainer(
        modifier = Modifier.fillMaxSize(),
        onGLSurfaceViewCreated = {
            it.setAnimationConfig(duration = SNAP_RENDER_DURATION_MS.toFloat(), particleSize = 2f)
            snap.renderer = it
        },
    ) {}
}
