package com.example.bluehive.themed.shared

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * ONE PRESS OF BACK LEAVES. Without this the first BACK only moved focus out
 * of the row (Compose's own key handling on the focused card took it), and it
 * took a second press to leave (owner, 2026-11-28). The page takes BACK before
 * anything inside it can.
 */
internal fun Modifier.backLeaves(onBack: () -> Unit): Modifier = onPreviewKeyEvent { e ->
    if (e.key != Key.Back && e.key != Key.Escape) return@onPreviewKeyEvent false
    if (e.type == KeyEventType.KeyDown) onBack()
    true
}
