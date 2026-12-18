package com.example.bluehive.details.shared.anime

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.bluehive.utilities.SnapEffect
import com.exjunk.lib.thanos.vanish.VanishGLSurfaceView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/*
 * The language row's snap, shared by both details screens (v828). It was the
 * TV page's episode card's alone (EpisodeSnap.kt, v585); the movie page's
 * anime buttons use it too now, so the server choice looks the same on both:
 * English / Japanese turn to dust and Default server / Choose a server fade in
 * where they were. The card's own snap (EpisodeSnapState) stays in
 * tvshowdetails and uses these.
 */

/** How long the snap holds the press. Playback starts only after it. */
internal const val SNAP_DURATION_MS = 1000L   // the user's call, 2026-10-27 (was 2 s)

/**
 * The duration handed to the particle renderer, longer than the hold so the
 * dust fills all of it. ThanosEffect's shader ends a particle at
 *   delay + life = (x / screenWidth) * D/4 + (D/4) * (1 + r),  r in [0, 1),
 * so the last one off a card centred on the screen (right edge at ~0.68 of
 * the width) goes at ~0.67 D: at D = 1000 the dust was gone by ~670 ms and
 * the rest of the second was empty. D = 1500 ends it at the 1 s mark, as
 * the loading screen begins.
 */
internal const val SNAP_RENDER_DURATION_MS = 1500L

/**
 * The dust's first frames overlap the card before the card hides, so nothing
 * blinks. 200 ms, not Favorites' 150: the surface is made fresh on each press
 * now, so its first frame (a new GL context, the shaders compiled) comes later.
 */
internal const val SNAP_HIDE_DELAY_MS = 200L

/** The longest the page refuses focus while the anime choice changes step -- see RowSnapHost.stepping. */
internal const val STEP_FOCUS_HOLD_MS = 600L

/** A capture that takes longer than this is abandoned: the press goes ahead without dust. */
internal const val SNAP_CAPTURE_TIMEOUT_MS = 600L

/** How long Default server / Choose a server take to fade in once the dust is gone (v585). */
internal const val SERVER_PAIR_FADE_MS = 350

private const val TAG = "RowSnap"

/**
 * Hands a recorded picture to the particle renderer; false when there is
 * nothing to animate with. Shared by the card's snap and the row's.
 */
internal suspend fun startDustOn(
    rendererOf: () -> VanishGLSurfaceView?,
    layer: GraphicsLayer?,
    bounds: Rect?,
): Boolean {
    // No dust below Android 7 (SnapEffect): the card or row simply goes.
    if (!SnapEffect.available()) return false
    // The surface is made on the press (rendererWanted): wait for it.
    val gl = snapshotFlow { rendererOf() }.first { it != null }!!
    layer ?: return false
    val box = bounds ?: return false
    if (box.width < 1f || box.height < 1f) return false
    var bitmap = layer.toImageBitmap().asAndroidBitmap()
    // The renderer uploads it as a GL texture, which a HARDWARE bitmap cannot be.
    // The copy reads the card back from the GPU (~2 MB): off the main thread,
    // which is drawing the press (v515).
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
        val hardware = bitmap
        bitmap = withContext(Dispatchers.Default) { hardware.copy(Bitmap.Config.ARGB_8888, false) } ?: return false
    }
    gl.startAnimationWithBitmap(
        bitmap,
        android.graphics.Rect(
            box.left.toInt(), box.top.toInt(), box.right.toInt(), box.bottom.toInt()
        ),
    )
    return true
}

/**
 * The anime language row's snap (v585): English or Japanese turns the
 * row -- both buttons -- to dust, and only once the dust is gone does
 * [snapThen]'s action run, which puts Default server / Choose a server in its
 * place (they fade in, SERVER_PAIR_FADE_MS). No second overlay. It degrades
 * like the card's snap: no renderer or a failed capture, and the row simply goes.
 *
 * [busy] from the press until the pair has faded in: keys are swallowed and
 * the page refuses focus, so nothing lands elsewhere while the row has no
 * button in it.
 */
@Stable
internal class RowSnapState(
    private val scope: CoroutineScope,
    private val rendererOf: () -> VanishGLSurfaceView?,
    private val warn: (String, Throwable) -> Unit,
    /** Starts the dust; false when there is nothing to animate with. Swapped in tests. */
    private val startDust: suspend (RowSnapState) -> Boolean = { startDustOn(rendererOf, it.layer, it.bounds) },
) {
    var busy by mutableStateOf(false)
        private set

    /** False while the dust has the row's place. */
    var rowVisible by mutableStateOf(true)
        private set

    /** The renderer is wanted for this row's dust. */
    var rendererWanted by mutableStateOf(false)
        private set

    internal var layer: GraphicsLayer? = null
    internal var bounds: Rect? = null

    /** Snap the row, then run [action]. A press while one is running does nothing. */
    fun snapThen(action: () -> Unit) {
        if (busy) return
        busy = true
        rendererWanted = true
        scope.launch {
            val dust = try {
                withTimeoutOrNull(SNAP_CAPTURE_TIMEOUT_MS) { startDust(this@RowSnapState) } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                warn("row capture failed; switching without the snap", t)
                false
            }
            if (dust) {
                delay(SNAP_HIDE_DELAY_MS)
                rowVisible = false
                delay(SNAP_DURATION_MS - SNAP_HIDE_DELAY_MS)
            } else {
                rowVisible = false
            }
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                warn("the row press's action failed", t)
            }
            // The row's place is the pair's now; it fades in from its own alpha.
            rowVisible = true
            delay(SERVER_PAIR_FADE_MS.toLong())
            busy = false
            if (dust) delay((SNAP_RENDER_DURATION_MS - SNAP_DURATION_MS - SERVER_PAIR_FADE_MS).coerceAtLeast(0L))
            rendererWanted = false
        }
    }
}

/**
 * On the language row: records its drawing for the dust (and draws that, so
 * it looks exactly as before), tracks its bounds and hides it while the dust
 * has its place.
 */
internal fun Modifier.rowSnap(row: RowSnapState): Modifier = this
    .graphicsLayer { alpha = if (row.rowVisible) 1f else 0f }
    .onGloballyPositioned { row.bounds = it.boundsInRoot() }
    .drawWithContent {
        val layer = row.layer
        if (layer == null) {
            drawContent()
        } else {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
    }
