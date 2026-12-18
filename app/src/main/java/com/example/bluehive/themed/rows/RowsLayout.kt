package com.example.bluehive.themed.rows

import androidx.compose.ui.unit.dp

// ── The rows page's layout, in screen dp (the stack's own coordinates) ──────
// WIDE-CARD ROWS (design 6, 2026-11-28; mock-up docs/mockups/wide-cards/
// design6-full-width.html): rows run nearly edge to edge -- the frame pieces
// sit 28 dp in from each side (the owner's markup), the titles line up with the
// left one, four wide cards fit between them.
internal val ROWS_TITLE_X      = 30.dp
internal val ROWS_TITLE_Y      = 12.dp

// THE ROWS SIT 14 DP FURTHER RIGHT (owner, 2026-12-16, v821): room for the
// scroll bar left of them. Everything that belongs to a row -- its title, the
// frame pieces and the cards' strip -- moves by ROW_SHIFT (the frames now sit
// 42 dp in from the left, 14 from the right); the page title and the type
// buttons stay where they were. Declared before its uses: top-level vals start
// in file order.
internal val ROW_SHIFT         = 14.dp
internal val ROW_TITLE_X       = ROWS_TITLE_X + ROW_SHIFT   // a row's title, still lined up with its left frame piece

// THE PAGE STAYS PUT, THE ROWS MOVE (owner, 2026-11-28): the title is fixed
// and the rows slide inside an area under it (clipped at its top), like the
// Media Catalog's grid. They never slide further than the last row needs, so
// on the last rows the screen stays full -- the last row ends at the bottom
// with the rows above it showing, instead of sitting alone at the top.
internal val ROWS_AREA_Y       = 64.dp       // under the page title: the edge where scrolled rows are cut off (52, then 58; owner 2026-11-29: still "way too close" to the title)
internal val ROWS_AREA_H       = 476.dp      // to the bottom of the screen (540 - ROWS_AREA_Y)
internal val FIRST_HEADER_Y    = 8.dp       // row 0's title, in the area
internal val FOCUS_PEEK        = 60.dp       // a focused row's title sits this far down, the row above peeking
internal val BOTTOM_MARGIN     = 34.dp       // the last row's cards end this far above the bottom (12 until the owner's "a bit upward", 2026-11-28)
internal val ROW_PITCH         = 178.dp      // 188 / 42 until the tagline went (2026-11-29): its 10 dp taken out
internal val CARDS_BELOW_HEAD  = 32.dp       // header top -> card face top

// The frame pieces (TvWideLazyRow's, cut to the wide card).
internal val FRAME_L_X         = 28.dp + ROW_SHIFT          // 28 until v821
internal val FRAME_R_X         = 915.dp + ROW_SHIFT         // 915 until v821
internal val FRAME_W           = 17.dp
internal val FRAME_H           = 136.dp      // the 193 dp pieces cut to the wide card
internal val FRAME_UP          = 8.dp        // how far the frame (upper and lower pieces) starts above the card face (6 until "a little too low", owner 2026-11-29)
// The lower pieces fill the upper pieces' whole see-through slot (rows 37..706 of
// 740), one row into the caps at each end; 13.5 / 167 of 193 (the home rows'
// numbers) left ~3 dp empty at both ends ("too short", owner 2026-11-29).
internal val LINE_TOP          = FRAME_H * (36f / 740f)
internal val LINE_H            = FRAME_H * (672f / 740f)
// The lower body pieces sit in the upper pieces' see-through edge, placed as
// TvWideLazyRow places them (left: 23.1 of the upper's 25.4 dp in; right: at the
// upper's own x), scaled to the 17 dp upper (x 0.669). At 42 / 917 they were
// under the uppers' solid parts and never showed (owner, 2026-11-29).
internal val LINE_L_X          = 43.5.dp + ROW_SHIFT
internal val LINE_R_X          = 915.dp + ROW_SHIFT
internal val LINE_W            = 1.5.dp     // the 9 px piece at the upper's 102 px -> 17 dp scale

// The cards' strip, clipped between the frame pieces.
internal val STRIP_X           = 28.dp + ROW_SHIFT          // 28 until v821
internal val STRIP_W           = 904.dp
internal val STRIP_PAD_Y       = 24.dp       // room for the white glow above and below (12 before the glow image, 20 before the thicker edge, 2026-11-29)
internal val FIRST_CARD_PAD    = 27.dp       // first card at screen x 69 (55 until v821's ROW_SHIFT)
internal val WIDE_GAP          = 14.dp       // 17 until "3 pixels smaller" (owner, 2026-11-29); 12 before ~5 more (2026-11-28). 4 x 200 + 3 x 14 ends at screen x 911 (897 until v821)

// Moving around.
internal const val SLOTS = 4                 // cards fully shown per row
internal const val LEAD_RIGHT = 2            // going right, the remote stays on the 3rd card (slot 2) while the row moves
internal const val LEAD_LEFT = 1             // going left, on the 2nd (slot 1)
internal const val WINDOW_RADIUS = 2         // rows composed either side of the focused one
internal const val NAV_COOLDOWN_MS = 120L
// The row's slide when the remote moves along it: a spring like the home rows'
// focus scroll (Compose's default), no bounce, ~300 ms for one card.
internal val ROW_SLIDE = androidx.compose.animation.core.spring<Float>(
    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
)
