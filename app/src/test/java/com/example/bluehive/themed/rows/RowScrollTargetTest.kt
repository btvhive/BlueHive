package com.example.bluehive.themed.rows

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The Themed Content rows slide before the edge (owner, 2026-11-29, v714):
 * going right the remote stays on the 3rd card, going left on the 2nd, never
 * past either end, always on whole cards. -1 = leave the row where it is.
 */
class RowScrollTargetTest {

    private fun target(c: Int, first: Int, size: Int = 50, aligned: Boolean = true) =
        rowScrollTarget(c = c, first = first, aligned = aligned, size = size)

    @Test fun `first three cards from the start do not move the row`() {
        assertEquals(-1, target(c = 0, first = 0))
        assertEquals(-1, target(c = 1, first = 0))
        assertEquals(-1, target(c = 2, first = 0))
    }

    @Test fun `right past the 3rd card keeps the remote on the 3rd`() {
        assertEquals(1, target(c = 3, first = 0))     // card 3 now shows in slot 2
        assertEquals(2, target(c = 4, first = 1))
        assertEquals(10, target(c = 12, first = 9))
    }

    @Test fun `left before the 2nd card keeps the remote on the 2nd`() {
        assertEquals(-1, target(c = 4, first = 3))    // slot 1: no move
        assertEquals(2, target(c = 3, first = 3))     // slot 0 -> row back one
        assertEquals(0, target(c = 0, first = 1))     // the first card: row at its start
    }

    @Test fun `never past the end of the row`() {
        // 10 cards: the last start that still fills four slots is 6.
        assertEquals(-1, target(c = 9, first = 6, size = 10))   // already at the end: the last card is reached in slot 3
        assertEquals(6, target(c = 9, first = 5, size = 10))
        assertEquals(-1, target(c = 8, first = 6, size = 10))
    }

    @Test fun `short rows never move`() {
        assertEquals(-1, target(c = 2, first = 0, size = 3))
        assertEquals(-1, target(c = 3, first = 0, size = 4))
    }

    @Test fun `a row left part-way snaps back to whole cards`() {
        assertEquals(5, target(c = 6, first = 5, aligned = false))
    }
}
