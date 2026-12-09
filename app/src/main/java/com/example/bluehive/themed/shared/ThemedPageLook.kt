package com.example.bluehive.themed.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// What both pages share. Each page's own layout lives next to it:
// rows/RowsLayout.kt and grid/ThemeGridScreen.kt.
internal val PAGE_TITLE_X     = 55.dp
internal val PAGE_TITLE_Y     = 18.dp
internal val CARD_COLUMN_W    = 112.dp      // the home rows' and catalog's card column
internal val CARD_SPACING     = 8.dp        // the catalog grid's gap (the grid page)
internal val TAGLINE_COLOR    = Color(0xFF9AA1B2)
