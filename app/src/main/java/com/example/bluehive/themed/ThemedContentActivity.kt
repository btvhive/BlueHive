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
import com.example.bluehive.themed.rows.ThemedContentScreen

/** The sidebar's Themed Content (HomeSidebar). */
fun openThemedContentScreen(context: Context, profileId: Int = -1) {
    context.startActivity(Intent(context, ThemedContentActivity::class.java).putExtra("PROFILE_ID", profileId))
}

/** The rows page (rows/ThemedContentScreen). The manifest names this class. */
class ThemedContentActivity : ComponentActivity() {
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
        val profileId = intent.getIntExtra("PROFILE_ID", -1)
        setContent { ThemedContentScreen(profileId, onBack = ::leave) }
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
