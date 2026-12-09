package com.example.bluehive.themed.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluehive.utilities.AppTypography

private val PANEL_SHAPE = RoundedCornerShape(12.dp)

/** "Nothing here" / "Failed to load", on either page. */
@Composable
internal fun ThemedEmptyState(title: String, body: String) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(Color(0xFF121213), PANEL_SHAPE)
                .border(1.dp, Color(0xFF3A3737), PANEL_SHAPE)
                .padding(horizontal = 40.dp, vertical = 28.dp)
                .width(520.dp),
        ) {
            Text(title, color = Color.White, fontFamily = AppTypography.interBold, fontSize = 20.sp,
                 textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            Text(body, color = Color(0xFFAAAAAA), fontFamily = AppTypography.interSemiBold, fontSize = 13.sp,
                 textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}
