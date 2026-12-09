package com.example.bluehive.utilities

import android.graphics.BitmapShader
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.bluehive.R
import java.lang.ref.WeakReference
import kotlin.math.max

/** How far a scrolled-up row or card fades out at the top edge of its area. */
internal val TOP_FADE = 24.dp

/** The dark scrim every page lays over [homeBackdrop] (Black 45%). */
internal val PAGE_SCRIM = Color.Black.copy(alpha = 0.45f)

// The smoothstep curve at 0, 1/4, 1/2, 3/4, 1 (mock-up docs/mockups/wide-cards/top-edge-1-fade.png).
private val FADE_CURVE = floatArrayOf(0f, 0.156f, 0.5f, 0.844f, 1f)
private val FADE_STOPS = FloatArray(FADE_CURVE.size) { it / (FADE_CURVE.size - 1f) }

// One decoded home_screen for every page and every fade, so the GPU holds ONE
// 8 MB texture (the AFTMM's texture cache is 48 MB; see android7-texture-cache-thrash).
private var backdropRef: WeakReference<ImageBitmap>? = null

/** The page background picture (R.drawable.home_screen), shared. */
@Composable
internal fun homeBackdrop(): ImageBitmap {
    val res = LocalContext.current.resources
    return remember {
        backdropRef?.get() ?: ImageBitmap.imageResource(res, R.drawable.home_screen)
            .also { backdropRef = WeakReference(it) }
    }
}

/** [homeBackdrop] as a painter, for the page's full-screen Image (ContentScale.Crop). */
@Composable
internal fun homeBackdropPainter(): Painter {
    val bmp = homeBackdrop()
    return remember(bmp) { BitmapPainter(bmp) }
}

/**
 * IDEA 1 (owner, 2026-11-29: "Build 1 (fade)"; the grid page too, "make it the
 * same"): whatever scrolls up under the page title melts away over [TOP_FADE]
 * instead of stopping at a hard line, and the page background shows through as
 * it is -- no black band over the blue. It comes in with the scroll
 * ([scrolledPx], how far the content has moved up, 0 at the top), so at the
 * top of the page nothing is faded.
 *
 * How (2026-11-30, for the AFTMM Fire Stick, Android 7): the first version
 * masked the content on its own offscreen layer (DstIn), which made the whole
 * list draw twice per frame -- Favorites went from 16-22% late frames to 63%.
 * Now the content is drawn as it is and the strip is painted over with the page
 * background itself ([homeBackdrop] under [scrim], placed exactly where the
 * page's ContentScale.Crop Image puts it) at the fade's alpha: one rectangle,
 * no layer, the same picture on screen.
 *
 * Only for an area that sits straight on the page background (all five pages).
 */
internal fun Modifier.topFade(
    scrim: () -> Color = { PAGE_SCRIM },
    scrolledPx: () -> Float,
): Modifier = composed {
    val backdrop = homeBackdrop()
    val cover = remember(backdrop) { StripCover(backdrop) }
    this
        .onGloballyPositioned { c ->
            cover.origin = c.positionInRoot()
            val root = c.findRootCoordinates().size
            cover.rootW = root.width.toFloat()
            cover.rootH = root.height.toFloat()
        }
        .drawWithContent {
            drawContent()
            val fadePx = TOP_FADE.toPx()
            val k = (scrolledPx() / fadePx).coerceIn(0f, 1f)
            if (k == 0f) return@drawWithContent
            val paint = cover.paint(fadePx, k, scrim()) ?: return@drawWithContent
            drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, fadePx, paint) }
        }
}

/** The strip's paint: the backdrop (Crop-placed, scrim on top) times the fade's alpha. */
private class StripCover(private val backdrop: ImageBitmap) {
    var origin: Offset? = null
    var rootW = 0f
    var rootH = 0f

    private val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    private val bitmapShader = BitmapShader(backdrop.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val matrix = Matrix()
    private var keyX = Float.NaN; private var keyY = Float.NaN; private var keyW = 0f; private var keyH = 0f
    private var keyFade = 0f; private var keyK = -1f; private var keyScrim = 0

    fun paint(fadePx: Float, k: Float, scrim: Color): android.graphics.Paint? {
        val o = origin ?: return null
        if (rootW <= 0f || rootH <= 0f) return null
        if (o.x != keyX || o.y != keyY || rootW != keyW || rootH != keyH) {
            // Where the page's full-screen Crop Image draws the picture, in this area's coordinates.
            val bw = backdrop.width.toFloat(); val bh = backdrop.height.toFloat()
            val s = max(rootW / bw, rootH / bh)
            matrix.setScale(s, s)
            matrix.postTranslate((rootW - bw * s) / 2f - o.x, (rootH - bh * s) / 2f - o.y)
            bitmapShader.setLocalMatrix(matrix)
            keyX = o.x; keyY = o.y; keyW = rootW; keyH = rootH
            keyK = -1f                                    // rebuild the ComposeShader too
        }
        if (k != keyK || fadePx != keyFade) {
            val colors = IntArray(FADE_CURVE.size) { i ->
                Color.Black.copy(alpha = k * (1f - FADE_CURVE[i])).toArgb()
            }
            val alpha = LinearGradient(0f, 0f, 0f, fadePx, colors, FADE_STOPS, Shader.TileMode.CLAMP)
            paint.shader = ComposeShader(bitmapShader, alpha, PorterDuff.Mode.DST_IN)
            keyK = k; keyFade = fadePx
        }
        val sc = scrim.toArgb()
        if (sc != keyScrim || paint.colorFilter == null) {
            paint.colorFilter = PorterDuffColorFilter(sc, PorterDuff.Mode.SRC_ATOP)
            keyScrim = sc
        }
        return paint
    }
}
