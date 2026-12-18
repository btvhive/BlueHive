package com.example.bluehive.utilities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/*
 * Title-card art without graphics layers (v825, 2026-12-17).
 *
 * Every Compose `Image` and every `Modifier.clip` makes a graphics layer (a RenderNode).
 * On the Fire TV 4K Max (AFTKA, Android 9) a layer costs ~0.5 ms to record the first time
 * it is drawn, where a plain draw costs 0.02-0.08 ms (atrace, fully compiled app). A card
 * had six layers, so drawing a new row of 8 cards spent ~25 ms on first records alone.
 *
 * These two draw the same pixels without the layer:
 *  - [NoClipImage]: Compose's own Image minus its clipToBounds(). Only for painters that
 *    stay inside their box (ContentScale.FillBounds, Fit, Inside). Crop draws past the
 *    box and needs the clip.
 *  - [clipNoLayer]: the same anti-aliased clip as Modifier.clip(shape), done on the
 *    canvas. Skia turns a rounded-rect path clip into the same clipRRect that a layer's
 *    outline clip uses, so the edges match (checked by screenshot diff, v825).
 *
 * Keep a real layer where something animates by itself (a crossfade, a scale): there the
 * layer lets only that part re-record each frame. That is why the poster keeps its
 * Modifier.clip and the card's press-scale wrapper keeps its graphicsLayer.
 */

/** Compose's Image (foundation 1.9.5) without clipToBounds(); see the note above. */
@Composable
@NonRestartableComposable
fun NoClipImage(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }
    Layout(
        modifier
            .then(semantics)
            .paint(painter, alignment = alignment, contentScale = contentScale),
        NoClipImageMeasurePolicy,
    )
}

// The same size rule as Image: take the smallest size the parent allows.
private val NoClipImageMeasurePolicy = MeasurePolicy { _, constraints ->
    layout(constraints.minWidth, constraints.minHeight) {}
}

/** The same clip as Modifier.clip(shape), drawn on the canvas instead of in a layer. */
fun Modifier.clipNoLayer(shape: Shape): Modifier = this.drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    onDrawWithContent {
        clipPath(path) { this@onDrawWithContent.drawContent() }
    }
}
