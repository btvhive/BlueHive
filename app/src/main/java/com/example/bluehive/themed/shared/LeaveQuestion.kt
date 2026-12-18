package com.example.bluehive.themed.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.utilities.LeavePageOverlay

/**
 * BACK ASKS (owner, v799): Back from a Themed Content page's titles asks
 * Close Page / Top of Page; from the buttons at the top ([atTop]) it still
 * leaves at once. Kept out of the screens' own functions, which sit at the
 * R8 register budget (checkMethodSizes).
 */
@Stable
internal class LeaveQuestion {
    var showing by mutableStateOf(false)
}

/**
 * The page's one Back handler (it replaces [backLeaves]). While the question is
 * up, Back means stay: this preview handler sees that Back before the overlay.
 */
internal fun Modifier.backAsks(
    q: LeaveQuestion,
    atTop: () -> Boolean,
    onBack: () -> Unit,
    onStay: () -> Unit,
): Modifier = backLeaves {
    when {
        q.showing -> { BlueHiveApplication.playBackOutSound(); q.showing = false; onStay() }
        atTop() -> onBack()
        else -> q.showing = true
    }
}

@Composable
internal fun LeaveQuestionOverlay(q: LeaveQuestion, pageName: String, onTop: () -> Unit, onStay: () -> Unit) {
    if (!q.showing) return
    LeavePageOverlay(
        pageName = pageName,
        onTop    = { q.showing = false; onTop() },
        onStay   = { q.showing = false; onStay() },
    )
}
