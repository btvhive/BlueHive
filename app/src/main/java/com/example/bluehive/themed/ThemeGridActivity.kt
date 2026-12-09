package com.example.bluehive.themed

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.bluehive.BlueHiveApplication
import com.example.bluehive.themed.data.ThemeRow
import com.example.bluehive.themed.grid.ThemeGridScreen

/** One theme's full grid: what OK on a row's title opens. */
fun openThemeGridScreen(context: Context, theme: ThemeRow, profileId: Int = -1, show: String = "all") {
    context.startActivity(
        Intent(context, ThemeGridActivity::class.java)
            .putExtra("PROFILE_ID", profileId)
            .putExtra("SLUG", theme.slug)
            .putExtra("TITLE", theme.title)
            .putExtra("TAGLINE", theme.tagline)
            .putExtra("COUNT_ALL", theme.counts.all)
            .putExtra("COUNT_MOVIE", theme.counts.movie)
            .putExtra("COUNT_TV", theme.counts.tv)
            .putExtra("SHOW", show)
    )
}

/** The grid page (grid/ThemeGridScreen). The manifest names this class. */
class ThemeGridActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leave()
        })
        val i = intent
        val counts = mapOf(
            "all" to i.getIntExtra("COUNT_ALL", 0),
            "movie" to i.getIntExtra("COUNT_MOVIE", 0),
            "tv" to i.getIntExtra("COUNT_TV", 0),
        )
        setContent {
            ThemeGridScreen(
                slug = i.getStringExtra("SLUG") ?: "",
                title = i.getStringExtra("TITLE") ?: "",
                tagline = i.getStringExtra("TAGLINE") ?: "",
                counts = counts,
                profileId = i.getIntExtra("PROFILE_ID", -1),
                initialShow = i.getStringExtra("SHOW") ?: "all",
                onBack = ::leave,
            )
        }
    }

    private fun leave() {
        if (isFinishing) return
        BlueHiveApplication.playBackOutSound()
        BlueHiveApplication.coilImageLoader.memoryCache?.clear()
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { BlueHiveApplication.coilImageLoader.memoryCache?.clear() }
    }
}
