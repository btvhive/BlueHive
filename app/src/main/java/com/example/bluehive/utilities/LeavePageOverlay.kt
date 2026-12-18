package com.example.bluehive.utilities

import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.R

/**
 * BACK FROM A PAGE'S CONTENT ASKS (owner, v799): "Close Page" or "Top of Page",
 * instead of one Back to the top and a second to leave. Used by Favorites,
 * Watch History, Themed Content (rows and theme grid) and the Media Catalog.
 *
 * Close Page comes first and takes the focus (owner). It leaves exactly the way
 * Back from the top of the page does: this overlay's own Back callback steps
 * aside and Back is dispatched again, so the page's own leave path (its sound,
 * its clean-up, finish) runs, nothing copied here.
 *
 * Back while this is up = stay: the caller hides it and gives the focus back to
 * where it was ([onStay]). Pages that take Back in a preview key handler (the
 * Themed Content pages) must route that Back to [onStay] themselves.
 *
 * Same O3 card as the home's "Where would you like to go?" (ChoiceOverlay).
 */
@Composable
fun LeavePageOverlay(
    pageName: String,
    onTop: () -> Unit,
    onStay: () -> Unit,
) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val stay by rememberUpdatedState(onStay)
    val callback = remember {
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                BlueHiveApplication.playBackOutSound()
                stay()
            }
        }
    }
    DisposableEffect(dispatcher) {
        dispatcher?.addCallback(callback)
        onDispose { callback.remove() }
    }

    ChoiceOverlay(
        message    = "Leave $pageName?",
        leftText   = "Close Page",
        rightText  = "Top of Page",
        subMessage = "Close this page, or jump back to the top.",
        badgeIcon  = R.drawable.ic_overlay_compass,
        leftIcon   = R.drawable.ic_overlay_close,
        rightIcon  = R.drawable.ic_overlay_top,
        onLeft     = {
            callback.isEnabled = false
            dispatcher?.onBackPressed()
        },
        onRight    = onTop,
    )
}
